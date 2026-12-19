package io.github.youssefabdelkawy.anilistunofficial.data.migration

import io.github.youssefabdelkawy.anilistunofficial.domain.ImportEntry
import io.github.youssefabdelkawy.anilistunofficial.domain.malDate
import io.github.youssefabdelkawy.anilistunofficial.domain.malScore
import io.github.youssefabdelkawy.anilistunofficial.domain.malStatus
import java.io.BufferedInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException
import org.w3c.dom.Element
import org.xml.sax.SAXException

/** The picked file can't be imported. The message is shown to the user as it is. */
class ImportFileException(message: String) : Exception(message)

/**
 * Reads a MyAnimeList anime list export: the .xml.gz file from MyAnimeList's export page, or the same
 * file unzipped. Other trackers that export "MyAnimeList XML" write the same format.
 */
object MalExportReader {
    private const val EXPORT_TYPE_MANGA = "2"

    fun read(input: InputStream): List<ImportEntry> {
        val document =
            try {
                newBuilderFactory().newDocumentBuilder().parse(unzipIfNeeded(input))
            } catch (e: SAXException) {
                throw notAnExport()
            } catch (e: IOException) {
                throw notAnExport()
            }
        val root = document.documentElement
        if (root?.tagName != "myanimelist") throw notAnExport()
        val isManga =
            root.child("myinfo")?.text("user_export_type") == EXPORT_TYPE_MANGA ||
                root.getElementsByTagName("manga").length > 0
        if (isManga) throw ImportFileException("This is a manga list. Pick the anime list export instead.")

        val nodes = root.getElementsByTagName("anime")
        return (0 until nodes.length).mapNotNull { index -> (nodes.item(index) as? Element)?.toEntry() }
    }

    private fun Element.toEntry(): ImportEntry? {
        val malId = text("series_animedb_id")?.toIntOrNull() ?: return null
        val status = malStatus(text("my_status"), rewatching = text("my_rewatching") == "1") ?: return null
        return ImportEntry(
            malId = malId,
            title = text("series_title") ?: "Anime $malId",
            status = status,
            progress = text("my_watched_episodes")?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            score = malScore(text("my_score")),
            startedOn = malDate(text("my_start_date")),
            finishedOn = malDate(text("my_finish_date")),
            rewatchCount = text("my_times_watched")?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            notes = text("my_comments")
        )
    }

    /** MyAnimeList hands out the export gzipped. Gzip files start with the bytes 1f 8b. */
    private fun unzipIfNeeded(input: InputStream): InputStream {
        val buffered = BufferedInputStream(input)
        buffered.mark(2)
        val isGzip = buffered.read() == 0x1f && buffered.read() == 0x8b
        buffered.reset()
        return if (isGzip) GZIPInputStream(buffered) else buffered
    }

    private fun newBuilderFactory(): DocumentBuilderFactory = DocumentBuilderFactory.newInstance().apply {
        isCoalescing = true // titles are in CDATA sections
        isExpandEntityReferences = false
        // The file comes from outside the app, so refuse DOCTYPEs (and with them external entities).
        // Android's parser doesn't support this switch, but it never loads external entities anyway.
        try {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        } catch (e: ParserConfigurationException) {
            // Not supported here.
        }
    }

    private fun notAnExport() =
        ImportFileException("This doesn't look like a MyAnimeList export. Pick the .xml or .xml.gz file.")

    private fun Element.child(name: String): Element? = getElementsByTagName(name).item(0) as? Element

    private fun Element.text(name: String): String? = child(name)?.textContent?.trim()?.takeIf { it.isNotEmpty() }
}
