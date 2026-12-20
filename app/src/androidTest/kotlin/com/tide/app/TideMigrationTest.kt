package com.tide.app

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.tide.app.data.local.TideDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TideMigrationTest {

    private val testDb = "tide-migration-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TideDatabase::class.java.canonicalName!!,
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migrate1To3_preservesExistingDataAndSeedsPersonalList() {
        helper.createDatabase(testDb, 1).apply {
            execSQL(
                """
                INSERT INTO items (type, title, notes, dueDate, dueTime, isAllDay, zoneId, priority, repeatRule, reminderOffset, completed, completedAt, deletedAt, createdAt, updatedAt)
                VALUES ('TASK', 'Pay rent', '', '2026-01-31', NULL, 1, 'UTC', 2, 'MONTHLY|1|||false', 'NONE', 0, NULL, NULL, 1000, 1000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO notes (title, body, pinned, linkedDate, deletedAt, createdAt, updatedAt)
                VALUES ('Journal', 'Calm day', 1, '2026-12-19', NULL, 1000, 1000)
                """.trimIndent()
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDb,
            3,
            true,
            TideDatabase.MIGRATION_1_2,
            TideDatabase.MIGRATION_2_3,
        )

        val itemCursor = migrated.query("SELECT title, anchorDayOfMonth, listId FROM items WHERE title = 'Pay rent'")
        assertThat(itemCursor.moveToFirst()).isTrue()
        assertThat(itemCursor.getString(0)).isEqualTo("Pay rent")
        assertThat(itemCursor.isNull(1)).isTrue()
        assertThat(itemCursor.isNull(2)).isTrue() // preserved in Inbox (listId = NULL)
        itemCursor.close()

        val listCursor = migrated.query("SELECT name FROM task_lists")
        assertThat(listCursor.moveToFirst()).isTrue()
        assertThat(listCursor.getString(0)).isEqualTo("Personal")
        listCursor.close()

        val roomDb = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            TideDatabase::class.java,
            testDb,
        ).addMigrations(TideDatabase.MIGRATION_1_2, TideDatabase.MIGRATION_2_3).build()
        roomDb.openHelper.writableDatabase
        roomDb.close()
    }
}
