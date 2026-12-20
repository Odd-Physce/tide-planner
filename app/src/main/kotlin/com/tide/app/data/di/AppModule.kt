package com.tide.app.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tide.app.data.local.TideDatabase
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.ItemRepositoryImpl
import com.tide.app.data.repository.LocalOnlySyncRepository
import com.tide.app.data.repository.NoteRepository
import com.tide.app.data.repository.NoteRepositoryImpl
import com.tide.app.data.repository.SettingsRepository
import com.tide.app.data.repository.SettingsRepositoryImpl
import com.tide.app.data.repository.SyncRepository
import com.tide.app.data.repository.TaskListRepository
import com.tide.app.data.repository.TaskListRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    fun provideTideDatabase(@ApplicationContext context: Context): TideDatabase =
        Room.databaseBuilder(
            context,
            TideDatabase::class.java,
            TideDatabase.DATABASE_NAME,
        )
            .addMigrations(TideDatabase.MIGRATION_1_2, TideDatabase.MIGRATION_2_3)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // Seed one calm default list on fresh install
                    db.execSQL(
                        "INSERT INTO `task_lists` (`name`, `position`, `createdAt`) VALUES ('Personal', 0, ${System.currentTimeMillis()})"
                    )
                }
            })
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindItemRepository(impl: ItemRepositoryImpl): ItemRepository

    @Binds
    @Singleton
    abstract fun bindNoteRepository(impl: NoteRepositoryImpl): NoteRepository

    @Binds
    @Singleton
    abstract fun bindTaskListRepository(impl: TaskListRepositoryImpl): TaskListRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindSyncRepository(impl: LocalOnlySyncRepository): SyncRepository
}
