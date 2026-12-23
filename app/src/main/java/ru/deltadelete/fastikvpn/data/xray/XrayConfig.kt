package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class XrayConfig(
    val log: LogConfig? = null,
    val inbounds: List<Inbound>? = null,
    val outbounds: List<Outbound>,
    /** Null для отключения */
    @EncodeDefault
    val stats: Stats? = Stats(),
    @EncodeDefault
    val dns: Dns? = Dns(),
    val routing: Routing? = null,
    val policy: Policy? = null,
) {
    /**
     * Находит конечный тег outbound-подключения, проходя по цепочке dialerProxy.
     *
     * @param startTag Тег начального outbound. Если null, берётся первый элемент из списка outbounds.
     * @return Тег конечного outbound, который фактически отправляет трафик в сеть, или null, если теги не заданы.
     */
    fun resolveTerminalOutboundTag(startTag: String? = null): String? {
        if (outbounds.isEmpty()) return null

        val outboundByTag = outbounds
            .filter { !it.tag.isNullOrBlank() }
            .associateBy { it.tag!! }

        var current: Outbound? = if (startTag != null) {
            outboundByTag[startTag]
        } else {
            outbounds.firstOrNull()
        }

        val visitedTags = mutableSetOf<String>()

        while (current != null) {
            val currentTag = current.tag ?: return null

            if (!visitedTags.add(currentTag)) {
                return currentTag
            }

            val nextTag = current.streamSettings?.sockopt?.dialerProxy
            if (nextTag.isNullOrBlank()) {
                return currentTag
            }

            current = outboundByTag[nextTag] ?: return nextTag
        }

        return null
    }
}

val XrayJson = Json {
    explicitNulls = false
    encodeDefaults = false
    ignoreUnknownKeys = true
    prettyPrint = true
}

@Serializable
data class LogConfig(
    val loglevel: LogLevel? = null,
    val access: String? = null,
    val error: String? = null,
)

@Serializable
data class Dns(
    @EncodeDefault
    val servers: List<String> = listOf("1.1.1.1", "8.8.8.8"),
)

/**
 * Пока что не xray не имеет настроек статистики, но для ее работы нужно присутствие пустого объекта в json
 */
@Serializable
class Stats