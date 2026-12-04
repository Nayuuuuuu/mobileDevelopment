package com.nyp.scaffoldingapp.models

data class Facility(
    val id: Int,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val sports: List<String>,
    val opensAtMinute: Int,     // minutes since midnight, e.g. 7:00 am = 420
    val closesAtMinute: Int,    // 24:00 = 1440
    val bookingUrl: String,
    val courts: Int = 4          // number of courts to choose from when booking
) {
    fun isOpenAt(minuteOfDay: Int): Boolean = minuteOfDay in opensAtMinute until closesAtMinute

    val hoursText: String
        get() = if (opensAtMinute == 0 && closesAtMinute == 24 * 60) {
            "Open 24 hours"
        } else {
            "${formatMinute(opensAtMinute)} - ${formatMinute(closesAtMinute)}"
        }
}

private fun formatMinute(total: Int): String {
    val h24 = (total / 60) % 24
    val m = total % 60
    val suffix = if (h24 < 12) "am" else "pm"
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return "%d:%02d %s".format(h12, m, suffix)
}