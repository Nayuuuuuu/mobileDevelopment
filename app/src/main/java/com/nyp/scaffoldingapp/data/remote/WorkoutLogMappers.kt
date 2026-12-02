package com.nyp.scaffoldingapp.data

import com.nyp.scaffoldingapp.data.local.WorkoutLogEntity
import com.nyp.scaffoldingapp.ui.log.LogKind
import com.nyp.scaffoldingapp.ui.log.WorkoutLog

fun WorkoutLogEntity.toModel() = WorkoutLog(
    id = id.toString(),
    exercise = exercise,
    sets = sets,
    reps = reps,
    weight = weight,
    timestamp = timestamp,
    isPersonalRecord = isPersonalRecord,
    kind = runCatching { LogKind.valueOf(kind) }.getOrDefault(LogKind.REPS),
    durationSeconds = durationSeconds
)

fun WorkoutLog.toEntity() = WorkoutLogEntity(
    id = id.toIntOrNull() ?: 0,      // "" (new log) -> 0 -> Room assigns an id
    exercise = exercise,
    sets = sets,
    reps = reps,
    weight = weight,
    timestamp = timestamp,
    isPersonalRecord = isPersonalRecord,
    kind = kind.name,
    durationSeconds = durationSeconds
)