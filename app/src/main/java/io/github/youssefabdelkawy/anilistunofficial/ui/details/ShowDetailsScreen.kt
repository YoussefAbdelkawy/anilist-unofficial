package io.github.youssefabdelkawy.anilistunofficial.ui.details

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import io.github.youssefabdelkawy.anilistunofficial.R
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.CastMember
import io.github.youssefabdelkawy.anilistunofficial.domain.Description
import io.github.youssefabdelkawy.anilistunofficial.domain.MediaCard
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Person
import io.github.youssefabdelkawy.anilistunofficial.domain.Season
import io.github.youssefabdelkawy.anilistunofficial.domain.SeasonLink
import io.github.youssefabdelkawy.anilistunofficial.domain.SeasonName
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.ShowDetails
import io.github.youssefabdelkawy.anilistunofficial.domain.Trailer
import io.github.youssefabdelkawy.anilistunofficial.domain.countdownHeadline
import io.github.youssefabdelkawy.anilistunofficial.domain.detailsSummary
import io.github.youssefabdelkawy.anilistunofficial.domain.formatAirTime
import io.github.youssefabdelkawy.anilistunofficial.domain.formatCountdown
import io.github.youssefabdelkawy.anilistunofficial.domain.nextEpisodeLine
import io.github.youssefabdelkawy.anilistunofficial.ui.FlipCountdown
import io.github.youssefabdelkawy.anilistunofficial.ui.rememberNowEpochSeconds
import io.github.youssefabdelkawy.anilistunofficial.ui.theme.EpisodeAlertsTheme
import java.time.ZoneId

/**
 * A show's page, opened from the season chart. Back (the arrow or the system gesture) calls [onBack].
 * Tapping a related or recommended anime calls [onOpenShow]; manga and novels open on AniList.
 */
@Composable
fun ShowDetailsScreen(
    mediaId: Int,
    onBack: () -> Unit,
    onOpenShow: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShowDetailsViewModel = hiltViewModel()
) {
    LaunchedEffect(mediaId) { viewModel.open(mediaId) }
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Until the new show starts loading, the state can still hold the last one opened.
    val shown = state.takeIf { it.mediaId == mediaId } ?: ShowDetailsUiState(mediaId, isLoading = true)
    ShowDetailsContent(shown, onBack = onBack, onRetry = viewModel::retry, onOpenShow = onOpenShow, modifier = modifier)
}

