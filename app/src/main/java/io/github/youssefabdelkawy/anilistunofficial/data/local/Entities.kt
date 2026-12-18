package io.github.youssefabdelkawy.anilistunofficial.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.ListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer

/** One show on the user's Watching or Planning list, saved so the app opens instantly and offline. */
@Entity(tableName = "list_entries")
data class ListEntryEntity(
    @PrimaryKey val mediaId: Int,
    val list: String,
    val progress: Int,
    val title: String,
    val coverUrl: String?,
    val totalEpisodes: Int?,
    val airingStatus: String,
    val nextEpisodeNumber: Int?,
    val nextEpisodeAiringAt: Long?
)

/** The logged-in user. The table only ever has one row. */
@Entity(tableName = "viewer")
data class ViewerEntity(@PrimaryKey val id: Int, val name: String, val avatarUrl: String?)

/** The newest episode of a show that the user was already notified about, so it isn't sent twice. */
@Entity(tableName = "notified_episodes")
data class NotifiedEpisodeEntity(@PrimaryKey val mediaId: Int, val episode: Int)

/** When the background check last finished. The table only ever has one row, with id 0. */
@Entity(tableName = "check_state")
data class CheckStateEntity(@PrimaryKey val id: Int = 0, val lastCheckedAtEpochSeconds: Long)

fun ListEntry.toEntity() = ListEntryEntity(
    mediaId = show.id,
    list = list.name,
    progress = progress,
    title = show.title,
    coverUrl = show.coverUrl,
    totalEpisodes = show.totalEpisodes,
    airingStatus = show.status.name,
    nextEpisodeNumber = show.nextEpisode?.number,
    nextEpisodeAiringAt = show.nextEpisode?.airingAtEpochSeconds
)

/** Returns null for a row saved by a future version with a list this version doesn't know. */
fun ListEntryEntity.toListEntry(): ListEntry? {
    val myList = MyList.entries.firstOrNull { it.name == list } ?: return null
    val next =
        if (nextEpisodeNumber != null && nextEpisodeAiringAt != null) {
            NextEpisode(nextEpisodeNumber, nextEpisodeAiringAt)
        } else {
            null
        }
    return ListEntry(
        show =
        Show(
            id = mediaId,
            title = title,
            coverUrl = coverUrl,
            totalEpisodes = totalEpisodes,
            status = AiringStatus.entries.firstOrNull { it.name == airingStatus } ?: AiringStatus.UNKNOWN,
            nextEpisode = next
        ),
        list = myList,
        progress = progress
    )
}

fun Viewer.toEntity() = ViewerEntity(id = id, name = name, avatarUrl = avatarUrl)

fun ViewerEntity.toViewer() = Viewer(id = id, name = name, avatarUrl = avatarUrl)
