package com.nyp.scaffoldingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.annotation.DrawableRes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.nyp.scaffoldingapp.data.ExerciseRepository
import com.nyp.scaffoldingapp.data.ProfileStore
import com.nyp.scaffoldingapp.ui.auth.AuthViewModel
import com.nyp.scaffoldingapp.ui.pages.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.viewmodel.compose.viewModel

// TESTING ONLY: true = every fresh launch forgets the saved profile, so you can sign up again.
// Set to false before you submit.
private const val RESET_PROFILE_ON_LAUNCH = true

/**
 * The bottom tabs. An enum keeps the list in one place — add a tab here
 * and the navigation bar updates itself.
 */
enum class Tab(val label: String, @DrawableRes val icon: Int) {
    EXERCISES("Exercises", R.drawable.ic_home),
    LOG("Log", R.drawable.ic_email),
    NEARBY("Nearby", R.drawable.ic_list),
    PROGRESS("Progress", R.drawable.ic_star),
    PROFILE("Profile", R.drawable.ic_list)
}

enum class Screen { SPLASH, SIGN_IN, SIGN_UP, MAIN }

@Composable
fun AppRoot() {
    val authViewModel: AuthViewModel = viewModel()
    val currentUser by authViewModel.currentUser.collectAsState()
    val signInError by authViewModel.signInError.collectAsState()

    var screen by rememberSaveable { mutableStateOf(Screen.SPLASH) }
    // Lives here (not inside AppScaffold) so the tab you were on is kept when you go and log in
    var selectedTab by rememberSaveable { mutableStateOf(Tab.EXERCISES) }

    // null = guest (or not signed in). Hearts, favourites and the Log tab all key off this.
    // The email identifies the one profile saved on this phone.
    val userId: String? = currentUser?.email

    when (screen) {
        Screen.SPLASH -> SplashScreen(
            isLoggedIn = authViewModel.isLoggedIn,
            onFinished = { loggedIn ->
                screen = if (loggedIn) Screen.MAIN else Screen.SIGN_IN
            }
        )
        Screen.SIGN_IN -> SignInScreen(
            onSignIn = { email, password ->
                authViewModel.signIn(email, password) { screen = Screen.MAIN }
            },
            onSignUp = {
                authViewModel.clearErrors()
                screen = Screen.SIGN_UP
            },
            onContinueAsGuest = { screen = Screen.MAIN },
            errorMessage = signInError
        )
        Screen.SIGN_UP -> {
            BackHandler { screen = Screen.SIGN_IN }            // back goes to Sign in, not out of the app
            SignUpScreen(
                onSignUp = { name, goal, email, password, postalCode ->
                    authViewModel.signUp(name, goal, email, password, postalCode) {
                        screen = Screen.MAIN
                    }
                },
                onBackToSignIn = { screen = Screen.SIGN_IN }
            )
        }
        Screen.MAIN -> AppScaffold(
            userId = userId,
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onRequestSignIn = { screen = Screen.SIGN_IN },
            onLogout = {
                authViewModel.logout()
                selectedTab = Tab.EXERCISES
                screen = Screen.SIGN_IN
            }
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // savedInstanceState is null on a fresh launch, and not null when the phone rotates
        if (RESET_PROFILE_ON_LAUNCH && savedInstanceState == null) {
            ProfileStore(this).clear()
        }

        setContent {
            ScaffoldingTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppScaffold(
    userId: String?,
    selectedTab: Tab,
    onTabSelected: (Tab) -> Unit,
    onRequestSignIn: () -> Unit,
    onLogout: () -> Unit
) {
    // null = showing the tabs, otherwise the exercise whose detail page is open
    var openExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    val stateHolder = rememberSaveableStateHolder()

    // Back from any other tab goes to Exercises. Back from Exercises exits the app.
    BackHandler(enabled = selectedTab != Tab.EXERCISES) { onTabSelected(Tab.EXERCISES) }

    val detailId = openExerciseId
    if (detailId != null) {
        ExerciseDetailHost(id = detailId, onBack = { openExerciseId = null })
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { onTabSelected(tab) },
                        icon = {
                            // Icon() tints the image with the theme colour,
                            // which is what gives you selected / unselected
                            // states for free. Use Image() instead if you
                            // want the picture's own colours.
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        // Use the padding Scaffold gives you, or your content hides behind
        // the navigation bar.
        Box(Modifier.padding(padding).fillMaxSize()) {
            stateHolder.SaveableStateProvider(selectedTab.name) {
                when (selectedTab) {
                    Tab.EXERCISES -> ExercisesScreen(
                        userId = userId,
                        onOpenExercise = { openExerciseId = it }
                    )
                    Tab.LOG -> LogScreen(
                        isLoggedIn = userId != null,
                        onLoginClick = onRequestSignIn
                    )
                    Tab.NEARBY -> NearbyScreen(
                        isLoggedIn = userId != null,
                        onLoginClick = onRequestSignIn
                    )
                    Tab.PROGRESS -> ProgressScreen(
                        isLoggedIn = userId != null,
                        onLoginClick = onRequestSignIn
                    )
                    Tab.PROFILE -> ProfileScreen(
                        onLogin = onRequestSignIn,
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}

/** Loads one exercise from the database by id and shows the detail page. Back closes it. */
@Composable
private fun ExerciseDetailHost(id: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { ExerciseRepository.get(context) }
    val exercise by remember(id) { repository.observeExercise(id) }.collectAsState(initial = null)

    BackHandler(onBack = onBack)
    ExerciseDetailScreen(exercise = exercise, onBack = onBack)
}