package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class GrpcSettings(
    val serviceName: String? = null,
    val authority: String? = null,
    val multiMode: Boolean? = null,
)