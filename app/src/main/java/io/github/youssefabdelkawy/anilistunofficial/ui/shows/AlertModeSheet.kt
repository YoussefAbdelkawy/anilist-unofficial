package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.BEHIND_THRESHOLD_RANGE
import io.github.youssefabdelkawy.anilistunofficial.domain.BehindSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.EVERY_N_RANGE
import io.github.youssefabdelkawy.anilistunofficial.domain.NotifyMode

/**
 * The bottom sheet for picking how to be told about new episodes: of one show, or the default for
 * new shows ([label] and [title] say which). Every change is passed
 * to [onChange] straight away, so there's no Save button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertModeSheet(
    label: String,
    title: String,
    setting: AlertSetting,
    onChange: (AlertSetting) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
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
            Column(Modifier.selectableGroup().padding(top = 8.dp)) {
                NotifyMode.entries.forEach { mode ->
                    ModeRow(
                        mode = mode,
                        everyN = setting.everyN,
                        selected = setting.mode == mode,
                        onSelect = { onChange(setting.copy(mode = mode)) }
                    )
                    if (mode == NotifyMode.EVERY_N && setting.mode == NotifyMode.EVERY_N) {
                        NumberStepper(
                            value = setting.everyN,
                            range = EVERY_N_RANGE,
                            onChange = { onChange(setting.copy(everyN = it)) },
                            modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeRow(mode: NotifyMode, everyN: Int, selected: Boolean, onSelect: () -> Unit) {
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
            Text(modeTitle(mode), style = MaterialTheme.typography.bodyLarge)
            Text(
                modeDescription(mode, everyN),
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
                NumberStepper(
                    value = setting.threshold,
                    range = BEHIND_THRESHOLD_RANGE,
                    onChange = { onChange(setting.copy(threshold = it)) }
                )
            }
        }
    }
}

/** A "− 3 +" stepper for a number of episodes, within [range]. */
@Composable
private fun NumberStepper(value: Int, range: IntRange, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        OutlinedButton(
            onClick = { onChange(value - 1) },
            enabled = value > range.first,
            modifier = Modifier.semantics { contentDescription = "Fewer episodes" }
        ) { Text("−") }
        Text("$value", style = MaterialTheme.typography.titleLarge)
        OutlinedButton(
            onClick = { onChange(value + 1) },
            enabled = value < range.last,
            modifier = Modifier.semantics { contentDescription = "More episodes" }
        ) { Text("+") }
    }
}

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
