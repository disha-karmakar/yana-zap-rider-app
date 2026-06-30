package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.Vehicle
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles WHERE zapPointId = :zapPointId")
    fun getVehiclesByZapPointFlow(zapPointId: Long): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles WHERE zapPointId = :zapPointId")
    suspend fun getVehiclesByZapPoint(zapPointId: Long): List<Vehicle>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getVehicleById(id: String): Vehicle?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicles(vehicles: List<Vehicle>)

    @Query("UPDATE vehicles SET status = :status WHERE id = :id")
    suspend fun updateVehicleStatus(id: String, status: String): Int

    @Query("SELECT COUNT(*) FROM vehicles WHERE zapPointId = :zapPointId AND status = 'AVAILABLE'")
    suspend fun getAvailableCountForZapPoint(zapPointId: Long): Int
}
