package io.github.youssefabdelkawy.anilistunofficial.ui.season

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.youssefabdelkawy.anilistunofficial.data.AlertSettingsRepository
import io.github.youssefabdelkawy.anilistunofficial.data.BehindReminderStore
import io.github.youssefabdelkawy.anilistunofficial.data.MyListRepository
import io.github.youssefabdelkawy.anilistunofficial.data.SeasonRepository
import io.github.youssefabdelkawy.anilistunofficial.domain.AlertSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.BehindSetting
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartFilter
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartShow
import io.github.youssefabdelkawy.anilistunofficial.domain.MyList
import io.github.youssefabdelkawy.anilistunofficial.domain.Season
import io.github.youssefabdelkawy.anilistunofficial.domain.formatsIn
import io.github.youssefabdelkawy.anilistunofficial.domain.genresIn
import io.github.youssefabdelkawy.anilistunofficial.ui.toUserMessage
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Everything the season screen shows. [shows] is the whole season and [visibleShows] what [filter]
 * lets through. [myLists] says which of the user's lists each show is on (by media id), and
 * [saving] which shows are being added right now. [alertSheetFor] is the show whose alert sheet is
 * open, and [behindReminder] the general "you're behind" setting it offers to follow. [errorMessage]
 * is set when the last load or add failed.
 */
data class SeasonUiState(
    val season: Season,
    val currentSeason: Season,
    val shows: List<ChartShow> = emptyList(),
    val filter: ChartFilter = ChartFilter(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val myLists: Map<Int, MyList> = emptyMap(),
    val alertSettings: Map<Int, AlertSetting> = emptyMap(),
    val defaultAlert: AlertSetting = AlertSetting(),
    val behindReminder: BehindSetting = BehindSetting(),
    val saving: Set<Int> = emptySet(),
    val alertSheetFor: Int? = null
) {
    fun alertSettingOf(mediaId: Int): AlertSetting = alertSettings[mediaId] ?: defaultAlert

    val visibleShows: List<ChartShow> = shows.filter(filter::matches)

    /** Format chips: those in this season, plus any picked ones so they can be turned off again. */
    val formats: List<String> = (formatsIn(shows) + filter.formats.sorted()).distinct()

    /** Genres to pick from: those in this season, plus the picked one if this season has none of it. */
    val genres: List<String> = (genresIn(shows) + listOfNotNull(filter.genre)).distinct()
}

@HiltViewModel
class SeasonViewModel @Inject constructor(
    private val seasons: SeasonRepository,
    private val myList: MyListRepository,
    private val alertSettings: AlertSettingsRepository,
    behindReminder: BehindReminderStore
) : ViewModel() {
    private val today = LocalDate.now()
    private val current = Season.of(today.year, today.monthValue)

    private val _uiState = MutableStateFlow(SeasonUiState(season = current, currentSeason = current))
    val uiState: StateFlow<SeasonUiState> =
        combine(
            _uiState,
            myList.entries,
            alertSettings.settings,
            alertSettings.defaultSetting,
            behindReminder.setting
        ) { chart, entries, settings, defaultAlert, behind ->
            chart.copy(
                myLists = entries.associate { it.show.id to it.list },
                alertSettings = settings,
                defaultAlert = defaultAlert,
                behindReminder = behind
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), _uiState.value)

    private var loadJob: Job? = null
    private var showsJob: Job? = null

    init {
        observe(current)
        load(force = false)
    }

    fun showNext() = showSeason(_uiState.value.season.next())

    fun showPrevious() = showSeason(_uiState.value.season.previous())

    fun showCurrent() = showSeason(current)

    private fun showSeason(season: Season) {
        _uiState.update { it.copy(season = season, shows = emptyList(), errorMessage = null) }
        observe(season)
        load(force = false)
    }

    /** Shows the saved copy of [season], and keeps showing it as downloads replace it. */
    private fun observe(season: Season) {
        showsJob?.cancel()
        showsJob =
            viewModelScope.launch {
                seasons.shows(season).collect { shows -> _uiState.update { it.copy(shows = shows) } }
            }
    }

    // Filters are kept when switching seasons, so "TV only" stays on while browsing.
    fun toggleFormat(format: String) = _uiState.update { it.copy(filter = it.filter.toggleFormat(format)) }

    fun setGenre(genre: String?) = _uiState.update { it.copy(filter = it.filter.copy(genre = genre)) }

    fun clearFilters() = _uiState.update { it.copy(filter = ChartFilter()) }

    /**
     * Adds a show to Watching or Planning on AniList. Once it is on Watching, its alert sheet opens
     * so the user can pick how to hear about it straight away.
     */
    fun addToList(item: ChartShow, list: MyList) {
        val id = item.show.id
        if (id in _uiState.value.saving) return
        _uiState.update { it.copy(saving = it.saving + id, errorMessage = null) }
        viewModelScope.launch {
            try {
                myList.add(id, list)
                _uiState.update {
                    it.copy(alertSheetFor = if (list == MyList.WATCHING) id else it.alertSheetFor)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val where = if (list == MyList.WATCHING) "Watching" else "Planning"
                val message = e.toUserMessage("Couldn't add ${item.show.title} to $where. Try again.")
                _uiState.update { it.copy(errorMessage = message) }
            } finally {
                _uiState.update { it.copy(saving = it.saving - id) }
            }
        }
    }

    fun openAlertSheet(mediaId: Int) = _uiState.update { it.copy(alertSheetFor = mediaId) }

    fun closeAlertSheet() = _uiState.update { it.copy(alertSheetFor = null) }

    /** Saves how the user wants to hear about a show. It applies from the next hourly check. */
    fun setAlert(mediaId: Int, setting: AlertSetting) {
        viewModelScope.launch { alertSettings.save(mediaId, setting) }
    }

    /** Downloads the shown season again. What is on screen stays there if this fails. */
    fun refresh() = load(force = true)

    /** Downloads the shown season, unless [force] is false and a recent copy is saved on the phone. */
    private fun load(force: Boolean) {
        // Switching seasons quickly should only download the last one picked.
        loadJob?.cancel()
        val season = _uiState.value.season
        _uiState.update { it.copy(isLoading = false, errorMessage = null) }
        loadJob =
            viewModelScope.launch {
                try {
                    if (!force && seasons.isSaved(season)) return@launch
                    _uiState.update { it.copy(isLoading = true) }
                    seasons.refresh(season)
                    _uiState.update { it.copy(isLoading = false) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val message = e.toUserMessage("Couldn't load ${season.label}. Pull down to try again.")
                    _uiState.update { it.copy(isLoading = false, errorMessage = message) }
                }
            }
    }
}
