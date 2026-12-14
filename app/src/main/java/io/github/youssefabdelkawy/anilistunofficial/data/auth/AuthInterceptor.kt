package io.github.youssefabdelkawy.anilistunofficial.data.auth

import com.apollographql.apollo.api.http.HttpRequest
import com.apollographql.apollo.api.http.HttpResponse
import com.apollographql.apollo.network.http.HttpInterceptor
import com.apollographql.apollo.network.http.HttpInterceptorChain
import javax.inject.Inject
import okio.Buffer

/**
 * Adds `Authorization: Bearer <token>` to every AniList request while logged in.
 * If AniList answers that the token is invalid (it expired or was revoked), logs the user out
 * so the app shows the login screen again.
 */
class AuthInterceptor @Inject constructor(private val auth: AuthRepository) : HttpInterceptor {
    override suspend fun intercept(request: HttpRequest, chain: HttpInterceptorChain): HttpResponse {
        val token = auth.accessToken ?: return chain.proceed(request)
        val response = chain.proceed(request.newBuilder().addHeader("Authorization", "Bearer $token").build())
        if (response.statusCode != 400 && response.statusCode != 401) return response

        // AniList answers a bad token with 400 "Invalid token" (or 401), so the body has to be read
        // to tell it apart from other errors. It is then handed on unchanged.
        val body = response.body?.readByteString()
        val tokenRejected =
            response.statusCode == 401 || body?.utf8()?.contains("invalid token", ignoreCase = true) == true
        if (tokenRejected) auth.onTokenRejected(token)

        return HttpResponse.Builder(response.statusCode)
            .addHeaders(response.headers)
            .apply { if (body != null) body(Buffer().write(body)) }
            .build()
    }
}
