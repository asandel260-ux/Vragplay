package com.example.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Simple caching DB for tracks if needed for offline playlists
@Database(entities = [TrackEntity::class], version = 1, exportSchema = false)
abstract class VragDatabase : RoomDatabase() {

    abstract fun trackDao(): TrackDao

    companion object {
        @Volatile
        private var Instance: VragDatabase? = null

        fun getDatabase(context: Context): VragDatabase {
            return Instance ?: synchronized(this) {
                Room.databaseBuilder(context, VragDatabase::class.java, "vrag_database")
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { Instance = it }
            }
        }
    }
}
