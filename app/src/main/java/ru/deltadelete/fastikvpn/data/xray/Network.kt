package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Network {
    @SerialName("raw") Raw,
    @SerialName("xhttp") Xhttp,
    @SerialName("ws") Ws,
    @SerialName("grpc") Grpc,
    @SerialName("httpupgrade") HttpUpgrade,
    @SerialName("kcp") Kcp,
    @SerialName("hysteria") Hysteria,
    @SerialName("masque") Masque,
}