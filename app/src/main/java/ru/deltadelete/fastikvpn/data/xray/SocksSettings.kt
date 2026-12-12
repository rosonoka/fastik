package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
@OptIn(ExperimentalSerializationApi::class)
data class SocksSettings(
    val auth: SocksAuth? = null,
    @JsonNames("accounts")
    val users: List<SocksUser>? = null,
    val udp: Boolean? = null,
    val ip: String? = null,
)

@Serializable
enum class SocksAuth {
    @SerialName("auth")
    Auth,
    @SerialName("noauth")
    NoAuth
}

@Serializable
data class SocksUser(
    val user: String? = null,
    @SerialName("pass")
    val password: String? = null
)