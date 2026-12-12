package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable

@Serializable
data class MasqueSettings(
    val address: String,
    @EncodeDefault
    val port: Int = 443,
    /** Только IP */
    val remoteDNS: List<String>? = null,
)