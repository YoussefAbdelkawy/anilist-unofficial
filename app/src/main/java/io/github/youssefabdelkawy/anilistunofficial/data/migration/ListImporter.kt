package io.github.youssefabdelkawy.anilistunofficial.data.migration

import android.content.Context
import android.net.Uri
import com.apollographql.apollo.exception.ApolloHttpException
import com.apollographql.apollo.exception.ApolloNetworkException
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.youssefabdelkawy.anilistunofficial.BuildConfig
import io.github.youssefabdelkawy.anilistunofficial.data.AniListRepository
import io.github.youssefabdelkawy.anilistunofficial.data.MyListRepository
import io.github.youssefabdelkawy.anilistunofficial.domain.IMPORT_SECONDS_PER_SHOW
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportPlan
import io.github.youssefabdelkawy.anilistunofficial.domain.planImport
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where an import is up to. */
enum class ImportStep { PICK_FILE, READING, READY, IMPORTING, DONE }

/**
 * The import's progress. [plan] is known from [ImportStep.READY] on. [error] is why the file couldn't be
 * read (back at [ImportStep.PICK_FILE]) or why the import stopped early (at [ImportStep.DONE]).
 * [waitingForAniList] is true while AniList has asked the app to slow down.
 */
data class ImportState(
    val step: ImportStep = ImportStep.PICK_FILE,
    val plan: ImportPlan? = null,
    val saved: Int = 0,
    val failed: List<ImportEntry> = emptyList(),
    val error: Throwable? = null,
    val waitingForAniList: Boolean = false,
    val wasCancelled: Boolean = false
)

/**
 * Brings a list from another tracker onto the user's AniList lists. Shows already on AniList are left
 * as they are, so running the same file again only adds what is still missing.
 *
 * Saving takes one request per show and AniList limits how fast apps may ask, so a big list takes
 * minutes. The import runs in the app's own scope, so it carries on if the user leaves the screen.
 */
