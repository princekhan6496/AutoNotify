package com.example.autonotify.Data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "contact")
data class Contact(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    val message: String, // Message to send when geofence is triggered
    val placeId: String // Foreign key linking to the Place
)
