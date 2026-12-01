package com.nyp.scaffoldingapp.ui.log

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import androidx.lifecycle.viewModelScope

data class WorkoutLog(
    val id: Long,
    val exercise: String,
    val sets: Int,
    val reps: Int,
    val weight: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val isPersonalRecord: Boolean = false
)

data class LogFormState(
    val exercise: String = "",
    val sets: String = "",
    val reps: String = "",
    val weight: String = "",
    val exerciseError: String? = null,
    val setsError: String? = null,
    val repsError: String? = null,
    val weightError: String? = null
)

class LogViewModel : ViewModel() {

    private var nextId = 1L

    private val _form = MutableStateFlow(LogFormState())
    val form: StateFlow<LogFormState> = _form.asStateFlow()

    /** Newest first. Swap this for a Room-backed Flow (ExerciseDao) when ready. */
    private val _history = MutableStateFlow<List<WorkoutLog>>(emptyList())
    val history: StateFlow<List<WorkoutLog>> = _history.asStateFlow()

    /** Best previous set for whatever exercise is currently typed in the form. */
    val previousBest: StateFlow<WorkoutLog?> =
        combine(_form, _history) { form, history -> bestFor(form.exercise, history) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---- Form input -------------------------------------------------------

    fun onExerciseChange(v: String) = _form.update { it.copy(exercise = v, exerciseError = null) }
    fun onSetsChange(v: String) = _form.update { it.copy(sets = v.filter(Char::isDigit), setsError = null) }
    fun onRepsChange(v: String) = _form.update { it.copy(reps = v.filter(Char::isDigit), repsError = null) }
    fun onWeightChange(v: String) {
        // allow digits and a single decimal point
        val cleaned = v.filter { it.isDigit() || it == '.' }
        if (cleaned.count { it == '.' } <= 1) {
            _form.update { it.copy(weight = cleaned, weightError = null) }
        }
    }

    // ---- Actions ----------------------------------------------------------

    fun save(): Boolean {
        val f = _form.value
        val sets = f.sets.toIntOrNull()
        val reps = f.reps.toIntOrNull()
        val weight = f.weight.toDoubleOrNull()

        val validated = f.copy(
            exerciseError = when {
                f.exercise.isBlank() -> "Exercise is required"
                f.exercise.trim().length < 2 -> "Enter at least 2 characters"
                else -> null
            },
            setsError = when {
                sets == null -> "Required"
                sets !in 1..20 -> "1 to 20"
                else -> null
            },
            repsError = when {
                reps == null -> "Required"
                reps !in 1..100 -> "1 to 100"
                else -> null
            },
            weightError = when {
                weight == null -> "Required"
                weight < 0 || weight > 1000 -> "0 to 1000 kg"
                else -> null
            }
        )
        _form.value = validated

        val hasError = listOf(
            validated.exerciseError, validated.setsError,
            validated.repsError, validated.weightError
        ).any { it != null }
        if (hasError) return false

        val name = f.exercise.trim()
        val prev = bestFor(name, _history.value)
        val entry = WorkoutLog(
            id = nextId++,
            exercise = name,
            sets = sets!!,
            reps = reps!!,
            weight = weight!!,
            // A PR only counts if there was something to beat
            isPersonalRecord = prev != null && weight > prev.weight
        )
        _history.update { listOf(entry) + it }
        _form.value = LogFormState()
        return true
    }

    /** Prefill the form with the most recent workout. */
    fun repeatLast() {
        val last = _history.value.firstOrNull() ?: return
        _form.value = LogFormState(
            exercise = last.exercise,
            sets = last.sets.toString(),
            reps = last.reps.toString(),
            weight = formatWeight(last.weight)
        )
    }

    fun delete(id: Long): WorkoutLog? {
        val removed = _history.value.firstOrNull { it.id == id } ?: return null
        _history.update { list -> list.filterNot { it.id == id } }
        return removed
    }

    fun restore(log: WorkoutLog) {
        _history.update { list -> (list + log).sortedByDescending { it.timestamp } }
    }

    // ---- Helpers ----------------------------------------------------------

    private fun bestFor(exercise: String, history: List<WorkoutLog>): WorkoutLog? {
        val name = exercise.trim()
        if (name.isEmpty()) return null
        return history
            .filter { it.exercise.equals(name, ignoreCase = true) }
            .maxWithOrNull(compareBy<WorkoutLog> { it.weight }.thenBy { it.reps })
    }
}

fun formatWeight(w: Double): String =
    if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()