@Singleton
class ListImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: AniListRepository,
    private val myList: MyListRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Reading a MyAnimeList list by username needs the app's MyAnimeList client ID, set at build time. */
    val canReadMyAnimeList: Boolean = BuildConfig.MAL_CLIENT_ID.isNotBlank()

    private val _state = MutableStateFlow(ImportState())
    val state: StateFlow<ImportState> = _state.asStateFlow()

    private var job: Job? = null

    /** Shows read from the last file or online list, kept so a stopped import can be tried again. */
    private var entries: List<ImportEntry> = emptyList()

    /** Reads a picked export file and works out what importing it would do. */
    fun open(file: Uri) = launchReading {
        val read =
            withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(file)?.use(MalExportReader::read)
            } ?: throw ImportException("Couldn't open that file. Try picking it again.")
        if (read.isEmpty()) throw ImportException("There are no anime in this file.")
        entries = read
        plan(read)
    }

    /** Reads a user's public list from Kitsu or MyAnimeList and works out what importing it would do. */
    fun openOnline(tracker: OnlineTracker, username: String) = launchReading {
        val read = withContext(Dispatchers.IO) { OnlineLists.read(tracker, username, BuildConfig.MAL_CLIENT_ID) }
        if (read.isEmpty()) throw ImportException("There are no anime on that ${tracker.label} list.")
        entries = read
        plan(read)
    }

    /** Works out the plan again from the last list, after an import stopped early. */
    fun retry() = launchReading { plan(entries) }

    /** Saves every show in the plan, one at a time. */
    fun start() {
        val plan = _state.value.plan ?: return
        if (_state.value.step != ImportStep.READY || job?.isActive == true) return
        _state.value = ImportState(step = ImportStep.IMPORTING, plan = plan)
        job =
            scope.launch {
                var stoppedBy: Throwable? = null
                for (match in plan.toAdd) {
                    try {
                        withRateLimit { api.saveImported(match) }
                        _state.update { it.copy(saved = it.saved + 1) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (e.isAboutThisShow()) {
                            _state.update { it.copy(failed = it.failed + match.entry) }
                        } else {
                            stoppedBy = e
                            break
                        }
                    }
                    delay(IMPORT_SECONDS_PER_SHOW * 1_000L)
                }
                _state.update { it.copy(step = ImportStep.DONE, error = stoppedBy, waitingForAniList = false) }
                refreshQuietly()
            }
    }

    /** Stops an import. Shows saved so far stay on AniList. */
    fun cancel() {
        if (_state.value.step != ImportStep.IMPORTING) return
        job?.cancel()
        _state.update { it.copy(step = ImportStep.DONE, waitingForAniList = false, wasCancelled = true) }
        scope.launch { refreshQuietly() }
    }

    /** Back to the start, ready for another file. Does nothing while an import runs. */
    fun reset() {
        if (_state.value.step == ImportStep.IMPORTING) return
        job?.cancel()
        entries = emptyList()
        _state.value = ImportState()
    }

    /** Runs a reading step, showing the spinner meanwhile and going back to the start if it fails. */
    private fun launchReading(block: suspend () -> Unit) {
        if (job?.isActive == true) return
        _state.value = ImportState(step = ImportStep.READING)
        job =
            scope.launch {
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.value = ImportState(error = e)
                }
            }
    }

    private suspend fun plan(entries: List<ImportEntry>) {
        val viewer = withRateLimit { api.getViewer() }
        val onMyList = withRateLimit { api.getMyListIds(viewer.id) }
        val aniListIdOfMal = mutableMapOf<Int, Int>()
        entries.filter {
            it.aniListId == null
        }.mapNotNull { it.malId }.distinct().chunked(50).forEachIndexed { index, chunk ->
            if (index > 0) delay(IMPORT_SECONDS_PER_SHOW * 1_000L)
            aniListIdOfMal += withRateLimit { api.findByMalIds(chunk) }
        }
        _state.value = ImportState(step = ImportStep.READY, plan = planImport(entries, aniListIdOfMal, onMyList))
    }

    /**
     * Runs [block], and when AniList answers "too many requests" waits as long as it asks (a minute if
     * it doesn't say) and tries again, a few times.
     */
    private suspend fun <T> withRateLimit(block: suspend () -> T): T {
        repeat(MAX_RATE_LIMIT_WAITS) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val tooMany = e.httpError()?.takeIf { it.statusCode == 429 } ?: throw e
                val waitSeconds =
                    tooMany.headers.firstOrNull { it.name.equals("Retry-After", ignoreCase = true) }
                        ?.value?.trim()?.toLongOrNull() ?: 60L
                _state.update { it.copy(waitingForAniList = true) }
                delay(waitSeconds.coerceIn(1L, 120L) * 1_000L)
                _state.update { it.copy(waitingForAniList = false) }
            }
        }
        return block()
    }

    /** Lets the My shows screen, the hourly check and default alerts pick up the imported shows. */
    private suspend fun refreshQuietly() {
        try {
            myList.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The list screen refreshes again when opened or pulled down.
        }
    }

    private companion object {
        const val MAX_RATE_LIMIT_WAITS = 5
    }
}

private fun Throwable.httpError(): ApolloHttpException? =
    generateSequence(this) { it.cause }.filterIsInstance<ApolloHttpException>().firstOrNull()

/**
 * True when AniList refused this one show (bad data, say) but the next one may well work. Lost
 * connections, expired logins, server trouble and rate limits that didn't clear stop the import instead.
 */
private fun Exception.isAboutThisShow(): Boolean {
    if (generateSequence<Throwable>(this) { it.cause }.any { it is ApolloNetworkException }) return false
    val status = httpError()?.statusCode ?: return true // a GraphQL error about this entry
    return status in 400..499 && status != 401 && status != 403 && status != 429
}
