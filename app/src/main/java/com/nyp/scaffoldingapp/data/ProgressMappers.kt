package com.nyp.scaffoldingapp.data

import com.nyp.scaffoldingapp.data.remote.ProgressSettingsDto
import com.nyp.scaffoldingapp.models.ProgressSettings

fun ProgressSettingsDto.toModel(): ProgressSettings {
    val defaults = ProgressSettings.DEFAULT
    val target = weeklyTarget.takeIf { it in 1..14 } ?: defaults.weeklyTarget
    val full = fullWeekSessions.takeIf { it in 1..target } ?: minOf(defaults.fullWeekSessions, target)

    val mapping = muscleGroups
        ?.mapNotNull { (muscle, group) ->
            val m = muscle.trim().lowercase()
            val g = group.trim()
            if (m.isEmpty() || g.isEmpty()) null else m to g
        }
        ?.toMap()
        ?.takeIf { it.isNotEmpty() }
        ?: defaults.muscleGroups

    val groupOrder = groups
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.distinct()
        ?.takeIf { it.isNotEmpty() }
        ?: mapping.values.distinct()

    return ProgressSettings(
        weeklyTarget = target,
        fullWeekSessions = full,
        groups = groupOrder,
        muscleGroups = mapping
    )
}