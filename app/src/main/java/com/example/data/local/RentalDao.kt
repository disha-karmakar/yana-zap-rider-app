package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Rental
import kotlinx.coroutines.flow.Flow

@Dao
interface RentalDao {
    @Query("SELECT * FROM rentals WHERE userId = :userId AND status = 'ACTIVE' LIMIT 1")
    fun getActiveRentalFlow(userId: Long): Flow<Rental?>

    @Query("SELECT * FROM rentals WHERE userId = :userId AND status = 'ACTIVE' LIMIT 1")
    suspend fun getActiveRental(userId: Long): Rental?

    @Query("SELECT * FROM rentals WHERE userId = :userId AND status = 'COMPLETED' ORDER BY startTime DESC")
    fun getCompletedRentalsFlow(userId: Long): Flow<List<Rental>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRental(rental: Rental): Long

    @Update
    suspend fun updateRental(rental: Rental): Int
}
