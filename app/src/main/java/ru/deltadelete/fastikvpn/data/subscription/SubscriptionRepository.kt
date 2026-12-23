package ru.deltadelete.fastikvpn.data.subscription

import android.net.Uri
import ru.deltadelete.fastikvpn.database.dao.ConnectionDao
import ru.deltadelete.fastikvpn.database.dao.SubscriptionDao
import ru.deltadelete.fastikvpn.database.entity.Connection
import ru.deltadelete.fastikvpn.database.entity.Subscription
import ru.deltadelete.fastikvpn.network.SubscriptionException
import ru.deltadelete.fastikvpn.network.SubscriptionFetcher
import javax.inject.Inject
import javax.inject.Singleton

/** Что пользователь вставил в диалог импорта. */
sealed interface ImportInput {
    data class SubscriptionUrl(val url: String) : ImportInput
    data class Links(val links: List<String>) : ImportInput
    data object Invalid : ImportInput
}

fun classifyImport(text: String): ImportInput {
    val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    return when {
        lines.isEmpty() -> ImportInput.Invalid
        lines.size == 1 && isHttpUrl(lines[0]) -> ImportInput.SubscriptionUrl(lines[0])
        else -> ImportInput.Links(lines)
    }
}

fun isHttpUrl(value: String): Boolean {
    val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return false
    return uri.scheme?.lowercase() in setOf("http", "https") && !uri.host.isNullOrEmpty()
}

@Singleton
class SubscriptionRepository @Inject constructor(
    private val subscriptionDao: SubscriptionDao,
    private val connectionDao: ConnectionDao,
    private val fetcher: SubscriptionFetcher,
    private val parser: ShareLinkParser,
) {
    /** Скачивает подписку и сохраняет её. Если загрузка не удалась, ничего не создаётся. */
    suspend fun addSubscription(name: String, url: String): Int {
        val normalized = url.trim()
        if (!isHttpUrl(normalized)) throw SubscriptionException(SubscriptionException.Kind.InvalidUrl)
        if (subscriptionDao.countByUrl(normalized) > 0) throw SubscriptionException(
            SubscriptionException.Kind.Duplicate
        )

        val payload = fetcher.fetch(normalized)
        val connections = toConnections(payload.links)

        val subscription = Subscription(
            name = name.trim().ifEmpty { payload.title ?: Uri.parse(normalized).host.orEmpty() },
            url = normalized,
            updatedAt = System.currentTimeMillis(),
            usedBytes = payload.usedBytes,
            totalBytes = payload.totalBytes,
            expireAt = payload.expireAt,
        )
        return subscriptionDao.addWithConnections(subscription, connections)
    }

    /** Обновляет подписку по сети. */
    suspend fun refresh(id: Int): Int {
        val current = subscriptionDao.getOnce(id) ?: return 0
        val payload = fetcher.fetch(current.url)
        val connections = toConnections(payload.links)

        return subscriptionDao.applySync(
            current.copy(
                updatedAt = System.currentTimeMillis(),
                usedBytes = payload.usedBytes,
                totalBytes = payload.totalBytes,
                expireAt = payload.expireAt,
            ),
            connections,
        )
    }

    /** Добавляет отдельные ссылки как подключения "вручную". */
    suspend fun importLinks(links: List<String>): Int {
        val added = connectionDao.addManual(toConnections(links))
        return added
    }

    private fun toConnections(links: List<String>): List<Connection> {
        val connections = links
            .mapNotNull { raw -> parser.parse(raw)?.let { raw.substringBefore('#') to it } }
            .distinctBy { (key, _) -> key }
            .mapIndexed { index, (key, parsed) ->
                Connection(
                    name = parsed.name,
                    host = parsed.host,
                    port = parsed.port,
                    link = key,
                    position = index,
                    outbound = parsed.outbound,
                )
            }
        if (connections.isEmpty()) throw SubscriptionException(SubscriptionException.Kind.Empty)
        return connections
    }

    suspend fun addOrRefresh(name: String, url: String): Int {
        val existing = subscriptionDao.getByUrl(url.trim())
        return if (existing != null) refresh(existing.id) else addSubscription(name, url)
    }
}