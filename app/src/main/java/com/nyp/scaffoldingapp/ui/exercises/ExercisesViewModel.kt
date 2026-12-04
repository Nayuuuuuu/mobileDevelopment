package com.nyp.scaffoldingapp.ui.exercises

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.ExerciseRepository
import com.nyp.scaffoldingapp.data.RefreshResult
import com.nyp.scaffoldingapp.models.Exercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LoadStatus {
    object Loading : LoadStatus
    object Loaded : LoadStatus
    data class Failed(val message: String) : LoadStatus
}

data class ExercisesUiState(
    val status: LoadStatus = LoadStatus.Loading,
    val exercises: List<Exercise> = emptyList(),   // after search and filters
    val totalCount: Int = 0,                       // before search and filters
    val muscles: List<String> = emptyList(),
    val equipments: List<String> = emptyList(),
    val selectedMuscle: String? = null,
    val selectedEquipment: String? = null,
    val favouritesOnly: Boolean = false,
    val favouriteIds: Set<Int> = emptySet(),
    val isFiltering: Boolean = false,
    val todaysPick: Exercise? = null,
    val lastUpdated: Long? = null                  // epoch millis of the last good refresh
)

class ExercisesViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = ExerciseRepository.get(application)

    private val status = MutableStateFlow<LoadStatus>(LoadStatus.Loading)
    private val lastUpdated = MutableStateFlow(repository.lastUpdated())

    // null = guest. The screen passes the logged-in user's id in through setUser().
    private val userId = MutableStateFlow<String?>(null)

    // Search and filters live in SavedStateHandle, so they survive process death too.
    // The query is kept separate from uiState so typing in the search box never lags.
    val query: StateFlow<String> = savedState.getStateFlow(KEY_QUERY, "")
    private val selectedMuscle = savedState.getStateFlow<String?>(KEY_MUSCLE, null)
    private val selectedEquipment = savedState.getStateFlow<String?>(KEY_EQUIPMENT, null)
    private val favouritesOnly = savedState.getStateFlow(KEY_FAVOURITES_ONLY, false)

    private data class Filters(
        val query: String,
        val muscle: String?,
        val equipment: String?,
        val favouritesOnly: Boolean
    ) {
        val isActive get() = query.isNotBlank() || muscle != null || equipment != null || favouritesOnly
    }

    private val filters = combine(query, selectedMuscle, selectedEquipment, favouritesOnly) { q, m, e, f ->
        Filters(q, m, e, f)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val favouriteIds: Flow<Set<Int>> = userId.flatMapLatest { id ->
        if (id == null) flowOf(emptySet()) else repository.observeFavouriteIds(id)
    }

    val uiState: StateFlow<ExercisesUiState> = combine(
        repository.exercises, favouriteIds, status, filters, lastUpdated
    ) { all, favourites, loadStatus, f, updated ->
        ExercisesUiState(
            status = loadStatus,
            exercises = all.filter { it.matches(f, favourites) },
            totalCount = all.size,
            muscles = all.flatMap { it.primaryMuscles }.distinct().sorted(),
            equipments = all.map { it.equipment }.filter { it.isNotBlank() }.distinct().sorted(),
            selectedMuscle = f.muscle,
            selectedEquipment = f.equipment,
            favouritesOnly = f.favouritesOnly,
            favouriteIds = favourites,
            isFiltering = f.isActive,
            todaysPick = pickForToday(all),
            lastUpdated = updated
        )
    }
        .flowOn(Dispatchers.Default)   // filtering a big list shouldn't run on the main thread
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    // ---------- Used by the Log tab ----------

    // The full list of names for the Log dropdown, ignoring the Exercises tab's search and filters
    val allExerciseNames: StateFlow<List<String>> = repository.exercises
        .map { list -> list.map { it.name }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // For the Log tab's recovery map: exercise name (lowercase) -> muscles it trains
    val muscleMap: StateFlow<Map<String, List<String>>> = repository.exercises
        .map { list -> list.associate { it.name.trim().lowercase() to it.primaryMuscles } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private var refreshJob: Job? = null

    init {
        refresh()
    }

    // ---------- Actions ----------

    fun setUser(id: String?) {
        userId.value = id
        // A guest can't have a favourites filter
        if (id == null) savedState[KEY_FAVOURITES_ONLY] = false
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return   // ignore taps while already loading
        refreshJob = viewModelScope.launch {
            status.value = LoadStatus.Loading
            status.value = when (val result = repository.refresh()) {
                is RefreshResult.Success -> {
                    lastUpdated.value = repository.lastUpdated()
                    LoadStatus.Loaded
                }
                is RefreshResult.Failure -> LoadStatus.Failed(result.message)
            }
        }
    }

    fun onQueryChange(text: String) { savedState[KEY_QUERY] = text }
    fun onMuscleSelected(muscle: String?) { savedState[KEY_MUSCLE] = muscle }
    fun onEquipmentSelected(equipment: String?) { savedState[KEY_EQUIPMENT] = equipment }
    fun onFavouritesOnlyChange(value: Boolean) { savedState[KEY_FAVOURITES_ONLY] = value }

    fun clearFilters() {
        savedState[KEY_QUERY] = ""
        savedState[KEY_MUSCLE] = null
        savedState[KEY_EQUIPMENT] = null
        savedState[KEY_FAVOURITES_ONLY] = false
    }

    /** Guests are stopped by requireLogin in the UI, but we check here too. */
    fun toggleFavourite(exerciseId: Int) {
        val user = userId.value ?: return
        val isFavourite = exerciseId in uiState.value.favouriteIds
        viewModelScope.launch { repository.setFavourite(user, exerciseId, !isFavourite) }
    }

    // ---------- Helpers ----------

    private fun Exercise.matches(f: Filters, favourites: Set<Int>): Boolean =
        (f.query.isBlank() || name.contains(f.query.trim(), ignoreCase = true)) &&
                (f.muscle == null || f.muscle in primaryMuscles) &&
                (f.equipment == null || equipment == f.equipment) &&
                (!f.favouritesOnly || id in favourites)

    // Same exercise all day, changes at midnight UTC
    private fun pickForToday(all: List<Exercise>): Exercise? {
        if (all.isEmpty()) return null
        val day = System.currentTimeMillis() / 86_400_000L
        return all[(day % all.size).toInt()]
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_MUSCLE = "muscle"
        const val KEY_EQUIPMENT = "equipment"
        const val KEY_FAVOURITES_ONLY = "favourites_only"
    }
}