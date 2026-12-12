package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Usage {
    @SerialName("encipherment") Encipherment,
    @SerialName("verify") Verify,
    @SerialName("issue") Issue,
}