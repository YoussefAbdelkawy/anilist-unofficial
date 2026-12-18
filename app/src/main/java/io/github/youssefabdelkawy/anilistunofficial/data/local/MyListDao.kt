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

    /**
     * Forgets the user's lists on log out, along with what the background check knew about them.
     * The alert mode of each show is kept, so logging back in (the login expires after a year) doesn't
     * lose it.
     */
    @Transaction
    open suspend fun clear() {
        deleteViewer()
        deleteEntries()
        deleteAlertProgress()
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

    @Query("DELETE FROM alert_progress")
    abstract suspend fun deleteAlertProgress()

    @Query("DELETE FROM check_state")
    abstract suspend fun deleteCheckState()
}
