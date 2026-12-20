package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.core.database.entities.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity)

    @Query("SELECT * FROM focus_sessions WHERE completed_at_ms >= :sinceMs ORDER BY completed_at_ms DESC")
    fun observeSessionsSince(sinceMs: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY completed_at_ms DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int = 50): Flow<List<FocusSessionEntity>>

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteById(id: String)
}
