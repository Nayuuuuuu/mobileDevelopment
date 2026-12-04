package com.nyp.scaffoldingapp.ui.pages

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.ui.auth.AuthViewModel
import com.nyp.scaffoldingapp.ui.components.EmptyView
import com.nyp.scaffoldingapp.ui.components.ErrorView
import com.nyp.scaffoldingapp.ui.components.FacilityCard
import com.nyp.scaffoldingapp.ui.components.LoadingView
import com.nyp.scaffoldingapp.ui.nearby.NearbyViewModel
import com.nyp.scaffoldingapp.ui.nearby.formatDistance

/**
 * Nearby tab (open to guests).
 *
 * @param isLoggedIn  guests can browse, but must log in before opening a booking page
 * @param onLoginClick navigate to your sign-in screen
 */
@Composable
fun NearbyScreen(
    modifier: Modifier = Modifier,
    isLoggedIn: Boolean = false,
    onLoginClick: () -> Unit = {},
    viewModel: NearbyViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()

    // The logged-in user's postal code from Profile, if it's a valid 6-digit code
    val profilePostal = currentUser?.postalCode
        ?.trim()
        ?.takeIf { it.length == 6 && it.all(Char::isDigit) }
    val context = LocalContext.current
    var showLoginDialog by remember { mutableStateOf(false) }
    var bookingFacilityId by rememberSaveable { mutableStateOf<Int?>(null) }
    val bookedKeys by viewModel.bookedKeys.collectAsStateWithLifecycle()

    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn) bookingFacilityId = null
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) viewModel.useDeviceLocation() else viewModel.onPermissionDenied()
    }

    fun requestLocation() {
        if (hasLocationPermission(context)) {
            viewModel.useDeviceLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    // Pick a starting location when nothing is chosen yet:
    // 1. the postal code saved in Profile (logged-in users who set one)
    // 2. otherwise the device location, if permission was already granted
    // 3. otherwise the standard page, where the user chooses
    LaunchedEffect(profilePostal) {
        if (state.origin != null || state.locating) return@LaunchedEffect
        if (profilePostal != null) {
            viewModel.usePostalCode(profilePostal)
        } else if (hasLocationPermission(context)) {
            viewModel.useDeviceLocation()
        }
    }

    Column(modifier.fillMaxSize()) {
        val origin = state.origin

        val bookingFacility = if (isLoggedIn) {
            bookingFacilityId?.let { viewModel.facilityById(it) }
        } else {
            null
        }

        if (bookingFacility != null) {
            BackHandler { bookingFacilityId = null }
            BookingScreen(
                facility = bookingFacility,
                takenKeys = bookedKeys,
                onConfirm = { court, epochDay, start ->
                    viewModel.book(bookingFacility.id, court, epochDay, start)
                },
                onBack = { bookingFacilityId = null }
            )
        } else if (origin == null) {
            LocationPrompt(
                locating = state.locating,
                message = state.message,
                onUseLocation = ::requestLocation,
                onUsePostalCode = viewModel::usePostalCode
            )
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Near ${origin.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = viewModel::clearLocation) { Text("Change") }
            }

            FilterRow(
                sports = state.allSports,
                selectedSport = state.selectedSport,
                openNowOnly = state.openNowOnly,
                onSportSelected = viewModel::onSportSelected,
                onOpenNowChange = viewModel::onOpenNowChange
            )

            if (state.loadingFacilities) {
                LoadingView("Loading facilities…", Modifier.weight(1f))
            } else if (state.facilitiesError != null) {
                ErrorView(state.facilitiesError!!, viewModel::loadFacilities, Modifier.weight(1f))
            } else if (state.items.isEmpty()) {
                EmptyView(
                    title = "No facilities found",
                    message = "No facilities match your filters.",
                    modifier = Modifier.weight(1f),
                    actionLabel = "Clear filters",
                    onAction = viewModel::clearFilters
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.items, key = { it.facility.id }) { item ->
                        FacilityCard(
                            facility = item.facility,
                            distanceText = formatDistance(item.distanceKm),
                            openNow = item.openNow,
                            onBookClick = {
                                if (isLoggedIn) {
                                    bookingFacilityId = item.facility.id
                                } else {
                                    showLoginDialog = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showLoginDialog) {
        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            title = { Text("Log in to book") },
            text = { Text("You need to be logged in to book a court.") },
            confirmButton = {
                TextButton(onClick = { showLoginDialog = false; onLoginClick() }) { Text("Log in") }
            },
            dismissButton = {
                TextButton(onClick = { showLoginDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// -----------------------------------------------------------------------------
// Location prompt: permission button + postal code fallback
// -----------------------------------------------------------------------------

@Composable
private fun LocationPrompt(
    locating: Boolean,
    message: String?,
    onUseLocation: () -> Unit,
    onUsePostalCode: (String) -> Unit
) {
    var postal by rememberSaveable { mutableStateOf("") }
    var postalError by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Find facilities near you", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Share your location to see the closest sports facilities, or enter a postal code instead.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (locating) LinearProgressIndicator(Modifier.fillMaxWidth())

                if (message != null) {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onUseLocation,
                    enabled = !locating,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Use my location") }

                Text(
                    "or",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                OutlinedTextField(
                    value = postal,
                    onValueChange = {
                        postal = it.filter(Char::isDigit).take(6)
                        postalError = null
                    },
                    label = { Text("Postal code") },
                    isError = postalError != null,
                    supportingText = { if (postalError != null) Text(postalError!!) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        if (postal.length == 6) {
                            onUsePostalCode(postal)
                        } else {
                            postalError = "Enter a 6-digit postal code"
                        }
                    },
                    enabled = !locating,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Use postal code") }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Filters: Open now + sport chips
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(
    sports: List<String>,
    selectedSport: String?,
    openNowOnly: Boolean,
    onSportSelected: (String?) -> Unit,
    onOpenNowChange: (Boolean) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = openNowOnly,
                onClick = { onOpenNowChange(!openNowOnly) },
                label = { Text("Open now") }
            )
        }
        item {
            FilterChip(
                selected = selectedSport == null,
                onClick = { onSportSelected(null) },
                label = { Text("All sports") }
            )
        }
        items(sports) { sport ->
            FilterChip(
                selected = sport == selectedSport,
                onClick = { onSportSelected(sport) },
                label = { Text(sport) }
            )
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean =
    listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION
    ).any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }