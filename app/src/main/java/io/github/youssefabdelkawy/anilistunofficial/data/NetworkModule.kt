package io.github.youssefabdelkawy.anilistunofficial.data

import com.apollographql.apollo.ApolloClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.youssefabdelkawy.anilistunofficial.data.auth.AuthInterceptor
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideApolloClient(authInterceptor: AuthInterceptor): ApolloClient = ApolloClient.Builder()
        .serverUrl(AniList.API_URL)
        .addHttpInterceptor(authInterceptor)
        .build()
}
