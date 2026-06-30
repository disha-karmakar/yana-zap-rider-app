package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.Rental
import com.example.data.model.User
import com.example.data.model.Vehicle
import com.example.data.model.ZapPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class RiderRepository(context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val userDao = database.userDao()
    private val zapPointDao = database.zapPointDao()
    private val vehicleDao = database.vehicleDao()
    private val rentalDao = database.rentalDao()

    private val sharedPrefs: SharedPreferences = context.getSharedPreferences(
        "zap_rider_prefs",
        Context.MODE_PRIVATE
    )

    private val _currentUserState = MutableStateFlow<User?>(null)
    val currentUserState: StateFlow<User?> = _currentUserState.asStateFlow()

    companion object {
        private const val KEY_USER_ID = "logged_in_user_id"
    }

    init {
        // Run session check on initialization
        _currentUserState.value = checkPersistedSession()
    }

    /**
     * Seeds the local database with rich EV hub data if empty.
     */
    suspend fun seedDatabaseIfEmpty() = withContext(Dispatchers.IO) {
        val existingPoints = zapPointDao.getAllZapPoints()
        if (existingPoints.isEmpty()) {
            database.withTransaction {
                // 1. Insert ZAP Points
                val hubs = listOf(
                    ZapPoint(id = 1, name = "Indiranagar EV Hub", description = "Near Indiranagar Metro Station, Block 2", totalVehicles = 3),
                    ZapPoint(id = 2, name = "Koramangala 80ft Rd Hub", description = "Opposite Bethany High School", totalVehicles = 2),
                    ZapPoint(id = 3, name = "HSR Layout Sector 1 Hub", description = "Near Sector 1 Park and Play Arena", totalVehicles = 2),
                    ZapPoint(id = 4, name = "Whitefield ITPL Hub", description = "Next to ITPL Main Gate (Maintenance Zone)", totalVehicles = 0)
                )
                zapPointDao.insertZapPoints(hubs)

                // 2. Insert Vehicles
                val vehicles = listOf(
                    // Indiranagar Vehicles
                    Vehicle(id = "ZAP-IND-101", zapPointId = 1, batteryPercentage = 95, status = "AVAILABLE"),
                    Vehicle(id = "ZAP-IND-102", zapPointId = 1, batteryPercentage = 68, status = "AVAILABLE"),
                    Vehicle(id = "ZAP-IND-103", zapPointId = 1, batteryPercentage = 12, status = "NOT_AVAILABLE"), // Needs Charge
                    Vehicle(id = "ZAP-IND-104", zapPointId = 1, batteryPercentage = 84, status = "AVAILABLE"),

                    // Koramangala Vehicles
                    Vehicle(id = "ZAP-KOR-201", zapPointId = 2, batteryPercentage = 81, status = "AVAILABLE"),
                    Vehicle(id = "ZAP-KOR-202", zapPointId = 2, batteryPercentage = 99, status = "AVAILABLE"),
                    Vehicle(id = "ZAP-KOR-203", zapPointId = 2, batteryPercentage = 0, status = "NOT_AVAILABLE"), // Dead battery

                    // HSR Layout Vehicles
                    Vehicle(id = "ZAP-HSR-301", zapPointId = 3, batteryPercentage = 75, status = "AVAILABLE"),
                    Vehicle(id = "ZAP-HSR-302", zapPointId = 3, batteryPercentage = 42, status = "AVAILABLE"),

                    // Whitefield Vehicles (All undergoing charging/maintenance - empty state check)
                    Vehicle(id = "ZAP-WTF-401", zapPointId = 4, batteryPercentage = 5, status = "NOT_AVAILABLE"),
                    Vehicle(id = "ZAP-WTF-402", zapPointId = 4, batteryPercentage = 8, status = "NOT_AVAILABLE")
                )
                vehicleDao.insertVehicles(vehicles)

                // Update total available vehicles on each hub
                updateAllHubCounts()
            }
        }
    }

    private suspend fun updateAllHubCounts() {
        val hubs = zapPointDao.getAllZapPoints()
        for (hub in hubs) {
            val availableCount = vehicleDao.getAvailableCountForZapPoint(hub.id)
            zapPointDao.updateVehicleCount(hub.id, availableCount)
        }
    }

    // --- Authentication ---

    private fun checkPersistedSession(): User? {
        val userId = sharedPrefs.getLong(KEY_USER_ID, -1L)
        if (userId != -1L) {
            // Fetch user on thread synchronously/blocking for initial app startup read or suspend flow
            // Since init cannot be suspend, we'll run a background task to load it or read it
            return null // Will be updated by the loadUserAsync helper
        }
        return null
    }

    suspend fun loadPersistedSession() = withContext(Dispatchers.IO) {
        val userId = sharedPrefs.getLong(KEY_USER_ID, -1L)
        if (userId != -1L) {
            val user = userDao.getUserById(userId)
            _currentUserState.value = user
        }
    }

    suspend fun login(phoneNumber: String, password: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val user = userDao.getUserByPhoneNumber(phoneNumber)
            if (user == null) {
                return@withContext Result.failure(Exception("Phone number not registered"))
            }
            if (user.passwordHash != password) {
                return@withContext Result.failure(Exception("Incorrect password"))
            }
            sharedPrefs.edit().putLong(KEY_USER_ID, user.id).apply()
            _currentUserState.value = user
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUp(name: String, phoneNumber: String, passwordHash: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val existing = userDao.getUserByPhoneNumber(phoneNumber)
            if (existing != null) {
                return@withContext Result.failure(Exception("Phone number already registered"))
            }
            if (name.isBlank() || phoneNumber.isBlank() || passwordHash.isBlank()) {
                return@withContext Result.failure(Exception("All fields are required"))
            }
            val newUser = User(name = name, phoneNumber = phoneNumber, passwordHash = passwordHash)
            val insertedId = userDao.registerUser(newUser)
            val registeredUser = newUser.copy(id = insertedId)

            sharedPrefs.edit().putLong(KEY_USER_ID, registeredUser.id).apply()
            _currentUserState.value = registeredUser
            Result.success(registeredUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        sharedPrefs.edit().remove(KEY_USER_ID).apply()
        _currentUserState.value = null
    }

    // --- Core Operations ---

    fun getZapPointsFlow(): Flow<List<ZapPoint>> {
        return zapPointDao.getAllZapPointsFlow().flowOn(Dispatchers.IO)
    }

    fun getVehiclesForZapPointFlow(zapPointId: Long): Flow<List<Vehicle>> {
        return vehicleDao.getVehiclesByZapPointFlow(zapPointId).flowOn(Dispatchers.IO)
    }

    fun getActiveRentalFlow(userId: Long): Flow<Rental?> {
        return rentalDao.getActiveRentalFlow(userId).flowOn(Dispatchers.IO)
    }

    fun getCompletedRentalsFlow(userId: Long): Flow<List<Rental>> {
        return rentalDao.getCompletedRentalsFlow(userId).flowOn(Dispatchers.IO)
    }

    /**
     * Core Double-Booking Prevention Booking Logic.
     * Run inside a database transaction to ensure atomicity.
     */
    suspend fun bookVehicle(userId: Long, vehicleId: String, zapPointId: Long): Result<Rental> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                // 1. Verify if the user already has an active rental
                val activeRental = rentalDao.getActiveRental(userId)
                if (activeRental != null) {
                    throw Exception("You already have an active rental. Please end your current ride before booking a new vehicle.")
                }

                // 2. Fetch the vehicle with status validation
                val vehicle = vehicleDao.getVehicleById(vehicleId)
                    ?: throw Exception("Vehicle not found")

                if (vehicle.status != "AVAILABLE") {
                    throw Exception("This vehicle is already booked by another rider.")
                }

                // 3. Mark the vehicle as BOOKED
                val updatedRows = vehicleDao.updateVehicleStatus(vehicleId, "BOOKED")
                if (updatedRows == 0) {
                    throw Exception("Failed to lock booking. Please try again.")
                }

                // 4. Fetch ZapPoint name for the rental record
                val hub = zapPointDao.getZapPointById(zapPointId)
                    ?: throw Exception("Associated EV Hub not found")

                // 5. Create the active rental record
                val rental = Rental(
                    userId = userId,
                    vehicleId = vehicleId,
                    zapPointName = hub.name,
                    startTime = System.currentTimeMillis(),
                    status = "ACTIVE"
                )
                val rentalId = rentalDao.insertRental(rental)

                // 6. Update ZapPoint counts dynamically
                updateAllHubCounts()

                Result.success(rental.copy(id = rentalId))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Completes an active rental, updates the database, and releases the vehicle.
     */
    suspend fun endRental(userId: Long, rentalId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val activeRental = rentalDao.getActiveRental(userId)
                    ?: throw Exception("No active rental found for this user.")

                if (activeRental.id != rentalId) {
                    throw Exception("Invalid rental session.")
                }

                val endTime = System.currentTimeMillis()
                val durationMs = endTime - activeRental.startTime
                val durationMinutes = (durationMs / 60000.0).coerceAtLeast(1.0)
                val calculatedFare = durationMinutes * 2.0 // ₹2.00 per minute

                // 1. Complete the rental record
                val completedRental = activeRental.copy(
                    endTime = endTime,
                    status = "COMPLETED",
                    fare = calculatedFare
                )
                rentalDao.updateRental(completedRental)

                // 2. Release the vehicle to AVAILABLE status
                vehicleDao.updateVehicleStatus(activeRental.vehicleId, "AVAILABLE")

                // 3. Update ZapPoint counts dynamically
                updateAllHubCounts()

                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
