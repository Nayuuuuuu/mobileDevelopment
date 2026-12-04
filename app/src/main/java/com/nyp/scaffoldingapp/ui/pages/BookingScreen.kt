package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.models.Facility
import com.nyp.scaffoldingapp.ui.nearby.MAX_SLOTS
import com.nyp.scaffoldingapp.ui.nearby.SLOT_MINUTES
import com.nyp.scaffoldingapp.ui.nearby.bookingKey
import com.nyp.scaffoldingapp.ui.nearby.courtsFor
import com.nyp.scaffoldingapp.ui.nearby.currentMinuteOfDay
import com.nyp.scaffoldingapp.ui.nearby.formatTime
import com.nyp.scaffoldingapp.ui.nearby.isPreBooked
import com.nyp.scaffoldingapp.ui.nearby.slotStarts
import com.nyp.scaffoldingapp.ui.nearby.upcomingDays

/**
 * Booking page: pick a date, a court (B1, TT2, ...) and a time slot, then confirm.
 *
 * @param takenKeys slots the user has booked (see NearbyViewModel.bookedKeys)
 * @param onConfirm called with the court code, day and slot start when the user confirms
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(
    facility: Facility,
    takenKeys: Set<String>,
    onConfirm: (court: String, epochDay: Long, startMinutes: List<Int>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val days = remember { upcomingDays() }
    val courts = remember(facility.id) { courtsFor(facility) }

    var dayIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedCourt by rememberSaveable(facility.id) { mutableStateOf(courts.firstOrNull()?.code) }
    var selectedStarts by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
    var limitReached by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf<String?>(null) }

    val day = days[dayIndex]
    val court = courts.firstOrNull { it.code == selectedCourt }
    val nowMinute = remember(dayIndex) { currentMinuteOfDay() }
    val starts = remember(facility.id) { slotStarts(facility) }

    // Tap to select. Tap the slot right before or after the selection to book more in a row.
    fun onSlotTap(start: Int) {
        limitReached = false
        val sel = selectedStarts
        selectedStarts = when {
            start in sel ->
                // tapping an end slot shortens the booking; tapping the middle starts over
                if (start == sel.first() || start == sel.last()) sel - start else listOf(start)
            sel.isEmpty() -> listOf(start)
            start == sel.last() + SLOT_MINUTES || start == sel.first() - SLOT_MINUTES ->
                if (sel.size >= MAX_SLOTS) {
                    limitReached = true
                    sel
                } else {
                    (sel + start).sorted()
                }
            else -> listOf(start)   // not next to the selection: start a new one
        }
    }

    Column(modifier.fillMaxSize()) {

        // ---- Header ------------------------------------------------------
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text(
                    "Book a court",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    facility.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // ---- Choices -----------------------------------------------------
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "${facility.address}  •  ${facility.hoursText}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SectionLabel("Date")
            LazyRow(
                contentPadding = PaddingValues(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(days) { d ->
                    FilterChip(
                        selected = d.offset == dayIndex,
                        onClick = { dayIndex = d.offset; selectedStarts = emptyList(); limitReached = false },
                        label = { Text(d.chipLabel) }
                    )
                }
            }

            SectionLabel("Court")
            if (courts.isEmpty()) {
                Text(
                    "No courts to book at this facility.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                // One group per sport: Badminton -> B1 B2 B3, Table Tennis -> TT1 TT2, ...
                facility.sports.distinct().forEach { sport ->
                    val group = courts.filter { it.sport == sport }
                    if (group.isNotEmpty()) {
                        Text(
                            sport,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            group.forEach { c ->
                                FilterChip(
                                    selected = c.code == selectedCourt,
                                    onClick = { selectedCourt = c.code; selectedStarts = emptyList(); limitReached = false },
                                    label = { Text(c.code) }
                                )
                            }
                        }
                    }
                }
            }

            SectionLabel("Time slot")
            if (court == null || starts.isEmpty()) {
                Text(
                    "No bookable slots for this facility.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    starts.forEach { start ->
                        val taken = bookingKey(facility.id, court.code, day.epochDay, start) in takenKeys ||
                                isPreBooked(facility.id, court.code, day.epochDay, start)
                        val passed = day.offset == 0 && start <= nowMinute
                        FilterChip(
                            selected = start in selectedStarts,
                            onClick = { onSlotTap(start) },
                            enabled = !taken && !passed,
                            label = { Text(formatTime(start)) }
                        )
                    }
                }
                Text(
                    "Each slot is 1 hour. Tap a slot, then the next one to book up to $MAX_SLOTS hours " +
                            "in a row. Greyed-out slots are taken or have already started.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (limitReached) {
                    Text(
                        "You can book up to $MAX_SLOTS hours in a row.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // ---- Confirm bar -------------------------------------------------
        Surface(tonalElevation = 3.dp) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val picked = selectedStarts
                val rangeEnd = picked.lastOrNull()?.plus(SLOT_MINUTES)
                val rangeText = if (picked.isEmpty() || rangeEnd == null) {
                    ""
                } else {
                    "${formatTime(picked.first())} - ${formatTime(rangeEnd)} " +
                            "(${picked.size} ${if (picked.size == 1) "hour" else "hours"})"
                }
                Text(
                    text = if (picked.isEmpty() || court == null) {
                        "Choose a date, court and time"
                    } else {
                        "${court.code}  •  ${day.fullLabel}  •  $rangeText"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        if (picked.isNotEmpty() && court != null) {
                            onConfirm(court.code, day.epochDay, picked)
                            confirmation = "${facility.name}\n${court.sport} court ${court.code}\n" +
                                    "${day.fullLabel}, $rangeText"
                            selectedStarts = emptyList()
                            limitReached = false
                        }
                    },
                    enabled = picked.isNotEmpty() && court != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Confirm booking") }
            }
        }
    }

    confirmation?.let { summary ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text("Booking confirmed") },
            text = { Text(summary) },
            confirmButton = {
                TextButton(onClick = { confirmation = null; onBack() }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
}