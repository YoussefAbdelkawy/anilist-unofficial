package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.BehindSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.NotifyMode
import io.github.youssefabdelkawy.anilistunofficial.domain.ShowBehind
import io.github.youssefabdelkawy.anilistunofficial.domain.behindLabel
import io.github.youssefabdelkawy.anilistunofficial.domain.episodeCountRange
import io.github.youssefabdelkawy.anilistunofficial.domain.everyNFor

/**
 * The bottom sheet for picking how to be told about new episodes: of one show, or the default for
 * new shows ([label] and [title] say which). Every change is passed to [onChange] straight away, so
 * there's no Save button.
 *
 * For one show, [totalEpisodes] caps the numbers that can be picked, and [generalBehind] adds the
 * show's own "you're behind" reminder. The default sheet passes null for both.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertModeSheet(
    label: String,
    title: String,
    setting: AlertSetting,
    onChange: (AlertSetting) -> Unit,
    onDismiss: () -> Unit,
    totalEpisodes: Int? = null,
    generalBehind: BehindSetting? = null
) {
    val range = episodeCountRange(totalEpisodes)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val everyN = setting.everyNFor(totalEpisodes)
            Column(Modifier.selectableGroup().padding(top = 8.dp)) {
                NotifyMode.entries.forEach { mode ->
                    OptionRow(
                        title = modeTitle(mode),
                        description = modeDescription(mode, everyN),
                        selected = setting.mode == mode,
                        onSelect = { onChange(setting.copy(mode = mode)) }
                    )
                    if (mode == NotifyMode.EVERY_N && setting.mode == NotifyMode.EVERY_N) {
                        EpisodeCountField(
                            value = everyN,
                            range = range,
                            totalEpisodes = totalEpisodes,
                            onChange = { onChange(setting.copy(everyN = it)) },
                            modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)
                        )
                    }
                }
            }
            if (generalBehind != null && setting.mode != NotifyMode.OFF) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                ShowBehindOptions(
                    own = setting.behind,
                    general = generalBehind,
                    range = range,
                    totalEpisodes = totalEpisodes,
                    onChange = { onChange(setting.copy(behind = it)) }
                )
            }
        }
    }
}

/** The show's own "you're behind" reminder: follow the general setting, a number of its own, or off. */
@Composable
private fun ShowBehindOptions(
    own: ShowBehind,
    general: BehindSetting,
    range: IntRange,
    totalEpisodes: Int?,
    onChange: (ShowBehind) -> Unit
) {
    Text("Behind reminder", style = MaterialTheme.typography.titleMedium)
    Column(Modifier.selectableGroup()) {
        OptionRow(
            title = "Use the general setting",
            description = behindLabel(general),
            selected = own == ShowBehind.UseDefault,
            onSelect = { onChange(ShowBehind.UseDefault) }
        )
        OptionRow(
            title = "Custom for this show",
            description = "When I have this many aired episodes left to watch",
            selected = own is ShowBehind.At,
            onSelect = { if (own !is ShowBehind.At) onChange(ShowBehind.At(general.threshold.coerceIn(range))) }
        )
        if (own is ShowBehind.At) {
            EpisodeCountField(
                value = own.threshold.coerceIn(range),
                range = range,
                totalEpisodes = totalEpisodes,
                onChange = { onChange(ShowBehind.At(it)) },
                modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)
            )
        }
        OptionRow(
            title = "Off for this show",
            description = "Never remind me about this one",
            selected = own == ShowBehind.Off,
            onSelect = { onChange(ShowBehind.Off) }
        )
    }
}

@Composable
private fun OptionRow(title: String, description: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = 8.dp)
    ) {
        // The whole row is the radio button, so the button itself doesn't take clicks.
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(end = 16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * The bottom sheet for the "you're behind" reminder: on or off, and how many episodes behind.
 * Changes are passed to [onChange] straight away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BehindReminderSheet(setting: BehindSetting, onChange: (BehindSetting) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = setting.enabled,
                        onValueChange = { onChange(setting.copy(enabled = it)) },
                        role = Role.Switch
                    )
                    .padding(vertical = 8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Remind me when I'm behind", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Uses your progress on AniList. Shows with alerts off are left out.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // The whole row is the switch, so the switch itself doesn't take clicks.
                Switch(checked = setting.enabled, onCheckedChange = null, modifier = Modifier.padding(start = 16.dp))
            }
            if (setting.enabled) {
                Text(
                    "When I have this many aired episodes left to watch",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                )
                Text(
                    "Shows can also have their own number: tap a show's alerts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                EpisodeCountField(
                    value = setting.threshold,
                    range = episodeCountRange(null),
                    totalEpisodes = null,
                    onChange = { onChange(setting.copy(threshold = it)) }
                )
            }
        }
    }
}

/**
 * A number of episodes within [range]: "−" and "+" buttons, and a box to type any number. A typed
 * number is only passed to [onChange] once it is in range.
 */
@Composable
private fun EpisodeCountField(
    value: Int,
    range: IntRange,
    totalEpisodes: Int?,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // What's in the box. It starts over whenever the saved value changes.
    var text by remember(value) { mutableStateOf("$value") }
    val typed = text.toIntOrNull()
    Column(modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onChange(value - 1) },
                enabled = value > range.first,
                modifier = Modifier.semantics { contentDescription = "Fewer episodes" }
            ) { Text("−") }
            OutlinedTextField(
                value = text,
                onValueChange = { new ->
                    text = new.filter(Char::isDigit).take(MAX_DIGITS)
                    text.toIntOrNull()?.takeIf { it in range }?.let(onChange)
                },
                singleLine = true,
                isError = typed == null || typed !in range,
                textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier =
                Modifier
                    .width(80.dp)
                    .semantics { contentDescription = "Number of episodes" }
            )
            OutlinedButton(
                onClick = { onChange(value + 1) },
                enabled = value < range.last,
                modifier = Modifier.semantics { contentDescription = "More episodes" }
            ) { Text("+") }
        }
        Text(
            if (totalEpisodes != null) {
                "${range.first} to ${range.last}: this show has $totalEpisodes episodes"
            } else {
                "${range.first} to ${range.last}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

private const val MAX_DIGITS = 2

private fun modeTitle(mode: NotifyMode): String = when (mode) {
    NotifyMode.EVERY_EPISODE -> "Every episode"
    NotifyMode.EVERY_N -> "Every few episodes"
    NotifyMode.SEASON_END -> "When the season ends"
    NotifyMode.OFF -> "Off"
}

private fun modeDescription(mode: NotifyMode, everyN: Int): String = when (mode) {
    NotifyMode.EVERY_EPISODE -> "As soon as each new episode airs"
    NotifyMode.EVERY_N -> "Once $everyN new episodes are ready to binge"
    NotifyMode.SEASON_END -> "Once, when the final episode airs"
    NotifyMode.OFF -> "No alerts. The show stays on your list"
}
