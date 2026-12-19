package io.github.youssefabdelkawy.anilistunofficial.data.migration

import io.github.youssefabdelkawy.anilistunofficial.domain.ImportDate
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.ImportStatus
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MalExportReaderTest {
    private val export =
        """
        <?xml version="1.0" encoding="UTF-8" ?>
        <myanimelist>
          <myinfo>
            <user_name>someone</user_name>
            <user_export_type>1</user_export_type>
          </myinfo>
          <anime>
            <series_animedb_id>5114</series_animedb_id>
            <series_title><![CDATA[Fullmetal Alchemist: Brotherhood]]></series_title>
            <my_watched_episodes>64</my_watched_episodes>
            <my_start_date>2020-01-03</my_start_date>
            <my_finish_date>2020-02-00</my_finish_date>
            <my_score>10</my_score>
            <my_status>Completed</my_status>
            <my_comments><![CDATA[Rewatch soon]]></my_comments>
            <my_times_watched>1</my_times_watched>
            <my_rewatching>0</my_rewatching>
          </anime>
          <anime>
            <series_animedb_id>21</series_animedb_id>
            <series_title><![CDATA[One Piece]]></series_title>
            <my_watched_episodes>300</my_watched_episodes>
            <my_start_date>0000-00-00</my_start_date>
            <my_finish_date>0000-00-00</my_finish_date>
            <my_score>0</my_score>
            <my_status>Watching</my_status>
            <my_comments><![CDATA[]]></my_comments>
            <my_times_watched>0</my_times_watched>
            <my_rewatching>0</my_rewatching>
          </anime>
          <anime>
            <series_animedb_id>1</series_animedb_id>
            <series_title><![CDATA[Bad status]]></series_title>
            <my_status>Something else</my_status>
          </anime>
        </myanimelist>
        """.trimIndent()

    private val expected =
        listOf(
            ImportEntry(
                malId = 5114,
                title = "Fullmetal Alchemist: Brotherhood",
                status = ImportStatus.COMPLETED,
                progress = 64,
                score = 100,
                startedOn = ImportDate(2020, 1, 3),
                finishedOn = ImportDate(2020, 2, null),
                rewatchCount = 1,
                notes = "Rewatch soon"
            ),
            ImportEntry(malId = 21, title = "One Piece", status = ImportStatus.WATCHING, progress = 300)
        )

    @Test
    fun `reads the plain XML file and skips shows with an unknown status`() {
        assertEquals(expected, MalExportReader.read(export.byteInputStream()))
    }

    @Test
    fun `reads the gzipped file MyAnimeList hands out`() {
        val zipped = ByteArrayOutputStream()
        GZIPOutputStream(zipped).use { it.write(export.toByteArray()) }
        assertEquals(expected, MalExportReader.read(zipped.toByteArray().inputStream()))
    }

    @Test
    fun `refuses a manga export`() {
        val manga = "<myanimelist><myinfo><user_export_type>2</user_export_type></myinfo></myanimelist>"
        val error = assertThrows(ImportFileException::class.java) { MalExportReader.read(manga.byteInputStream()) }
        assertEquals("This is a manga list. Pick the anime list export instead.", error.message)
    }

    @Test
    fun `refuses files that are not a MyAnimeList export`() {
        assertThrows(ImportFileException::class.java) { MalExportReader.read("not xml".byteInputStream()) }
        assertThrows(ImportFileException::class.java) { MalExportReader.read("<html></html>".byteInputStream()) }
    }

    @Test
    fun `refuses files with a DOCTYPE so they can't pull in outside files`() {
        val sneaky = "<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/hostname\">]><myanimelist>&e;</myanimelist>"
        assertThrows(ImportFileException::class.java) { MalExportReader.read(sneaky.byteInputStream()) }
    }
}
