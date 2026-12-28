package com.jjas.labpomodoro.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.jjas.labpomodoro.data.local.entity.HourTotal
import com.jjas.labpomodoro.data.local.entity.SessionEntity
import kotlinx.coroutines.flow.Flow
import androidx.room.OnConflictStrategy

@Dao
interface SessionDao {

    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Query("SELECT * FROM sessions ORDER BY startedAtMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SessionEntity>>

    /** Días (epochDay) con al menos un pomodoro de trabajo completado; base de la racha. */
    @Query("SELECT DISTINCT epochDay FROM sessions WHERE type = 'WORK' AND completed = 1 ORDER BY epochDay")
    fun observeActiveDays(): Flow<List<Long>>

    /** Tiempo de trabajo completado por hora del día, para detectar las horas pico. */
    @Query(
        """
        SELECT hourOfDay, SUM(actualSeconds) AS totalSeconds, COUNT(*) AS sessions
        FROM sessions
        WHERE type = 'WORK' AND completed = 1
        GROUP BY hourOfDay
        ORDER BY hourOfDay
        """
    )
    fun observeProductiveHours(): Flow<List<HourTotal>>

    @Query("SELECT COALESCE(SUM(actualSeconds), 0) FROM sessions WHERE type = 'WORK' AND completed = 1")
    fun observeTotalWorkSeconds(): Flow<Long>

    @Query("SELECT COALESCE(SUM(actualSeconds), 0) FROM sessions WHERE type = 'WORK' AND completed = 1")
    suspend fun totalWorkSeconds(): Long

    @Query("SELECT * FROM sessions ORDER BY startedAtMillis")
    suspend fun all(): List<SessionEntity>

    @Query("SELECT * FROM sessions ORDER BY startedAtMillis")
    fun observeAll(): Flow<List<SessionEntity>>

    // Para restaurar un respaldo: se reemplaza todo el historial
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<SessionEntity>)

    @Query("UPDATE sessions SET note = :note WHERE startedAtMillis = :startedAtMillis")
    suspend fun setNote(startedAtMillis: Long, note: String)

    /** Las notas de logro más recientes, para el diario. */
    @Query("SELECT * FROM sessions WHERE note IS NOT NULL AND note != '' ORDER BY startedAtMillis DESC LIMIT :limit")
    fun observeNotes(limit: Int): Flow<List<SessionEntity>>

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    /** Segundos de trabajo completado desde [sinceMillis] (los puntos de la liga de esta semana). */
    @Query("SELECT COALESCE(SUM(actualSeconds), 0) FROM sessions WHERE type = 'WORK' AND completed = 1 AND startedAtMillis >= :sinceMillis")
    fun observeWorkSecondsSince(sinceMillis: Long): Flow<Long>
}
