package com.tide.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tide.app.core.model.TaskList

@Entity(
    tableName = "task_lists",
    indices = [
        Index(value = ["position"]),
    ],
)
data class TaskListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): TaskList = TaskList(
        id = id,
        name = name,
        position = position,
        createdAt = createdAt,
    )

    companion object {
        fun fromDomain(list: TaskList): TaskListEntity = TaskListEntity(
            id = list.id,
            name = list.name,
            position = list.position,
            createdAt = list.createdAt,
        )
    }
}
