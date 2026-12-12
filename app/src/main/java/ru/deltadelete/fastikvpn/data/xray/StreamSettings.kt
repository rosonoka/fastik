package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StreamSettings(
    /** Транспорт. В актуальной документации ключ называется "method" (раньше был "network"). */
    @SerialName("method")
    val method: Network? = null,
    val security: Security? = null,

    val tlsSettings: TlsSettings? = null,
    val realitySettings: RealitySettings? = null,

    val xhttpSettings: XhttpSettings? = null,
    val wsSettings: WsSettings? = null,
    val grpcSettings: GrpcSettings? = null,
    val masqueSettings: MasqueTransportSettings? = null,
    val sockopt: Sockopt? = null
) {
    init {
        if (security == Security.Tls) requireNotNull(tlsSettings) { "tlsSettings required for security=tls" }
        if (security == Security.Reality) requireNotNull(realitySettings) { "realitySettings required for security=reality" }
    }
}