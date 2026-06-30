package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ZapPoint
import kotlinx.coroutines.flow.Flow

@Dao
interface ZapPointDao {
    @Query("SELECT * FROM zap_points ORDER BY name ASC")
    fun getAllZapPointsFlow(): Flow<List<ZapPoint>>

    @Query("SELECT * FROM zap_points ORDER BY name ASC")
    suspend fun getAllZapPoints(): List<ZapPoint>

    @Query("SELECT * FROM zap_points WHERE id = :id LIMIT 1")
    suspend fun getZapPointById(id: Long): ZapPoint?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZapPoints(zapPoints: List<ZapPoint>)

    @Query("UPDATE zap_points SET totalVehicles = :count WHERE id = :id")
    suspend fun updateVehicleCount(id: Long, count: Int)
}
