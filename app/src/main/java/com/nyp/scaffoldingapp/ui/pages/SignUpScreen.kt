package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.models.FitnessGoal
import com.nyp.scaffoldingapp.ui.components.GoalPicker
import com.nyp.scaffoldingapp.ui.components.ValidatedTextField
import com.nyp.scaffoldingapp.validation.Validators

@Composable
fun SignUpScreen(
    onSignUp: (name: String, goal: FitnessGoal, email: String, password: String, postalCode: String) -> Unit,
    onBackToSignIn: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var postalCode by rememberSaveable { mutableStateOf("") }
    var goal by rememberSaveable { mutableStateOf<FitnessGoal?>(null) }

    var nameTouched by rememberSaveable { mutableStateOf(false) }
    var emailTouched by rememberSaveable { mutableStateOf(false) }
    var passwordTouched by rememberSaveable { mutableStateOf(false) }
    var confirmTouched by rememberSaveable { mutableStateOf(false) }
    var postalTouched by rememberSaveable { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val nameError = Validators.nameError(name)
    val emailError = Validators.emailError(email)
    val passwordError = Validators.passwordError(password)
    val confirmError = Validators.confirmPasswordError(password, confirmPassword)
    val postalError = Validators.postalCodeError(postalCode)
    val isFormValid = nameError == null && emailError == null &&
            passwordError == null && confirmError == null &&
            postalError == null && goal != null

    val focusManager = LocalFocusManager.current

    fun submit() {
        val selectedGoal = goal ?: return
        if (isFormValid) onSignUp(name.trim(), selectedGoal, email.trim(), password, postalCode)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Create account", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        ValidatedTextField(
            value = name,
            onValueChange = { name = it; nameTouched = true },
            label = "Name",
            error = nameError,
            showError = nameTouched,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = email,
            onValueChange = { email = it; emailTouched = true },
            label = "Email",
            error = emailError,
            showError = emailTouched,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        ValidatedTextField(
            value = password,
            onValueChange = { password = it; passwordTouched = true },
            label = "Password",
            error = passwordError,
            showError = passwordTouched,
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
            onValueChange = { confirmPassword = it; confirmTouched = true },
            label = "Confirm password",
            error = confirmError,
            showError = confirmTouched,
            visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        // Optional: only checked if the user types something
        ValidatedTextField(
            value = postalCode,
            onValueChange = {
                postalCode = it.take(Validators.POSTAL_CODE_LENGTH)
                postalTouched = true
            },
            label = "Postal code (optional)",
            error = postalError,
            showError = postalTouched,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                submit()
            }),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        GoalPicker(selected = goal, onSelected = { goal = it })

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { submit() },
            enabled = isFormValid,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Create account")
        }

        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Already have an account?")
            TextButton(onClick = onBackToSignIn) { Text("Sign in") }
        }
    }
}