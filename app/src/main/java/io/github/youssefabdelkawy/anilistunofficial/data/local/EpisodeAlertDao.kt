package io.github.youssefabdelkawy.anilistunofficial.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * The alert mode of each show, and what the background check remembers between runs: when it last
 * ran and where each show's alerts are up to.
 */
@Dao
abstract class EpisodeAlertDao {
    @Query("SELECT * FROM alert_settings")
    abstract fun observeSettings(): Flow<List<AlertSettingEntity>>

    @Query("SELECT * FROM alert_settings WHERE mediaId IN (:mediaIds)")
    abstract suspend fun getSettings(mediaIds: List<Int>): List<AlertSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveSetting(setting: AlertSettingEntity)

    /** Saves the rows for shows that have no setting yet, and leaves the others as they are. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSettingsIfMissing(rows: List<AlertSettingEntity>)

    @Query("SELECT lastCheckedAtEpochSeconds FROM check_state WHERE id = 0")
    abstract suspend fun getLastCheckedAt(): Long?

    @Query("SELECT * FROM alert_progress WHERE mediaId IN (:mediaIds)")
    abstract suspend fun getProgress(mediaIds: List<Int>): List<AlertProgressEntity>

    /** Saves the result of a check in one go: where each changed show is up to, and the time it ran. */
    @Transaction
    open suspend fun saveCheck(progress: List<AlertProgressEntity>, checkedAtEpochSeconds: Long) {
        insertProgress(progress)
        insertCheckState(CheckStateEntity(lastCheckedAtEpochSeconds = checkedAtEpochSeconds))
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertProgress(rows: List<AlertProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCheckState(state: CheckStateEntity)
}
