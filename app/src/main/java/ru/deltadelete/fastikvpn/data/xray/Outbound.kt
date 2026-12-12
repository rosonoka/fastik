package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("protocol")
sealed interface Outbound {
    val tag: String?
    val sendThrough: String?
    val targetStrategy: TargetStrategy?
    val streamSettings: StreamSettings?

    @Serializable
    @SerialName("vless")
    data class Vless(
        val settings: VlessSettings,
        override val tag: String? = "proxy",
        override val sendThrough: String? = null,
        override val targetStrategy: TargetStrategy? = null,
        override val streamSettings: StreamSettings? = null,
    ) : Outbound

    @Serializable
    @SerialName("masque")
    data class Masque(
        val settings: MasqueSettings,
        override val streamSettings: StreamSettings,
        override val tag: String? = "proxy",
        override val sendThrough: String? = null,
        override val targetStrategy: TargetStrategy? = null,
    ) : Outbound {
        init {
            require(streamSettings.method == Network.Masque) {
                "MASQUE outbound requires method = masque"
            }
            require(streamSettings.security == Security.Tls) {
                "MASQUE outbound requires security = tls"
            }
        }
    }

    @Serializable
    @SerialName("freedom")
    object Direct : Outbound {
        override val tag: String = "direct"
        override val sendThrough: String? = null
        override val targetStrategy: TargetStrategy? = null
        override val streamSettings: StreamSettings? = null
    }

    @Serializable
    @SerialName("blackhole")
    object Block : Outbound {
        override val tag: String = "block"
        override val sendThrough: String? = null
        override val targetStrategy: TargetStrategy? = null
        override val streamSettings: StreamSettings? = null
    }
}

