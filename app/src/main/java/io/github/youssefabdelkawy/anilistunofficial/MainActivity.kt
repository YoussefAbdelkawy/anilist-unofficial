package io.github.youssefabdelkawy.anilistunofficial

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.youssefabdelkawy.anilistunofficial.data.AniList
import io.github.youssefabdelkawy.anilistunofficial.data.auth.AuthRepository
import io.github.youssefabdelkawy.anilistunofficial.ui.AskForNotificationPermission
import io.github.youssefabdelkawy.anilistunofficial.ui.login.LoginScreen
import io.github.youssefabdelkawy.anilistunofficial.ui.shows.ShowsScreen
import io.github.youssefabdelkawy.anilistunofficial.ui.theme.EpisodeAlertsTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var auth: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // After a rotation the same redirect would arrive again, so only read it the first time.
        if (savedInstanceState == null) handleAuthRedirect(intent)
        enableEdgeToEdge()
        setContent {
            EpisodeAlertsTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    val authState by auth.state.collectAsStateWithLifecycle()
                    if (authState.isLoggedIn) {
                        AskForNotificationPermission()
                        ShowsScreen(Modifier.padding(padding))
                    } else {
                        val loginUrl = auth.loginUrl()
                        LoginScreen(
                            message = authState.message,
                            onLogIn = loginUrl?.let { url -> { openLoginPage(url) } },
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
    }

    /** The activity is singleTask, so AniList's redirect comes back here instead of opening a new screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuthRedirect(intent)
    }

    private fun handleAuthRedirect(intent: Intent?) {
        val url = intent?.dataString ?: return
        if (url.startsWith(AniList.REDIRECT_URI)) auth.handleRedirect(url)
    }

    /** Opens AniList's login page in a Custom Tab, which shares the browser's AniList session. */
    private fun openLoginPage(url: String) {
        try {
            CustomTabsIntent.Builder().build().launchUrl(this, url.toUri())
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Install a web browser to log in with AniList.", Toast.LENGTH_LONG).show()
        }
    }
}
