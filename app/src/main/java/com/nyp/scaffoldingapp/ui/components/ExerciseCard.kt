package com.nyp.scaffoldingapp.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nyp.scaffoldingapp.models.Exercise

private const val PREVIEW_STEPS = 3

/**
 * Tap the card to expand it in place (muscles + first steps). "View full details"
 * opens the detail page. The heart is separate, so tapping it never expands the card.
 *
 * REPLACES your old ExerciseCard: the signature changed (see ExercisesScreen for the call).
 */
@Composable
fun ExerciseCard(
    exercise: Exercise,
    expanded: Boolean,
    isFavourite: Boolean,
    onToggleExpand: () -> Unit,
    onFavouriteClick: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
    showFavourite: Boolean = true   // false for guests: the heart is hidden
) {
    val arrowAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "expandArrow"
    )

    Card(modifier = modifier.fillMaxWidth().animateContentSize()) {
        Column {
            // ---- Always visible header ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = exercise.imageUrls.firstOrNull(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = listOf(exercise.category, exercise.equipment)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                        .replaceFirstChar { it.uppercase() }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (showFavourite) {
                    IconButton(onClick = onFavouriteClick) {
                        Icon(
                            imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavourite) "Remove from favourites" else "Add to favourites",
                            tint = if (isFavourite) MaterialTheme.colorScheme.error else LocalContentColor.current
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    modifier = Modifier.rotate(arrowAngle)
                )
            }

            // ---- Expanded part ----
            if (expanded) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                    if (exercise.primaryMuscles.isNotEmpty()) {
                        LabelledLine("Primary", exercise.primaryMuscles.joinToString(", "))
                    }
                    if (exercise.secondaryMuscles.isNotEmpty()) {
                        LabelledLine("Secondary", exercise.secondaryMuscles.joinToString(", "))
                    }

                    if (exercise.steps.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Steps",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        exercise.steps.take(PREVIEW_STEPS).forEachIndexed { index, step ->
                            Row(Modifier.padding(top = 4.dp)) {
                                Text("${index + 1}.", modifier = Modifier.padding(end = 8.dp))
                                Text(step, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        val hidden = exercise.steps.size - PREVIEW_STEPS
                        if (hidden > 0) {
                            Text(
                                "+ $hidden more steps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    TextButton(
                        onClick = onOpenDetail,
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("View full details") }
                }
            }
        }
    }
}

@Composable
private fun LabelledLine(label: String, value: String) {
    Row(Modifier.padding(top = 2.dp)) {
        Text(
            "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            value.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodyMedium
        )
    }
}