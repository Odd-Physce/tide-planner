package com.tide.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tide.app.data.local.entity.TaskListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskListDao {
    @Query("SELECT * FROM task_lists ORDER BY position ASC, createdAt ASC")
    fun observeAll(): Flow<List<TaskListEntity>>

    @Query("SELECT * FROM task_lists ORDER BY position ASC, createdAt ASC")
    suspend fun getAllSnapshot(): List<TaskListEntity>

    @Query("SELECT * FROM task_lists WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskListEntity?

    @Query("SELECT COUNT(*) FROM task_lists")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(list: TaskListEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lists: List<TaskListEntity>): List<Long>

    @Update
    suspend fun update(list: TaskListEntity)

    @Query("UPDATE task_lists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM task_lists WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM task_lists")
    suspend fun deleteAllHard()
}
