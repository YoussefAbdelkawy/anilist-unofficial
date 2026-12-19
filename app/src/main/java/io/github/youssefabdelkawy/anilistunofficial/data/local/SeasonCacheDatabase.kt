package io.github.youssefabdelkawy.anilistunofficial.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartShow
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * Saved copies of the seasonal chart. It is its own database, apart from AppDatabase, because it only
 * holds AniList data that can be downloaded again: a schema change can wipe it without a migration,
 * while AppDatabase keeps the user's alert settings safe.
 */
@Database(entities = [SeasonShowEntity::class, SeasonFetchEntity::class], version = 1)
abstract class SeasonCacheDatabase : RoomDatabase() {
    abstract fun seasonDao(): SeasonDao
}

/** One show of a saved season. [position] keeps AniList's popularity order. */
@Entity(tableName = "season_shows", primaryKeys = ["seasonKey", "mediaId"])
data class SeasonShowEntity(
    val seasonKey: String,
    val position: Int,
    val mediaId: Int,
    val title: String,
    val coverUrl: String?,
    val totalEpisodes: Int?,
    val airingStatus: String,
    val nextEpisodeNumber: Int?,
    val nextEpisodeAiringAt: Long?,
    val format: String?,
    val studio: String?,
    /** Genre names joined with [GENRE_SEPARATOR]. AniList genre names never contain it. */
    val genres: String
)

/** When a season was last downloaded. */
@Entity(tableName = "season_fetches", primaryKeys = ["seasonKey"])
data class SeasonFetchEntity(val seasonKey: String, val fetchedAtEpochSeconds: Long)

@Dao
abstract class SeasonDao {
    @Query("SELECT * FROM season_shows WHERE seasonKey = :seasonKey ORDER BY position")
    abstract fun observeShows(seasonKey: String): Flow<List<SeasonShowEntity>>

    @Query("SELECT fetchedAtEpochSeconds FROM season_fetches WHERE seasonKey = :seasonKey")
    abstract suspend fun getFetchedAt(seasonKey: String): Long?

    /**
     * Swaps in a fresh copy of one season in one go, so the grid never shows half of it. Seasons not
     * downloaded since [forgetBeforeEpochSeconds] are dropped, so old seasons don't pile up.
     */
    @Transaction
    open suspend fun replaceSeason(
        seasonKey: String,
        shows: List<SeasonShowEntity>,
        fetchedAtEpochSeconds: Long,
        forgetBeforeEpochSeconds: Long
    ) {
        deleteShows(seasonKey)
        insertShows(shows)
        insertFetch(SeasonFetchEntity(seasonKey, fetchedAtEpochSeconds))
        deleteShowsFetchedBefore(forgetBeforeEpochSeconds)
        deleteFetchesBefore(forgetBeforeEpochSeconds)
    }

    @Query("DELETE FROM season_shows WHERE seasonKey = :seasonKey")
    abstract suspend fun deleteShows(seasonKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertShows(shows: List<SeasonShowEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertFetch(fetch: SeasonFetchEntity)

    @Query(
        "DELETE FROM season_shows WHERE seasonKey IN " +
            "(SELECT seasonKey FROM season_fetches WHERE fetchedAtEpochSeconds < :before)"
    )
    abstract suspend fun deleteShowsFetchedBefore(before: Long)

    @Query("DELETE FROM season_fetches WHERE fetchedAtEpochSeconds < :before")
    abstract suspend fun deleteFetchesBefore(before: Long)
}

private const val GENRE_SEPARATOR = "|"

fun ChartShow.toEntity(seasonKey: String, position: Int) = SeasonShowEntity(
    seasonKey = seasonKey,
    position = position,
    mediaId = show.id,
    title = show.title,
    coverUrl = show.coverUrl,
    totalEpisodes = show.totalEpisodes,
    airingStatus = show.status.name,
    nextEpisodeNumber = show.nextEpisode?.number,
    nextEpisodeAiringAt = show.nextEpisode?.airingAtEpochSeconds,
    format = format,
    studio = studio,
    genres = genres.joinToString(GENRE_SEPARATOR)
)

fun SeasonShowEntity.toChartShow() = ChartShow(
    show =
    Show(
        id = mediaId,
        title = title,
        coverUrl = coverUrl,
        totalEpisodes = totalEpisodes,
        status = AiringStatus.entries.firstOrNull { it.name == airingStatus } ?: AiringStatus.UNKNOWN,
        nextEpisode =
        if (nextEpisodeNumber != null && nextEpisodeAiringAt != null) {
            NextEpisode(nextEpisodeNumber, nextEpisodeAiringAt)
        } else {
            null
        }
    ),
    format = format,
    studio = studio,
    genres = if (genres.isEmpty()) emptyList() else genres.split(GENRE_SEPARATOR)
)

@Module
@InstallIn(SingletonComponent::class)
object SeasonCacheModule {
    @Provides
    @Singleton
    fun provideSeasonCacheDatabase(@ApplicationContext context: Context): SeasonCacheDatabase =
        Room.databaseBuilder(context, SeasonCacheDatabase::class.java, "season_cache.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideSeasonDao(database: SeasonCacheDatabase): SeasonDao = database.seasonDao()
}
