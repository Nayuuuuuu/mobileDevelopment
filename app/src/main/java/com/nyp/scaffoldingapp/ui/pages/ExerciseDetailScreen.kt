package com.nyp.scaffoldingapp.ui.pages

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.nyp.scaffoldingapp.models.Exercise

// ---------------------------------------------------------------------------
// Detail page (the "sub page" you see after tapping an exercise)
// ---------------------------------------------------------------------------

@Composable
fun ExerciseDetailScreen(
    exercise: Exercise?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        // Header with back button (own header so it doesn't clash with your app's top bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = exercise?.name ?: "Exercise",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (exercise == null) {
            Text("Exercise not found.", modifier = Modifier.padding(16.dp))
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            // 1. Pictures (swipe sideways)
            if (exercise.imageUrls.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(exercise.imageUrls) { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = exercise.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(220.dp)
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }

            Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                // 2. Title + tags
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(exercise.level, exercise.category, exercise.equipment)
                        .filter { it.isNotBlank() }
                        .forEach { tag ->
                            AssistChip(
                                onClick = {},
                                label = { Text(tag.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                }

                // 3. Muscles + suggested sets
                if (exercise.primaryMuscles.isNotEmpty()) {
                    InfoSection("Primary muscles", exercise.primaryMuscles.joinToString(", "))
                }
                if (exercise.secondaryMuscles.isNotEmpty()) {
                    InfoSection("Secondary muscles", exercise.secondaryMuscles.joinToString(", "))
                }
                if (exercise.suggested.isNotBlank()) {
                    InfoSection("Suggested sets x reps", exercise.suggested)
                }

                // 4. Steps
                if (exercise.steps.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "How to do it",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    exercise.steps.forEachIndexed { index, step ->
                        Row(Modifier.padding(vertical = 4.dp)) {
                            Text(
                                "${index + 1}.",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(step, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // 5. Video
                Spacer(Modifier.height(20.dp))
                Text(
                    "Video",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                VideoSection(exercise)
            }
        }
    }
}

@Composable
private fun InfoSection(title: String, body: String) {
    Spacer(Modifier.height(16.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(body.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun VideoSection(exercise: Exercise) {
    val uriHandler = LocalUriHandler.current
    val videoId = extractYouTubeId(exercise.videoUrl)

    if (videoId != null) {
        // A real YouTube video link -> play it inside the page
        key(videoId) {
            YouTubeEmbed(
                videoId = videoId,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { uriHandler.openUri("https://www.youtube.com/watch?v=$videoId") },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Open in YouTube") }
    } else {
        // No real video link (e.g. a YouTube search link) -> offer a search instead
        val query = Uri.encode("${exercise.name} exercise form")
        Text(
            "No video linked for this exercise yet.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { uriHandler.openUri("https://www.youtube.com/results?search_query=$query") },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Search on YouTube") }
    }
}

// ---------------------------------------------------------------------------
// YouTube helpers
// ---------------------------------------------------------------------------

/** Pulls the 11-character video id out of watch / YouTube / embed / shorts links. */
fun extractYouTubeId(url: String?): String? {
    if (url.isNullOrBlank()) return null
    val regex = Regex(
        """(?:youtu\.be/|youtube\.com/(?:watch\?(?:.*&)?v=|embed/|shorts/|v/))([A-Za-z0-9_-]{11})"""
    )
    return regex.find(url)?.groupValues?.get(1)
}

/** Plays a YouTube video inside the page using a WebView and the official iframe player. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbed(videoId: String, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.mediaPlaybackRequiresUserGesture = true
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()

                val html = """
                    <html>
                    <head>
                      <meta name="viewport" content="width=device-width, initial-scale=1">
                      <style>
                        html, body { margin:0; height:100%; background:#000; }
                        iframe { width:100%; height:100%; border:0; }
                      </style>
                    </head>
                    <body>
                      <iframe
                        src="https://www.youtube.com/embed/$videoId?playsinline=1&rel=0"
                        allow="accelerometer; encrypted-media; gyroscope; picture-in-picture"
                        allowfullscreen></iframe>
                    </body>
                    </html>
                """.trimIndent()

                // A real https base URL is needed, otherwise YouTube can refuse to play (error 153).
                loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null)
            }
        },
        onRelease = { it.destroy() }
    )
}
