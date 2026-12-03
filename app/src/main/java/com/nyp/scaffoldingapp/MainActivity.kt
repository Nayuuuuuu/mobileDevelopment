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
import com.nyp.scaffoldingapp.ui.pages.*
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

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

// TODO: remove once login is real and you have an actual user id (e.g. the email or account id).
// Until then every signed-in user shares this id, so they also share favourites.
private const val PLACEHOLDER_USER_ID = "demo-user"

@Composable
fun AppRoot() {
    var screen by rememberSaveable { mutableStateOf(Screen.SPLASH) }

    // null = guest (or not signed in). Hearts, favourites and the Log tab all key off this.
    var userId by rememberSaveable { mutableStateOf<String?>(null) }

    when (screen) {
        Screen.SPLASH -> SplashScreen(
            onFinished = { isLoggedIn ->
                if (isLoggedIn) userId = PLACEHOLDER_USER_ID   // TODO: real user id
                screen = if (isLoggedIn) Screen.MAIN else Screen.SIGN_IN
            }
        )
        Screen.SIGN_IN -> SignInScreen(
            onSignIn = { _, _ ->                               // TODO: real login check
                userId = PLACEHOLDER_USER_ID
                screen = Screen.MAIN
            },
            onSignUp = { screen = Screen.SIGN_UP },
            onContinueAsGuest = {
                userId = null
                screen = Screen.MAIN
            }
        )
        Screen.SIGN_UP -> {
            BackHandler { screen = Screen.SIGN_IN }            // back goes to Sign in, not out of the app
            SignUpScreen(
                onSignUp = { _, _, _, _ ->                     // TODO: save the account
                    userId = PLACEHOLDER_USER_ID
                    screen = Screen.MAIN
                },
                onBackToSignIn = { screen = Screen.SIGN_IN }
            )
        }
        Screen.MAIN -> AppScaffold(
            userId = userId,
            onRequestSignIn = { screen = Screen.SIGN_IN }
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    onRequestSignIn: () -> Unit
) {
    // rememberSaveable, not remember: the selected tab must survive a rotation.
    var selectedTab by rememberSaveable { mutableStateOf(Tab.EXERCISES) }
    // null = showing the tabs, otherwise the exercise whose detail page is open
    var openExerciseId by rememberSaveable { mutableStateOf<Int?>(null) }
    val stateHolder = rememberSaveableStateHolder()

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
                        onClick = { selectedTab = tab },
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
                    Tab.NEARBY -> NearbyScreen()
                    Tab.PROGRESS -> ProgressScreen()
                    Tab.PROFILE -> ProfileScreen()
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