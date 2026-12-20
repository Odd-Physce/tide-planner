package com.tide.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tide.app.data.local.entity.ItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    @Query("SELECT * FROM items WHERE deletedAt IS NULL ORDER BY dueDate IS NULL, dueDate ASC, isAllDay ASC, dueTime ASC, priority DESC, createdAt ASC")
    fun observeAllActive(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND completed = 0 ORDER BY dueDate IS NULL, dueDate ASC, isAllDay ASC, dueTime ASC, priority DESC")
    fun observeUpcoming(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND completed = 1 ORDER BY completedAt DESC, updatedAt DESC")
    fun observeCompleted(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND dueDate = :isoDate ORDER BY completed ASC, isAllDay ASC, dueTime ASC, priority DESC")
    fun observeByDate(isoDate: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND dueDate >= :startIso AND dueDate <= :endIso ORDER BY dueDate ASC, completed ASC, isAllDay ASC, dueTime ASC, priority DESC")
    fun observeBetweenDates(startIso: String, endIso: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND listId = :listId ORDER BY completed ASC, dueDate IS NULL, dueDate ASC, isAllDay ASC, dueTime ASC, priority DESC")
    fun observeByList(listId: Long): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND listId IS NULL ORDER BY completed ASC, dueDate IS NULL, dueDate ASC, isAllDay ASC, dueTime ASC, priority DESC")
    fun observeInbox(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND completed = 0 AND dueDate IS NOT NULL AND dueDate < :todayIso ORDER BY dueDate ASC, dueTime ASC")
    fun observeOverdue(todayIso: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND completed = 0 AND dueDate IS NOT NULL")
    suspend fun getAllScheduledForAlarms(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND dueDate = :isoDate ORDER BY completed ASC, isAllDay ASC, dueTime ASC")
    suspend fun getByDateSnapshot(isoDate: String): List<ItemEntity>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND dueDate >= :startIso AND dueDate <= :endIso ORDER BY dueDate ASC, completed ASC, isAllDay ASC, dueTime ASC")
    suspend fun getBetweenDatesSnapshot(startIso: String, endIso: String): List<ItemEntity>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ItemEntity?

    @Query("SELECT * FROM items WHERE deletedAt IS NULL")
    suspend fun getAllActiveSnapshot(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE deletedAt IS NULL AND (title LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%') ORDER BY completed ASC, dueDate IS NULL, dueDate ASC")
    fun search(query: String): Flow<List<ItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ItemEntity>): List<Long>

    @Update
    suspend fun update(item: ItemEntity)

    @Query("UPDATE items SET listId = NULL, updatedAt = :updatedAt WHERE listId = :listId")
    suspend fun detachItemsFromList(listId: Long, updatedAt: Long)

    @Query("UPDATE items SET dueDate = :newDateIso, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rescheduleItem(id: Long, newDateIso: String, updatedAt: Long)

    @Query("UPDATE items SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long)

    @Query("UPDATE items SET deletedAt = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun restoreFromDelete(id: Long, updatedAt: Long)

    @Query("UPDATE items SET dueDate = :newDateIso, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun moveItemsToDate(ids: List<Long>, newDateIso: String, updatedAt: Long)

    @Query("UPDATE items SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE completed = 1 AND deletedAt IS NULL")
    suspend fun softDeleteAllCompleted(deletedAt: Long)

    @Query("UPDATE items SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE completed = 1 AND deletedAt IS NULL AND listId = :listId")
    suspend fun softDeleteCompletedInList(listId: Long, deletedAt: Long)

    @Query("UPDATE items SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE completed = 1 AND deletedAt IS NULL AND listId IS NULL")
    suspend fun softDeleteCompletedInInbox(deletedAt: Long)

    @Query("DELETE FROM items WHERE deletedAt IS NOT NULL")
    suspend fun purgeSoftDeleted()

    @Query("DELETE FROM items")
    suspend fun deleteAllHard()
}
