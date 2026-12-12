package io.github.youssefabdelkawy.anilistunofficial.data

import io.github.youssefabdelkawy.anilistunofficial.BuildConfig

/** Fixed values for talking to AniList. API calls and storage code go in this package. */
object AniList {
    const val API_URL = "https://graphql.anilist.co"

    /** Redirect URI registered at anilist.co/settings/developer. Used by login in Phase 2. */
    const val REDIRECT_URI = "anilistunofficial://auth"

    /** From local.properties (`anilist.clientId`). Empty until you set it. */
    val clientId: String = BuildConfig.ANILIST_CLIENT_ID
}
