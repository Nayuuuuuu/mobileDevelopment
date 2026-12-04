package com.nyp.scaffoldingapp.ui.progress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.ExerciseRepository
import com.nyp.scaffoldingapp.data.ProgressRepository
import com.nyp.scaffoldingapp.data.WorkoutLogRepository
import com.nyp.scaffoldingapp.data.local.AppDatabase
import com.nyp.scaffoldingapp.models.ProgressSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class ProgressUiState(
    val loading: Boolean = true,
    val settings: ProgressSettings = ProgressSettings.DEFAULT,
    val usingDefaultSettings: Boolean = false,   // true if MockAPI couldn't be reached
    val summary: ProgressSummary? = null
)

class ProgressViewModel(application: Application) : AndroidViewModel(application) {

    private val logRepository = WorkoutLogRepository(AppDatabase.get(application).workoutLogDao())
    private val exerciseRepository = ExerciseRepository.get(application)
    private val progressRepository = ProgressRepository()

    private val settings = MutableStateFlow(ProgressSettings.DEFAULT)
    private val settingsLoaded = MutableStateFlow(false)
    private val usingDefaults = MutableStateFlow(false)

    // exercise name (lowercase) -> the muscles it trains, from the Exercises data
    private val muscleMap = exerciseRepository.exercises.map { list ->
        list.associate { it.name.trim().lowercase() to it.primaryMuscles }
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        logRepository.logs, muscleMap, settings, settingsLoaded, usingDefaults
    ) { logs, muscles, s, loaded, defaults ->
        ProgressUiState(
            loading = !loaded,
            settings = s,
            usingDefaultSettings = defaults,
            summary = summarise(logs, s, muscles)
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    init {
        loadSettings()
    }

    fun loadSettings() {
        viewModelScope.launch {
            try {
                settings.value = progressRepository.fetchSettings()
                usingDefaults.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                settings.value = ProgressSettings.DEFAULT
                usingDefaults.value = true
            } finally {
                settingsLoaded.value = true
            }
        }
    }
}