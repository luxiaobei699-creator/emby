package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ServerEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EmbyFlowDatabase : RoomDatabase() {
    abstract fun serverDao(): ServerDao
}
