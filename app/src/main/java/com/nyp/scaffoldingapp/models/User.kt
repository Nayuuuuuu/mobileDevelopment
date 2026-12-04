package com.nyp.scaffoldingapp.models

data class User(
    val name: String,
    val email: String,
    val goal: FitnessGoal,
    val postalCode: String   // "" when the user skipped it
)