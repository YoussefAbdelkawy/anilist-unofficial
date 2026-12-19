package io.github.youssefabdelkawy.anilistunofficial.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * The app's local database. Room writes its schema to app/schemas when the app builds.
 *
 * Version 2 added the tables for notifications, version 3 the alert mode of each show. Up to version 3
 * everything here was a copy of AniList data or notification bookkeeping, so an older database is simply
 * wiped and filled again on the next refresh. From version 3 on, alert_settings holds the user's own
 * choices: later versions need a real migration so they aren't lost.
 *
 * Version 4 added each show's own "you're behind" reminder ([MIGRATION_3_4]).
 */
@Database(
    entities = [
        ListEntryEntity::class,
        ViewerEntity::class,
        AlertSettingEntity::class,
        AlertProgressEntity::class,
        CheckStateEntity::class
    ],
    version = 4
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun myListDao(): MyListDao

    abstract fun episodeAlertDao(): EpisodeAlertDao
}

/** Adds the per-show "you're behind" column. Existing shows keep following the general setting (null). */
val MIGRATION_3_4 =
    object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE alert_settings ADD COLUMN behindThreshold INTEGER")
        }
    }

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "episode_alerts.db")
            .addMigrations(MIGRATION_3_4)
            // Versions 1 and 2 held nothing the user chose, so they're rebuilt from AniList.
            .fallbackToDestructiveMigrationFrom(true, 1, 2)
            .build()

    @Provides
    fun provideMyListDao(database: AppDatabase): MyListDao = database.myListDao()

    @Provides
    fun provideEpisodeAlertDao(database: AppDatabase): EpisodeAlertDao = database.episodeAlertDao()
}
