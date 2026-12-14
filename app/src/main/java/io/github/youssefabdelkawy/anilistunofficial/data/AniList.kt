package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.BuildConfig

/** Fixed values for talking to AniList. API calls and storage code go in this package. */
object AniList {
    const val API_URL = "https://graphql.anilist.co"

    /** Redirect URI registered at anilist.co/settings/developer. AniList sends the token here. */
    const val REDIRECT_URI = "anilistunofficial://auth"

    /** From local.properties (`anilist.clientId`). Empty until you set it. */
    val clientId: String = BuildConfig.ANILIST_CLIENT_ID

    /**
     * AniList's login page for the implicit grant: after the user approves, AniList redirects to
     * [REDIRECT_URI] with the token. No client secret is needed, so none is stored in the app.
     */
    fun loginUrl(clientId: String): String =
        "https://anilist.co/api/v2/oauth/authorize?client_id=$clientId&response_type=token"
}
