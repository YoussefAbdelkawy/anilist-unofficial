package io.github.youssefabdelkawy.anilistunofficial.ui.migration

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.youssefabdelkawy.anilistunofficial.data.migration.ImportFileException
import io.github.youssefabdelkawy.anilistunofficial.data.migration.ImportState
import io.github.youssefabdelkawy.anilistunofficial.data.migration.ListImporter
import io.github.youssefabdelkawy.anilistunofficial.ui.toUserMessage
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The import screen's state: the importer's progress plus the error, worded for the user. */
data class ImportUiState(val progress: ImportState = ImportState(), val errorMessage: String? = null)

@HiltViewModel
class ImportViewModel @Inject constructor(private val importer: ListImporter) : ViewModel() {
    val uiState: StateFlow<ImportUiState> =
        importer.state
            .map { ImportUiState(it, it.error?.let(::messageFor)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ImportUiState(importer.state.value))

    fun open(file: Uri) = importer.open(file)

    fun start() = importer.start()

    fun cancel() = importer.cancel()

    fun retry() = importer.retry()

    fun reset() = importer.reset()

    private fun messageFor(error: Throwable): String = (error as? ImportFileException)?.message
        ?: error.toUserMessage("Something went wrong talking to AniList. Try again.")
}
