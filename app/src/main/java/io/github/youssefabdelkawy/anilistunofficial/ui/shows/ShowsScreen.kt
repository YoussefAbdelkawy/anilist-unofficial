package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
import io.github.youssefabdelkawy.anilistunofficial.domain.NextEpisode
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer
import io.github.youssefabdelkawy.anilistunofficial.domain.nextEpisodeLine
import io.github.youssefabdelkawy.anilistunofficial.ui.theme.EpisodeAlertsTheme
import kotlinx.coroutines.delay

@Composable
fun ShowsScreen(modifier: Modifier = Modifier, viewModel: ShowsViewModel = hiltViewModel()) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    val viewer by viewModel.viewer.collectAsStateWithLifecycle()
    ShowsList(
        viewer = viewer,
        rows = rows,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onLogOut = viewModel::logOut,
        modifier = modifier
    )
}

@Composable
private fun ShowsList(
    viewer: Viewer?,
    rows: List<ShowRow>,
    onRefresh: () -> Unit,
    onRetry: (Int) -> Unit,
    onLogOut: () -> Unit,
    modifier: Modifier = Modifier,
    nowEpochSeconds: Long = rememberNowEpochSeconds()
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ViewerHeader(viewer, onLogOut) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Next episodes",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRefresh) { Text("Refresh") }
            }
        }
        items(rows, key = { it.showId }) { row ->
            when (row) {
                is ShowRow.Loading -> LoadingRow()
                is ShowRow.Loaded -> ShowRowItem(row.show, nowEpochSeconds)
                is ShowRow.Failed -> FailedRow(row.message, onRetry = { onRetry(row.showId) })
            }
        }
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

/** The current time in seconds, updated at the start of every minute while the screen is shown. */
@Composable
private fun rememberNowEpochSeconds(): Long {
    val now by produceState(initialValue = System.currentTimeMillis() / 1000) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            value = System.currentTimeMillis() / 1000
        }
    }
    return now
}

private val CoverModifier = Modifier.width(56.dp).height(80.dp)

@Composable
private fun ShowRowItem(show: Show, nowEpochSeconds: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = show.coverUrl,
            contentDescription = "Cover of ${show.title}",
            contentScale = ContentScale.Crop,
            modifier =
            CoverModifier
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
            Text(
                nextEpisodeLine(show, nowEpochSeconds),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            show.totalEpisodes?.let {
                Text(
                    "$it episodes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LoadingRow() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            CoverModifier.clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
        Spacer(Modifier.width(12.dp))
        Text("Loading…", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FailedRow(message: String, onRetry: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        TextButton(onClick = onRetry) { Text("Retry") }
    }
}

@Preview(showBackground = true)
@Composable
private fun ShowsListPreview() {
    val now = 1_800_000_000L
    EpisodeAlertsTheme {
        ShowsList(
            viewer = Viewer(id = 1, name = "Viewer", avatarUrl = null),
            rows =
            listOf(
                ShowRow.Loaded(
                    Show(
                        id = 1,
                        title = "Airing show",
                        coverUrl = null,
                        totalEpisodes = 12,
                        status = AiringStatus.AIRING,
                        nextEpisode = NextEpisode(7, now + 2 * 86_400 + 4 * 3_600)
                    )
                ),
                ShowRow.Loaded(Show(2, "Finished show", null, 24, AiringStatus.FINISHED, null)),
                ShowRow.Loading(3),
                ShowRow.Failed(4, "No connection. Check your internet and try again.")
            ),
            onRefresh = {},
            onRetry = {},
            onLogOut = {},
            nowEpochSeconds = now
        )
    }
}
