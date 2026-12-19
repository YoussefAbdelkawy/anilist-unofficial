package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.data.local.MyListDao
import io.github.youssefabdelkawy.anilistunofficial.data.local.toEntity
import io.github.youssefabdelkawy.anilistunofficial.data.local.toListEntry
import io.github.youssefabdelkawy.anilistunofficial.data.local.toViewer
import io.github.youssefabdelkawy.anilistunofficial.domain.ListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The user's lists. The screen always reads the saved copy, so it opens instantly and works offline;
 * [refresh] downloads a fresh copy from AniList and saves it.
 */
@Singleton
class MyListRepository @Inject constructor(
    private val api: AniListRepository,
    private val dao: MyListDao,
    private val alertSettings: AlertSettingsRepository
) {
    val viewer: Flow<Viewer?> = dao.observeViewer().map { it?.toViewer() }

    val entries: Flow<List<ListEntry>> = dao.observeEntries().map { rows -> rows.mapNotNull { it.toListEntry() } }

    suspend fun refresh() {
        val viewer = api.getViewer()
        val entries = api.getMyLists(viewer.id)
        dao.replaceAll(viewer.toEntity(), entries.map { it.toEntity() })
        // Shows newly on the Watching list get the default alert mode.
        alertSettings.assignDefault(entries.filter { it.list == MyList.WATCHING }.map { it.show.id })
    }

    /** Forgets the saved user and lists, on log out. */
    suspend fun clear() = dao.clear()
}
