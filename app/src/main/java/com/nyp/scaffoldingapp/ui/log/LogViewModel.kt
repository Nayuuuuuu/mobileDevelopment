package com.nyp.scaffoldingapp.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** REPS = sets x reps x weight. TIMED = sets x duration (plank, wall sit, stretches...). */
enum class LogKind { REPS, TIMED }

data class WorkoutLog(
    val id: Long,
    val exercise: String,
    val sets: Int,
    val reps: Int,
    val weight: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val isPersonalRecord: Boolean = false,
    val kind: LogKind = LogKind.REPS,
    val durationSeconds: Int = 0
)

data class LogFormState(
    val exercise: String = "",
    val kind: LogKind = LogKind.REPS,
    val sets: String = "",
    val reps: String = "",
    val weight: String = "",
    val duration: String = "",
    val exerciseError: String? = null,
    val setsError: String? = null,
    val repsError: String? = null,
    val weightError: String? = null,
    val durationError: String? = null
)

class LogViewModel : ViewModel() {

    private var nextId = 1L

    private val _form = MutableStateFlow(LogFormState())
    val form: StateFlow<LogFormState> = _form.asStateFlow()

    /** Newest first. Swap this for a Room-backed Flow (ExerciseDao) when ready. */
    private val _history = MutableStateFlow<List<WorkoutLog>>(emptyList())
    val history: StateFlow<List<WorkoutLog>> = _history.asStateFlow()

    /** Best previous result for the exercise currently selected in the form. */
    val previousBest: StateFlow<WorkoutLog?> =
        combine(_form, _history) { form, history -> bestFor(form.exercise, form.kind, history) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---- Form input -------------------------------------------------------

    fun onExerciseSelected(name: String, kind: LogKind) = _form.update {
        it.copy(
            exercise = name,
            kind = kind,
            exerciseError = null,
            repsError = null,
            weightError = null,
            durationError = null
        )
    }

    fun onSetsChange(v: String) = _form.update { it.copy(sets = v.filter(Char::isDigit), setsError = null) }
    fun onRepsChange(v: String) = _form.update { it.copy(reps = v.filter(Char::isDigit), repsError = null) }
    fun onDurationChange(v: String) =
        _form.update { it.copy(duration = v.filter(Char::isDigit).take(4), durationError = null) }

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
        val timed = f.kind == LogKind.TIMED
        val sets = f.sets.toIntOrNull()
        val reps = f.reps.toIntOrNull()
        val weight = f.weight.toDoubleOrNull()
        val duration = f.duration.toIntOrNull()

        val validated = f.copy(
            exerciseError = if (f.exercise.isBlank()) "Select an exercise" else null,
            setsError = when {
                sets == null -> "Required"
                sets !in 1..20 -> "1 to 20"
                else -> null
            },
            repsError = if (timed) null else when {
                reps == null -> "Required"
                reps !in 1..100 -> "1 to 100"
                else -> null
            },
            weightError = if (timed) null else when {
                weight == null -> "Required"
                weight < 0 || weight > 1000 -> "0 to 1000 kg"
                else -> null
            },
            durationError = if (!timed) null else when {
                duration == null -> "Required"
                duration !in 1..3600 -> "1 to 3600 sec"
                else -> null
            }
        )
        _form.value = validated

        val hasError = listOf(
            validated.exerciseError, validated.setsError, validated.repsError,
            validated.weightError, validated.durationError
        ).any { it != null }
        if (hasError) return false

        val name = f.exercise.trim()
        val prev = bestFor(name, f.kind, _history.value)
        val isPr = prev != null && if (timed) {
            duration!! > prev.durationSeconds
        } else {
            weight!! > prev.weight
        }

        val entry = WorkoutLog(
            id = nextId++,
            exercise = name,
            sets = sets!!,
            reps = if (timed) 0 else reps!!,
            weight = if (timed) 0.0 else weight!!,
            kind = f.kind,
            durationSeconds = if (timed) duration!! else 0,
            // A PR only counts if there was something to beat
            isPersonalRecord = isPr
        )
        _history.update { listOf(entry) + it }
        _form.value = LogFormState()
        return true
    }

    /** Prefill the form with the most recent workout. */
    fun repeatLast() {
        val last = _history.value.firstOrNull() ?: return
        val timed = last.kind == LogKind.TIMED
        _form.value = LogFormState(
            exercise = last.exercise,
            kind = last.kind,
            sets = last.sets.toString(),
            reps = if (timed) "" else last.reps.toString(),
            weight = if (timed) "" else formatWeight(last.weight),
            duration = if (timed) last.durationSeconds.toString() else ""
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

    private fun bestFor(exercise: String, kind: LogKind, history: List<WorkoutLog>): WorkoutLog? {
        val name = exercise.trim()
        if (name.isEmpty()) return null
        val matches = history.filter { it.exercise.equals(name, ignoreCase = true) && it.kind == kind }
        return if (kind == LogKind.TIMED) {
            matches.maxByOrNull { it.durationSeconds }
        } else {
            matches.maxWithOrNull(compareBy<WorkoutLog> { it.weight }.thenBy { it.reps })
        }
    }
}

// ---- Exercise type ----------------------------------------------------------

private val TIMED_KEYWORDS = listOf(
    "plank", "wall sit", "dead hang", "bar hang", "l-sit", "l sit",
    "isometric", "stretch", "hold"
)

/**
 * Decides from the exercise name whether it is logged by time or by reps/weight.
 * Add more keywords to TIMED_KEYWORDS as needed.
 */
fun logKindFor(exerciseName: String): LogKind {
    val n = exerciseName.trim().lowercase()
    return if (TIMED_KEYWORDS.any { n.contains(it) }) LogKind.TIMED else LogKind.REPS
}

// ---- Formatting -------------------------------------------------------------

fun formatWeight(w: Double): String =
    if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()

fun formatDuration(totalSeconds: Int): String =
    if (totalSeconds < 60) "${totalSeconds}s" else "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)