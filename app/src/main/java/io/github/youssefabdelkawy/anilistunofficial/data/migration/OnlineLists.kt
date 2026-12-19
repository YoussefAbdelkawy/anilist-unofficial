package io.github.youssefabdelkawy.anilistunofficial.data.migration

import io.github.youssefabdelkawy.anilistunofficial.domain.ImportEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.kitsuScore
import io.github.youssefabdelkawy.anilistunofficial.domain.kitsuStatus
import io.github.youssefabdelkawy.anilistunofficial.domain.malDate
import io.github.youssefabdelkawy.anilistunofficial.domain.malScore
import io.github.youssefabdelkawy.anilistunofficial.domain.malStatus
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Where a list can be read from online, by username. */
enum class OnlineTracker(val label: String) { MY_ANIME_LIST("MyAnimeList"), KITSU("Kitsu") }

/**
 * Reads a user's public anime list straight from another tracker, so they don't need to export a file.
 * Calls block, so run them off the main thread. Failures are thrown as [ImportException]s with a
 * message for the user.
 */
object OnlineLists {
    /** Kitsu returns at most this many entries per page; [MAX_PAGES] pages is 10,000 shows. */
    private const val KITSU_PAGE_SIZE = 500
    private const val MAL_PAGE_SIZE = 1000
    private const val MAX_PAGES = 20

    fun read(tracker: OnlineTracker, username: String, malClientId: String): List<ImportEntry> {
        val name = username.trim().removePrefix("@")
        if (name.isEmpty()) throw ImportException("Type your ${tracker.label} username.")
        return try {
            when (tracker) {
                OnlineTracker.KITSU -> readKitsu(name)
                OnlineTracker.MY_ANIME_LIST -> readMyAnimeList(name, malClientId)
            }
        } catch (e: HttpStatusException) {
            throw when (e.status) {
                401, 403, 404 -> ImportException("Couldn't find a public ${tracker.label} list for \"$name\".")
                429 -> ImportException("${tracker.label} is busy. Try again in a minute.")
                else -> ImportException("${tracker.label} is having problems. Try again later.")
            }
        } catch (e: IOException) {
            throw ImportException("Couldn't reach ${tracker.label}. Check your internet and try again.")
        } catch (e: JSONException) {
            throw ImportException("${tracker.label} sent something unexpected. Try again later.")
        }
    }

    /**
     * Kitsu's public API: find the user by profile name (the one in their profile link), or else by
     * display name, then page through their anime library. Kitsu links each anime to its AniList and
     * MyAnimeList pages. Entries the user made private aren't visible.
     */
    private fun readKitsu(name: String): List<ImportEntry> {
        val userId =
            findKitsuUser("filter[slug]", name)
                ?: findKitsuUser("filter[name]", name)
                ?: throw ImportException("There's no Kitsu user called \"$name\".")
        val entries = mutableListOf<ImportEntry>()
        var next: String? =
            "https://kitsu.app/api/edge/library-entries" +
                query(
                    "filter[userId]" to userId,
                    "filter[kind]" to "anime",
                    "include" to "anime.mappings",
                    "fields[anime]" to "canonicalTitle,mappings",
                    "fields[mappings]" to "externalSite,externalId",
                    "page[limit]" to KITSU_PAGE_SIZE.toString()
                )
        var pages = 0
        while (next != null && pages < MAX_PAGES) {
            val page = getJson(next, KITSU_HEADERS)
            entries += kitsuPage(page)
            next = page.optJSONObject("links")?.optString("next")?.takeIf { it.isNotEmpty() }
            pages++
        }
        return entries
    }

    private fun findKitsuUser(filter: String, name: String): String? {
        val url = "https://kitsu.app/api/edge/users" + query(filter to name, "fields[users]" to "slug")
        return getJson(url, KITSU_HEADERS).optJSONArray("data")?.optJSONObject(0)?.optString("id")
            ?.takeIf { it.isNotEmpty() }
    }

