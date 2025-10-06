package com.example.autonotify.Data.dao

import androidx.room.* // CRITICAL: Import all Room annotations
import com.example.autonotify.Data.model.Contact // CRITICAL: Import the Contact data class
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: Contact)

    @Update
    suspend fun update(contact: Contact)

    @Delete
    suspend fun delete(contact: Contact)

    @Query("SELECT * FROM contact WHERE id = :id")
    suspend fun getContact(id: String): Contact?

    @Query("SELECT * FROM contact")
    fun getAllContactsFlow(): Flow<List<Contact>>

    /**
     * Retrieves all contacts associated with a specific Place ID.
     */
    @Query("SELECT * FROM contact WHERE placeId = :placeId")
    suspend fun getContactsForPlace(placeId: String): List<Contact>

    /**
     * Deletes all contacts associated with a specific Place ID.
     */
    @Query("DELETE FROM contact WHERE placeId = :placeId")
    suspend fun deleteContactsByPlaceId(placeId: String)
}
