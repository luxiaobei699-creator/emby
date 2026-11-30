package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerDao {

    @Query("SELECT * FROM emby_servers ORDER BY isActive DESC, lastConnectedAt DESC")
    fun observeAllServers(): Flow<List<ServerEntity>>

    @Query("SELECT * FROM emby_servers WHERE isActive = 1 LIMIT 1")
    fun observeActiveServer(): Flow<ServerEntity?>

    @Query("SELECT * FROM emby_servers WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveServer(): ServerEntity?

    @Query("SELECT * FROM emby_servers WHERE id = :id LIMIT 1")
    suspend fun getServerById(id: Long): ServerEntity?

    @Query("UPDATE emby_servers SET isActive = 0")
    suspend fun deactivateAll()

    @Query("UPDATE emby_servers SET isActive = 1, lastConnectedAt = :timestamp WHERE id = :id")
    suspend fun activateById(id: Long, timestamp: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServer(server: ServerEntity): Long

    @Query("DELETE FROM emby_servers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    suspend fun insertAndActivate(server: ServerEntity): Long {
        deactivateAll()
        return upsertServer(server.copy(isActive = true, lastConnectedAt = System.currentTimeMillis()))
    }

    @Transaction
    suspend fun switchActiveServer(id: Long) {
        deactivateAll()
        activateById(id)
    }
}
