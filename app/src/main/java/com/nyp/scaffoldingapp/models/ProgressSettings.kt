package com.nyp.scaffoldingapp.models

/** Progress goals and muscle groups. Loaded from MockAPI, with these defaults if that fails. */
data class ProgressSettings(
    val weeklyTarget: Int,                 // sessions the ring counts up to
    val fullWeekSessions: Int,             // sessions that count as a full week
    val groups: List<String>,              // muscle groups, in display order
    val muscleGroups: Map<String, String>  // muscle (lowercase) -> group, e.g. "biceps" -> "Arms"
) {
    companion object {
        val DEFAULT = ProgressSettings(
            weeklyTarget = 5,
            fullWeekSessions = 3,
            groups = listOf("Chest", "Back", "Shoulders", "Arms", "Legs", "Core"),
            muscleGroups = mapOf(
                "chest" to "Chest",
                "lats" to "Back", "middle back" to "Back", "lower back" to "Back", "traps" to "Back",
                "shoulders" to "Shoulders", "neck" to "Shoulders",
                "biceps" to "Arms", "triceps" to "Arms", "forearms" to "Arms",
                "quadriceps" to "Legs", "hamstrings" to "Legs", "glutes" to "Legs",
                "calves" to "Legs", "adductors" to "Legs", "abductors" to "Legs",
                "abdominals" to "Core"
            )
        )
    }
}