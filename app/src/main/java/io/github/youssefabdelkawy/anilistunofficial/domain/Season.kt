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

    /** A stable id for saving the season, such as "FALL-2026". */
    val key: String get() = "${name.name}-$year"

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

/** How long a saved season is used before it is downloaded again: air dates and popularity change. */
const val SEASON_CACHE_MAX_AGE_SECONDS = 6L * 3600

/** Whether a season saved at [fetchedAtEpochSeconds] (null if never) can be shown without downloading it. */
fun isSeasonCacheFresh(fetchedAtEpochSeconds: Long?, nowEpochSeconds: Long): Boolean = fetchedAtEpochSeconds != null &&
    nowEpochSeconds - fetchedAtEpochSeconds in 0 until SEASON_CACHE_MAX_AGE_SECONDS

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
    "MANGA" -> "Manga"
    "NOVEL" -> "Light novel"
    "ONE_SHOT" -> "One shot"
    else -> rawFormat.lowercase().replaceFirstChar { it.uppercase() }.replace('_', ' ')
}
