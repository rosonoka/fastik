package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("protocol")
sealed interface Inbound {
    val tag: String?
    @SerialName("listen")
    val address: String?
    val port: Int?

    @Serializable
    @SerialName("socks")
    data class Socks(
        override val tag: String? = "proxy-inbound",
        @SerialName("listen")
        override val address: String? = null,
        override val port: Int? = null,
        val settings: SocksSettings
    ) : Inbound

    @Serializable
    @SerialName("tun")
    data class Tun(
        @EncodeDefault
        override val tag: String = "tun-in",
        override val address: String? = null,
        @EncodeDefault
        override val port: Int = 0,
        @EncodeDefault
        val settings: TunSettings = TunSettings(
            name = "xray0",
            mtu = 1500
        ),
        @EncodeDefault
        val sniffing: Sniffing = Sniffing(true)
    ) : Inbound
}

@Serializable
data class TunSettings(
    val name: String? = null,
    val mtu: Int? = null
)

@Serializable
data class Sniffing(
    val enabled: Boolean? = null,
    @EncodeDefault
    val destOverride: List<String>? = listOf("http", "tls", "quic")
)