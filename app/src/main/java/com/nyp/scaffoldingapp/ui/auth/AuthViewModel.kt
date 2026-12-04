package com.nyp.scaffoldingapp.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.ProfileStore
import com.nyp.scaffoldingapp.models.FitnessGoal
import com.nyp.scaffoldingapp.models.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val store = ProfileStore(application)

    // The logged-in user's profile. null means a guest.
    private val _currentUser = MutableStateFlow(if (store.isLoggedIn) store.loadProfile() else null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
    val isLoggedIn: Boolean get() = _currentUser.value != null

    // THE POSTAL CODE FOR NEARBY. "" means none saved (guest, or the user skipped it).
    val postalCode: StateFlow<String> = _currentUser
        .map { it?.postalCode.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _currentUser.value?.postalCode.orEmpty())

    private val _signInError = MutableStateFlow<String?>(null)
    val signInError: StateFlow<String?> = _signInError.asStateFlow()

    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val profile = store.loadProfile()
            if (profile == null) {
                _signInError.value = "No account on this phone yet. Tap Sign up to create one."
                return@launch
            }
            // Hashing is slow on purpose, so it runs off the main thread
            val passwordOk = withContext(Dispatchers.Default) { store.passwordMatches(password) }
            if (passwordOk && profile.email.equals(email.trim(), ignoreCase = true)) {
                store.isLoggedIn = true
                _currentUser.value = profile
                _signInError.value = null
                onSuccess()
            } else {
                _signInError.value = "Wrong email or password."
            }
        }
    }

    // Replaces any profile already saved on this phone
    fun signUp(
        name: String,
        goal: FitnessGoal,
        email: String,
        password: String,
        postalCode: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val user = User(name.trim(), email.trim().lowercase(), goal, postalCode)
            withContext(Dispatchers.Default) { store.savePassword(password) }
            store.saveProfile(user)
            store.isLoggedIn = true
            _currentUser.value = user
            onSuccess()
        }
    }

    // An empty newPassword means "keep the current password"
    fun updateProfile(
        name: String,
        goal: FitnessGoal,
        email: String,
        postalCode: String,
        newPassword: String
    ) {
        val updated = User(name.trim(), email.trim().lowercase(), goal, postalCode)
        viewModelScope.launch {
            if (newPassword.isNotEmpty()) {
                withContext(Dispatchers.Default) { store.savePassword(newPassword) }
            }
            store.saveProfile(updated)
            _currentUser.value = updated
        }
    }

    fun logout() {
        store.isLoggedIn = false
        _currentUser.value = null
        _signInError.value = null
    }

    fun clearErrors() {
        _signInError.value = null
    }
}