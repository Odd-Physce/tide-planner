package com.tide.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tide.app.core.model.TideNote
import java.time.LocalDate

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["pinned", "updatedAt"]),
        Index(value = ["linkedDate", "deletedAt"]),
    ],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val pinned: Boolean = false,
    val linkedDate: String? = null, // ISO LocalDate yyyy-MM-dd
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): TideNote = TideNote(
        id = id,
        title = title,
        body = body,
        pinned = pinned,
        linkedDate = linkedDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        deletedAt = deletedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(note: TideNote): NoteEntity = NoteEntity(
            id = note.id,
            title = note.title,
            body = note.body,
            pinned = note.pinned,
            linkedDate = note.linkedDate?.toString(),
            deletedAt = note.deletedAt,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt,
        )
    }
}
