package com.nyp.scaffoldingapp.ui.log

enum class RecoveryStatus { READY, ALMOST, RECOVERING }

data class MuscleRecovery(
    val muscle: String,
    val lastTrained: Long?,          // null = never logged
    val status: RecoveryStatus
)

private const val HOUR_MS = 3_600_000L

/**
 * @param muscleMap exercise name (trimmed, lowercase) -> muscles it trains.
 *                  Comes from ExercisesViewModel.muscleMap.
 */
fun computeRecovery(
    history: List<WorkoutLog>,
    muscleMap: Map<String, List<String>>,
    now: Long = System.currentTimeMillis()
): List<MuscleRecovery> {
    val allMuscles = muscleMap.values.flatten().distinct().sorted()

    val lastTrained = mutableMapOf<String, Long>()
    history.forEach { log ->
        muscleMap[log.exercise.trim().lowercase()]?.forEach { muscle ->
            lastTrained[muscle] = maxOf(lastTrained[muscle] ?: 0L, log.timestamp)
        }
    }

    return allMuscles.map { muscle ->
        val last = lastTrained[muscle]
        val hours = last?.let { (now - it) / HOUR_MS }
        val status = when {
            hours == null -> RecoveryStatus.READY
            hours < 24 -> RecoveryStatus.RECOVERING
            hours < 48 -> RecoveryStatus.ALMOST
            else -> RecoveryStatus.READY
        }
        MuscleRecovery(muscle, last, status)
    }
}

fun formatAgo(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val hours = ((now - timestamp) / HOUR_MS).coerceAtLeast(0)
    return when {
        hours < 1 -> "Just now"
        hours < 24 -> "${hours}h ago"
        else -> "${hours / 24}d ago"
    }
}