@Composable
private fun ShowDetailsContent(
    state: ShowDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenShow: (Int) -> Unit,
    modifier: Modifier = Modifier,
    nowEpochSeconds: Long = rememberNowEpochSeconds(),
    zone: ZoneId = ZoneId.systemDefault()
) {
    Column(modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
            }
            Text(
                state.details?.show?.title ?: "",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val details = state.details
        when {
            // Keyed by show, so opening a related show starts at the top of its page.
            details != null ->
                key(details.show.id) { DetailsList(details, state.seasons, nowEpochSeconds, zone, onOpenShow) }
            state.isLoading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else ->
                Column(Modifier.padding(16.dp)) {
                    Text(
                        state.errorMessage ?: "Couldn't load this show.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) { Text("Try again") }
                }
        }
    }
}

@Composable
private fun DetailsList(
    details: ShowDetails,
    seasons: List<SeasonLink>,
    nowEpochSeconds: Long,
    zone: ZoneId,
    onOpenShow: (Int) -> Unit
) {
    val show = details.show
    val uriHandler = LocalUriHandler.current
    val openCard = { card: MediaCard -> if (card.isAnime) onOpenShow(card.id) else uriHandler.openUri(card.siteUrl) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        details.bannerUrl?.let { banner ->
            item {
                AsyncImage(
                    model = banner,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                )
            }
        }
        item { Header(details, nowEpochSeconds) }
        val next = show.nextEpisode
        countdownHeadline(show, nowEpochSeconds)?.let { headline ->
            if (next != null) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(headline, style = MaterialTheme.typography.titleSmall)
                        FlipCountdown(next.airingAtEpochSeconds, Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = { uriHandler.openUri(details.siteUrl) },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text("Open on AniList")
            }
        }
        details.description?.let { description ->
            item { Heading("Synopsis") }
            item { Synopsis(description) }
        }
        // Only worth a row when the show has more than one season.
        if (seasons.size > 1) {
            item { Heading("Seasons") }
            item {
                val state = rememberLazyListState(seasons.indexOfFirst { it.card.id == show.id }.coerceAtLeast(0))
                LazyRow(
                    state = state,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(seasons, key = { _, season -> season.card.id }) { index, season ->
                        val isThis = season.card.id == show.id
                        CoverCard(
                            card = season.card,
                            label = "Season ${index + 1}",
                            footer = if (isThis) "You're here" else season.startDate?.let { "${it / 10_000}" },
                            onClick = { if (!isThis) onOpenShow(season.card.id) }
                        )
                    }
                }
            }
        }
        if (details.related.isNotEmpty()) {
            item { Heading("Franchise") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(details.related, key = { it.media.id }) { related ->
                        CoverCard(
                            card = related.media,
                            label = related.relation,
                            footer = listOfNotNull(related.format, related.status).joinToString(" · "),
                            onClick = { openCard(related.media) }
                        )
                    }
                }
            }
        }
        if (details.characters.isNotEmpty()) {
            item { Heading("Characters") }
            item {
                ExpandableList(details.characters, itemKey = { it.character.id }) { member ->
                    CastRow(member, onOpen = uriHandler::openUri)
                }
            }
        }
        if (details.staff.isNotEmpty()) {
            item { Heading("Staff") }
            item {
                ExpandableList(details.staff, itemKey = { it.person.id }) { member ->
                    PersonRow(member.person, member.role, onOpen = uriHandler::openUri)
                }
            }
        }
        if (details.upcoming.isNotEmpty()) {
            item { Heading("Airing schedule") }
            items(details.upcoming, key = { it.number }) { episode ->
                ScheduleRow(episode, nowEpochSeconds, zone)
            }
        } else if (show.status == AiringStatus.AIRING || show.status == AiringStatus.NOT_YET_RELEASED) {
            item { Heading("Airing schedule") }
            item {
                Text(
                    "AniList has no air dates for upcoming episodes yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
        details.trailer?.let { trailer ->
            item { Heading("Trailer") }
            item { TrailerCard(trailer, onClick = { uriHandler.openUri(trailer.watchUrl) }) }
        }
        if (details.recommendations.isNotEmpty()) {
            item { Heading("Recommendations") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(details.recommendations, key = { it.id }) { card ->
                        CoverCard(card = card, onClick = { openCard(card) })
                    }
                }
            }
        }
    }
}

/**
 * The first few of [all], with a button to show the rest. Used for characters and staff, which can
 * run to 25 each.
 */
@Composable
private fun <T> ExpandableList(all: List<T>, itemKey: (T) -> Any, row: @Composable (T) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded) all else all.take(COLLAPSED_PEOPLE)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.forEach { item -> key(itemKey(item)) { row(item) } }
        if (all.size > COLLAPSED_PEOPLE) {
            TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) {
                Text(if (expanded) "Show fewer" else "Show all ${all.size}")
            }
        }
    }
}

private const val COLLAPSED_PEOPLE = 6

/**
 * A character on the left and their voice actors on the right: Japanese, then English below it when
 * the show has an English dub. Tapping a name opens that page on AniList.
 */
@Composable
private fun CastRow(member: CastMember, onOpen: (String) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(10.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Row(Modifier.weight(1f).clickable { onOpen(member.character.siteUrl) }) {
                PersonPicture(member.character.imageUrl, member.character.name)
                Column(Modifier.padding(10.dp)) {
                    Text(member.character.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                    if (member.role.isNotEmpty()) SmallLine(member.role)
                }
            }
            Column(Modifier.weight(1f)) {
                listOfNotNull(
                    member.japanese?.to("Japanese"),
                    member.english?.to("English")
                ).forEach { (actor, language) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onOpen(actor.siteUrl) }
                    ) {
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp), horizontalAlignment = Alignment.End) {
                            Text(
                                actor.name,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.End,
                                maxLines = 2
                            )
                            SmallLine(language)
                        }
                        PersonPicture(actor.imageUrl, actor.name)
                    }
                }
            }
        }
    }
}

/** A staff member's picture, name and what they did. Tapping opens their AniList page. */
@Composable
private fun PersonRow(person: Person, role: String, onOpen: (String) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(10.dp)) {
        Row(Modifier.fillMaxWidth().clickable { onOpen(person.siteUrl) }) {
            PersonPicture(person.imageUrl, person.name)
            Column(Modifier.padding(10.dp)) {
                Text(person.name, style = MaterialTheme.typography.bodyMedium)
                if (role.isNotEmpty()) SmallLine(role)
            }
        }
    }
}

