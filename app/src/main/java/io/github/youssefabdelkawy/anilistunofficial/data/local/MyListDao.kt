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

    @Query("SELECT * FROM viewer LIMIT 1")
    abstract fun observeViewer(): Flow<ViewerEntity?>

    /** Swaps in a fresh copy of the user and their lists in one go, so the screen never sees half of it. */
    @Transaction
    open suspend fun replaceAll(viewer: ViewerEntity, entries: List<ListEntryEntity>) {
        clear()
        insertViewer(viewer)
        insertEntries(entries)
    }

    @Transaction
    open suspend fun clear() {
        deleteViewer()
        deleteEntries()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertEntries(entries: List<ListEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertViewer(viewer: ViewerEntity)

    @Query("DELETE FROM list_entries")
    abstract suspend fun deleteEntries()

    @Query("DELETE FROM viewer")
    abstract suspend fun deleteViewer()
}
