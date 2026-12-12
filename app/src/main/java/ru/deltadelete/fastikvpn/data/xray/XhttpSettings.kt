package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class XhttpSettings(
    val host: String? = null,
    val path: String? = null,
    val mode: XHttpMode? = null,
    /** Сырой блок extra, чтобы не плодить классы */
    val extra: JsonObject? = null,
)

@Serializable
enum class XHttpMode {
    @SerialName("auto")
    Auto,
    @SerialName("packet-up")
    PacketUp,
    @SerialName("stream-up")
    StreamUp,
    @SerialName("stream-one")
    StreamOne,
}