@Composable
private fun PersonPicture(url: String?, name: String) {
    AsyncImage(
        model = url,
        contentDescription = "Picture of $name",
        contentScale = ContentScale.Crop,
        modifier =
        Modifier
            .width(56.dp)
            .height(80.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

/** The synopsis on a card, cut to a few lines until "Read more" is tapped, with its source below. */
@Composable
private fun Synopsis(description: Description) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var cutOff by remember { mutableStateOf(false) }
    val text = remember(description.html) { AnnotatedString.fromHtml(description.html) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_LINES,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) cutOff = it.hasVisualOverflow }
            )
            if (cutOff || expanded) {
                TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) {
                    Text(if (expanded) "Show less" else "Read more")
                }
            }
            description.source?.let {
                Text(
                    "Source: $it",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

private const val COLLAPSED_LINES = 6

/** A cover with its title, for a related or recommended show. [label] says how it relates, if it does. */
@Composable
private fun CoverCard(card: MediaCard, onClick: () -> Unit, label: String? = null, footer: String? = null) {
    Column(Modifier.width(112.dp).clickable(onClick = onClick)) {
        AsyncImage(
            model = card.coverUrl,
            contentDescription = "Cover of ${card.title}",
            contentScale = ContentScale.Crop,
            modifier =
            Modifier
                .width(112.dp)
                .height(160.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        label?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Text(
            card.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = if (label == null) 6.dp else 0.dp)
        )
        footer?.takeIf { it.isNotEmpty() }?.let { SmallLine(it) }
    }
}

/** The trailer's picture with a play button. Tapping it opens the video in YouTube or the browser. */
@Composable
private fun TrailerCard(trailer: Trailer, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = trailer.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier =
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        ) {
            Icon(
                painterResource(R.drawable.ic_play),
                contentDescription = "Play trailer",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

/** Cover beside the title, studio, format, season, score, airing status and genres. */
@Composable
private fun Header(details: ShowDetails, nowEpochSeconds: Long) {
    val show = details.show
    Row(Modifier.padding(horizontal = 16.dp)) {
        AsyncImage(
            model = show.coverUrl,
            contentDescription = "Cover of ${show.title}",
            contentScale = ContentScale.Crop,
            modifier =
            Modifier
                .width(100.dp)
                .height(142.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(show.title, style = MaterialTheme.typography.titleMedium)
            details.otherTitle?.let { SmallLine(it) }
            details.studio?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            detailsSummary(details.format, show.totalEpisodes, details.minutesPerEpisode)?.let { SmallLine(it) }
            details.season?.let { SmallLine(it.label) }
            details.averageScore?.let { SmallLine("Average score $it%") }
            // A coming episode gets the flip clock below; otherwise say where the show is at.
            if (countdownHeadline(show, nowEpochSeconds) == null) {
                Text(nextEpisodeLine(show, nowEpochSeconds), style = MaterialTheme.typography.bodyMedium)
            }
            if (details.genres.isNotEmpty()) SmallLine(details.genres.joinToString(" · "))
        }
    }
}

@Composable
private fun SmallLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
    )
}

/** "Episode 8 · Sun 27 Dec, 17:30" with the time left on the right. */
@Composable
private fun ScheduleRow(episode: NextEpisode, nowEpochSeconds: Long, zone: ZoneId) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Episode ${episode.number} · ${formatAirTime(episode.airingAtEpochSeconds, zone)}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            formatCountdown(episode.airingAtEpochSeconds - nowEpochSeconds),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ShowDetailsPreview() {
    val now = 1_800_000_000L
    EpisodeAlertsTheme {
        ShowDetailsContent(
            state =
            ShowDetailsUiState(
                mediaId = 1,
                details =
                ShowDetails(
                    show = Show(1, "Airing show", null, 12, AiringStatus.AIRING, NextEpisode(7, now + 86_400)),
                    otherTitle = "Native title",
                    bannerUrl = null,
                    description = Description("A <i>quiet</i> town.<br><br>Something happens.", source = "AniList"),
                    format = "TV",
                    minutesPerEpisode = 24,
                    season = Season(SeasonName.FALL, 2026),
                    studio = "Studio A",
                    genres = listOf("Action", "Drama"),
                    averageScore = 82,
                    siteUrl = "https://anilist.co/anime/1",
                    upcoming = listOf(NextEpisode(7, now + 86_400), NextEpisode(8, now + 8 * 86_400))
                )
            ),
            onBack = {},
            onRetry = {},
            onOpenShow = {},
            nowEpochSeconds = now,
            zone = ZoneId.of("UTC")
        )
    }
}
