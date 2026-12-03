package com.nyp.scaffoldingapp.data

import com.nyp.scaffoldingapp.models.Facility

/**
 * Placeholder data so the Nearby UI works. Names, hours and booking links are made up.
 * Replace with your real source (API / Room) later.
 */
object SampleFacilities {

    private fun t(hour: Int, minute: Int = 0) = hour * 60 + minute

    val all: List<Facility> = listOf(
        Facility(
            1, "Bishan Sports Hub", "Bishan Street 14",
            1.3526, 103.8352,
            listOf("Swimming", "Badminton", "Basketball"),
            t(7), t(22), "https://example.com/book/1"
        ),
        Facility(
            2, "Jurong Lake Courts", "Jurong East Avenue 1",
            1.3331, 103.7422,
            listOf("Tennis", "Badminton"),
            t(8), t(22), "https://example.com/book/2"
        ),
        Facility(
            3, "Tampines Fitness Hub", "Tampines Walk",
            1.3535, 103.9400,
            listOf("Gym", "Swimming", "Futsal"),
            t(6), t(23), "https://example.com/book/3"
        ),
        Facility(
            4, "Woodlands Stadium", "Woodlands Avenue 2",
            1.4370, 103.7865,
            listOf("Football", "Running"),
            t(7), t(21, 30), "https://example.com/book/4"
        ),
        Facility(
            5, "Clementi Climbing Wall", "Clementi Road",
            1.3150, 103.7650,
            listOf("Climbing", "Gym"),
            t(10), t(21, 30), "https://example.com/book/5"
        ),
        Facility(
            6, "Yishun Swim Complex", "Yishun Avenue 4",
            1.4294, 103.8350,
            listOf("Swimming"),
            t(7), t(21), "https://example.com/book/6"
        ),
        Facility(
            7, "Toa Payoh Hoops", "Toa Payoh Lorong 6",
            1.3343, 103.8563,
            listOf("Basketball"),
            0, 24 * 60, "https://example.com/book/7"
        ),
        Facility(
            8, "Punggol Padel Club", "Punggol Central",
            1.4043, 103.9020,
            listOf("Padel", "Tennis"),
            t(8), t(23), "https://example.com/book/8"
        ),
        Facility(
            9, "Queenstown Sports Centre", "Commonwealth Avenue",
            1.2943, 103.8060,
            listOf("Badminton", "Table Tennis", "Gym"),
            t(9), t(22), "https://example.com/book/9"
        )
    )
}