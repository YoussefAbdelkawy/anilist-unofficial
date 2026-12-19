package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.youssefabdelkawy.anilistunofficial.data.AlertSettingsRepository
import io.github.youssefabdelkawy.anilistunofficial.data.BehindReminderStore
import io.github.youssefabdelkawy.anilistunofficial.data.MyListRepository
import io.github.youssefabdelkawy.anilistunofficial.data.auth.AuthRepository
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.BehindSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.ListEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer
import io.github.youssefabdelkawy.anilistunofficial.domain.sortedBySoonestEpisode
import io.github.youssefabdelkawy.anilistunofficial.ui.toUserMessage
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Everything the list screen shows. [alertSettings] holds the alert mode of each show that has one
 * (by media id); the rest use the default. [errorMessage] is set when the last refresh failed.
 */
data class ShowsUiState(
    val viewer: Viewer? = null,
    val watching: List<ListEntry> = emptyList(),
    val planning: List<ListEntry> = emptyList(),
    val alertSettings: Map<Int, AlertSetting> = emptyMap(),
    val defaultAlert: AlertSetting = AlertSetting(),
    val behindReminder: BehindSetting = BehindSetting(),
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

private data class RefreshState(val isRefreshing: Boolean = false, val errorMessage: String? = null)

@HiltViewModel
class ShowsViewModel @Inject constructor(
    private val myList: MyListRepository,
    private val alertSettings: AlertSettingsRepository,
    private val behindReminder: BehindReminderStore,
    private val auth: AuthRepository
) : ViewModel() {
    private val refreshState = MutableStateFlow(RefreshState())
    private var refreshJob: Job? = null

    val uiState: StateFlow<ShowsUiState> =
        combine(
            myList.viewer,
            myList.entries,
            alertSettings.settings,
            combine(alertSettings.defaultSetting, behindReminder.setting, ::Pair),
            refreshState
        ) { viewer, entries, settings, (defaultAlert, behind), refresh ->
            ShowsUiState(
                viewer = viewer,
                watching = entries.filter { it.list == MyList.WATCHING }.sortedBySoonestEpisode(),
                planning = entries.filter { it.list == MyList.PLANNING }.sortedBySoonestEpisode(),
                alertSettings = settings,
                defaultAlert = defaultAlert,
                behindReminder = behind,
                isRefreshing = refresh.isRefreshing,
                errorMessage = refresh.errorMessage
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShowsUiState(isRefreshing = true))

    init {
        viewModelScope.launch {
            auth.state.map { it.token }.distinctUntilChanged().collect { token ->
                if (token != null) {
                    // Logged in (also after logging out and back in): get a fresh copy of the lists.
                    refresh()
                } else {
                    // Logged out or the login expired: forget this user's saved lists.
                    refreshJob?.cancel()
                    refreshState.value = RefreshState()
                    myList.clear()
                }
            }
        }
    }

    /** Downloads the lists again. The saved copy stays on screen if this fails. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshState.value = RefreshState(isRefreshing = true)
        refreshJob =
            viewModelScope.launch {
                val error =
                    try {
                        myList.refresh()
                        null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        e.toUserMessage("Couldn't update your list. Pull down to try again.")
                    }
                refreshState.value = RefreshState(errorMessage = error)
            }
    }

    /** Saves how the user wants to hear about a show. It applies from the next hourly check. */
    fun setAlert(mediaId: Int, setting: AlertSetting) {
        viewModelScope.launch { alertSettings.save(mediaId, setting) }
    }

    /** Saves the alert mode for shows added to the Watching list from now on. */
    fun setDefaultAlert(setting: AlertSetting) {
        viewModelScope.launch { alertSettings.saveDefault(setting) }
    }

    /** Turns the "you're behind" reminder on or off, or changes how far behind it waits for. */
    fun setBehindReminder(setting: BehindSetting) {
        viewModelScope.launch { behindReminder.set(setting) }
    }

    fun logOut() = auth.logOut()
}
