package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class RealitySettings(
    val serverName: String,
    val password: String,
    val shortId: String = "",
    val fingerprint: String = "chrome",
    val spiderX: String? = null,
    val mldsa65Verify: String? = null,
)