package com.nyp.scaffoldingapp.ui.progress

import com.nyp.scaffoldingapp.models.ProgressSettings
import com.nyp.scaffoldingapp.ui.log.LogKind
import com.nyp.scaffoldingapp.ui.log.WorkoutLog
import java.util.TimeZone

/** Totals for one week. A session is a day with at least one logged workout. */
data class WeekStats(
    val sessions: Int = 0,
    val sets: Int = 0,
    val volumeKg: Double = 0.0,     // sets x reps x weight, for weighted exercises
    val timedSeconds: Int = 0       // sets x duration, for timed exercises
)

data class GroupStat(val name: String, val sets: Int) {
    val trained: Boolean get() = sets > 0
}

data class ProgressSummary(
    val thisWeek: WeekStats,
    val lastWeek: WeekStats,
    val currentStreak: Int,         // full weeks in a row
    val bestStreak: Int,
    val muscleGroups: List<GroupStat>
)

// ---- Dates ------------------------------------------------------------------

/** Days since 1970 in local time. */
fun localEpochDay(millis: Long): Long =
    Math.floorDiv(millis + TimeZone.getDefault().getOffset(millis), 86_400_000L)

/** The Monday on or before this day. (Day 0, 1 Jan 1970, was a Thursday.) */
fun weekStart(epochDay: Long): Long = epochDay - Math.floorMod(epochDay + 3, 7L)

// ---- Calculations -----------------------------------------------------------

fun summarise(
    logs: List<WorkoutLog>,
    settings: ProgressSettings,
    muscleMap: Map<String, List<String>>,   // exercise name (lowercase) -> muscles
    nowMillis: Long = System.currentTimeMillis()
): ProgressSummary {
    val thisWeekStart = weekStart(localEpochDay(nowMillis))
    val lastWeekStart = thisWeekStart - 7

    val byWeek = logs.groupBy { weekStart(localEpochDay(it.timestamp)) }
    val thisWeekLogs = byWeek[thisWeekStart].orEmpty()

    val (current, best) = streaks(byWeek, thisWeekStart, settings.fullWeekSessions)

    return ProgressSummary(
        thisWeek = statsFor(thisWeekLogs),
        lastWeek = statsFor(byWeek[lastWeekStart].orEmpty()),
        currentStreak = current,
        bestStreak = best,
        muscleGroups = groupStats(thisWeekLogs, settings, muscleMap)
    )
}

private fun statsFor(logs: List<WorkoutLog>) = WeekStats(
    sessions = logs.map { localEpochDay(it.timestamp) }.distinct().size,
    sets = logs.sumOf { it.sets },
    volumeKg = logs.filter { it.kind == LogKind.REPS }.sumOf { it.sets * it.reps * it.weight },
    timedSeconds = logs.filter { it.kind == LogKind.TIMED }.sumOf { it.sets * it.durationSeconds }
)

/**
 * A week is "full" when it has at least [fullWeek] sessions.
 * The current streak is the full weeks in a row up to now. This week only counts once it is full,
 * and an unfinished week doesn't break the streak, so it isn't lost on a Monday.
 */
private fun streaks(byWeek: Map<Long, List<WorkoutLog>>, thisWeekStart: Long, fullWeek: Int): Pair<Int, Int> {
    fun isFull(week: Long) = byWeek[week].orEmpty().map { localEpochDay(it.timestamp) }.distinct().size >= fullWeek

    var current = 0
    var week = if (isFull(thisWeekStart)) thisWeekStart else thisWeekStart - 7
    while (isFull(week)) {
        current++
        week -= 7
    }

    var best = 0
    var run = 0
    val first = byWeek.keys.minOrNull() ?: return current to 0
    week = first
    while (week <= thisWeekStart) {
        if (isFull(week)) {
            run++
            best = maxOf(best, run)
        } else {
            run = 0
        }
        week += 7
    }
    return current to maxOf(best, current)
}

/** Sets per muscle group this week. Every configured group is listed, trained or not. */
private fun groupStats(
    logs: List<WorkoutLog>,
    settings: ProgressSettings,
    muscleMap: Map<String, List<String>>
): List<GroupStat> {
    val sets = mutableMapOf<String, Int>()
    logs.forEach { log ->
        val muscles = muscleMap[log.exercise.trim().lowercase()].orEmpty()
        // one exercise can hit two muscles in the same group: count the sets once per group
        muscles
            .map { muscle -> settings.muscleGroups[muscle.trim().lowercase()] ?: muscle.trim().capitalised() }
            .distinct()
            .forEach { group -> sets[group] = (sets[group] ?: 0) + log.sets }
    }
    val ordered = settings.groups + (sets.keys - settings.groups.toSet()).sorted()
    return ordered.map { GroupStat(it, sets[it] ?: 0) }
}

private fun String.capitalised() = replaceFirstChar { it.uppercase() }