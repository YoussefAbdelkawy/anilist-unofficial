package io.github.youssefabdelkawy.anilistunofficial.ui.season

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import io.github.youssefabdelkawy.anilistunofficial.R
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartShow
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Season
import io.github.youssefabdelkawy.anilistunofficial.domain.SeasonName
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.modeLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.nextEpisodeLine
import io.github.youssefabdelkawy.anilistunofficial.ui.details.ShowDetailsScreen
import io.github.youssefabdelkawy.anilistunofficial.ui.rememberNowEpochSeconds
import io.github.youssefabdelkawy.anilistunofficial.ui.shows.AlertModeSheet
import io.github.youssefabdelkawy.anilistunofficial.ui.theme.EpisodeAlertsTheme

@Composable
fun SeasonScreen(modifier: Modifier = Modifier, viewModel: SeasonViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SeasonChart(
        state = state,
        onPrevious = viewModel::showPrevious,
        onNext = viewModel::showNext,
        onCurrent = viewModel::showCurrent,
        onRefresh = viewModel::refresh,
        onToggleFormat = viewModel::toggleFormat,
        onGenre = viewModel::setGenre,
        onClearFilters = viewModel::clearFilters,
        onAdd = viewModel::addToList,
        onOpenAlerts = viewModel::openAlertSheet,
        onCloseAlerts = viewModel::closeAlertSheet,
        onAlertChange = viewModel::setAlert,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeasonChart(
    state: SeasonUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCurrent: () -> Unit,
    onRefresh: () -> Unit,
    onToggleFormat: (String) -> Unit,
    onGenre: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onAdd: (ChartShow, MyList) -> Unit,
    onOpenAlerts: (mediaId: Int) -> Unit,
    onCloseAlerts: () -> Unit,
    onAlertChange: (mediaId: Int, setting: AlertSetting) -> Unit,
    modifier: Modifier = Modifier,
    nowEpochSeconds: Long = rememberNowEpochSeconds()
) {
    // The show pages open on top of the chart, newest last: a related show opened from a page goes on
    // top, and back returns to the page before it. The grid's scroll position is kept here so going
    // back to the chart returns to the same place.
    val openShows = rememberSaveable(saver = ShowStackSaver) { mutableStateListOf<Int>() }
    val gridState = rememberLazyGridState()
    openShows.lastOrNull()?.let { id ->
        ShowDetailsScreen(
            mediaId = id,
            onBack = { openShows.removeAt(openShows.lastIndex) },
            onOpenShow = { openShows.add(it) },
            modifier = modifier
        )
        return
    }
    Column(modifier.fillMaxSize()) {
        SeasonSwitcher(state, onPrevious, onNext, onCurrent)
        FilterRow(state, onToggleFormat, onGenre, onClearFilters)
        PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.errorMessage?.let { message ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (state.shows.isEmpty() && !state.isLoading && state.errorMessage == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            "AniList has no anime for ${state.season.label} yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.shows.isNotEmpty() && state.visibleShows.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Text(
                                "No shows in ${state.season.label} match these filters.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = onClearFilters, contentPadding = PaddingValues(horizontal = 0.dp)) {
                                Text("Clear filters")
                            }
                        }
                    }
                }
                items(state.visibleShows, key = { it.show.id }) { item ->
                    val id = item.show.id
                    ShowCard(item, nowEpochSeconds, onClick = { openShows.add(id) }) {
                        ListActions(
                            list = state.myLists[id],
                            isSaving = id in state.saving,
                            alertSetting = state.alertSettingOf(id),
                            totalEpisodes = item.show.totalEpisodes,
                            onAdd = { list -> onAdd(item, list) },
                            onOpenAlerts = { onOpenAlerts(id) }
                        )
                    }
                }
            }
        }
    }

    // Alerts are only for Watching shows: the hourly check doesn't look at Planning.
    state.alertSheetFor
        ?.takeIf { state.myLists[it] == MyList.WATCHING }
        ?.let { id ->
            val show = state.shows.firstOrNull { it.show.id == id }?.show
            AlertModeSheet(
                label = "Alerts for",
                title = show?.title ?: "",
                setting = state.alertSettingOf(id),
                onChange = { onAlertChange(id, it) },
                onDismiss = onCloseAlerts,
                totalEpisodes = show?.totalEpisodes,
                generalBehind = state.behindReminder
            )
        }
}

/** Keeps the stack of open show pages across rotation and process death. */
private val ShowStackSaver =
    listSaver<SnapshotStateList<Int>, Int>(save = { it.toList() }, restore = { it.toMutableStateList() })

/** Arrows to step through seasons, and a way back to the season airing now. */
@Composable
private fun SeasonSwitcher(state: SeasonUiState, onPrevious: () -> Unit, onNext: () -> Unit, onCurrent: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        IconButton(onClick = onPrevious) {
            Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = "Previous season")
        }
        Text(
            state.season.label,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onNext) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = "Next season")
        }
    }
    if (state.season != state.currentSeason) {
        TextButton(onClick = onCurrent, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text("Back to ${state.currentSeason.label}")
        }
    }
}

