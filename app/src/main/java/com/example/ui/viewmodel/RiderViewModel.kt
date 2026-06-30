package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Rental
import com.example.data.model.User
import com.example.data.model.Vehicle
import com.example.data.model.ZapPoint
import com.example.data.repository.RiderRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class Screen {
    object Auth : Screen()
    object Home : Screen()
    data class VehicleList(val zapPoint: ZapPoint) : Screen()
}

@OptIn(ExperimentalCoroutinesApi::class)
class RiderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RiderRepository(application)

    // Persistent User State
    val currentUser: StateFlow<User?> = repository.currentUserState

    // Navigation state
    private val _currentRoute = MutableStateFlow<Screen>(Screen.Auth)
    val currentRoute: StateFlow<Screen> = _currentRoute.asStateFlow()

    // EV Hubs / Zap Points State
    val zapPoints: StateFlow<List<ZapPoint>> = repository.getZapPointsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Selected Zap Point state for vehicle display
    private val _selectedZapPoint = MutableStateFlow<ZapPoint?>(null)
    val selectedZapPoint: StateFlow<ZapPoint?> = _selectedZapPoint.asStateFlow()

    // Vehicles list flow based on selected Zap Point
    val vehicles: StateFlow<List<Vehicle>> = _selectedZapPoint
        .flatMapLatest { hub ->
            if (hub != null) {
                repository.getVehiclesForZapPointFlow(hub.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Active Rental flow based on logged in user
    val activeRental: StateFlow<Rental?> = currentUser
        .flatMapLatest { user ->
            if (user != null) {
                repository.getActiveRentalFlow(user.id)
            } else {
                flowOf(null)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Completed Rental History
    val rentalHistory: StateFlow<List<Rental>> = currentUser
        .flatMapLatest { user ->
            if (user != null) {
                repository.getCompletedRentalsFlow(user.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Loading & Notification states
    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading = _isAuthLoading.asStateFlow()

    private val _isBookingLoading = MutableStateFlow(false)
    val isBookingLoading = _isBookingLoading.asStateFlow()

    private val _isRentalActionLoading = MutableStateFlow(false)
    val isRentalActionLoading = _isRentalActionLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage = _successMessage.asStateFlow()

    init {
        viewModelScope.launch {
            // Seed database with mockup data on first startup
            repository.seedDatabaseIfEmpty()
            // Auto check persisted login session
            repository.loadPersistedSession()
            // If user was successfully restored, navigate to Home
            if (repository.currentUserState.value != null) {
                _currentRoute.value = Screen.Home
            }
        }
    }

    // --- Navigation Actions ---

    fun navigateTo(screen: Screen) {
        if (screen is Screen.VehicleList) {
            _selectedZapPoint.value = screen.zapPoint
        }
        _currentRoute.value = screen
    }

    fun navigateBack() {
        if (_currentRoute.value is Screen.VehicleList) {
            _currentRoute.value = Screen.Home
            _selectedZapPoint.value = null
        }
    }

    // --- Authentication Operations ---

    fun login(phoneNumber: String, passwordHash: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _errorMessage.value = null
            repository.login(phoneNumber, passwordHash)
                .onSuccess {
                    _successMessage.value = "Welcome back, ${it.name}!"
                    _currentRoute.value = Screen.Home
                }
                .onFailure {
                    _errorMessage.value = it.message ?: "Login failed"
                }
            _isAuthLoading.value = false
        }
    }

    fun signUp(name: String, phoneNumber: String, passwordHash: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _errorMessage.value = null
            repository.signUp(name, phoneNumber, passwordHash)
                .onSuccess {
                    _successMessage.value = "Registration successful!"
                    _currentRoute.value = Screen.Home
                }
                .onFailure {
                    _errorMessage.value = it.message ?: "Sign-up failed"
                }
            _isAuthLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _successMessage.value = "Logged out successfully"
            _currentRoute.value = Screen.Auth
        }
    }

    // --- Core Booking & Rental Management ---

    fun bookVehicle(vehicle: Vehicle) {
        val user = currentUser.value ?: run {
            _errorMessage.value = "User not authenticated."
            return
        }

        viewModelScope.launch {
            _isBookingLoading.value = true
            _errorMessage.value = null
            repository.bookVehicle(user.id, vehicle.id, vehicle.zapPointId)
                .onSuccess {
                    _successMessage.value = "Booking confirmed! Have a safe ride on ${vehicle.id}."
                    _currentRoute.value = Screen.Home
                }
                .onFailure {
                    _errorMessage.value = it.message ?: "Booking failed."
                }
            _isBookingLoading.value = false
        }
    }

    fun endRental(rental: Rental) {
        viewModelScope.launch {
            _isRentalActionLoading.value = true
            _errorMessage.value = null
            repository.endRental(rental.userId, rental.id)
                .onSuccess {
                    _successMessage.value = "Ride completed! Thank you for riding with ZAP Rider."
                }
                .onFailure {
                    _errorMessage.value = it.message ?: "Failed to end ride."
                }
            _isRentalActionLoading.value = false
        }
    }

    // --- Message Management ---

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun clearSuccessMessage() {
        _successMessage.value = null
    }
}
