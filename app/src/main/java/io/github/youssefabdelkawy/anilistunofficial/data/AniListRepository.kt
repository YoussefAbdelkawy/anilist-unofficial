package io.github.youssefabdelkawy.anilistunofficial.data

import com.apollographql.apollo.ApolloClient
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.ListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer
import io.github.youssefabdelkawy.anilistunofficial.graphql.MyListsQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.ViewerQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.MediaListStatus
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.MediaStatus
import javax.inject.Inject
import javax.inject.Singleton

/** Thrown when AniList answers without a logged-in user, which means the token was not accepted. */
class NotLoggedInException : Exception("AniList didn't recognise the login")

/**
 * Reads data from AniList. Requests carry the user's token when logged in (see AuthInterceptor).
 * Functions throw an Apollo exception on network or API errors.
 */
@Singleton
class AniListRepository @Inject constructor(private val apollo: ApolloClient) {
    /** Gets the logged-in user's name and avatar. */
    suspend fun getViewer(): Viewer {
        val viewer = apollo.query(ViewerQuery()).execute().dataOrThrow().Viewer ?: throw NotLoggedInException()
        return Viewer(id = viewer.id, name = viewer.name, avatarUrl = viewer.avatar?.medium)
    }

    /** Gets the user's Watching and Planning anime with their progress. */
    suspend fun getMyLists(userId: Int): List<ListEntry> {
        val lists =
            apollo.query(MyListsQuery(userId = userId)).execute().dataOrThrow().MediaListCollection?.lists.orEmpty()
        return lists
            .flatMap { it?.entries.orEmpty() }
            .mapNotNull { entry ->
                val media = entry?.media ?: return@mapNotNull null
                val list =
                    when (entry.status) {
                        MediaListStatus.CURRENT, MediaListStatus.REPEATING -> MyList.WATCHING
                        MediaListStatus.PLANNING -> MyList.PLANNING
                        else -> return@mapNotNull null
                    }
                val show =
                    Show(
                        id = media.id,
                        title = media.title?.userPreferred ?: "Untitled",
                        coverUrl = media.coverImage?.large,
                        totalEpisodes = media.episodes,
                        status = media.status.toAiringStatus(),
                        nextEpisode =
                        media.nextAiringEpisode?.let {
                            NextEpisode(number = it.episode, airingAtEpochSeconds = it.airingAt.toLong())
                        }
                    )
                ListEntry(show = show, list = list, progress = entry.progress ?: 0)
            }
            // A show in one of the user's custom lists shows up there as well as in its status list.
            .distinctBy { it.show.id }
    }
}

private fun MediaStatus?.toAiringStatus(): AiringStatus = when (this) {
    MediaStatus.RELEASING -> AiringStatus.AIRING
    MediaStatus.FINISHED -> AiringStatus.FINISHED
    MediaStatus.NOT_YET_RELEASED -> AiringStatus.NOT_YET_RELEASED
    MediaStatus.HIATUS -> AiringStatus.ON_HOLD
    MediaStatus.CANCELLED -> AiringStatus.CANCELLED
    else -> AiringStatus.UNKNOWN
}
