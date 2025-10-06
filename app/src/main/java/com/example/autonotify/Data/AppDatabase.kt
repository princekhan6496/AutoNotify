package com.example.autonotify.Data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.autonotify.Data.dao.ContactDao
import com.example.autonotify.Data.dao.PlaceDao
import com.example.autonotify.Data.LocationDao
import com.example.autonotify.Data.model.Contact
import com.example.autonotify.Data.model.Place
import com.example.autonotify.Data.LocationEntity

// Define the database version and the entities (tables) it contains
@Database(
    entities = [Place::class, Contact::class, LocationEntity::class],
    version = 2, // ⬅ bumped version since we added a new entity
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    // DAOs to access the tables
    abstract fun placeDao(): PlaceDao
    abstract fun contactDao(): ContactDao
    abstract fun locationDao(): LocationDao   // ✅ added

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "autonotify_database" // Database file name
                )
                    .fallbackToDestructiveMigration() // ✅ handles schema changes for testing
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
