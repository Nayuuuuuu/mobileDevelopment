package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.models.ProgressSettings
import com.nyp.scaffoldingapp.ui.progress.GroupStat
import com.nyp.scaffoldingapp.ui.progress.ProgressSummary
import com.nyp.scaffoldingapp.ui.progress.ProgressViewModel
import com.nyp.scaffoldingapp.ui.progress.WeekStats
import kotlin.math.roundToInt

private val Success = Color(0xFF43A047)

/**
 * Progress tab (logged-in only).
 *
 * @param isLoggedIn  guests see a prompt to log in
 * @param onLoginClick go to the sign-in screen
 */
@Composable
fun ProgressScreen(
    modifier: Modifier = Modifier,
    isLoggedIn: Boolean = false,
    onLoginClick: () -> Unit = {},
    viewModel: ProgressViewModel = viewModel()
) {
    if (!isLoggedIn) {
        GuestProgress(onLoginClick, modifier)
        return
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary

    if (state.loading || summary == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Your progress", style = MaterialTheme.typography.headlineSmall)

        if (state.usingDefaultSettings) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Couldn't load your goals, so default goals are shown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = viewModel::loadSettings) { Text("Retry") }
            }
        }

        WeeklyRingCard(summary.thisWeek.sessions, state.settings)
        WeekComparisonCard(summary.thisWeek, summary.lastWeek)
        StreakCard(summary, state.settings)
        MuscleGroupsCard(summary.muscleGroups)
    }
}

// -----------------------------------------------------------------------------
// Guest
// -----------------------------------------------------------------------------

@Composable
private fun GuestProgress(onLoginClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Log in to see your progress",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onLoginClick) { Text("Log in") }
    }
}

// -----------------------------------------------------------------------------
// [1] Forgiving weekly ring
// -----------------------------------------------------------------------------

@Composable
private fun WeeklyRingCard(sessions: Int, settings: ProgressSettings) {
    val target = settings.weeklyTarget
    val full = sessions >= settings.fullWeekSessions
    val progress by animateFloatAsState(
        targetValue = (sessions.toFloat() / target).coerceIn(0f, 1f),
        animationSpec = tween(800),
        label = "weeklyRing"
    )
    val ringColor = if (full) Success else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val thresholdColor = MaterialTheme.colorScheme.onSurfaceVariant
    val thresholdAngle = 360f * settings.fullWeekSessions / target

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "This week",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth()
            )

            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(160.dp)) {
                    val stroke = 16.dp.toPx()
                    // inset by half the stroke so the ring isn't clipped at the edges
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(trackColor, -90f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                    drawArc(
                        ringColor, -90f, 360f * progress, false, topLeft, arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    // small tick where a full week starts
                    if (settings.fullWeekSessions < target) {
                        drawArc(
                            thresholdColor, -90f + thresholdAngle - 1f, 2f, false, topLeft, arcSize,
                            style = Stroke(stroke)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "$sessions / $target",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("sessions", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Text(
                text = when {
                    sessions >= target -> "Target smashed! Every session counts."
                    full -> "Full week! Anything more is a bonus."
                    else -> {
                        val left = settings.fullWeekSessions - sessions
                        "$left more ${if (left == 1) "session" else "sessions"} for a full week"
                    }
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (full) Success else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                "${settings.fullWeekSessions} of $target sessions counts as a full week. " +
                        "A session is any day you log a workout.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// -----------------------------------------------------------------------------
// [1] This week vs last week
// -----------------------------------------------------------------------------

@Composable
private fun WeekComparisonCard(thisWeek: WeekStats, lastWeek: WeekStats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("This week vs last week", style = MaterialTheme.typography.titleLarge)

            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1.4f))
                HeaderCell("This week")
                HeaderCell("Last week")
                HeaderCell("Change")
            }
            HorizontalDivider()

            CompareRow("Sessions", thisWeek.sessions.toDouble(), lastWeek.sessions.toDouble()) { it.roundToInt().toString() }
            CompareRow("Sets", thisWeek.sets.toDouble(), lastWeek.sets.toDouble()) { it.roundToInt().toString() }
            CompareRow("Volume (kg)", thisWeek.volumeKg, lastWeek.volumeKg) { "%,d".format(it.roundToInt()) }
            CompareRow("Timed (min)", thisWeek.timedSeconds / 60.0, lastWeek.timedSeconds / 60.0) {
                if (it % 1.0 == 0.0) it.roundToInt().toString() else "%.1f".format(it)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderCell(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun CompareRow(label: String, now: Double, before: Double, format: (Double) -> String) {
    val diff = now - before
    val (changeText, changeColor) = when {
        before == 0.0 && now == 0.0 -> "–" to MaterialTheme.colorScheme.onSurfaceVariant
        diff > 0 -> "▲ ${format(diff)}" to Success
        diff < 0 -> "▼ ${format(-diff)}" to MaterialTheme.colorScheme.error
        else -> "Same" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
        Text(
            format(now),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Text(
            format(before),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Text(
            changeText,
            style = MaterialTheme.typography.bodyMedium,
            color = changeColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

// -----------------------------------------------------------------------------
// [2] Training streak
// -----------------------------------------------------------------------------

@Composable
private fun StreakCard(summary: ProgressSummary, settings: ProgressSettings) {
    val streak = summary.currentStreak
    val sessions = summary.thisWeek.sessions
    val thisWeekFull = sessions >= settings.fullWeekSessions

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Training streak", style = MaterialTheme.typography.titleLarge)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "$streak",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (streak > 0) Success else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (streak == 1) " week in a row" else " weeks in a row",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Text(
                "Best: ${summary.bestStreak} ${if (summary.bestStreak == 1) "week" else "weeks"}",
                style = MaterialTheme.typography.bodyMedium
            )
            val left = settings.fullWeekSessions - sessions
            Text(
                text = when {
                    thisWeekFull -> "This week already counts. Keep it up!"
                    streak > 0 -> "Log $left more ${if (left == 1) "session" else "sessions"} this week to extend your streak."
                    else -> "Do ${settings.fullWeekSessions} sessions this week to start a streak."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// -----------------------------------------------------------------------------
// [2] Muscle groups trained this week
// -----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleGroupsCard(groups: List<GroupStat>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Muscle groups this week", style = MaterialTheme.typography.titleLarge)

            if (groups.none { it.trained }) {
                Text(
                    "No workouts logged this week yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val untrained = groups.filterNot { it.trained }.map { it.name }
                if (untrained.isNotEmpty()) {
                    Text(
                        "Not trained yet: ${untrained.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groups.forEach { GroupChip(it) }
            }
        }
    }
}

@Composable
private fun GroupChip(group: GroupStat) {
    Surface(
        color = if (group.trained) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                group.name,
                style = MaterialTheme.typography.labelLarge,
                color = if (group.trained) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                if (group.trained) "${group.sets} ${if (group.sets == 1) "set" else "sets"}" else "–",
                style = MaterialTheme.typography.bodySmall,
                color = if (group.trained) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}