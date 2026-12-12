package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class Certificate(
    val ocspStapling: Int? = null,
    val oneTimeLoading: Boolean? = null,
    val usage: Usage? = null,
    /** Только при usage = issue */
    val buildChain: Boolean? = null,
    val certificate: List<String>? = null,
    val certificateFile: String? = null,
    val key: List<String>? = null,
    val keyFile: String? = null,
)