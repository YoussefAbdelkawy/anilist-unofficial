package io.github.youssefabdelkawy.anilistunofficial.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/** What the background check remembers between runs: when it last ran and what it already announced. */
@Dao
abstract class EpisodeAlertDao {
    @Query("SELECT lastCheckedAtEpochSeconds FROM check_state WHERE id = 0")
    abstract suspend fun getLastCheckedAt(): Long?

    @Query("SELECT * FROM notified_episodes WHERE mediaId IN (:mediaIds)")
    abstract suspend fun getNotified(mediaIds: List<Int>): List<NotifiedEpisodeEntity>

    /** Saves the result of a check in one go: the episodes just announced and the time it ran. */
    @Transaction
    open suspend fun saveCheck(notified: List<NotifiedEpisodeEntity>, checkedAtEpochSeconds: Long) {
        insertNotified(notified)
        insertCheckState(CheckStateEntity(lastCheckedAtEpochSeconds = checkedAtEpochSeconds))
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertNotified(rows: List<NotifiedEpisodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCheckState(state: CheckStateEntity)
}
