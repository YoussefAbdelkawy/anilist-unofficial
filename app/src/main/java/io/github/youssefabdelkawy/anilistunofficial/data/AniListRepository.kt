package io.github.youssefabdelkawy.anilistunofficial.data

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import io.github.youssefabdelkawy.anilistunofficial.domain.AiredEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.CastMember
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartShow
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportDate
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportMatch
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.ListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.MediaCard
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Person
import io.github.youssefabdelkawy.anilistunofficial.domain.RelatedMedia
import io.github.youssefabdelkawy.anilistunofficial.domain.Season
import io.github.youssefabdelkawy.anilistunofficial.domain.SeasonEdge
import io.github.youssefabdelkawy.anilistunofficial.domain.SeasonLink
import io.github.youssefabdelkawy.anilistunofficial.domain.SeasonName
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.ShowDetails
import io.github.youssefabdelkawy.anilistunofficial.domain.StaffMember
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer
import io.github.youssefabdelkawy.anilistunofficial.domain.characterRoleLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.formatLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.mergeStaffRoles
import io.github.youssefabdelkawy.anilistunofficial.domain.parseDescription
import io.github.youssefabdelkawy.anilistunofficial.domain.relationLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.releaseStatusLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.seasonNeighbours
import io.github.youssefabdelkawy.anilistunofficial.domain.sortRelations
import io.github.youssefabdelkawy.anilistunofficial.domain.startDateKey
import io.github.youssefabdelkawy.anilistunofficial.domain.trailerOf
import io.github.youssefabdelkawy.anilistunofficial.domain.walkSeasons
import io.github.youssefabdelkawy.anilistunofficial.graphql.AiredEpisodesQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.ImportListEntryMutation
import io.github.youssefabdelkawy.anilistunofficial.graphql.MalIdLookupQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.MyListIdsQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.MyListsQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.SaveListEntryMutation
import io.github.youssefabdelkawy.anilistunofficial.graphql.SeasonChartQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.SeasonLinksQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.ShowDetailsQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.ViewerQuery
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.FuzzyDateInput
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.MediaListStatus
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.MediaSeason
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.MediaStatus
import io.github.youssefabdelkawy.anilistunofficial.graphql.type.MediaType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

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

    /**
     * Gets the episodes of [mediaIds] that aired after [afterEpochSeconds] and up to [untilEpochSeconds],
     * oldest first. All shows go in one request; more pages are fetched only if over 50 episodes aired.
     */
    suspend fun getAiredEpisodes(
        mediaIds: List<Int>,
        afterEpochSeconds: Long,
        untilEpochSeconds: Long
    ): List<AiredEpisode> {
        if (mediaIds.isEmpty()) return emptyList()
        val episodes = mutableListOf<AiredEpisode>()
        var page = 1
        do {
            val query =
                AiredEpisodesQuery(
                    mediaIds = mediaIds,
                    after = afterEpochSeconds.toInt(),
                    until = untilEpochSeconds.toInt(),
                    page = page
                )
            val result = apollo.query(query).execute().dataOrThrow().Page
            result?.airingSchedules.orEmpty().filterNotNull().mapTo(episodes) {
                AiredEpisode(
                    mediaId = it.mediaId,
                    title = it.media?.title?.userPreferred ?: "Untitled",
                    episode = it.episode,
                    airingAtEpochSeconds = it.airingAt.toLong()
                )
            }
            page++
        } while (result?.pageInfo?.hasNextPage == true && page <= MAX_AIRED_PAGES)
        return episodes
    }

    /** Gets everything the show page needs. Throws if AniList has no anime with this id. */
    suspend fun getShowDetails(mediaId: Int): ShowDetails {
        val media =
            apollo.query(ShowDetailsQuery(id = mediaId)).execute().dataOrThrow().Media
                ?: throw NoSuchElementException("AniList has no anime $mediaId")
        val title = media.title?.userPreferred ?: "Untitled"
        val season = media.season?.toSeasonName()
        val year = media.seasonYear
        return ShowDetails(
            show =
            Show(
                id = media.id,
                title = title,
                coverUrl = media.coverImage?.large,
                totalEpisodes = media.episodes,
                status = media.status.toAiringStatus(),
                nextEpisode =
                media.nextAiringEpisode?.let {
                    NextEpisode(number = it.episode, airingAtEpochSeconds = it.airingAt.toLong())
                }
            ),
            otherTitle = listOfNotNull(media.title?.english, media.title?.native).firstOrNull { it != title },
            bannerUrl = media.bannerImage,
            description = parseDescription(media.description),
            format = formatLabel(media.format?.rawValue),
            minutesPerEpisode = media.duration,
            season = if (season != null && year != null) Season(season, year) else null,
            studio = media.studios?.nodes?.firstNotNullOfOrNull { it?.name },
            genres = media.genres.orEmpty().filterNotNull(),
            averageScore = media.averageScore,
            siteUrl = media.siteUrl ?: "https://anilist.co/anime/${media.id}",
            upcoming =
            media.airingSchedule?.nodes.orEmpty().filterNotNull()
                .map { NextEpisode(number = it.episode, airingAtEpochSeconds = it.airingAt.toLong()) }
                .sortedBy { it.airingAtEpochSeconds },
            trailer = media.trailer?.let { trailerOf(it.site, it.id, it.thumbnail) },
            related =
            sortRelations(
                media.relations?.edges.orEmpty().mapNotNull { edge ->
                    val node = edge?.node?.takeIf { it.isAdult != true } ?: return@mapNotNull null
                    val type = edge.relationType?.rawValue ?: "OTHER"
                    val card =
                        mediaCard(node.id, node.title?.userPreferred, node.coverImage?.large, node.type, node.siteUrl)
                    type to
                        RelatedMedia(
                            media = card,
                            relation = relationLabel(type),
                            format = formatLabel(node.format?.rawValue),
                            status = releaseStatusLabel(node.status?.rawValue)
                        )
                }
            ),
            recommendations =
            media.recommendations?.nodes.orEmpty()
                .mapNotNull { it?.mediaRecommendation?.takeIf { rec -> rec.isAdult != true } }
                .map { mediaCard(it.id, it.title?.userPreferred, it.coverImage?.large, it.type, it.siteUrl) },
            characters =
            media.characters?.edges.orEmpty().mapNotNull { edge ->
                val node = edge?.node ?: return@mapNotNull null
                CastMember(
                    character = person(node.id, node.name?.userPreferred, node.image?.large, node.siteUrl, "character"),
                    role = characterRoleLabel(edge.role?.rawValue),
                    japanese =
                    edge.japanese?.firstOrNull()?.let {
                        person(it.id, it.name?.userPreferred, it.image?.large, it.siteUrl, "staff")
                    },
                    english =
                    edge.english?.firstOrNull()?.let {
                        person(it.id, it.name?.userPreferred, it.image?.large, it.siteUrl, "staff")
                    }
                )
            },
            staff =
            mergeStaffRoles(
                media.staff?.edges.orEmpty().mapNotNull { edge ->
                    val node = edge?.node ?: return@mapNotNull null
                    StaffMember(
                        person(node.id, node.name?.userPreferred, node.image?.large, node.siteUrl, "staff"),
                        edge.role.orEmpty()
                    )
                }
            )
        )
    }

    /**
     * Every season of the show [mediaId] belongs to, oldest first (see walkSeasons). Each season is one
     * request, so this is loaded after the rest of the page. A season that fails to load is left out.
     */
    suspend fun getSeasons(mediaId: Int): List<SeasonLink> = walkSeasons(mediaId) { id ->
        val media =
            (
                try {
                    apollo.query(SeasonLinksQuery(id = id)).execute().data?.Media
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                ) ?: return@walkSeasons null
        SeasonLink(
            card = mediaCard(
                media.id,
                media.title?.userPreferred,
                media.coverImage?.large,
                MediaType.ANIME,
                media.siteUrl
            ),
            startDate = media.startDate?.let { startDateKey(it.year, it.month, it.day) },
            neighbours =
            seasonNeighbours(
                media.relations?.edges.orEmpty().mapNotNull { edge ->
                    val node = edge?.node ?: return@mapNotNull null
                    SeasonEdge(
                        edge.relationType?.rawValue,
                        node.id,
                        node.type == MediaType.ANIME,
                        node.format?.rawValue
                    )
                }
            )
        )
    }

    /** [kind] is the AniList page type ("character" or "staff") for when AniList sends no link. */
    private fun person(id: Int, name: String?, image: String?, siteUrl: String?, kind: String) = Person(
        id = id,
        name = name ?: "Unknown",
        imageUrl = image,
        siteUrl = siteUrl ?: "https://anilist.co/$kind/$id"
    )

    private fun mediaCard(id: Int, title: String?, cover: String?, type: MediaType?, siteUrl: String?): MediaCard {
        val isAnime = type == MediaType.ANIME
        return MediaCard(
            id = id,
            title = title ?: "Untitled",
            coverUrl = cover,
            isAnime = isAnime,
            siteUrl = siteUrl ?: "https://anilist.co/${if (isAnime) "anime" else "manga"}/$id"
        )
    }

    /** Puts a show on the user's Watching or Planning list on AniList, moving it from any other list. */
    suspend fun saveToList(mediaId: Int, list: MyList) {
        val status =
            when (list) {
                MyList.WATCHING -> MediaListStatus.CURRENT
                MyList.PLANNING -> MediaListStatus.PLANNING
            }
        apollo.mutation(SaveListEntryMutation(mediaId = mediaId, status = status)).execute().dataOrThrow()
    }

    /** Gets the id of every anime on any of the user's lists, including Completed, Paused and Dropped. */
    suspend fun getMyListIds(userId: Int): Set<Int> {
        val lists =
            apollo.query(MyListIdsQuery(userId = userId)).execute().dataOrThrow().MediaListCollection?.lists.orEmpty()
        return lists.flatMap { it?.entries.orEmpty() }.mapNotNull { it?.mediaId }.toSet()
    }

    /**
     * Finds the AniList ids of up to 50 anime by their MyAnimeList ids. Ids AniList doesn't know are left
     * out of the result.
     */
    suspend fun findByMalIds(malIds: List<Int>): Map<Int, Int> {
        require(malIds.size <= 50) { "Look up at most 50 ids at a time" }
        val found = mutableMapOf<Int, Int>()
        var page = 1
        do {
            val result = apollo.query(MalIdLookupQuery(malIds = malIds, page = page)).execute().dataOrThrow().Page
            result?.media.orEmpty().filterNotNull().forEach { media ->
                media.idMal?.let { malId -> found.putIfAbsent(malId, media.id) }
            }
            page++
        } while (result?.pageInfo?.hasNextPage == true && page <= 2)
        return found
    }

    /** Saves a show imported from another tracker to the user's AniList lists. */
    suspend fun saveImported(match: ImportMatch) {
        val entry = match.entry
        val mutation =
            ImportListEntryMutation(
                mediaId = match.mediaId,
                status = entry.status.toMediaListStatus(),
                progress = entry.progress,
                repeat = entry.rewatchCount,
                scoreRaw = Optional.presentIfNotNull(entry.score),
                notes = Optional.presentIfNotNull(entry.notes),
                startedAt = Optional.presentIfNotNull(entry.startedOn?.toFuzzyDate()),
                completedAt = Optional.presentIfNotNull(entry.finishedOn?.toFuzzyDate())
            )
        apollo.mutation(mutation).execute().dataOrThrow()
    }

    /**
     * Gets a season's anime, most popular first, without adult titles. Pages of 50 are fetched
     * until AniList has no more, up to [MAX_SEASON_PAGES].
     */
    suspend fun getSeason(season: Season): List<ChartShow> {
        val shows = mutableListOf<ChartShow>()
        var page = 1
        do {
            val query = SeasonChartQuery(season = season.name.toMediaSeason(), seasonYear = season.year, page = page)
            val result = apollo.query(query).execute().dataOrThrow().Page
            result?.media.orEmpty().filterNotNull().mapTo(shows) { media ->
                ChartShow(
                    show =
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
                    ),
                    format = formatLabel(media.format?.rawValue),
                    studio = media.studios?.nodes?.firstNotNullOfOrNull { it?.name },
                    genres = media.genres.orEmpty().filterNotNull()
                )
            }
            page++
        } while (result?.pageInfo?.hasNextPage == true && page <= MAX_SEASON_PAGES)
        // A show can move between pages while they load, since popularity changes; keep its first place.
        return shows.distinctBy { it.show.id }
    }

    private companion object {
        /** A safety cap on requests per check. 5 pages is 250 episodes, far more than an hour or two brings. */
        const val MAX_AIRED_PAGES = 5

        /** 6 pages is 300 shows. A busy season has about 150 to 250 without adult titles. */
        const val MAX_SEASON_PAGES = 6
    }
}

