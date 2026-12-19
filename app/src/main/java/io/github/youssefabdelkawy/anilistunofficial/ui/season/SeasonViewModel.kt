package io.github.youssefabdelkawy.anilistunofficial.ui.season

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.youssefabdelkawy.anilistunofficial.data.AniListRepository
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartFilter
import io.github.youssefabdelkawy.anilistunofficial.domain.ChartShow
import io.github.youssefabdelkawy.anilistunofficial.domain.Season
import io.github.youssefabdelkawy.anilistunofficial.domain.formatsIn
import io.github.youssefabdelkawy.anilistunofficial.domain.genresIn
import io.github.youssefabdelkawy.anilistunofficial.ui.toUserMessage
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Everything the season screen shows. [shows] is the whole season and [visibleShows] what [filter]
 * lets through. [errorMessage] is set when the last load failed.
 */
data class SeasonUiState(
    val season: Season,
    val currentSeason: Season,
    val shows: List<ChartShow> = emptyList(),
    val filter: ChartFilter = ChartFilter(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val visibleShows: List<ChartShow> = shows.filter(filter::matches)

    /** Format chips: those in this season, plus any picked ones so they can be turned off again. */
    val formats: List<String> = (formatsIn(shows) + filter.formats.sorted()).distinct()

    /** Genres to pick from: those in this season, plus the picked one if this season has none of it. */
    val genres: List<String> = (genresIn(shows) + listOfNotNull(filter.genre)).distinct()
}

@HiltViewModel
class SeasonViewModel @Inject constructor(private val aniList: AniListRepository) : ViewModel() {
    private val today = LocalDate.now()
    private val current = Season.of(today.year, today.monthValue)

    private val _uiState = MutableStateFlow(SeasonUiState(season = current, currentSeason = current))
    val uiState: StateFlow<SeasonUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun showNext() = showSeason(_uiState.value.season.next())

    fun showPrevious() = showSeason(_uiState.value.season.previous())

    fun showCurrent() = showSeason(current)

    private fun showSeason(season: Season) {
        _uiState.update { it.copy(season = season, shows = emptyList(), errorMessage = null) }
        load()
    }

    // Filters are kept when switching seasons, so "TV only" stays on while browsing.
    fun toggleFormat(format: String) = _uiState.update { it.copy(filter = it.filter.toggleFormat(format)) }

    fun setGenre(genre: String?) = _uiState.update { it.copy(filter = it.filter.copy(genre = genre)) }

    fun clearFilters() = _uiState.update { it.copy(filter = ChartFilter()) }

    /** Downloads the shown season again. What is on screen stays there if this fails. */
    fun refresh() = load()

    private fun load() {
        // Switching seasons quickly should only show the last one picked.
        loadJob?.cancel()
        val season = _uiState.value.season
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        loadJob =
            viewModelScope.launch {
                try {
                    val shows = aniList.getSeason(season)
                    _uiState.update { it.copy(shows = shows, isLoading = false) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val message = e.toUserMessage("Couldn't load ${season.label}. Pull down to try again.")
                    _uiState.update { it.copy(isLoading = false, errorMessage = message) }
                }
            }
    }
}
