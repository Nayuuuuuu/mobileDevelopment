package com.nyp.scaffoldingapp.ui.pages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.models.FitnessGoal
import com.nyp.scaffoldingapp.models.User
import com.nyp.scaffoldingapp.ui.auth.AuthViewModel
import com.nyp.scaffoldingapp.ui.components.GoalPicker
import com.nyp.scaffoldingapp.ui.components.ValidatedTextField
import com.nyp.scaffoldingapp.validation.Validators

@Composable
fun ProfileScreen(
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = viewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val currentUser = user   // a "by" property can't be smart-cast, so copy it first

    // false = the profile page, true = the edit form. Survives rotation.
    var isEditing by rememberSaveable { mutableStateOf(false) }

    // Back closes the edit form first. When you're not editing this is switched off.
    BackHandler(enabled = isEditing) { isEditing = false }

    when {
        currentUser == null -> GuestProfile(onLogin = onLogin, modifier = modifier)
        isEditing -> EditProfileForm(
            user = currentUser,
            onSave = { name, goal, email, postalCode, newPassword ->
                viewModel.updateProfile(name, goal, email, postalCode, newPassword)
                isEditing = false
            },
            onCancel = { isEditing = false },
            modifier = modifier
        )
        else -> ProfileView(
            user = currentUser,
            onEdit = { isEditing = true },
            onLogout = onLogout,
            modifier = modifier
        )
    }
}

@Composable
private fun GuestProfile(onLogin: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("You're browsing as a guest", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Log in to save your workouts and progress, and to set the postal code Nearby uses.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onLogin) { Text("Log in or sign up") }
    }
}

// The profile page: just shows the details
@Composable
private fun ProfileView(
    user: User,
    onEdit: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Avatar(name = user.name)
        Spacer(Modifier.height(12.dp))
        Text(user.name, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = user.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                InfoRow(label = "Fitness goal", value = user.goal.label)
                InfoRow(
                    label = "Postal code",
                    value = user.postalCode.ifEmpty { "Not set" }
                )
                // The real password is never saved, only a hash, so it can't be shown
                InfoRow(label = "Password", value = "••••••••")
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Text("Edit profile")
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Text("Log out")
        }
    }
}

// The edit form: shown after tapping "Edit profile"
@Composable
private fun EditProfileForm(
    user: User,
    onSave: (name: String, goal: FitnessGoal, email: String, postalCode: String, newPassword: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by rememberSaveable { mutableStateOf(user.name) }
    var email by rememberSaveable { mutableStateOf(user.email) }
    var goal by rememberSaveable { mutableStateOf(user.goal) }
    var postalCode by rememberSaveable { mutableStateOf(user.postalCode) }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val nameError = Validators.nameError(name)
    val emailError = Validators.emailError(email)
    val postalError = Validators.postalCodeError(postalCode)
    val newPasswordError = Validators.optionalPasswordError(newPassword)
    val confirmError = Validators.optionalConfirmError(newPassword, confirmPassword)
    val isValid = listOf(nameError, emailError, postalError, newPasswordError, confirmError)
        .all { it == null }

    val hasChanges = name.trim() != user.name ||
            email.trim().lowercase() != user.email ||
            goal != user.goal ||
            postalCode != user.postalCode ||
            newPassword.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Edit profile", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))

        ValidatedTextField(
            value = name,
            onValueChange = { name = it },
            label = "Name",
            error = nameError,
            showError = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            error = emailError,
            showError = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = postalCode,
            onValueChange = { postalCode = it.take(Validators.POSTAL_CODE_LENGTH) },
            label = "Postal code (optional)",
            error = postalError,
            showError = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        GoalPicker(selected = goal, onSelected = { goal = it })

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Change password",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Leave these empty to keep your current password.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = newPassword,
            onValueChange = { newPassword = it },
            label = "New password",
            error = newPasswordError,
            showError = newPassword.isNotEmpty(),
            visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showPassword = !showPassword }) {
                    Text(if (showPassword) "Hide" else "Show")
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = "Confirm new password",
            error = confirmError,
            showError = newPassword.isNotEmpty(),
            visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { onSave(name.trim(), goal, email.trim(), postalCode, newPassword) },
            enabled = isValid && hasChanges,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save changes")
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel")
        }
    }
}

// Avatar: the first letter of the name
@Composable
private fun Avatar(name: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(88.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

// One label and value on the profile card
@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}