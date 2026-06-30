package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey val id: String, // e.g. "ZAP-101"
    val zapPointId: Long,
    val batteryPercentage: Int,
    val status: String // "AVAILABLE", "BOOKED", "NOT_AVAILABLE"
)