/** A genre picker, a chip for each format, and a way to clear both. Scrolls sideways when it doesn't fit. */
@Composable
private fun FilterRow(
    state: SeasonUiState,
    onToggleFormat: (String) -> Unit,
    onGenre: (String?) -> Unit,
    onClearFilters: () -> Unit
) {
    if (state.shows.isEmpty() && !state.filter.isActive) return
    var genreMenuOpen by remember { mutableStateOf(false) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "genre") {
            Box {
                FilterChip(
                    selected = state.filter.genre != null,
                    onClick = { genreMenuOpen = true },
                    label = { Text(state.filter.genre ?: "Genre") },
                    trailingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_arrow_drop_down),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                )
                DropdownMenu(expanded = genreMenuOpen, onDismissRequest = { genreMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("All genres") },
                        onClick = {
                            onGenre(null)
                            genreMenuOpen = false
                        }
                    )
                    state.genres.forEach { genre ->
                        DropdownMenuItem(
                            text = { Text(genre) },
                            onClick = {
                                onGenre(genre)
                                genreMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
        items(state.formats, key = { "format-$it" }) { format ->
            FilterChip(
                selected = format in state.filter.formats,
                onClick = { onToggleFormat(format) },
                label = { Text(format) }
            )
        }
        if (state.filter.isActive) {
            item(key = "clear") { TextButton(onClick = onClearFilters) { Text("Clear") } }
        }
    }
}

/**
 * The bottom of a card. A show on no list gets an Add button with a menu; a Planning show can move
 * to Watching; a Watching show shows its alert mode, which opens the alert sheet.
 */
@Composable
private fun ListActions(
    list: MyList?,
    isSaving: Boolean,
    alertSetting: AlertSetting,
    totalEpisodes: Int?,
    onAdd: (MyList) -> Unit,
    onOpenAlerts: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val small = PaddingValues(horizontal = 0.dp)
    when {
        isSaving ->
            Text(
                "Saving to AniList…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        list == MyList.WATCHING ->
            Column {
                ListLabel("On Watching")
                TextButton(onClick = onOpenAlerts, contentPadding = small) {
                    Text(
                        "Alerts: ${modeLabel(alertSetting, totalEpisodes)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        list == MyList.PLANNING ->
            Column {
                ListLabel("On Planning")
                TextButton(onClick = { onAdd(MyList.WATCHING) }, contentPadding = small) { Text("Start watching") }
            }
        else ->
            Box {
                TextButton(onClick = { menuOpen = true }, contentPadding = small) { Text("+ Add to list") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Watching") },
                        onClick = {
                            menuOpen = false
                            onAdd(MyList.WATCHING)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Planning") },
                        onClick = {
                            menuOpen = false
                            onAdd(MyList.PLANNING)
                        }
                    )
                }
            }
    }
}

@Composable
private fun ListLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
}

/**
 * One show on the chart: cover, title, studio, countdown, format and genres, then [actions].
 * Tapping the card opens the show's page.
 */
@Composable
private fun ShowCard(item: ChartShow, nowEpochSeconds: Long, onClick: () -> Unit, actions: @Composable () -> Unit) {
    val show = item.show
    Card(onClick = onClick) {
        AsyncImage(
            model = show.coverUrl,
            contentDescription = "Cover of ${show.title}",
            contentScale = ContentScale.Crop,
            modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.7f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Column(Modifier.padding(8.dp)) {
            Text(
                show.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            item.studio?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(nextEpisodeLine(show, nowEpochSeconds), style = MaterialTheme.typography.bodySmall)
            detailsLine(item)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.genres.isNotEmpty()) {
                Text(
                    item.genres.take(3).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            actions()
        }
    }
}

/** "TV · 12 episodes", or whichever half AniList knows. */
private fun detailsLine(item: ChartShow): String? {
    val episodes = item.show.totalEpisodes?.let { if (it == 1) "1 episode" else "$it episodes" }
    return listOfNotNull(item.format, episodes).joinToString(" · ").ifEmpty { null }
}

@Preview(showBackground = true)
@Composable
private fun SeasonChartPreview() {
    val now = 1_800_000_000L
    val fall = Season(SeasonName.FALL, 2026)
    EpisodeAlertsTheme {
        SeasonChart(
            state =
            SeasonUiState(
                season = fall,
                currentSeason = fall,
                shows =
                listOf(
                    ChartShow(
                        Show(1, "Airing show", null, 12, AiringStatus.AIRING, NextEpisode(7, now + 2 * 86_400)),
                        format = "TV",
                        studio = "Studio A",
                        genres = listOf("Action", "Fantasy", "Drama", "Comedy")
                    ),
                    ChartShow(
                        Show(2, "A movie with a long title that wraps", null, 1, AiringStatus.FINISHED, null),
                        format = "Movie",
                        studio = null,
                        genres = listOf("Romance")
                    )
                ),
                myLists = mapOf(1 to MyList.WATCHING)
            ),
            onPrevious = {},
            onNext = {},
            onCurrent = {},
            onRefresh = {},
            onToggleFormat = {},
            onGenre = {},
            onClearFilters = {},
            onAdd = { _, _ -> },
            onOpenAlerts = {},
            onCloseAlerts = {},
            onAlertChange = { _, _ -> },
            nowEpochSeconds = now
        )
    }
}
