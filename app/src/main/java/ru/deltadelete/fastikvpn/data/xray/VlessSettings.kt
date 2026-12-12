package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable

@Serializable
data class VlessSettings(
    val address: String,
    @EncodeDefault
    val port: Int = 443,
    val id: String,
    /** "xtls-rprx-vision" только для raw(tcp) + tls/reality. Для остальных транспортов — null. */
    val flow: String? = null,
    @EncodeDefault
    val encryption: String = "none",
    val level: Int? = null,
)