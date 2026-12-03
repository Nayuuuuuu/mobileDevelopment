package com.nyp.scaffoldingapp.ui.exercises

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.ExerciseRepository
import com.nyp.scaffoldingapp.models.Exercise
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseDetailUiState(
    val isLoading: Boolean = true,      // true only until the database answers the first time
    val exercise: Exercise? = null,     // null after loading = really not found
    val isFavourite: Boolean = false
)

/**
 * The exercise id comes from the navigation route ("exercise/{id}"), which Navigation
 * puts in the SavedStateHandle automatically. It survives rotation and process death.
 */
class ExerciseDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = ExerciseRepository.get(application)
    private val exerciseId: Int = checkNotNull(savedStateHandle.get<Int>(ARG_ID)) { "Missing exercise id" }

    private val userId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val isFavourite: Flow<Boolean> = userId.flatMapLatest { id ->
        if (id == null) flowOf(false) else repository.observeIsFavourite(id, exerciseId)
    }

    // Looked up by id from the database, so search and filters on the list can't hide it
    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        repository.observeExercise(exerciseId), isFavourite
    ) { exercise, favourite ->
        ExerciseDetailUiState(isLoading = false, exercise = exercise, isFavourite = favourite)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseDetailUiState())

    fun setUser(id: String?) {
        userId.value = id
    }

    fun toggleFavourite() {
        val user = userId.value ?: return
        val now = uiState.value.isFavourite
        viewModelScope.launch { repository.setFavourite(user, exerciseId, !now) }
    }

    companion object {
        const val ARG_ID = "id"
    }
}
