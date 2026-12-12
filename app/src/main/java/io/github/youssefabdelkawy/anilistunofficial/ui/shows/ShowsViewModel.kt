package io.github.youssefabdelkawy.anilistunofficial.ui.shows

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apollographql.apollo.exception.ApolloHttpException
import com.apollographql.apollo.exception.ApolloNetworkException
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.youssefabdelkawy.anilistunofficial.data.AniListRepository
import io.github.youssefabdelkawy.anilistunofficial.data.ShowNotFoundException
import io.github.youssefabdelkawy.anilistunofficial.domain.Show
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
class ShowsViewModel @Inject constructor(private val repository: AniListRepository) : ViewModel() {
    private val _rows = MutableStateFlow<List<ShowRow>>(emptyList())
    val rows: StateFlow<List<ShowRow>> = _rows.asStateFlow()

    init {
        refresh()
    }

    /** Loads every show again. Each show loads on its own, so one failure doesn't hide the others. */
    fun refresh() {
        _rows.value = SHOW_IDS.map { ShowRow.Loading(it) }
        SHOW_IDS.forEach { id -> load(id) }
    }

    fun retry(showId: Int) {
        replace(ShowRow.Loading(showId))
        load(showId)
    }

    private fun load(showId: Int) {
        viewModelScope.launch {
            val row =
                try {
                    ShowRow.Loaded(repository.getNextEpisode(showId))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ShowRow.Failed(showId, e.toUserMessage())
                }
            replace(row)
        }
    }

    private fun replace(row: ShowRow) {
        _rows.update { rows -> rows.map { if (it.showId == row.showId) row else it } }
    }

    companion object {
        /**
         * Hard-coded until login arrives in Phase 2: One Piece, Detective Conan and
         * The Apothecary Diaries Season 3 (all airing in December 2026).
         */
        val SHOW_IDS = listOf(21, 235, 195516)
    }
}

private fun Exception.toUserMessage(): String = when {
    this is ApolloNetworkException -> "No connection. Check your internet and try again."
    this is ApolloHttpException && statusCode == 429 -> "AniList is busy. Try again in a minute."
    this is ShowNotFoundException -> "This show isn't on AniList."
    else -> "Couldn't load this show."
}
