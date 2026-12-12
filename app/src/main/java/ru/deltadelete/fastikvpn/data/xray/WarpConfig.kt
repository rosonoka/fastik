package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class WarpConfig(
    val privateKey: String,
    val publicKey: String,
    val address: List<String> = emptyList(),
)