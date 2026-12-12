package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class WsSettings(
    val host: String? = null,
    val path: String? = null,
    val headers: Map<String, String>? = null,
    val heartbeatPeriod: Int? = null,
)