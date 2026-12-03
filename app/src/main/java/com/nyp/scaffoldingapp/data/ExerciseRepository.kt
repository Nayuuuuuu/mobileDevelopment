package com.nyp.scaffoldingapp.data

import android.content.Context
import android.content.SharedPreferences
import com.nyp.scaffoldingapp.data.local.AppDatabase
import com.nyp.scaffoldingapp.data.local.ExerciseDao
import com.nyp.scaffoldingapp.data.local.FavouriteDao
import com.nyp.scaffoldingapp.data.local.FavouriteEntity
import com.nyp.scaffoldingapp.data.remote.ApiClient
import com.nyp.scaffoldingapp.data.remote.ExerciseApi
import com.nyp.scaffoldingapp.models.Exercise
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

sealed interface RefreshResult {
    object Success : RefreshResult
    data class Failure(val message: String) : RefreshResult
}

/**
 * One instance for the whole app (use ExerciseRepository.get(context)), so the Exercises tab,
 * the detail page and the Log form all read the same data and never refresh twice at once.
 */
class ExerciseRepository(
    private val dao: ExerciseDao,
    private val favouriteDao: FavouriteDao,
    private val api: ExerciseApi,
    private val prefs: SharedPreferences
) {
    private val refreshMutex = Mutex()

    // The screens always read from the database. The network only refreshes it.
    val exercises: Flow<List<Exercise>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }

    // Used by the Log form (moved here from ExercisesViewModel)
    val exerciseNames: Flow<List<String>> =
        exercises.map { list -> list.map { it.name }.distinct().sorted() }

    val muscleMap: Flow<Map<String, List<String>>> =
        exercises.map { list -> list.associate { it.name.trim().lowercase() to it.primaryMuscles } }

    fun observeExercise(id: Int): Flow<Exercise?> =
        dao.observeById(id).map { it?.toModel() }

    // ---------- Favourites (per user) ----------

    fun observeFavouriteIds(userId: String): Flow<Set<Int>> =
        favouriteDao.observeIds(userId).map { it.toSet() }

    fun observeIsFavourite(userId: String, exerciseId: Int): Flow<Boolean> =
        favouriteDao.observeIsFavourite(userId, exerciseId)

    suspend fun setFavourite(userId: String, exerciseId: Int, favourite: Boolean) {
        if (favourite) favouriteDao.add(FavouriteEntity(userId, exerciseId))
        else favouriteDao.remove(userId, exerciseId)
    }

    // ---------- Refresh ----------

    /** Epoch millis of the last successful refresh, or null if it has never succeeded. */
    fun lastUpdated(): Long? = prefs.getLong(KEY_LAST_UPDATED, 0L).takeIf { it > 0L }

    suspend fun refresh(): RefreshResult = refreshMutex.withLock {
        try {
            // Hard timeout on top of whatever ApiClient sets
            val fresh = withTimeout(REFRESH_TIMEOUT_MS) { api.getExercises() }
                .mapNotNull { it.toEntity() }
            dao.replaceAll(fresh)
            prefs.edit().putLong(KEY_LAST_UPDATED, System.currentTimeMillis()).apply()
            RefreshResult.Success
        } catch (e: TimeoutCancellationException) {
            // Must come BEFORE CancellationException, because it is a subclass of it
            RefreshResult.Failure("The server is taking too long to respond. Please try again.")
        } catch (e: CancellationException) {
            throw e   // never swallow cancellation
        } catch (e: SocketTimeoutException) {
            RefreshResult.Failure("The server is taking too long to respond. Please try again.")
        } catch (e: IOException) {
            RefreshResult.Failure("No internet connection. Check your connection and try again.")
        } catch (e: HttpException) {
            RefreshResult.Failure("The server had a problem (code ${e.code()}). Please try again in a moment.")
        } catch (e: Exception) {
            RefreshResult.Failure("Something went wrong loading the exercises.")
        }
    }

    companion object {
        private const val KEY_LAST_UPDATED = "exercises_last_updated"
        private const val REFRESH_TIMEOUT_MS = 20_000L

        @Volatile
        private var instance: ExerciseRepository? = null

        fun get(context: Context): ExerciseRepository {
            val appContext = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: ExerciseRepository(
                    dao = AppDatabase.get(appContext).exerciseDao(),
                    favouriteDao = AppDatabase.get(appContext).favouriteDao(),
                    api = ApiClient.exerciseApi,
                    prefs = appContext.getSharedPreferences("exercise_cache", Context.MODE_PRIVATE)
                ).also { instance = it }
            }
        }
    }
}
