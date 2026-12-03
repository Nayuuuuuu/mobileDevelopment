package com.nyp.scaffoldingapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val MainColor = Color(0xFFE53935)       // red    = primary muscle
private val SecondaryColor = Color(0xFFFF9800)  // orange = secondary muscle

// A region is a rectangle on a 100 x 190 grid. Swap these for a real vector body later;
// the muscle names and the colouring logic stay the same.
private class Region(val muscle: String, val l: Float, val t: Float, val r: Float, val b: Float)

// A left region plus its mirror image on the right
private fun pair(muscle: String, l: Float, t: Float, r: Float, b: Float) = listOf(
    Region(muscle, l, t, r, b),
    Region(muscle, 100f - r, t, 100f - l, b)
)

// Names match the free-exercise-db muscle names used in your data.
private val FRONT: List<Region> =
    listOf(
        Region("neck", 44f, 24f, 56f, 31f),
        Region("chest", 38f, 33f, 62f, 52f),
        Region("abdominals", 41f, 53f, 59f, 84f)
    ) +
            pair("shoulders", 24f, 32f, 37f, 46f) +
            pair("biceps", 15f, 47f, 26f, 68f) +
            pair("forearms", 9f, 69f, 21f, 96f) +
            pair("abductors", 26f, 86f, 32f, 108f) +
            pair("quadriceps", 32f, 90f, 49f, 134f) +
            pair("adductors", 44f, 96f, 49f, 120f) +     // drawn after quads so it shows on top
            pair("calves", 34f, 140f, 47f, 178f)

private val BACK: List<Region> =
    listOf(
        Region("neck", 44f, 24f, 56f, 31f),
        Region("traps", 38f, 30f, 62f, 44f),
        Region("middle back", 41f, 46f, 59f, 64f),
        Region("lower back", 41f, 65f, 59f, 82f)
    ) +
            pair("shoulders", 24f, 32f, 37f, 46f) +
            pair("lats", 29f, 47f, 41f, 66f) +
            pair("triceps", 15f, 47f, 26f, 68f) +
            pair("forearms", 9f, 69f, 21f, 96f) +
            pair("glutes", 34f, 84f, 49f, 104f) +
            pair("hamstrings", 33f, 106f, 49f, 138f) +
            pair("calves", 34f, 140f, 47f, 178f)

@Composable
fun BodyMap(
    primary: List<String>,
    secondary: List<String>,
    modifier: Modifier = Modifier
) {
    val main = primary.map { it.trim().lowercase() }.toSet()
    val second = secondary.map { it.trim().lowercase() }.toSet() - main   // red wins over orange

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            BodyFigure("Front", FRONT, main, second)
            BodyFigure("Back", BACK, main, second)
        }
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot(MainColor, "Primary")
            LegendDot(SecondaryColor, "Secondary")
        }
    }
}

@Composable
private fun BodyFigure(
    label: String,
    regions: List<Region>,
    main: Set<String>,
    second: Set<String>
) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier
                .width(120.dp)
                .aspectRatio(100f / 190f)
        ) {
            val s = size.width / 100f

            // Head (no muscle)
            drawCircle(base, radius = 10f * s, center = Offset(50f * s, 14f * s))

            regions.forEach { r ->
                val color = when (r.muscle) {
                    in main -> MainColor
                    in second -> SecondaryColor
                    else -> base
                }
                val topLeft = Offset(r.l * s, r.t * s)
                val regionSize = Size((r.r - r.l) * s, (r.b - r.t) * s)
                drawRoundRect(color, topLeft, regionSize, CornerRadius(4f * s))
                drawRoundRect(outline, topLeft, regionSize, CornerRadius(4f * s), Stroke(width = 0.6f * s))
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(
            Modifier
                .size(12.dp)
                .background(color, CircleShape)
        )
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}
