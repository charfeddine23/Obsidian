package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.StrikeEvent
import kotlinx.coroutines.flow.Flow

data class YearlyPersonAggregate(
    val year: Int,
    val individualName: String,
    val totalStrikes: Int,
    val eventCount: Int
)

data class IndividualLatestDateTuple(
    val individualId: Long,
    val latestDate: String?
)

data class HistoricalYearlyPersonTuple(
    val individualId: Long,
    val year: Int,
    val totalStrikes: Int
)

@Dao
interface StrikeEventDao {
    @Query("SELECT * FROM strike_events ORDER BY timestamp DESC, id DESC LIMIT 10000")
    fun getAllStrikeEvents(): Flow<List<StrikeEvent>>

    @Query("SELECT * FROM strike_events ORDER BY timestamp DESC, id DESC")
    fun getAllStrikeEventsUnlimited(): Flow<List<StrikeEvent>>

    @Query("SELECT COALESCE(SUM(count), 0) FROM strike_events")
    fun getAllTimeStrikesCountFlow(): Flow<Int>

    @Query("SELECT COALESCE(SUM(count), 0) FROM strike_events")
    suspend fun getAllTimeStrikesCount(): Int

    @Query(
        """
        SELECT year, individualName,
               COALESCE(SUM(count), 0) AS totalStrikes,
               COUNT(*) AS eventCount
        FROM strike_events
        GROUP BY year, individualName
        ORDER BY year DESC, totalStrikes DESC
        """
    )
    fun getYearlyPersonAggregatesFlow(): Flow<List<YearlyPersonAggregate>>

    @Query(
        """
        SELECT year, individualName,
               COALESCE(SUM(count), 0) AS totalStrikes,
               COUNT(*) AS eventCount
        FROM strike_events
        GROUP BY year, individualName
        ORDER BY year DESC, totalStrikes DESC
        """
    )
    suspend fun getYearlyPersonAggregates(): List<YearlyPersonAggregate>

    @Query(
        """
        SELECT individualId, year, COALESCE(SUM(count), 0) AS totalStrikes
        FROM strike_events
        WHERE strikeType LIKE 'Historical%' OR strikeType = 'Historical'
        GROUP BY individualId, year
        ORDER BY year DESC
        """
    )
    fun getHistoricalYearlyByIndividualFlow(): Flow<List<HistoricalYearlyPersonTuple>>

    @Query("SELECT individualId, MAX(date) AS latestDate FROM strike_events GROUP BY individualId")
    fun getLatestStrikeDateByIndividualFlow(): Flow<List<IndividualLatestDateTuple>>

    @Query("SELECT * FROM strike_events WHERE individualId = :id ORDER BY timestamp DESC, id DESC")
    fun getEventsForIndividual(id: Long): Flow<List<StrikeEvent>>

    @Query("SELECT * FROM strike_events WHERE individualId = :id ORDER BY year DESC, timestamp DESC, id DESC")
    suspend fun getEventsForIndividualList(id: Long): List<StrikeEvent>

    @Query("SELECT * FROM strike_events WHERE individualId = :id AND (id = :eventId OR timestamp >= :sinceMillis) ORDER BY timestamp DESC, id DESC")
    suspend fun getRecentEventsForIndividual(id: Long, eventId: Long, sinceMillis: Long): List<StrikeEvent>

    @Query("SELECT * FROM strike_events WHERE year = :year ORDER BY timestamp DESC, id DESC")
    fun getEventsForYear(year: Int): Flow<List<StrikeEvent>>

    @Query("SELECT * FROM strike_events WHERE id = :id")
    suspend fun getEventById(id: Long): StrikeEvent?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: StrikeEvent): Long

    @Delete
    suspend fun deleteEvent(event: StrikeEvent)

    @Query("DELETE FROM strike_events WHERE id = :id")
    suspend fun deleteEventById(id: Long)

    @Query("DELETE FROM strike_events WHERE individualId = :id")
    suspend fun deleteEventsForIndividual(id: Long)

    @Query("DELETE FROM strike_events WHERE individualId = :id AND (strikeType LIKE 'Historical%' OR strikeType = 'Historical')")
    suspend fun deleteHistoricalEventsForIndividual(id: Long)

    @Query("UPDATE strike_events SET individualName = :name WHERE individualId = :id")
    suspend fun updateIndividualNameForEvents(id: Long, name: String)

    @Query("UPDATE strike_events SET performanceValue = :boost WHERE individualId = :id")
    suspend fun updatePerformanceValueForIndividual(id: Long, boost: Double)

    @Query("SELECT COUNT(*) FROM strike_events")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<StrikeEvent>)

    @Query("SELECT * FROM strike_events ORDER BY timestamp DESC, id DESC")
    suspend fun getAllStrikeEventsList(): List<StrikeEvent>

    @Query("SELECT MAX(date) FROM strike_events")
    suspend fun getLatestStrikeDate(): String?

    @Query("SELECT * FROM strike_events WHERE date = :date ORDER BY timestamp ASC")
    suspend fun getEventsForDate(date: String): List<StrikeEvent>

    @Query("UPDATE strike_events SET notes = :notes WHERE id = :id")
    suspend fun updateEventNotes(id: Long, notes: String)

    @Query(
        """
        UPDATE strike_events
        SET lat = :lat,
            lng = :lng,
            placeName = :placeName,
            isFirstStrike = :isFirstStrike,
            regionName = CASE WHEN :lat IS NULL OR :lng IS NULL THEN '' ELSE regionName END
        WHERE id = :id
        """
    )
    suspend fun updateEventLocationAndCategory(
        id: Long,
        lat: Double?,
        lng: Double?,
        placeName: String,
        isFirstStrike: Boolean
    )

    @Query("SELECT * FROM strike_events WHERE id IN (:eventIds)")
    suspend fun getEventsByIds(eventIds: List<Long>): List<StrikeEvent>

    @Query("UPDATE strike_events SET regionName = :regionName WHERE id IN (:eventIds)")
    suspend fun updateEventsRegion(eventIds: List<Long>, regionName: String)

    @Query(
        """
        UPDATE strike_events
        SET lat = :lat,
            lng = :lng,
            placeName = :placeName,
            regionName = CASE WHEN :lat IS NULL OR :lng IS NULL THEN '' ELSE regionName END
        WHERE id IN (:eventIds)
        """
    )
    suspend fun updateEventsLocationBatch(
        eventIds: List<Long>,
        lat: Double?,
        lng: Double?,
        placeName: String
    )

    @Query("UPDATE strike_events SET regionName = '' WHERE individualId = :individualId AND regionName = :regionName")
    suspend fun clearRegionForIndividual(individualId: Long, regionName: String)

    @Query("UPDATE strike_events SET regionName = :newName WHERE individualId = :individualId AND regionName = :oldName")
    suspend fun renameRegionForIndividual(individualId: Long, oldName: String, newName: String)

    @Query("DELETE FROM strike_events")
    suspend fun clearAll()
}
