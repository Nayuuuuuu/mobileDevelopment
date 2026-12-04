package com.nyp.scaffoldingapp.ui.nearby

import com.nyp.scaffoldingapp.models.Facility
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

const val SLOT_MINUTES = 60
const val MAX_SLOTS = 3          // most one-hour slots that can be booked in a row

data class BookingDay(
    val offset: Int,          // 0 = today
    val epochDay: Long,       // days since 1970, in local time
    val chipLabel: String,    // "Today", "Tomorrow", "Mon 7"
    val fullLabel: String     // "Mon 7 Dec"
)

/** Today plus the next days, for the date chips. */
fun upcomingDays(count: Int = 7): List<BookingDay> {
    val chipFormat = SimpleDateFormat("EEE d", Locale.getDefault())
    val fullFormat = SimpleDateFormat("EEE d MMM", Locale.getDefault())
    return (0 until count).map { offset ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
        val millis = cal.timeInMillis
        val epochDay = Math.floorDiv(millis + TimeZone.getDefault().getOffset(millis), 86_400_000L)
        BookingDay(
            offset = offset,
            epochDay = epochDay,
            chipLabel = when (offset) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> chipFormat.format(cal.time)
            },
            fullLabel = fullFormat.format(cal.time)
        )
    }
}

/** Start minutes of every one-hour slot that fits inside the opening hours. */
fun slotStarts(facility: Facility): List<Int> =
    generateSequence(facility.opensAtMinute) { it + SLOT_MINUTES }
        .takeWhile { it + SLOT_MINUTES <= facility.closesAtMinute }
        .toList()

fun currentMinuteOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

fun bookingKey(facilityId: Int, courtCode: String, epochDay: Long, startMinute: Int): String =
    "$facilityId|$courtCode|$epochDay|$startMinute"

/**
 * Makes about a quarter of the slots look already taken so the page feels real.
 * Replace with real availability from your server later.
 */
fun isPreBooked(facilityId: Int, courtCode: String, epochDay: Long, startMinute: Int): Boolean {
    val seed = facilityId * 31 + courtCode.hashCode() * 17 + (epochDay % 1000).toInt() * 13 + (startMinute / 60) * 7
    return Math.floorMod(seed, 4) == 0
}

/** 450 -> "7:30 am" */
fun formatTime(minute: Int): String {
    val h24 = (minute / 60) % 24
    val m = minute % 60
    val suffix = if (h24 < 12) "am" else "pm"
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return "%d:%02d %s".format(h12, m, suffix)
}

// ---- Courts -----------------------------------------------------------------

/** One bookable court, e.g. Court(sport = "Badminton", code = "B2"). */
data class Court(val sport: String, val code: String)

private data class CourtType(val abbreviation: String, val count: Int)

/**
 * Court code prefix and how many of them a facility has, per sport.
 * Add a line here to give a new sport its own abbreviation.
 */
private val COURT_TYPES = mapOf(
    "badminton" to CourtType("B", 4),       // B1, B2, B3, B4
    "table tennis" to CourtType("TT", 3),   // TT1, TT2, TT3
    "tennis" to CourtType("TN", 3),         // TN1, TN2, TN3
    "padel" to CourtType("PD", 2),          // PD1, PD2
    "basketball" to CourtType("BB", 2),     // BB1, BB2
    "futsal" to CourtType("FS", 2),         // FS1, FS2
    "football" to CourtType("FB", 1),       // FB1 (pitch)
    "swimming" to CourtType("L", 6),        // L1 to L6 (lanes)
    "climbing" to CourtType("CW", 3),       // CW1 to CW3 (climbing walls)
    "gym" to CourtType("GY", 2),            // GY1, GY2 (zones)
    "running" to CourtType("RT", 4)         // RT1 to RT4 (track lanes)
)

/** Sports not listed above get the first two letters of their name, with 2 courts. */
private fun courtTypeFor(sport: String): CourtType =
    COURT_TYPES[sport.trim().lowercase()]
        ?: CourtType(
            abbreviation = sport.filter { it.isLetter() }.take(2).uppercase().ifEmpty { "C" },
            count = 2
        )

/** Every bookable court at a facility, grouped by sport in the order the sports are listed. */
fun courtsFor(facility: Facility): List<Court> =
    facility.sports.distinct().flatMap { sport ->
        val type = courtTypeFor(sport)
        (1..type.count).map { number -> Court(sport, "${type.abbreviation}$number") }
    }

// ---- Bookings ---------------------------------------------------------------

/** One confirmed booking: a run of 1 to MAX_SLOTS one-hour slots on one court. */
data class Booking(
    val id: Long,
    val facilityId: Int,
    val facilityName: String,
    val sport: String,
    val courtCode: String,
    val epochDay: Long,
    val startMinute: Int,
    val slots: Int
) {
    val endMinute: Int get() = startMinute + slots * SLOT_MINUTES

    /** True until the booking's end time has passed. */
    fun isUpcoming(todayEpochDay: Long = todayEpochDay(), nowMinute: Int = currentMinuteOfDay()): Boolean =
        epochDay > todayEpochDay || (epochDay == todayEpochDay && endMinute > nowMinute)
}

/** Today's date as days since 1970, in local time (same scale as BookingDay.epochDay). */
fun todayEpochDay(): Long {
    val millis = System.currentTimeMillis()
    return Math.floorDiv(millis + TimeZone.getDefault().getOffset(millis), 86_400_000L)
}

/** epochDay -> "Today", "Tomorrow" or "Mon 7 Dec" */
fun formatEpochDay(epochDay: Long): String {
    return when (epochDay - todayEpochDay()) {
        0L -> "Today"
        1L -> "Tomorrow"
        else -> SimpleDateFormat("EEE d MMM", Locale.getDefault())
            .apply { timeZone = TimeZone.getTimeZone("UTC") }   // epochDay is already local
            .format(java.util.Date(epochDay * 86_400_000L))
    }
}