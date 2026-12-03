package com.nyp.scaffoldingapp.`data`.local

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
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
public class FavouriteDao_Impl(
  __db: RoomDatabase,
) : FavouriteDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfFavouriteEntity: EntityInsertAdapter<FavouriteEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfFavouriteEntity = object : EntityInsertAdapter<FavouriteEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `favourites` (`userId`,`exerciseId`) VALUES (?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: FavouriteEntity) {
        statement.bindText(1, entity.userId)
        statement.bindLong(2, entity.exerciseId.toLong())
      }
    }
  }

  public override suspend fun add(item: FavouriteEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfFavouriteEntity.insert(_connection, item)
  }

  public override fun observeIds(userId: String): Flow<List<Int>> {
    val _sql: String = "SELECT exerciseId FROM favourites WHERE userId = ?"
    return createFlow(__db, false, arrayOf("favourites")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        val _result: MutableList<Int> = mutableListOf()
        while (_stmt.step()) {
          val _item: Int
          _item = _stmt.getLong(0).toInt()
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeIsFavourite(userId: String, exerciseId: Int): Flow<Boolean> {
    val _sql: String = "SELECT EXISTS(SELECT 1 FROM favourites WHERE userId = ? AND exerciseId = ?)"
    return createFlow(__db, false, arrayOf("favourites")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, exerciseId.toLong())
        val _result: Boolean
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp != 0
        } else {
          _result = false
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun remove(userId: String, exerciseId: Int) {
    val _sql: String = "DELETE FROM favourites WHERE userId = ? AND exerciseId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, userId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, exerciseId.toLong())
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
