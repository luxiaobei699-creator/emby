package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "emby_servers")
data class ServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val serverId: String,
    val embyVersion: String,
    val username: String,
    val userId: String,
    val accessToken: String,
    val isActive: Boolean = false,
    val lastConnectedAt: Long = System.currentTimeMillis()
)
