package com.example.autonotify.Data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

// This is the clean Place entity. The foreign key linking to Contact is handled in the Contact entity.
@Entity(
    tableName = "place",
    // Adding an index ensures the ID is quickly searchable.
    indices = [Index(value = ["id"], unique = true)]
)
data class Place(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Float,
    val enterMessage: String,
    val exitMessage: String
)
