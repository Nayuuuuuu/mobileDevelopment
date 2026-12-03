package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.ui.exercises.ExercisesViewModel
import com.nyp.scaffoldingapp.ui.log.LogKind
import com.nyp.scaffoldingapp.ui.log.LogViewModel
import com.nyp.scaffoldingapp.ui.log.formatDuration
import com.nyp.scaffoldingapp.ui.log.logKindFor
import com.nyp.scaffoldingapp.ui.log.MuscleRecovery
import com.nyp.scaffoldingapp.ui.log.RecoveryStatus
import com.nyp.scaffoldingapp.ui.log.computeRecovery
import com.nyp.scaffoldingapp.ui.log.formatAgo
import com.nyp.scaffoldingapp.ui.log.WorkoutLog
import com.nyp.scaffoldingapp.ui.log.formatWeight
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil
import androidx.compose.ui.platform.LocalContext
import com.nyp.scaffoldingapp.data.ExerciseRepository

/**
 * Log tab (logged-in only). Guests see a prompt to log in.
 *
 * @param isLoggedIn  plug in your auth state here
 * @param onLoginClick navigate to SignInScreen
 */
@Composable
fun LogScreen(
    modifier: Modifier = Modifier,
    isLoggedIn: Boolean = true,
    onLoginClick: () -> Unit = {},
    viewModel: LogViewModel = viewModel()
) {
    if (!isLoggedIn) {
        GuestLogPrompt(modifier, onLoginClick)
        return
    }

    val form by viewModel.form.collectAsState()
    val history by viewModel.history.collectAsState()
    val previousBest by viewModel.previousBest.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val context = LocalContext.current
    val repository = remember { ExerciseRepository.get(context) }
    val exerciseNames by repository.exerciseNames.collectAsState(initial = emptyList())
    val muscleMap by repository.muscleMap.collectAsState(initial = emptyMap())

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Form --------------------------------------------------
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Log a set", style = MaterialTheme.typography.titleLarge)

                        ExerciseDropdown(
                            selected = form.exercise,
                            options = exerciseNames,
                            onSelected = { name -> viewModel.onExerciseSelected(name, logKindFor(name)) },
                            error = form.exerciseError,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Previous best, updates as the exercise name is typed
                        previousBest?.let {
                            Text(
                                if (it.kind == LogKind.TIMED) {
                                    "Previous best: ${formatDuration(it.durationSeconds)}"
                                } else {
                                    "Previous best: ${formatWeight(it.weight)} kg × ${it.reps} reps"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormField(
                                value = form.sets,
                                onValueChange = viewModel::onSetsChange,
                                label = "Sets",
                                error = form.setsError,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            if (form.kind == LogKind.TIMED) {
                                FormField(
                                    value = form.duration,
                                    onValueChange = viewModel::onDurationChange,
                                    label = "Duration (sec)",
                                    error = form.durationError,
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(2.3f)
                                )
                            } else {
                                FormField(
                                    value = form.reps,
                                    onValueChange = viewModel::onRepsChange,
                                    label = "Reps",
                                    error = form.repsError,
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f)
                                )
                                FormField(
                                    value = form.weight,
                                    onValueChange = viewModel::onWeightChange,
                                    label = "Weight (kg)",
                                    error = form.weightError,
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.save() },
                                enabled = !isSaving,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (isSaving) "Saving..." else "Save") }
                            OutlinedButton(
                                onClick = viewModel::repeatLast,
                                enabled = history.isNotEmpty(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Repeat last") }
                        }
                    }
                }
            }

            // ---- Rest timer --------------------------------------------
            item { RestTimerCard() }

            // ---- Plan your day (recovery map) -------------------------
            item { RecoveryMapCard(history, muscleMap) }

            // ---- History -----------------------------------------------
            item {
                Text("Workout history", style = MaterialTheme.typography.titleLarge)
            }

            if (history.isEmpty()) {
                item {
                    Text(
                        "No workouts logged yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(history, key = { it.id }) { log ->
                    HistoryRow(
                        log = log,
                        onDelete = {
                            val removed = viewModel.delete(log.id)
                            if (removed != null) {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Deleted ${removed.exercise}",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.restore(removed)
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// -----------------------------------------------------------------------------
// Guest
// -----------------------------------------------------------------------------

@Composable
private fun GuestLogPrompt(modifier: Modifier, onLoginClick: () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Log in to start logging",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Button(onClick = onLoginClick, modifier = Modifier.padding(top = 16.dp)) {
            Text("Log in")
        }
    }
}

// -----------------------------------------------------------------------------
// Form field with inline validation message
// (swap for your ValidatedTextField if its signature fits)
// -----------------------------------------------------------------------------

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
    )
}

// -----------------------------------------------------------------------------
// Exercise dropdown (options come from the Exercises tab)
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseDropdown(
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("Exercise") },
            isError = error != null,
            supportingText = { if (error != null) Text(error) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelected(name)
                        expanded = false
                    }
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// "Plan your day" recovery map
// -----------------------------------------------------------------------------

private val TileInk = Color(0xFF1B1B1B)

private fun recoveryColor(status: RecoveryStatus): Color = when (status) {
    RecoveryStatus.READY -> Color(0xFFC8E6C9)
    RecoveryStatus.ALMOST -> Color(0xFFFFE0B2)
    RecoveryStatus.RECOVERING -> Color(0xFFFFCDD2)
}

private fun String.capitalised() = replaceFirstChar { it.uppercase() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecoveryMapCard(
    history: List<WorkoutLog>,
    muscleMap: Map<String, List<String>>
) {
    val now = remember(history) { System.currentTimeMillis() }
    val recovery = remember(history, muscleMap) { computeRecovery(history, muscleMap, now) }

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Plan your day", style = MaterialTheme.typography.titleLarge)

            if (recovery.isEmpty()) {
                Text(
                    "Open the Exercises tab to load exercises, then your recovery map will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val suggestions = recovery
                    .filter { it.status == RecoveryStatus.READY }
                    .sortedBy { it.lastTrained ?: 0L }   // never trained, then longest rested
                    .take(3)

                Text(
                    text = if (suggestions.isEmpty()) {
                        "Everything is still recovering. Consider a rest day."
                    } else {
                        "Suggested today: " + suggestions.joinToString { it.muscle.capitalised() }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recovery.forEach { RecoveryTile(it, now) }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LegendItem(RecoveryStatus.READY, "Ready (48h+)")
                    LegendItem(RecoveryStatus.ALMOST, "Almost (24-48h)")
                    LegendItem(RecoveryStatus.RECOVERING, "Recovering (<24h)")
                }
            }
        }
    }
}

@Composable
private fun RecoveryTile(item: MuscleRecovery, now: Long) {
    Surface(
        color = recoveryColor(item.status),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                item.muscle.capitalised(),
                style = MaterialTheme.typography.labelLarge,
                color = TileInk
            )
            Text(
                item.lastTrained?.let { formatAgo(it, now) } ?: "Not trained yet",
                style = MaterialTheme.typography.bodySmall,
                color = TileInk
            )
        }
    }
}

@Composable
private fun LegendItem(status: RecoveryStatus, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .background(recoveryColor(status), CircleShape)
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

// -----------------------------------------------------------------------------
// History row with swipe to delete
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryRow(log: WorkoutLog, onDelete: () -> Unit) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        log.exercise,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (log.kind == LogKind.TIMED) {
                            "${log.sets} × ${formatDuration(log.durationSeconds)}"
                        } else {
                            "${log.sets} × ${log.reps} @ ${formatWeight(log.weight)} kg"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(Date(log.timestamp)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (log.isPersonalRecord) {
                    AssistChip(
                        onClick = {},
                        label = { Text("PR") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Personal record",
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Rest timer with animated countdown and custom length
// -----------------------------------------------------------------------------

@Composable
private fun RestTimerCard() {
    val scope = rememberCoroutineScope()
    var totalSeconds by remember { mutableIntStateOf(60) }
    var customText by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    // Single source of truth: seconds remaining, animated linearly
    val secondsLeft = remember { Animatable(60f) }

    LaunchedEffect(running) {
        if (running) {
            if (secondsLeft.value <= 0f) secondsLeft.snapTo(totalSeconds.toFloat())
            secondsLeft.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = (secondsLeft.value * 1000).toInt().coerceAtLeast(1),
                    easing = LinearEasing
                )
            )
            running = false // finished
        }
    }

    fun setLength(seconds: Int) {
        totalSeconds = seconds
        running = false
        scope.launch { secondsLeft.snapTo(seconds.toFloat()) }
    }

    val shown = ceil(secondsLeft.value).toInt()
    val finished = !running && secondsLeft.value <= 0f

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Rest timer",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.Start)
            )

            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { (secondsLeft.value / totalSeconds).coerceIn(0f, 1f) },
                    modifier = Modifier.size(140.dp),
                    strokeWidth = 10.dp
                )
                Text(
                    text = if (finished) "Go!" else "%d:%02d".format(shown / 60, shown % 60),
                    style = MaterialTheme.typography.headlineLarge
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60, 90, 120).forEach { s ->
                    FilterChip(
                        selected = totalSeconds == s && customText.isEmpty(),
                        onClick = { customText = ""; setLength(s) },
                        label = { Text("${s}s") }
                    )
                }
            }

            OutlinedTextField(
                value = customText,
                onValueChange = { input ->
                    val digits = input.filter(Char::isDigit).take(4)
                    customText = digits
                    digits.toIntOrNull()?.takeIf { it in 1..3600 }?.let(::setLength)
                },
                label = { Text("Custom length (seconds)") },
                supportingText = { Text("1 to 3600") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { running = !running }) {
                    Text(if (running) "Pause" else if (finished) "Restart" else "Start")
                }
                OutlinedButton(onClick = { setLength(totalSeconds) }) { Text("Reset") }
            }
        }
    }
}