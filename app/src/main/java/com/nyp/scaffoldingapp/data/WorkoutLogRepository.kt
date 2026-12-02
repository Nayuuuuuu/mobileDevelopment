package com.nyp.scaffoldingapp.data

import com.nyp.scaffoldingapp.data.local.WorkoutLogDao
import com.nyp.scaffoldingapp.ui.log.WorkoutLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Stores workout logs in Room. The UI observes [logs] and updates by itself. */
class WorkoutLogRepository(private val dao: WorkoutLogDao) {

    /** Newest first. Emits again whenever a log is added or deleted. */
    val logs: Flow<List<WorkoutLog>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    /** A log with id "" gets a new id; a log with an existing id replaces that row. */
    suspend fun add(log: WorkoutLog) {
        dao.insert(log.toEntity())
    }

    suspend fun delete(id: String) {
        id.toIntOrNull()?.let { dao.deleteById(it) }
    }
}