package com.example.autonotify.Data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.autonotify.Data.model.Place
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for the Place entity.
 * Provides methods to interact with the 'place' table in the Room database.
 */
@Dao
interface PlaceDao {

    /**
     * Retrieves all Place entities as a Flow, which emits updates in real-time.
     */
    @Query("SELECT * FROM place ORDER BY title ASC")
    fun getAllPlacesFlow(): Flow<List<Place>>

    /**
     * Retrieves a single Place entity by its ID.
     */
    @Query("SELECT * FROM place WHERE id = :id LIMIT 1")
    suspend fun getPlace(id: String): Place

    /**
     * Inserts a new Place entity into the table.
     * Replaces the existing data if a conflict occurs (based on the primary key).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(place: Place)

    /**
     * Deletes a specific Place entity from the table.
     */
    @Delete
    suspend fun delete(place: Place)

    /**
     * Retrieves all Place IDs. Useful for managing Geofences.
     */
    @Query("SELECT id FROM place")
    suspend fun getAllPlaceIds(): List<String>
}
