package com.baonko.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for reading, inserting, and deleting baon entries.
 */
@Dao
interface BaonEntryDao {

    @Query("SELECT * FROM baon_entries WHERE dateKey = :dateKey ORDER BY timestampMillis DESC, id DESC")
    fun observeEntriesForDate(dateKey: String): Flow<List<BaonEntryEntity>>

    @Query("SELECT * FROM baon_entries WHERE dateKey <= :dateKey ORDER BY timestampMillis DESC, id DESC")
    fun observeEntriesUpToDate(dateKey: String): Flow<List<BaonEntryEntity>>

    @Query("SELECT * FROM baon_entries ORDER BY timestampMillis DESC, id DESC")
    fun observeAllEntries(): Flow<List<BaonEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BaonEntryEntity)

    @Query("DELETE FROM baon_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)
}
