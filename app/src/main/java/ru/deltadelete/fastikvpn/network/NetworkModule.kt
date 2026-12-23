package ru.deltadelete.fastikvpn.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.DefaultJson
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @JvmStatic
    val USER_AGENT = "rosonoka/FastikVPN"
    val NetworkJson = Json {
        encodeDefaults = true
        isLenient = true
        allowSpecialFloatingPointValues = true
        allowStructuredMapKeys = true
        prettyPrint = false
        useArrayPolymorphism = false
        ignoreUnknownKeys = true
    }

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient {
        return HttpClient(CIO) {
            install(ContentNegotiation) {
                json(NetworkJson, contentType = ContentType.Application.Json)
                json(NetworkJson, contentType = ContentType.Text.Plain)
            }
            install(Logging) {
                level = LogLevel.ALL
            }
            install(UserAgent) {
                this.agent = USER_AGENT
            }
            defaultRequest {
                header("skip_zrok_interstitial", 1)
                // костыль, т.к. api требует application/json в Content-Type запроса,
                // но возвращает json с Content-Type: text/plain
                header(HttpHeaders.Accept, "application/json, text/plain;q=0.8")
            }
        }
    }

    @Provides
    @Singleton
    fun provideApiService(): ApiService {
        return ApiClient(provideHttpClient())
    }

    @Provides
    @Singleton
    fun provideSubFetcher(): SubscriptionFetcher {
        return SubscriptionFetcherImpl(
            client = HttpClient(CIO) {
                expectSuccess = false
                install(HttpTimeout) {
                    connectTimeoutMillis = 10_000
                    socketTimeoutMillis = 20_000
                    requestTimeoutMillis = 30_000
                }
                install(UserAgent) { agent = USER_AGENT }
            }
        )
    }
}