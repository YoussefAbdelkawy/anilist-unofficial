package io.github.youssefabdelkawy.anilistunofficial.domain

/** AniList's four seasons, in calendar order. Winter is January to March, and so on. */
enum class SeasonName(val label: String) {
    WINTER("Winter"),
    SPRING("Spring"),
    SUMMER("Summer"),
    FALL("Fall")
}

/** One anime season, such as Fall 2026. */
data class Season(val name: SeasonName, val year: Int) {
    val label: String get() = "${name.label} $year"

    fun next(): Season = if (name == SeasonName.FALL) {
        Season(SeasonName.WINTER, year + 1)
    } else {
        Season(SeasonName.entries[name.ordinal + 1], year)
    }

    fun previous(): Season = if (name == SeasonName.WINTER) {
        Season(SeasonName.FALL, year - 1)
    } else {
        Season(SeasonName.entries[name.ordinal - 1], year)
    }

    companion object {
        /** The season a date falls in. [month] is 1 for January to 12 for December. */
        fun of(year: Int, month: Int): Season {
            require(month in 1..12) { "month must be 1 to 12, was $month" }
            return Season(SeasonName.entries[(month - 1) / 3], year)
        }
    }
}

/** A show on the seasonal chart, with the extra details the chart's cards show. */
data class ChartShow(val show: Show, val format: String?, val studio: String?, val genres: List<String>)

/**
 * AniList's MediaFormat name (such as "TV_SHORT") as the chart shows it.
 * Takes the name rather than the generated enum so tests don't need generated GraphQL code.
 */
fun formatLabel(rawFormat: String?): String? = when (rawFormat) {
    null, "UNKNOWN__" -> null
    "TV" -> "TV"
    "TV_SHORT" -> "TV Short"
    "MOVIE" -> "Movie"
    "SPECIAL" -> "Special"
    "OVA" -> "OVA"
    "ONA" -> "ONA"
    "MUSIC" -> "Music"
    else -> rawFormat.lowercase().replaceFirstChar { it.uppercase() }.replace('_', ' ')
}
