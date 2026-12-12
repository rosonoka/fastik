package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

@Serializable
data class XrayConfig(
    val log: LogConfig? = null,
    val inbounds: List<Inbound>? = null,
    val outbounds: List<Outbound>,
    /** Null для отключения */
    @EncodeDefault
    val stats: Stats? = Stats(),
    @EncodeDefault
    val dns: Dns? = Dns()
)

val XrayJson = Json {
    explicitNulls = false
    encodeDefaults = false
    ignoreUnknownKeys = true
    prettyPrint = true
}

@Serializable
data class LogConfig(
    val loglevel: String? = null, // debug | info | warning | error | none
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