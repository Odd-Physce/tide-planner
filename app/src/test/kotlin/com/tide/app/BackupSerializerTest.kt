package com.tide.app

import com.google.common.truth.Truth.assertThat
import com.tide.app.core.backup.BackupSerializer
import com.tide.app.core.model.ItemType
import com.tide.app.core.model.TaskList
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.parser.Priority
import com.tide.parser.ReminderOffset
import com.tide.parser.RepeatFrequency
import com.tide.parser.RepeatRule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class BackupSerializerTest {

    @Test
    fun roundTrip_exportsAndImportsItemsNotesAndListsAccurately() {
        val lists = listOf(
            TaskList(id = 3, name = "Personal", position = 0),
            TaskList(id = 4, name = "Work", position = 1),
        )
        val items = listOf(
            TideItem(
                id = 10,
                type = ItemType.REMINDER,
                title = "Attend meeting",
                notes = "Bring sketchbook",
                dueDate = LocalDate.of(2026, 12, 20),
                dueTime = LocalTime.of(16, 0),
                isAllDay = false,
                zoneId = "Asia/Kolkata",
                priority = Priority.HIGH,
                repeatRule = RepeatRule(RepeatFrequency.WEEKLY, interval = 1, dayOfWeek = DayOfWeek.SUNDAY),
                reminderOffset = ReminderOffset.MIN_10,
                completed = false,
                anchorDayOfMonth = 20,
                listId = 4L,
            ),
            TideItem(
                id = 11,
                type = ItemType.TASK,
                title = "Soft deleted task",
                deletedAt = 12345L,
            ),
        )
        val notes = listOf(
            TideNote(
                id = 1,
                title = "Morning note",
                body = "• Breathe\n• Plan gently",
                pinned = true,
                linkedDate = LocalDate.of(2026, 12, 19),
            ),
        )

        val json = BackupSerializer.exportToJson(items, notes, lists, nowMillis = 99999L)
        val imported = BackupSerializer.importFullFromJson(json).getOrThrow()

        assertThat(imported.lists).hasSize(2)
        assertThat(imported.lists.map { it.name }).containsExactly("Personal", "Work").inOrder()

        assertThat(imported.items).hasSize(1) // soft-deleted excluded
        val item = imported.items.first()
        assertThat(item.id).isEqualTo(0)
        assertThat(item.title).isEqualTo("Attend meeting")
        assertThat(item.type).isEqualTo(ItemType.REMINDER)
        assertThat(item.dueDate).isEqualTo(LocalDate.of(2026, 12, 20))
        assertThat(item.dueTime).isEqualTo(LocalTime.of(16, 0))
        assertThat(item.isAllDay).isFalse()
        assertThat(item.priority).isEqualTo(Priority.HIGH)
        assertThat(item.repeatRule?.dayOfWeek).isEqualTo(DayOfWeek.SUNDAY)
        assertThat(item.reminderOffset).isEqualTo(ReminderOffset.MIN_10)
        assertThat(item.listId).isEqualTo(4L)

        assertThat(imported.notes).hasSize(1)
        val note = imported.notes.first()
        assertThat(note.title).isEqualTo("Morning note")
        assertThat(note.pinned).isTrue()
        assertThat(note.linkedDate).isEqualTo(LocalDate.of(2026, 12, 19))
    }

    @Test
    fun backwardCompatibility_importsV1JsonWithoutListsField() {
        val v1Json = """
            {
              "version": 1,
              "exportedAt": 1000,
              "items": [
                { "id": 1, "type": "TASK", "title": "Legacy task", "isAllDay": true, "priority": "NONE", "reminderOffset": "NONE", "completed": false }
              ],
              "notes": []
            }
        """.trimIndent()
        val imported = BackupSerializer.importFullFromJson(v1Json).getOrThrow()
        assertThat(imported.lists).isEmpty()
        assertThat(imported.items).hasSize(1)
        assertThat(imported.items.first().title).isEqualTo("Legacy task")
        assertThat(imported.items.first().listId).isNull()
    }

    @Test
    fun invalidJson_returnsFailure() {
        val result = BackupSerializer.importFromJson("{not-valid")
        assertThat(result.isFailure).isTrue()
    }
}