    /** Turns one page of Kitsu library entries, with their anime and links included, into shows. */
    internal fun kitsuPage(page: JSONObject): List<ImportEntry> {
        val included = page.optJSONArray("included").objects()
        val mappings =
            included.filter { it.optString("type") == "mappings" }.associate { mapping ->
                val attributes = mapping.optJSONObject("attributes")
                mapping.optString("id") to
                    (attributes?.optString("externalSite").orEmpty() to attributes?.optString("externalId").orEmpty())
            }
        val anime = included.filter { it.optString("type") == "anime" }.associateBy { it.optString("id") }

        return page.optJSONArray("data").objects().mapNotNull { entry ->
            val attributes = entry.optJSONObject("attributes") ?: return@mapNotNull null
            val animeId =
                entry.optJSONObject("relationships")?.optJSONObject("anime")?.optJSONObject("data")
                    ?.optString("id") ?: return@mapNotNull null
            val show = anime[animeId]
            val links =
                show?.optJSONObject("relationships")?.optJSONObject("mappings")?.optJSONArray("data").objects()
                    .mapNotNull { mappings[it.optString("id")] }
            fun idOn(site: String) = links.firstOrNull { it.first == site }?.second?.toIntOrNull()
            val aniListId = idOn("anilist/anime")
            val malId = idOn("myanimelist/anime")
            if (aniListId == null && malId == null) return@mapNotNull null
            val status =
                kitsuStatus(attributes.optString("status"), attributes.optBoolean("reconsuming"))
                    ?: return@mapNotNull null
            ImportEntry(
                malId = malId,
                aniListId = aniListId,
                title = show?.optJSONObject("attributes")?.optString("canonicalTitle")?.takeIf { it.isNotEmpty() }
                    ?: "Kitsu anime $animeId",
                status = status,
                progress = attributes.optInt("progress").coerceAtLeast(0),
                score = kitsuScore(attributes.optIntOrNull("ratingTwenty")),
                startedOn = malDate(attributes.optStringOrNull("startedAt")),
                finishedOn = malDate(attributes.optStringOrNull("finishedAt")),
                rewatchCount = attributes.optInt("reconsumeCount").coerceAtLeast(0),
                notes = attributes.optStringOrNull("notes")
            )
        }
    }

    /**
     * MyAnimeList's official API. Reading a public list needs only the app's client ID (from
     * myanimelist.net/apiconfig), not a login.
     */
    private fun readMyAnimeList(name: String, clientId: String): List<ImportEntry> {
        if (clientId.isBlank()) throw ImportException("This version of the app can't read MyAnimeList yet. Use a file.")
        val headers = mapOf("X-MAL-CLIENT-ID" to clientId)
        val entries = mutableListOf<ImportEntry>()
        var next: String? =
            "https://api.myanimelist.net/v2/users/${encode(name)}/animelist" +
                query(
                    "fields" to "list_status{status,score,num_episodes_watched,is_rewatching,start_date," +
                        "finish_date,num_times_rewatched,comments}",
                    "limit" to MAL_PAGE_SIZE.toString(),
                    "nsfw" to "true"
                )
        var pages = 0
        while (next != null && pages < MAX_PAGES) {
            val page = getJson(next, headers)
            entries += malPage(page)
            next = page.optJSONObject("paging")?.optStringOrNull("next")
            pages++
        }
        return entries
    }

    /** Turns one page of MyAnimeList's list API into shows. */
    internal fun malPage(page: JSONObject): List<ImportEntry> = page.optJSONArray("data").objects().mapNotNull { item ->
        val node = item.optJSONObject("node") ?: return@mapNotNull null
        val list = item.optJSONObject("list_status") ?: return@mapNotNull null
        val malId = node.optIntOrNull("id") ?: return@mapNotNull null
        val status =
            malStatus(list.optString("status"), list.optBoolean("is_rewatching"))
                ?: return@mapNotNull null
        ImportEntry(
            malId = malId,
            title = node.optStringOrNull("title") ?: "Anime $malId",
            status = status,
            progress = list.optInt("num_episodes_watched").coerceAtLeast(0),
            score = malScore(list.optInt("score").toString()),
            startedOn = malDate(list.optStringOrNull("start_date")),
            finishedOn = malDate(list.optStringOrNull("finish_date")),
            rewatchCount = list.optInt("num_times_rewatched").coerceAtLeast(0),
            notes = list.optStringOrNull("comments")
        )
    }

    private val KITSU_HEADERS =
        mapOf("Accept" to "application/vnd.api+json")

    private class HttpStatusException(val status: Int) : IOException("HTTP $status")

    private fun getJson(url: String, headers: Map<String, String>): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            headers.forEach(connection::setRequestProperty)
            val status = connection.responseCode
            if (status !in 200..299) throw HttpStatusException(status)
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun query(vararg params: Pair<String, String>): String =
        params.joinToString("&", prefix = "?") { (key, value) -> "${encode(key)}=${encode(value)}" }

    private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    /** org.json gives "null" for JSON nulls in optString, so check for them first. */
    private fun JSONObject.optStringOrNull(name: String): String? =
        if (isNull(name)) null else optString(name).trim().takeIf { it.isNotEmpty() }

    private fun JSONObject.optIntOrNull(name: String): Int? = if (isNull(name)) null else optString(name).toIntOrNull()
}
