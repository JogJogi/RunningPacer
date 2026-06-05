package com.stridesync.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: RunSession): Long

    @Query("SELECT * FROM run_sessions ORDER BY startTimestamp DESC")
    fun getAllSessions(): Flow<List<RunSession>>

    @Query("SELECT * FROM run_sessions ORDER BY startTimestamp DESC LIMIT 3")
    fun getRecentSessions(): Flow<List<RunSession>>

    @Query("SELECT * FROM run_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): RunSession?

    @Delete
    suspend fun deleteSession(session: RunSession)
}
