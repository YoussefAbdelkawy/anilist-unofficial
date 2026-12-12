package io.github.youssefabdelkawy.anilistunofficial.domain

/** A show as the app uses it, built from AniList's answer. */
data class Show(
    val id: Int,
    val title: String,
    val coverUrl: String?,
    val totalEpisodes: Int?,
    val status: AiringStatus,
    val nextEpisode: NextEpisode?
)

/** The next episode AniList has a date for. */
data class NextEpisode(val number: Int, val airingAtEpochSeconds: Long)

/** AniList's MediaStatus, kept separate so the UI and tests don't depend on generated GraphQL code. */
enum class AiringStatus { AIRING, FINISHED, NOT_YET_RELEASED, ON_HOLD, CANCELLED, UNKNOWN }

/**
 * The line shown under a show's title, such as "Episode 7 in 2d 4h".
 * [nowEpochSeconds] is passed in so the countdown can tick and tests can fix the time.
 */
fun nextEpisodeLine(show: Show, nowEpochSeconds: Long): String {
    val next = show.nextEpisode
    if (next != null) {
        val secondsLeft = next.airingAtEpochSeconds - nowEpochSeconds
        return if (secondsLeft > 0) {
            "Episode ${next.number} in ${formatCountdown(secondsLeft)}"
        } else {
            "Episode ${next.number} has aired"
        }
    }
    return when (show.status) {
        AiringStatus.FINISHED ->
            show.totalEpisodes?.let { "Finished airing ($it episodes)" } ?: "Finished airing"
        AiringStatus.CANCELLED -> "Cancelled"
        AiringStatus.ON_HOLD -> "On hiatus"
        AiringStatus.NOT_YET_RELEASED -> "Not scheduled yet"
        AiringStatus.AIRING, AiringStatus.UNKNOWN -> "Next episode not scheduled yet"
    }
}
