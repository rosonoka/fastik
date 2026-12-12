package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class Sockopt(
    val dialerProxy: String? = null,
    // TODO: Добить
)