package com.example.freizeittickettracker.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits ORDER BY date DESC")
    fun getAllVisits(): Flow<List<VisitEntity>>

    @Query("SELECT * FROM visits")
    suspend fun getAllVisitsList(): List<VisitEntity>

    @Query("SELECT COUNT(*) FROM visits WHERE venueId = :venueId AND date = :date")
    suspend fun countVisitsOn(venueId: String, date: LocalDate): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVisit(visit: VisitEntity): Long

    @Update
    suspend fun updateVisit(visit: VisitEntity)

    @Delete
    suspend fun deleteVisit(visit: VisitEntity)
}

@Dao
interface TicketConfigDao {
    @Query("SELECT * FROM ticket_config WHERE id = 1 LIMIT 1")
    fun getConfig(): Flow<TicketConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: TicketConfigEntity)
}
