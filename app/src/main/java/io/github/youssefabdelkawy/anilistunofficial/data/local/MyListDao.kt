package io.github.youssefabdelkawy.anilistunofficial.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MyListDao {
    @Query("SELECT * FROM list_entries")
    abstract fun observeEntries(): Flow<List<ListEntryEntity>>

    /** The Watching list, read once (for the background check). */
    @Query("SELECT * FROM list_entries WHERE list = 'WATCHING'")
    abstract suspend fun getWatching(): List<ListEntryEntity>

    @Query("SELECT * FROM viewer LIMIT 1")
    abstract fun observeViewer(): Flow<ViewerEntity?>

    /** Swaps in a fresh copy of the user and their lists in one go, so the screen never sees half of it. */
    @Transaction
    open suspend fun replaceAll(viewer: ViewerEntity, entries: List<ListEntryEntity>) {
        deleteViewer()
        deleteEntries()
        insertViewer(viewer)
        insertEntries(entries)
    }

    /** Forgets everything about the user on log out, including which episodes they were notified about. */
    @Transaction
    open suspend fun clear() {
        deleteViewer()
        deleteEntries()
        deleteNotifiedEpisodes()
        deleteCheckState()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertEntries(entries: List<ListEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertViewer(viewer: ViewerEntity)

    @Query("DELETE FROM list_entries")
    abstract suspend fun deleteEntries()

    @Query("DELETE FROM viewer")
    abstract suspend fun deleteViewer()

    @Query("DELETE FROM notified_episodes")
    abstract suspend fun deleteNotifiedEpisodes()

    @Query("DELETE FROM check_state")
    abstract suspend fun deleteCheckState()
}
