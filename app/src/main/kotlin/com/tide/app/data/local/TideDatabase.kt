package com.tide.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tide.app.data.local.dao.ItemDao
import com.tide.app.data.local.dao.NoteDao
import com.tide.app.data.local.dao.TaskListDao
import com.tide.app.data.local.entity.ItemEntity
import com.tide.app.data.local.entity.NoteEntity
import com.tide.app.data.local.entity.TaskListEntity

@Database(
    entities = [ItemEntity::class, NoteEntity::class, TaskListEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class TideDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun noteDao(): NoteDao
    abstract fun taskListDao(): TaskListDao

    companion object {
        const val DATABASE_NAME = "tide.db"

        /**
         * Migration v1 -> v2:
         * Adds anchorDayOfMonth to items and index on notes(linkedDate, deletedAt).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE items ADD COLUMN anchorDayOfMonth INTEGER DEFAULT NULL")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_notes_linkedDate_deletedAt ON notes (linkedDate, deletedAt)"
                )
            }
        }

        /**
         * Migration v2 -> v3:
         * Adds user-created task_lists table and nullable listId column on items.
         * Preserves all existing items intact with listId = NULL (shown in Inbox).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `task_lists` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_lists_position` ON `task_lists` (`position`)")
                db.execSQL("ALTER TABLE `items` ADD COLUMN `listId` INTEGER DEFAULT NULL")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_items_listId_completed_deletedAt` ON `items` (`listId`, `completed`, `deletedAt`)"
                )
                db.execSQL(
                    "INSERT INTO `task_lists` (`name`, `position`, `createdAt`) VALUES ('Personal', 0, ${System.currentTimeMillis()})"
                )
            }
        }
    }
}
