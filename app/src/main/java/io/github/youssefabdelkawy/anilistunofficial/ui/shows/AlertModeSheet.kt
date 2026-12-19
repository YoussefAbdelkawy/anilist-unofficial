package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
                        EveryNPicker(
                            value = setting.everyN,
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

/** A "− 3 +" stepper for N, within [EVERY_N_RANGE]. */
@Composable
private fun EveryNPicker(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        OutlinedButton(
            onClick = { onChange(value - 1) },
            enabled = value > EVERY_N_RANGE.first,
            modifier = Modifier.semantics { contentDescription = "Fewer episodes" }
        ) { Text("−") }
        Text("$value", style = MaterialTheme.typography.titleLarge)
        OutlinedButton(
            onClick = { onChange(value + 1) },
            enabled = value < EVERY_N_RANGE.last,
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
