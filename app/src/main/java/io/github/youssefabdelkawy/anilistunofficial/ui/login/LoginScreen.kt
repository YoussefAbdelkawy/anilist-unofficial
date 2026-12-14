package io.github.youssefabdelkawy.anilistunofficial.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.youssefabdelkawy.anilistunofficial.ui.theme.EpisodeAlertsTheme

/**
 * Shown while logged out. [message] says why (login cancelled, login expired...).
 * [onLogIn] is null when no AniList client ID is set, so the button can't work.
 */
@Composable
fun LoginScreen(message: String?, onLogIn: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Episode Alerts", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Log in with your AniList account to see the shows you're watching and when their next episodes air.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        if (message != null) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }
        if (onLogIn != null) {
            Button(onClick = onLogIn) { Text("Log in with AniList") }
        } else {
            Text(
                "Login isn't set up in this build: add anilist.clientId to local.properties and rebuild.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    EpisodeAlertsTheme {
        LoginScreen(
            message = "Your AniList login has expired. Log in again to keep your list up to date.",
            onLogIn = {}
        )
    }
}
