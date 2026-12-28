package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.DreamEntity

@Database(entities = [DreamEntity::class], version = 1, exportSchema = false)
abstract class SwapnaDatabase : RoomDatabase() {
    abstract fun dreamDao(): DreamDao

    companion object {
        @Volatile
        private var INSTANCE: SwapnaDatabase? = null

        fun getInstance(context: Context): SwapnaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SwapnaDatabase::class.java,
                    "swapna_dream_journal.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
