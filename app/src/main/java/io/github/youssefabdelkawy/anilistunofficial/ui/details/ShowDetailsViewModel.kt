package io.github.youssefabdelkawy.anilistunofficial.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.youssefabdelkawy.anilistunofficial.data.AniListRepository
import io.github.youssefabdelkawy.anilistunofficial.domain.ShowDetails
import io.github.youssefabdelkawy.anilistunofficial.ui.toUserMessage
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The show page's state. [details] is null until loaded; [errorMessage] is set if loading failed. */
data class ShowDetailsUiState(
    val mediaId: Int? = null,
    val details: ShowDetails? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class ShowDetailsViewModel @Inject constructor(private val aniList: AniListRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ShowDetailsUiState())
    val uiState: StateFlow<ShowDetailsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    /** Loads a show's page. Opening the same show again (after a rotation, say) keeps what is loaded. */
    fun open(mediaId: Int) {
        val current = _uiState.value
        if (current.mediaId == mediaId && (current.details != null || current.isLoading)) return
        load(mediaId)
    }

    fun retry() {
        _uiState.value.mediaId?.let(::load)
    }

    private fun load(mediaId: Int) {
        loadJob?.cancel()
        _uiState.value = ShowDetailsUiState(mediaId = mediaId, isLoading = true)
        loadJob =
            viewModelScope.launch {
                _uiState.value =
                    try {
                        ShowDetailsUiState(mediaId = mediaId, details = aniList.getShowDetails(mediaId))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        ShowDetailsUiState(
                            mediaId = mediaId,
                            errorMessage = e.toUserMessage("Couldn't load this show. Try again.")
                        )
                    }
            }
    }
}
