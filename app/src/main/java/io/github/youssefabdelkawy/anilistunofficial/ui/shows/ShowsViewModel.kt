package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.youssefabdelkawy.anilistunofficial.data.AniListRepository
import io.github.youssefabdelkawy.anilistunofficial.data.ShowNotFoundException
import io.github.youssefabdelkawy.anilistunofficial.data.auth.AuthRepository
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import io.github.youssefabdelkawy.anilistunofficial.domain.Viewer
import io.github.youssefabdelkawy.anilistunofficial.ui.toUserMessage
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One row of the list: still loading, loaded, or failed with a message for the user. */
sealed interface ShowRow {
    val showId: Int

    data class Loading(override val showId: Int) : ShowRow

    data class Loaded(val show: Show) : ShowRow {
        override val showId: Int get() = show.id
    }

    data class Failed(override val showId: Int, val message: String) : ShowRow
}

@HiltViewModel
class ShowsViewModel @Inject constructor(private val repository: AniListRepository, private val auth: AuthRepository) :
    ViewModel() {
    private val _rows = MutableStateFlow<List<ShowRow>>(emptyList())
    val rows: StateFlow<List<ShowRow>> = _rows.asStateFlow()

    private val _viewer = MutableStateFlow<Viewer?>(null)

    /** The logged-in user, or null until it has loaded. */
    val viewer: StateFlow<Viewer?> = _viewer.asStateFlow()

    init {
        // Load everything again each time someone logs in, including after a log out.
        viewModelScope.launch {
            auth.state.map { it.token }.distinctUntilChanged().filterNotNull().collect { refresh() }
        }
    }

    /** Loads every show again. Each show loads on its own, so one failure doesn't hide the others. */
    fun refresh() {
        loadViewer()
        _rows.value = SHOW_IDS.map { ShowRow.Loading(it) }
        SHOW_IDS.forEach { id -> load(id) }
    }

    fun retry(showId: Int) {
        replace(ShowRow.Loading(showId))
        load(showId)
    }

    fun logOut() {
        _viewer.value = null
        auth.logOut()
    }

    private fun loadViewer() {
        viewModelScope.launch {
            try {
                _viewer.value = repository.getViewer()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The header just shows no name; an invalid token is handled by AuthInterceptor.
            }
        }
    }

    private fun load(showId: Int) {
        viewModelScope.launch {
            val row =
                try {
                    ShowRow.Loaded(repository.getNextEpisode(showId))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ShowNotFoundException) {
                    ShowRow.Failed(showId, "This show isn't on AniList.")
                } catch (e: Exception) {
                    ShowRow.Failed(showId, e.toUserMessage("Couldn't load this show."))
                }
            replace(row)
        }
    }

    private fun replace(row: ShowRow) {
        _rows.update { rows -> rows.map { if (it.showId == row.showId) row else it } }
    }

    companion object {
        /**
         * Still hard-coded: the next change replaces these with the user's Watching list.
         * One Piece, Detective Conan and The Apothecary Diaries Season 3.
         */
        val SHOW_IDS = listOf(21, 235, 195516)
    }
}
