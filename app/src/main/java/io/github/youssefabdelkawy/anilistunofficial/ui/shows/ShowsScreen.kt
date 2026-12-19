package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import io.github.youssefabdelkawy.anilistunofficial.domain.AiringStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.BehindSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.ListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.NotifyMode
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer
import io.github.youssefabdelkawy.anilistunofficial.domain.behindLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.countdownHeadline
import io.github.youssefabdelkawy.anilistunofficial.domain.modeLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.nextEpisodeLine
import io.github.youssefabdelkawy.anilistunofficial.domain.progressLine
import io.github.youssefabdelkawy.anilistunofficial.ui.FlipClockSize
import io.github.youssefabdelkawy.anilistunofficial.ui.FlipCountdown
import io.github.youssefabdelkawy.anilistunofficial.ui.migration.ImportScreen
import io.github.youssefabdelkawy.anilistunofficial.ui.rememberNowEpochSeconds
import io.github.youssefabdelkawy.anilistunofficial.ui.theme.EpisodeAlertsTheme

@Composable
fun ShowsScreen(modifier: Modifier = Modifier, viewModel: ShowsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var importing by rememberSaveable { mutableStateOf(false) }
    if (importing) {
        ImportScreen(onBack = { importing = false }, modifier = modifier)
        return
    }
    ShowsList(
        state = state,
        onRefresh = viewModel::refresh,
        onLogOut = viewModel::logOut,
        onAlertChange = viewModel::setAlert,
        onDefaultAlertChange = viewModel::setDefaultAlert,
        onBehindReminderChange = viewModel::setBehindReminder,
        onImport = { importing = true },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShowsList(
    state: ShowsUiState,
    onRefresh: () -> Unit,
    onLogOut: () -> Unit,
    onAlertChange: (mediaId: Int, setting: AlertSetting) -> Unit,
    onDefaultAlertChange: (AlertSetting) -> Unit,
    onBehindReminderChange: (BehindSetting) -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
    nowEpochSeconds: Long = rememberNowEpochSeconds()
) {
    // The show whose alert sheet is open, if any. Kept by id so a refresh doesn't close the sheet.
    var editingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingDefault by rememberSaveable { mutableStateOf(false) }
    var editingBehind by rememberSaveable { mutableStateOf(false) }
    val settingOf = { mediaId: Int -> state.alertSettings[mediaId] ?: state.defaultAlert }

    PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ViewerHeader(state.viewer, onLogOut) }
            item {
                TextButton(onClick = { editingDefault = true }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text("Alerts for new shows: ${modeLabel(state.defaultAlert)}")
                }
            }
            item {
                TextButton(onClick = { editingBehind = true }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text("Behind reminders for all shows: ${behindLabel(state.behindReminder)}")
                }
            }
            item {
                TextButton(onClick = onImport, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text("Import from MyAnimeList or another tracker")
                }
            }
            state.errorMessage?.let { message ->
                item {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            section("Watching", state.watching, nowEpochSeconds, settingOf, onEditAlert = { editingId = it })
            if (state.watching.isEmpty() && !state.isRefreshing && state.errorMessage == null) {
                item {
                    Text(
                        "Nothing on your Watching list yet. Add shows on AniList, then pull down to refresh.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.planning.isNotEmpty()) section("Planning", state.planning, nowEpochSeconds)
        }
    }

    // Alerts are only for Watching shows: the hourly check doesn't look at Planning.
    state.watching.firstOrNull { it.show.id == editingId }?.let { entry ->
        AlertModeSheet(
            label = "Alerts for",
            title = entry.show.title,
            setting = settingOf(entry.show.id),
            onChange = { onAlertChange(entry.show.id, it) },
            onDismiss = { editingId = null },
            totalEpisodes = entry.show.totalEpisodes,
            generalBehind = state.behindReminder
        )
    }

    if (editingDefault) {
        AlertModeSheet(
            label = "Default alerts",
            title = "New shows on your Watching list",
            setting = state.defaultAlert,
            onChange = onDefaultAlertChange,
            onDismiss = { editingDefault = false }
        )
    }

    if (editingBehind) {
        BehindReminderSheet(
            setting = state.behindReminder,
            onChange = onBehindReminderChange,
            onDismiss = { editingBehind = false }
        )
    }
}

/** A list with a heading. Rows get an alert button only when [settingOf] and [onEditAlert] are given. */
private fun LazyListScope.section(
    title: String,
    entries: List<ListEntry>,
    nowEpochSeconds: Long,
    settingOf: ((Int) -> AlertSetting)? = null,
    onEditAlert: ((Int) -> Unit)? = null
) {
    item(key = "header-$title") {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
    }
    items(entries, key = { "${it.list}-${it.show.id}" }) { entry ->
        val alert =
            if (settingOf != null && onEditAlert != null) {
                settingOf(entry.show.id) to { onEditAlert(entry.show.id) }
            } else {
                null
            }
        EntryRow(entry, nowEpochSeconds, alert)
    }
}

/** Who is logged in, with a button to log out. */
@Composable
private fun ViewerHeader(viewer: Viewer?, onLogOut: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = viewer?.avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            viewer?.name ?: "",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onLogOut) { Text("Log out") }
    }
}

/** One show. [alert] is the show's alert setting and what tapping it does, for Watching shows. */
@Composable
private fun EntryRow(entry: ListEntry, nowEpochSeconds: Long, alert: Pair<AlertSetting, () -> Unit>?) {
    val show = entry.show
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = show.coverUrl,
            contentDescription = "Cover of ${show.title}",
            contentScale = ContentScale.Crop,
            modifier =
            Modifier
                .width(56.dp)
                .height(80.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                show.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val next = show.nextEpisode
            val headline = countdownHeadline(show, nowEpochSeconds)
            if (headline != null && next != null) {
                Text(headline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                FlipCountdown(
                    next.airingAtEpochSeconds,
                    size = FlipClockSize.SMALL,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
            } else {
                Text(
                    nextEpisodeLine(show, nowEpochSeconds),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            progressLine(entry)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            alert?.let { (setting, onClick) ->
                TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text(
                        "Alerts: ${modeLabel(setting, show.totalEpisodes)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ShowsListPreview() {
    val now = 1_800_000_000L
    EpisodeAlertsTheme {
        ShowsList(
            state =
            ShowsUiState(
                viewer = Viewer(id = 1, name = "Viewer", avatarUrl = null),
                watching =
                listOf(
                    ListEntry(
                        Show(1, "Airing show", null, 12, AiringStatus.AIRING, NextEpisode(7, now + 2 * 86_400)),
                        MyList.WATCHING,
                        progress = 5
                    ),
                    ListEntry(Show(2, "Finished show", null, 24, AiringStatus.FINISHED, null), MyList.WATCHING, 20)
                ),
                alertSettings = mapOf(1 to AlertSetting(NotifyMode.EVERY_N, everyN = 3)),
                planning =
                listOf(
                    ListEntry(
                        Show(3, "Upcoming show", null, null, AiringStatus.NOT_YET_RELEASED, null),
                        MyList.PLANNING,
                        progress = 0
                    )
                )
            ),
            onRefresh = {},
            onLogOut = {},
            onAlertChange = { _, _ -> },
            onDefaultAlertChange = {},
            onBehindReminderChange = {},
            onImport = {},
            nowEpochSeconds = now
        )
    }
}
