package io.github.youssefabdelkawy.anilistunofficial.ui

import com.apollographql.apollo.exception.ApolloHttpException
import com.apollographql.apollo.exception.ApolloNetworkException

/**
 * Turns an API error into a short message for the user.
 * Apollo's `dataOrThrow()` wraps the real error in a NoDataException, so the causes are checked too.
 */
fun Throwable.toUserMessage(fallback: String): String {
    val error = generateSequence(this) { it.cause }.firstOrNull {
        it is ApolloNetworkException || it is ApolloHttpException
    }
    return when {
        error is ApolloNetworkException -> "No connection. Check your internet and try again."
        error is ApolloHttpException && error.statusCode == 429 -> "AniList is busy. Try again in a minute."
        error is ApolloHttpException && error.statusCode >= 500 -> "AniList is having problems. Try again later."
        else -> fallback
    }
}
