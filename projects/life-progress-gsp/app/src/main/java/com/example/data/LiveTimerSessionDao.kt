package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LiveTimerSessionDao {

    @Query("SELECT * FROM live_timer_sessions ORDER BY updated_at DESC")
    fun observeAllLiveTimerSessions(): Flow<List<LiveTimerSessionEntity>>

    @Query("SELECT * FROM live_timer_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY updated_at DESC")
    fun observeOpenLiveTimerSessions(): Flow<List<LiveTimerSessionEntity>>

    @Query("SELECT * FROM live_timer_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY updated_at DESC")
    suspend fun getOpenLiveTimerSessionsOnce(): List<LiveTimerSessionEntity>

    /**
     * Returns the single current active live timer session (prefers RUNNING over PAUSED,
     * then most recently updated).
     */
    @Query(
        """
        SELECT * FROM live_timer_sessions
        WHERE status IN ('RUNNING', 'PAUSED')
        ORDER BY CASE WHEN status = 'RUNNING' THEN 0 ELSE 1 END, updated_at DESC
        LIMIT 1
        """
    )
    fun observeCurrentActiveSession(): Flow<LiveTimerSessionEntity?>

    @Query(
        """
        SELECT * FROM live_timer_sessions
        WHERE status IN ('RUNNING', 'PAUSED')
        ORDER BY CASE WHEN status = 'RUNNING' THEN 0 ELSE 1 END, updated_at DESC
        LIMIT 1
        """
    )
    suspend fun getCurrentActiveSessionOnce(): LiveTimerSessionEntity?

    @Query("SELECT * FROM live_timer_sessions WHERE status = 'RUNNING' ORDER BY updated_at DESC")
    suspend fun getRunningSessionsOnce(): List<LiveTimerSessionEntity>

    @Query("SELECT * FROM live_timer_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LiveTimerSessionEntity?

    @Query("SELECT * FROM live_timer_sessions ORDER BY session_start_timestamp ASC")
    suspend fun getAllOnce(): List<LiveTimerSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: LiveTimerSessionEntity)

    @Update
    suspend fun update(session: LiveTimerSessionEntity)

    @Query("DELETE FROM live_timer_sessions")
    suspend fun deleteAll()
}
