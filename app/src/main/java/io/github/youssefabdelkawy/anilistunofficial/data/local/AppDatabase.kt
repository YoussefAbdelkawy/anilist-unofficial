package io.github.youssefabdelkawy.anilistunofficial.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The app's local database. Room writes its schema to app/schemas when the app builds. */
@Database(entities = [ListEntryEntity::class, ViewerEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun myListDao(): MyListDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "episode_alerts.db").build()

    @Provides
    fun provideMyListDao(database: AppDatabase): MyListDao = database.myListDao()
}
