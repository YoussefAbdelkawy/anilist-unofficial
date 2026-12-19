package io.github.youssefabdelkawy.anilistunofficial.ui.migration

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.youssefabdelkawy.anilistunofficial.R
import io.github.youssefabdelkawy.anilistunofficial.data.migration.ImportState
import io.github.youssefabdelkawy.anilistunofficial.data.migration.ImportStep
import io.github.youssefabdelkawy.anilistunofficial.data.migration.OnlineTracker
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportMatch
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportPlan
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.importTimeLabel
import io.github.youssefabdelkawy.anilistunofficial.ui.theme.EpisodeAlertsTheme

private const val MAL_EXPORT_URL = "https://myanimelist.net/panel.php?go=export"

/** How many titles to list under "couldn't be found" before saying "and N more". */
private const val MAX_TITLES_LISTED = 30

/**
 * Imports a list from MyAnimeList or Kitsu (by username), or from any tracker that exports
 * MyAnimeList's file format, into the user's AniList lists. Back (the arrow or the system gesture) calls [onBack]; an import keeps going.
 */
@Composable
fun ImportScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: ImportViewModel = hiltViewModel()) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let(viewModel::open)
    }
    ImportContent(
        state = state,
        canReadMyAnimeList = viewModel.canReadMyAnimeList,
        onBack = onBack,
        onReadOnline = viewModel::openOnline,
        // MyAnimeList's .xml.gz has no reliable type on Android, so any file can be picked.
        onPickFile = { pickFile.launch(arrayOf("*/*")) },
        onStart = viewModel::start,
        onCancel = viewModel::cancel,
        onRetry = viewModel::retry,
        onDone = {
            viewModel.reset()
            onBack()
        },
        onStartOver = viewModel::reset,
        modifier = modifier
    )
}

@Composable
private fun ImportContent(
    state: ImportUiState,
    canReadMyAnimeList: Boolean,
    onBack: () -> Unit,
    onReadOnline: (OnlineTracker, String) -> Unit,
    onPickFile: () -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDone: () -> Unit,
    onStartOver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = state.progress
    if (progress.step == ImportStep.IMPORTING) KeepScreenOn()
    Column(modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back to my shows")
            }
            Text("Import your list", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (progress.step) {
                ImportStep.PICK_FILE -> ChooseSource(state.errorMessage, canReadMyAnimeList, onReadOnline, onPickFile)
                ImportStep.READING -> Reading()
                ImportStep.READY -> progress.plan?.let { Ready(it, onStart, onStartOver) }
                ImportStep.IMPORTING -> Importing(progress, onCancel)
                ImportStep.DONE -> Done(progress, state.errorMessage, onRetry, onDone)
            }
        }
    }
}

@Composable
private fun ChooseSource(
    errorMessage: String?,
    canReadMyAnimeList: Boolean,
    onReadOnline: (OnlineTracker, String) -> Unit,
    onPickFile: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    Text(
        "Moving from MyAnimeList, Kitsu or another tracker? Bring your whole anime list over to AniList " +
            "in one go. Nothing is changed until you've seen what will be added, and shows already on your " +
            "AniList lists are left as they are.",
        style = MaterialTheme.typography.bodyLarge
    )
    errorMessage?.let { ErrorText(it) }

    val trackers = if (canReadMyAnimeList) OnlineTracker.entries else listOf(OnlineTracker.KITSU)
    trackers.forEach { tracker ->
        HorizontalDivider()
        UsernameImport(tracker, onReadOnline)
    }

    HorizontalDivider()
    Text("From an export file", style = MaterialTheme.typography.titleMedium)
    Text(
        "On MyAnimeList, open the export page and export your anime list. You get a file ending in " +
            ".xml.gz. Any other tracker that can export a \"MyAnimeList XML\" file works too.",
        style = MaterialTheme.typography.bodyMedium
    )
    OutlinedButton(onClick = { uriHandler.openUri(MAL_EXPORT_URL) }) { Text("Open MyAnimeList's export page") }
    Button(onClick = onPickFile) { Text("Pick the file") }
}

/** A username box for a tracker whose public lists can be read online. */
@Composable
private fun UsernameImport(tracker: OnlineTracker, onReadOnline: (OnlineTracker, String) -> Unit) {
    var username by rememberSaveable(tracker) { mutableStateOf("") }
    val submit = { if (username.isNotBlank()) onReadOnline(tracker, username) }
    Text("From ${tracker.label}", style = MaterialTheme.typography.titleMedium)
    Text(
        "Type your ${tracker.label} username. Your list there has to be public.",
        style = MaterialTheme.typography.bodyMedium
    )
    OutlinedTextField(
        value = username,
        onValueChange = { username = it },
        label = { Text("${tracker.label} username") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { submit() }),
        modifier = Modifier.fillMaxWidth()
    )
    Button(onClick = submit, enabled = username.isNotBlank()) { Text("Import from ${tracker.label}") }
}

