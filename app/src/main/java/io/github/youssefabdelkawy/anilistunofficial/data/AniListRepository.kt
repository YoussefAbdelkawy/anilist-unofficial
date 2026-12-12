package io.github.youssefabdelkawy.anilistunofficial.data

import com.apollographql.apollo.ApolloClient
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.graphql.NextEpisodeQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.MediaStatus
import javax.inject.Inject
import javax.inject.Singleton

/** Thrown when AniList has no anime with the given id. */
class ShowNotFoundException(showId: Int) : Exception("No anime with id $showId on AniList")

/** Reads show data from AniList. Needs no login. */
@Singleton
class AniListRepository @Inject constructor(private val apollo: ApolloClient) {
    /**
     * Gets a show and its next airing episode.
     * Throws an Apollo exception on network or API errors, and [ShowNotFoundException] for an unknown id.
     */
    suspend fun getNextEpisode(showId: Int): Show {
        val media =
            apollo.query(NextEpisodeQuery(id = showId)).execute().dataOrThrow().Media
                ?: throw ShowNotFoundException(showId)
        return Show(
            id = media.id,
            title = media.title?.english ?: media.title?.userPreferred ?: "Untitled",
            coverUrl = media.coverImage?.large,
            totalEpisodes = media.episodes,
            status = media.status.toAiringStatus(),
            nextEpisode =
            media.nextAiringEpisode?.let {
                NextEpisode(number = it.episode, airingAtEpochSeconds = it.airingAt.toLong())
            }
        )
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
