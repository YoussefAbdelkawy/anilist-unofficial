package io.github.youssefabdelkawy.anilistunofficial.data.migration

import io.github.youssefabdelkawy.anilistunofficial.domain.ImportDate
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportStatus
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineListsTest {
    @Test
    fun `reads a Kitsu page, preferring the AniList link and falling back to MyAnimeList`() {
        val page =
            JSONObject(
                """
                {
                  "data": [
                    {"type": "libraryEntries", "attributes": {"status": "completed", "progress": 37,
                      "reconsuming": false, "reconsumeCount": 1, "notes": null, "ratingTwenty": 18,
                      "startedAt": "2017-09-15T16:07:56.861Z", "finishedAt": null},
                     "relationships": {"anime": {"data": {"type": "anime", "id": "1376"}}}},
                    {"type": "libraryEntries", "attributes": {"status": "current", "progress": 3,
                      "reconsuming": false, "reconsumeCount": 0, "notes": "Good", "ratingTwenty": null,
                      "startedAt": null, "finishedAt": null},
                     "relationships": {"anime": {"data": {"type": "anime", "id": "2"}}}},
                    {"type": "libraryEntries", "attributes": {"status": "planned", "progress": 0},
                     "relationships": {"anime": {"data": {"type": "anime", "id": "3"}}}}
                  ],
                  "included": [
                    {"id": "1376", "type": "anime", "attributes": {"canonicalTitle": "Death Note"},
                     "relationships": {"mappings": {"data": [{"type": "mappings", "id": "10"},
                       {"type": "mappings", "id": "11"}]}}},
                    {"id": "2", "type": "anime", "attributes": {"canonicalTitle": "Only on MAL"},
                     "relationships": {"mappings": {"data": [{"type": "mappings", "id": "20"}]}}},
                    {"id": "3", "type": "anime", "attributes": {"canonicalTitle": "No links"},
                     "relationships": {"mappings": {"data": []}}},
                    {"id": "10", "type": "mappings",
                     "attributes": {"externalSite": "myanimelist/anime", "externalId": "1535"}},
                    {"id": "11", "type": "mappings", "attributes": {"externalSite": "anilist/anime", "externalId": "1535"}},
                    {"id": "20", "type": "mappings", "attributes": {"externalSite": "myanimelist/anime", "externalId": "99"}}
                  ]
                }
                """.trimIndent()
            )
        val expected =
            listOf(
                ImportEntry(
                    malId = 1535,
                    aniListId = 1535,
                    title = "Death Note",
                    status = ImportStatus.COMPLETED,
                    progress = 37,
                    score = 90,
                    startedOn = ImportDate(2017, 9, 15),
                    rewatchCount = 1
                ),
                ImportEntry(
                    malId = 99,
                    title = "Only on MAL",
                    status = ImportStatus.WATCHING,
                    progress = 3,
                    notes = "Good"
                )
            )
        assertEquals(expected, OnlineLists.kitsuPage(page))
    }

    @Test
    fun `reads a page of MyAnimeList's list API`() {
        val page =
            JSONObject(
                """
                {
                  "data": [
                    {"node": {"id": 5114, "title": "Fullmetal Alchemist: Brotherhood"},
                     "list_status": {"status": "completed", "score": 10, "num_episodes_watched": 64,
                       "is_rewatching": true, "start_date": "2020-01", "finish_date": "2020-02-14",
                       "num_times_rewatched": 2, "comments": ""}},
                    {"node": {"id": 21, "title": "One Piece"},
                     "list_status": {"status": "plan_to_watch", "score": 0, "num_episodes_watched": 0,
                       "is_rewatching": false}}
                  ],
                  "paging": {}
                }
                """.trimIndent()
            )
        val expected =
            listOf(
                ImportEntry(
                    malId = 5114,
                    title = "Fullmetal Alchemist: Brotherhood",
                    status = ImportStatus.REWATCHING,
                    progress = 64,
                    score = 100,
                    startedOn = ImportDate(2020, 1, null),
                    finishedOn = ImportDate(2020, 2, 14),
                    rewatchCount = 2
                ),
                ImportEntry(malId = 21, title = "One Piece", status = ImportStatus.PLANNING)
            )
        assertEquals(expected, OnlineLists.malPage(page))
    }

    @Test
    fun `an empty username is refused before asking anyone`() {
        val error =
            org.junit.Assert.assertThrows(ImportException::class.java) {
                OnlineLists.read(OnlineTracker.KITSU, "  ", malClientId = "")
            }
        assertEquals("Type your Kitsu username.", error.message)
    }
}