@Composable
private fun Reading() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator()
        Text("Reading your list and finding each show on AniList…", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Ready(plan: ImportPlan, onStart: () -> Unit, onStartOver: () -> Unit) {
    val count = plan.toAdd.size
    Text("Found ${shows(plan.total)} in the file.", style = MaterialTheme.typography.titleMedium)
    Text("${shows(count)} will be added to your AniList lists:", style = MaterialTheme.typography.bodyMedium)
    plan.toAdd.groupingBy { it.entry.status }.eachCount().forEach { (status, n) ->
        Text("• ${status.label}: $n", style = MaterialTheme.typography.bodyMedium)
    }
    if (plan.alreadyOnList.isNotEmpty()) {
        Text(
            "${shows(plan.alreadyOnList.size)} already on your AniList lists won't be changed.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
    if (plan.notFound.isNotEmpty()) NotFound(plan.notFound)
    if (count > 0) {
        Text(
            "This takes ${importTimeLabel(count)}, because AniList limits how fast apps can save. " +
                "Keep the app open until it's done.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = onStart) { Text("Add ${shows(count)}") }
    } else {
        Text("There's nothing new to add.", style = MaterialTheme.typography.bodyMedium)
    }
    TextButton(onClick = onStartOver) { Text("Pick another file") }
}

@Composable
private fun Importing(progress: ImportState, onCancel: () -> Unit) {
    val total = progress.plan?.toAdd?.size ?: 0
    val handled = progress.saved + progress.failed.size
    Text("Added ${progress.saved} of $total", style = MaterialTheme.typography.titleMedium)
    LinearProgressIndicator(
        progress = { if (total == 0) 0f else handled.toFloat() / total },
        modifier = Modifier.fillMaxWidth()
    )
    val note =
        if (progress.waitingForAniList) {
            "AniList asked the app to slow down. It carries on by itself in a moment."
        } else {
            "About ${importTimeLabel(total - handled)} left. Keep the app open until it's done."
        }
    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedButton(onClick = onCancel) { Text("Stop") }
}

@Composable
private fun Done(progress: ImportState, errorMessage: String?, onRetry: () -> Unit, onDone: () -> Unit) {
    Text(
        "Added ${shows(progress.saved)} to your AniList lists.",
        style = MaterialTheme.typography.titleMedium
    )
    if (progress.wasCancelled) {
        Text(
            "You stopped the import. Import the same list again later to add the rest.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
    errorMessage?.let {
        ErrorText("The import stopped early. $it")
        OutlinedButton(onClick = onRetry) { Text("Add the rest") }
    }
    if (progress.failed.isNotEmpty()) {
        Text(
            "AniList didn't accept ${shows(progress.failed.size)}. Add them on AniList by hand:",
            style = MaterialTheme.typography.bodyMedium
        )
        TitleList(progress.failed)
    }
    progress.plan?.notFound?.takeIf { it.isNotEmpty() }?.let { NotFound(it) }
    Button(onClick = onDone) { Text("Done") }
}

@Composable
private fun NotFound(entries: List<ImportEntry>) {
    Text(
        "${shows(entries.size)} couldn't be found on AniList, so they'll be skipped:",
        style = MaterialTheme.typography.bodyMedium
    )
    TitleList(entries)
}

@Composable
private fun TitleList(entries: List<ImportEntry>) {
    entries.take(MAX_TITLES_LISTED).forEach {
        Text(
            "• ${it.title}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (entries.size > MAX_TITLES_LISTED) {
        Text(
            "and ${entries.size - MAX_TITLES_LISTED} more",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

/** A big list takes minutes; keep the screen from sleeping meanwhile. */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

private fun shows(count: Int) = if (count == 1) "1 show" else "$count shows"

@Preview(showBackground = true)
@Composable
private fun ReadyPreview() {
    val entry = ImportEntry(1, "Some show", ImportStatus.COMPLETED, progress = 12)
    val plan =
        ImportPlan(
            toAdd = List(40) { ImportMatch(it, entry) },
            alreadyOnList = listOf(entry),
            notFound = listOf(entry.copy(title = "An old OVA"))
        )
    EpisodeAlertsTheme {
        ImportContent(
            state = ImportUiState(ImportState(step = ImportStep.READY, plan = plan)),
            canReadMyAnimeList = true,
            onBack = {},
            onReadOnline = { _, _ -> },
            onPickFile = {},
            onStart = {},
            onCancel = {},
            onRetry = {},
            onDone = {},
            onStartOver = {}
        )
    }
}
