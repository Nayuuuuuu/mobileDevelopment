package com.nyp.scaffoldingapp.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class WorkoutLogDao_Impl(
  __db: RoomDatabase,
) : WorkoutLogDao() {
  private val __db: RoomDatabase

  private val __insertAdapterOfWorkoutLogEntity: EntityInsertAdapter<WorkoutLogEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfWorkoutLogEntity = object : EntityInsertAdapter<WorkoutLogEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `workout_logs` (`id`,`exercise`,`sets`,`reps`,`weight`,`timestamp`,`isPersonalRecord`,`kind`,`durationSeconds`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: WorkoutLogEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindText(2, entity.exercise)
        statement.bindLong(3, entity.sets.toLong())
        statement.bindLong(4, entity.reps.toLong())
        statement.bindDouble(5, entity.weight)
        statement.bindLong(6, entity.timestamp)
        val _tmp: Int = if (entity.isPersonalRecord) 1 else 0
        statement.bindLong(7, _tmp.toLong())
        statement.bindText(8, entity.kind)
        statement.bindLong(9, entity.durationSeconds.toLong())
      }
    }
  }

  public override suspend fun insert(log: WorkoutLogEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfWorkoutLogEntity.insert(_connection, log)
  }

  public override fun observeAll(): Flow<List<WorkoutLogEntity>> {
    val _sql: String = "SELECT * FROM workout_logs ORDER BY timestamp DESC"
    return createFlow(__db, false, arrayOf("workout_logs")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfExercise: Int = getColumnIndexOrThrow(_stmt, "exercise")
        val _columnIndexOfSets: Int = getColumnIndexOrThrow(_stmt, "sets")
        val _columnIndexOfReps: Int = getColumnIndexOrThrow(_stmt, "reps")
        val _columnIndexOfWeight: Int = getColumnIndexOrThrow(_stmt, "weight")
        val _columnIndexOfTimestamp: Int = getColumnIndexOrThrow(_stmt, "timestamp")
        val _columnIndexOfIsPersonalRecord: Int = getColumnIndexOrThrow(_stmt, "isPersonalRecord")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "durationSeconds")
        val _result: MutableList<WorkoutLogEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WorkoutLogEntity
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpExercise: String
          _tmpExercise = _stmt.getText(_columnIndexOfExercise)
          val _tmpSets: Int
          _tmpSets = _stmt.getLong(_columnIndexOfSets).toInt()
          val _tmpReps: Int
          _tmpReps = _stmt.getLong(_columnIndexOfReps).toInt()
          val _tmpWeight: Double
          _tmpWeight = _stmt.getDouble(_columnIndexOfWeight)
          val _tmpTimestamp: Long
          _tmpTimestamp = _stmt.getLong(_columnIndexOfTimestamp)
          val _tmpIsPersonalRecord: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsPersonalRecord).toInt()
          _tmpIsPersonalRecord = _tmp != 0
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpDurationSeconds: Int
          _tmpDurationSeconds = _stmt.getLong(_columnIndexOfDurationSeconds).toInt()
          _item = WorkoutLogEntity(_tmpId,_tmpExercise,_tmpSets,_tmpReps,_tmpWeight,_tmpTimestamp,_tmpIsPersonalRecord,_tmpKind,_tmpDurationSeconds)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Int) {
    val _sql: String = "DELETE FROM workout_logs WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
