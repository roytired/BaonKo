package com.baonko.app.data

import com.baonko.app.model.BaonEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Clean contract for reading and saving baon entries.
 * Having an interface makes HomeViewModel easy to test without a real phone.
 */
interface BaonRepository {
    fun observeEntriesForDate(dateKey: String): Flow<List<BaonEntry>>
    fun observeAllEntries(): Flow<List<BaonEntry>>
    suspend fun addEntry(
        amount: Double,
        note: String,
        isAddition: Boolean,
        timestampMillis: Long = System.currentTimeMillis(),
        dateKey: String = todayDateKey()
    )
    suspend fun deleteEntry(entryId: Long)
}

/**
 * Offline-first implementation backed by Room.
 */
class RoomBaonRepository(
    private val dao: BaonEntryDao
) : BaonRepository {

    override fun observeEntriesForDate(dateKey: String): Flow<List<BaonEntry>> {
        return dao.observeEntriesForDate(dateKey).map { entities ->
            entities.map { it.toModel() }
        }
    }

    override fun observeAllEntries(): Flow<List<BaonEntry>> {
        return dao.observeAllEntries().map { entities ->
            entities.map { it.toModel() }
        }
    }

    override suspend fun addEntry(
        amount: Double,
        note: String,
        isAddition: Boolean,
        timestampMillis: Long,
        dateKey: String
    ) {
        dao.insert(
            BaonEntryEntity(
                amount = amount,
                note = note,
                isAddition = isAddition,
                timestampMillis = timestampMillis,
                dateKey = dateKey
            )
        )
    }

    override suspend fun deleteEntry(entryId: Long) {
        dao.deleteById(entryId)
    }
}
