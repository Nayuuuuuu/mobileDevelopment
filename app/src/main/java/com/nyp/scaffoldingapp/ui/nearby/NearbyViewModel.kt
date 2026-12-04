package com.nyp.scaffoldingapp.ui.nearby

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nyp.scaffoldingapp.data.FacilityRepository
import com.nyp.scaffoldingapp.models.Facility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume

data class Origin(val latitude: Double, val longitude: Double, val label: String)

data class FacilityItem(
    val facility: Facility,
    val distanceKm: Double,
    val openNow: Boolean
)

data class NearbyUiState(
    val origin: Origin? = null,              // null = location not chosen yet
    val locating: Boolean = false,
    val message: String? = null,             // error / info shown on the location prompt
    val allSports: List<String> = emptyList(),
    val selectedSport: String? = null,
    val openNowOnly: Boolean = false,
    val items: List<FacilityItem> = emptyList(),  // filtered and sorted by distance
    val loadingFacilities: Boolean = true,
    val facilitiesError: String? = null
)

class NearbyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FacilityRepository()
    private var facilities: List<Facility> = emptyList()

    private val _state = MutableStateFlow(NearbyUiState())
    val uiState: StateFlow<NearbyUiState> = _state.asStateFlow()

    // Bookings made this session (kept in memory; they reset when the app closes)
    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    // Every booked one-hour slot, so the booking page can grey them out
    val bookedKeys: StateFlow<Set<String>> = _bookings
        .map { list ->
            list.flatMap { b ->
                (0 until b.slots).map { i ->
                    bookingKey(b.facilityId, b.courtCode, b.epochDay, b.startMinute + i * SLOT_MINUTES)
                }
            }.toSet()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private var nextBookingId = 1L

    fun book(facilityId: Int, court: String, epochDay: Long, startMinutes: List<Int>) {
        if (startMinutes.isEmpty()) return
        val facility = facilityById(facilityId)
        val sport = facility?.let { f -> courtsFor(f).firstOrNull { it.code == court }?.sport }.orEmpty()
        val booking = Booking(
            id = nextBookingId++,
            facilityId = facilityId,
            facilityName = facility?.name ?: "Facility $facilityId",
            sport = sport,
            courtCode = court,
            epochDay = epochDay,
            startMinute = startMinutes.min(),
            slots = startMinutes.size
        )
        _bookings.update { list ->
            (list + booking).sortedWith(compareBy({ it.epochDay }, { it.startMinute }))
        }
    }

    fun cancelBooking(id: Long) {
        _bookings.update { list -> list.filterNot { it.id == id } }
    }

    fun facilityById(id: Int): Facility? = facilities.firstOrNull { it.id == id }

    private var locateJob: Job? = null

    init {
        loadFacilities()
    }

    // ---- Facilities (MockAPI) ---------------------------------------------

    fun loadFacilities() {
        viewModelScope.launch {
            _state.update { it.copy(loadingFacilities = true, facilitiesError = null) }
            try {
                facilities = repository.fetch()
                change { state ->
                    state.copy(
                        loadingFacilities = false,
                        allSports = facilities.flatMap { it.sports }.distinct().sorted(),
                        // drop a selected sport that no longer exists in the data
                        selectedSport = state.selectedSport?.takeIf { sport ->
                            facilities.any { sport in it.sports }
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loadingFacilities = false,
                        facilitiesError = "Couldn't load facilities. Check your connection and try again."
                    )
                }
            }
        }
    }

    // ---- Location ---------------------------------------------------------

    /** Call only after the location permission has been granted. */
    fun useDeviceLocation() {
        if (locateJob?.isActive == true) return
        locateJob = viewModelScope.launch {
            _state.update { it.copy(locating = true, message = null) }
            val location = fetchDeviceLocation()
            if (location == null) {
                _state.update {
                    it.copy(
                        locating = false,
                        message = "Couldn't get your location. Make sure location is turned on, or enter a postal code."
                    )
                }
            } else {
                setOrigin(Origin(location.latitude, location.longitude, "your location"))
            }
        }
    }

    fun onPermissionDenied() {
        _state.update { it.copy(message = "Location permission denied. Enter a postal code instead.") }
    }

    fun usePostalCode(code: String) {
        locateJob?.cancel()
        locateJob = viewModelScope.launch {
            _state.update { it.copy(locating = true, message = null) }
            val point = geocodePostal(code)
            if (point == null) {
                _state.update {
                    it.copy(
                        locating = false,
                        message = "Couldn't find postal code $code. Check it and your connection, then try again."
                    )
                }
            } else {
                setOrigin(Origin(point.first, point.second, "postal code $code"))
            }
        }
    }

    fun clearLocation() {
        locateJob?.cancel()
        _state.update { it.copy(origin = null, items = emptyList(), locating = false, message = null) }
    }

    // ---- Filters ----------------------------------------------------------

    fun onSportSelected(sport: String?) = change { it.copy(selectedSport = sport) }
    fun onOpenNowChange(enabled: Boolean) = change { it.copy(openNowOnly = enabled) }
    fun clearFilters() = change { it.copy(selectedSport = null, openNowOnly = false) }

    // ---- Internals --------------------------------------------------------

    private fun setOrigin(origin: Origin) =
        change { it.copy(origin = origin, locating = false, message = null) }

    private fun change(block: (NearbyUiState) -> NearbyUiState) {
        _state.update { refresh(block(it)) }
    }

    /** Recomputes the visible list from origin + filters. */
    private fun refresh(s: NearbyUiState): NearbyUiState {
        val origin = s.origin ?: return s.copy(items = emptyList())

        val cal = Calendar.getInstance()
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val items = facilities
            .filter { s.selectedSport == null || s.selectedSport in it.sports }
            .map { f ->
                val result = FloatArray(1)
                Location.distanceBetween(
                    origin.latitude, origin.longitude, f.latitude, f.longitude, result
                )
                FacilityItem(f, result[0] / 1000.0, f.isOpenAt(minuteOfDay))
            }
            .filter { !s.openNowOnly || it.openNow }
            .sortedBy { it.distanceKm }

        return s.copy(items = items)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchDeviceLocation(): Location? {
        val lm = getApplication<Application>()
            .getSystemService(Context.LOCATION_SERVICE) as LocationManager

        for (provider in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
            try {
                if (!lm.isProviderEnabled(provider)) continue
                val location = withTimeoutOrNull(6_000) { currentLocation(lm, provider) }
                if (location != null) return location
            } catch (_: SecurityException) {
                // e.g. only coarse permission granted and this provider needs fine
            }
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(lm: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                lm,
                provider,
                signal,
                ContextCompat.getMainExecutor(getApplication())
            ) { location -> cont.resume(location) }
        }

    @Suppress("DEPRECATION")
    private suspend fun geocodePostal(code: String): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) return@withContext null
                Geocoder(getApplication(), Locale.getDefault())
                    .getFromLocationName("Singapore $code", 1)
                    ?.firstOrNull()
                    ?.let { it.latitude to it.longitude }
            } catch (_: Exception) {
                null
            }
        }
}

fun formatDistance(km: Double): String =
    if (km < 1.0) "${(km * 1000).toInt()} m" else "%.1f km".format(km)