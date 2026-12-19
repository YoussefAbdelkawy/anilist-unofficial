package io.github.youssefabdelkawy.anilistunofficial.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertProgress
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.ListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.NotifyMode
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.ShowBehind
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

/**
 * How the user wants to hear about a show. Shows without a row use the default (every episode).
 * [behindThreshold] is the show's own "you're behind" reminder: null follows the general setting,
 * 0 is off, and any other number is the threshold (added in version 4).
 */
@Entity(tableName = "alert_settings")
data class AlertSettingEntity(
    @PrimaryKey val mediaId: Int,
    val mode: String,
    val everyN: Int,
    val behindThreshold: Int? = null
)

/** What the background check remembers about a show between runs (see AlertProgress). */
@Entity(tableName = "alert_progress")
data class AlertProgressEntity(
    @PrimaryKey val mediaId: Int,
    val lastSeenEpisode: Int,
    val pendingFirstEpisode: Int?,
    val pendingCount: Int
)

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

/** A mode saved by a future version that this one doesn't know falls back to the default. */
fun AlertSettingEntity.toAlertSetting() = AlertSetting(
    mode = NotifyMode.entries.firstOrNull { it.name == mode } ?: NotifyMode.EVERY_EPISODE,
    everyN = everyN,
    behind =
    when (behindThreshold) {
        null -> ShowBehind.UseDefault
        0 -> ShowBehind.Off
        else -> ShowBehind.At(behindThreshold)
    }
)

fun AlertSetting.toEntity(mediaId: Int) = AlertSettingEntity(
    mediaId = mediaId,
    mode = mode.name,
    everyN = everyN,
    behindThreshold =
    when (val own = behind) {
        ShowBehind.UseDefault -> null
        ShowBehind.Off -> 0
        is ShowBehind.At -> own.threshold
    }
)

fun AlertProgressEntity.toAlertProgress() = AlertProgress(lastSeenEpisode, pendingFirstEpisode, pendingCount)

fun AlertProgress.toEntity(mediaId: Int) =
    AlertProgressEntity(mediaId, lastSeenEpisode, pendingFirstEpisode, pendingCount)
