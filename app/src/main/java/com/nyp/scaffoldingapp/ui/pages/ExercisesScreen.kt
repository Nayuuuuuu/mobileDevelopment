package com.nyp.scaffoldingapp.ui.pages

import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.ui.components.EmptyView
import com.nyp.scaffoldingapp.ui.components.ErrorView
import com.nyp.scaffoldingapp.ui.components.ExerciseCard
import com.nyp.scaffoldingapp.ui.components.LoadingView
import com.nyp.scaffoldingapp.ui.components.OfflineBanner
import com.nyp.scaffoldingapp.ui.exercises.ExercisesViewModel
import com.nyp.scaffoldingapp.ui.exercises.LoadStatus

/**
 * The list page only. The detail page is its own navigation destination
 * (see ExerciseDetailScreen.kt), so the system Back button, and keeping the scroll
 * position and filters when you return, are handled by the back stack.
 *
 * @param userId  the logged-in user's id, or null for a guest
 */
@Composable
fun ExercisesScreen(
    userId: String?,
    onOpenExercise: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExercisesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    LaunchedEffect(userId) { viewModel.setUser(userId) }

    // Guests (userId == null) can't favourite, so the hearts and the Favourites chip are hidden
    val canFavourite = userId != null

    // Which card is expanded (only one at a time). Survives rotation.
    var expandedId by rememberSaveable { mutableStateOf<Int?>(null) }

    // Created here (outside the `when`) and saved with the back stack entry, so the scroll
    // position is still there when you come back from the detail page.
    val listState = rememberLazyListState()

    val status = state.status
    val hasData = state.totalCount > 0

    Column(modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            label = { Text("Search exercises") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (state.muscles.isNotEmpty()) {
            MuscleFilterRow(
                muscles = state.muscles,
                selected = state.selectedMuscle,
                onSelect = viewModel::onMuscleSelected
            )
            Spacer(Modifier.height(8.dp))
        }

        if (hasData) {
            ExtraFilterRow(
                equipments = state.equipments,
                selectedEquipment = state.selectedEquipment,
                favouritesOnly = state.favouritesOnly,
                showFavourites = canFavourite,
                onSelectEquipment = viewModel::onEquipmentSelected,
                onToggleFavourites = { viewModel.onFavouritesOnlyChange(!state.favouritesOnly) }
            )
            Spacer(Modifier.height(8.dp))
        }

        when {
            // Nothing saved yet, still loading
            !hasData && status is LoadStatus.Loading ->
                LoadingView("Loading exercises…", Modifier.weight(1f))

            // Nothing saved and the request failed: explain it and offer a retry
            !hasData && status is LoadStatus.Failed ->
                ErrorView(status.message, viewModel::refresh, Modifier.weight(1f))

            // Server returned nothing
            !hasData ->
                EmptyView(
                    title = "No exercises yet",
                    message = "There are no exercises to show right now.",
                    modifier = Modifier.weight(1f),
                    actionLabel = "Refresh",
                    onAction = viewModel::refresh
                )

            else -> {
                if (status is LoadStatus.Failed) {
                    val updated = state.lastUpdated
                    val label = if (updated != null) {
                        val ago = DateUtils.getRelativeTimeSpanString(
                            updated, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
                        )
                        "Offline, showing saved data · updated $ago"
                    } else {
                        "Offline, showing saved data"
                    }
                    OfflineBanner(label, viewModel::refresh)
                }
                if (status is LoadStatus.Loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }

                if (state.exercises.isEmpty()) {
                    EmptyView(
                        title = if (state.favouritesOnly && !state.isFiltering.not()) "No matches" else "No matches",
                        message = if (state.favouritesOnly)
                            "No favourites match your search or filters yet."
                        else
                            "No exercises match your search or filter.",
                        modifier = Modifier.weight(1f),
                        actionLabel = "Clear filters",
                        onAction = viewModel::clearFilters
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Today's pick: only when nothing is being searched or filtered
                        val pick = state.todaysPick
                        if (pick != null && !state.isFiltering) {
                            item(key = "todays_pick") {
                                Column {
                                    Text(
                                        "Today's pick",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                    ExerciseCard(
                                        exercise = pick,
                                        expanded = false,
                                        isFavourite = pick.id in state.favouriteIds,
                                        // the pick opens the detail page straight away
                                        onToggleExpand = { onOpenExercise(pick.id) },
                                        onFavouriteClick = { viewModel.toggleFavourite(pick.id) },
                                        onOpenDetail = { onOpenExercise(pick.id) },
                                        showFavourite = canFavourite
                                    )
                                }
                            }
                            // Gap + heading so the list clearly starts after Today's pick
                            item(key = "all_exercises_header") {
                                Text(
                                    "All exercises",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 16.dp)
                                )
                            }
                        }

                        items(state.exercises, key = { it.id }) { exercise ->
                            ExerciseCard(
                                exercise = exercise,
                                expanded = expandedId == exercise.id,
                                isFavourite = exercise.id in state.favouriteIds,
                                onToggleExpand = {
                                    expandedId = if (expandedId == exercise.id) null else exercise.id
                                },
                                onFavouriteClick = { viewModel.toggleFavourite(exercise.id) },
                                onOpenDetail = { onOpenExercise(exercise.id) },
                                showFavourite = canFavourite
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuscleFilterRow(
    muscles: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("All") }
            )
        }
        items(muscles) { muscle ->
            FilterChip(
                selected = muscle == selected,
                onClick = { onSelect(muscle) },
                label = { Text(muscle.replaceFirstChar { it.uppercase() }) }
            )
        }
    }
}

/** Second row: Favourites toggle, then one chip per equipment type. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtraFilterRow(
    equipments: List<String>,
    selectedEquipment: String?,
    favouritesOnly: Boolean,
    showFavourites: Boolean,
    onSelectEquipment: (String?) -> Unit,
    onToggleFavourites: () -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showFavourites) item {
            FilterChip(
                selected = favouritesOnly,
                onClick = onToggleFavourites,
                label = { Text("Favourites") },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                }
            )
        }
        items(equipments) { equipment ->
            FilterChip(
                selected = equipment == selectedEquipment,
                // tapping the selected chip again clears it
                onClick = { onSelectEquipment(if (equipment == selectedEquipment) null else equipment) },
                label = { Text(equipment.replaceFirstChar { it.uppercase() }) }
            )
        }
    }
}