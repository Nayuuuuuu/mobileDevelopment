package com.nyp.scaffoldingapp.data

import android.content.Context
import com.nyp.scaffoldingapp.models.FitnessGoal
import com.nyp.scaffoldingapp.models.User
import java.security.MessageDigest

// One profile per phone, saved in SharedPreferences. No accounts list, no database.
class ProfileStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("profile", Context.MODE_PRIVATE)

    // Is someone logged in right now? (A guest is not.)
    var isLoggedIn: Boolean
        get() = prefs.getBoolean(KEY_LOGGED_IN, false)
        set(value) {
            prefs.edit().putBoolean(KEY_LOGGED_IN, value).apply()
        }

    // The saved profile, or null if nobody has signed up on this phone yet
    fun loadProfile(): User? {
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        val savedGoal = prefs.getString(KEY_GOAL, null)
        return User(
            name = prefs.getString(KEY_NAME, "").orEmpty(),
            email = email,
            goal = FitnessGoal.entries.firstOrNull { it.name == savedGoal } ?: FitnessGoal.STAY_ACTIVE,
            postalCode = prefs.getString(KEY_POSTAL_CODE, "").orEmpty()
        )
    }

    fun saveProfile(user: User) {
        prefs.edit()
            .putString(KEY_NAME, user.name)
            .putString(KEY_EMAIL, user.email)
            .putString(KEY_GOAL, user.goal.name)
            .putString(KEY_POSTAL_CODE, user.postalCode)
            .apply()
    }

    // The real password is never saved, only its hash
    fun savePassword(password: String) {
        prefs.edit().putString(KEY_HASH, PasswordHasher.hash(password)).apply()
    }

    fun passwordMatches(password: String): Boolean {
        val savedHash = prefs.getString(KEY_HASH, null) ?: return false
        return PasswordHasher.hash(password) == savedHash
    }

    // Forgets the saved profile and logs out (used to start fresh while testing)
    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_LOGGED_IN = "logged_in"
        const val KEY_NAME = "name"
        const val KEY_EMAIL = "email"
        const val KEY_GOAL = "goal"
        const val KEY_POSTAL_CODE = "postal_code"
        const val KEY_SALT = "salt"
        const val KEY_HASH = "hash"
    }
}