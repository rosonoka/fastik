package ru.deltadelete.fastikvpn.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlin.io.encoding.Base64

class SubscriptionException(
    val kind: Kind,
    val detail: String? = null,
    cause: Throwable? = null,
) : Exception(detail ?: kind.name, cause) {
    enum class Kind { InvalidUrl, Duplicate, Network, Http, TooLarge, Empty }
}

data class SubscriptionPayload(
    /** Строки-ссылки вида vless://..., как отдал провайдер. */
    val links: List<String>,
    val title: String?,
    val usedBytes: Long?,
    val totalBytes: Long?,
    val expireAt: Long?,
)

/**
 * Скачивает подписку.
 * Поддерживается самый распространённый формат: текст из ссылок (по одной в строке), base64 или plain text.
 */
interface SubscriptionFetcher {
    suspend fun fetch(url: String): SubscriptionPayload
}

class SubscriptionFetcherImpl constructor(
    private val client: HttpClient
) : SubscriptionFetcher {
    override suspend fun fetch(url: String): SubscriptionPayload {
        val response: HttpResponse = try {
            client.get(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw SubscriptionException(SubscriptionException.Kind.Network, e.message, e)
        }

        if (!response.status.isSuccess()) {
            throw SubscriptionException(SubscriptionException.Kind.Http, response.status.value.toString())
        }
        val length = response.contentLength()
        if (length != null && length > MAX_BYTES) {
            throw SubscriptionException(SubscriptionException.Kind.TooLarge)
        }

        val body = try {
            response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw SubscriptionException(SubscriptionException.Kind.Network, e.message, e)
        }
        if (body.length > MAX_BYTES) throw SubscriptionException(SubscriptionException.Kind.TooLarge)

        val links = extractLinks(body)
        if (links.isEmpty()) throw SubscriptionException(SubscriptionException.Kind.Empty)

        val userInfo = parseUserInfo(response.headers["subscription-userinfo"])
        return SubscriptionPayload(
            links = links,
            title = response.headers["profile-title"]?.let(::decodeTitle),
            usedBytes = userInfo.used,
            totalBytes = userInfo.total,
            expireAt = userInfo.expireAt,
        )
    }

    private companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
    }
}

internal fun extractLinks(body: String): List<String> {
    fun lines(text: String) = text.lineSequence().map { it.trim() }.filter { "://" in it }.toList()

    val plain = lines(body)
    if (plain.isNotEmpty()) return plain
    return decodeBase64(body)?.let(::lines).orEmpty()
}

/** Переваривает переводы строк, URL-safe алфавит и отсутствию паддинга base64. */
internal fun decodeBase64(text: String): String? {
    val cleaned = text.filterNot(Char::isWhitespace)
    if (cleaned.isEmpty()) return null
    for (codec in listOf(Base64.Default, Base64.UrlSafe)) {
        val bytes = runCatching {
            codec.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(cleaned)
        }.getOrNull()
        if (bytes != null) return bytes.decodeToString()
    }
    return null
}

private fun decodeTitle(raw: String): String? {
    val value = raw.trim()
    val title = if (value.startsWith("base64:", ignoreCase = true)) {
        decodeBase64(value.substring("base64:".length))
    } else value
    return title?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
}

private data class UserInfo(val used: Long?, val total: Long?, val expireAt: Long?)

/**
 * Парсит значения HTTP заголовка Subscription-Userinfo.
 * Формат: `upload=0; download=123; total=456; expire=1700000000`.
 */
private fun parseUserInfo(header: String?): UserInfo {
    if (header.isNullOrBlank()) return UserInfo(null, null, null)
    val values = header.split(';')
        .map { it.trim().split('=', limit = 2) }
        .filter { it.size == 2 }
        .associate { it[0].trim().lowercase() to it[1].trim().toLongOrNull() }

    val upload = values["upload"]
    val download = values["download"]
    val used = if (upload == null && download == null) null else (upload ?: 0) + (download ?: 0)
    val expire = values["expire"]?.takeIf { it > 0 }?.times(1000)
    return UserInfo(used, values["total"]?.takeIf { it > 0 }, expire)
}