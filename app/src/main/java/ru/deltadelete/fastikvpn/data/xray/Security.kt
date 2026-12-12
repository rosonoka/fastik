package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * В зависимости от выбранного, используется значение следующих полей в [StreamSettings]:
 * - Tls -> tlsSettings
 * - Reality -> realitySettings
 * - None -> ничего
 */
@Serializable
enum class Security {
    @SerialName("none") None,
    @SerialName("tls") Tls,
    @SerialName("reality") Reality,
}