private fun SeasonName.toMediaSeason(): MediaSeason = when (this) {
    SeasonName.WINTER -> MediaSeason.WINTER
    SeasonName.SPRING -> MediaSeason.SPRING
    SeasonName.SUMMER -> MediaSeason.SUMMER
    SeasonName.FALL -> MediaSeason.FALL
}

private fun MediaSeason.toSeasonName(): SeasonName? = when (this) {
    MediaSeason.WINTER -> SeasonName.WINTER
    MediaSeason.SPRING -> SeasonName.SPRING
    MediaSeason.SUMMER -> SeasonName.SUMMER
    MediaSeason.FALL -> SeasonName.FALL
    else -> null
}

private fun MediaStatus?.toAiringStatus(): AiringStatus = when (this) {
    MediaStatus.RELEASING -> AiringStatus.AIRING
    MediaStatus.FINISHED -> AiringStatus.FINISHED
    MediaStatus.NOT_YET_RELEASED -> AiringStatus.NOT_YET_RELEASED
    MediaStatus.HIATUS -> AiringStatus.ON_HOLD
    MediaStatus.CANCELLED -> AiringStatus.CANCELLED
    else -> AiringStatus.UNKNOWN
}

private fun ImportStatus.toMediaListStatus(): MediaListStatus = when (this) {
    ImportStatus.WATCHING -> MediaListStatus.CURRENT
    ImportStatus.COMPLETED -> MediaListStatus.COMPLETED
    ImportStatus.ON_HOLD -> MediaListStatus.PAUSED
    ImportStatus.DROPPED -> MediaListStatus.DROPPED
    ImportStatus.PLANNING -> MediaListStatus.PLANNING
    ImportStatus.REWATCHING -> MediaListStatus.REPEATING
}

private fun ImportDate.toFuzzyDate() = FuzzyDateInput(
    year = Optional.presentIfNotNull(year),
    month = Optional.presentIfNotNull(month),
    day = Optional.presentIfNotNull(day)
)
