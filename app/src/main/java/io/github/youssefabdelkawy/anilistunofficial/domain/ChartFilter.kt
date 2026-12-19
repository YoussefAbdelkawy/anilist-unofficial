package io.github.youssefabdelkawy.anilistunofficial.domain

/**
 * What the seasonal chart is narrowed to. An empty [formats] means every format, and a null
 * [genre] means every genre. Format names are the labels from [formatLabel], such as "TV Short".
 */
data class ChartFilter(val formats: Set<String> = emptySet(), val genre: String? = null) {
    val isActive: Boolean get() = formats.isNotEmpty() || genre != null

    fun toggleFormat(format: String): ChartFilter =
        copy(formats = if (format in formats) formats - format else formats + format)

    fun matches(item: ChartShow): Boolean =
        (formats.isEmpty() || item.format in formats) && (genre == null || genre in item.genres)
}

/** The order format chips appear in: series first, then films and extras. Others go last. */
private val FORMAT_ORDER = listOf("TV", "TV Short", "ONA", "OVA", "Movie", "Special", "Music")

/** The formats in [shows], in chip order, so the chart only offers chips that match something. */
fun formatsIn(shows: List<ChartShow>): List<String> {
    val (known, others) = shows.mapNotNull { it.format }.distinct().partition { it in FORMAT_ORDER }
    return known.sortedBy { FORMAT_ORDER.indexOf(it) } + others.sorted()
}

/** The genres in [shows], A to Z. */
fun genresIn(shows: List<ChartShow>): List<String> = shows.flatMap { it.genres }.distinct().sorted()
