package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class MasqueTransportSettings(
    /** :authority запроса. Приоритет: host > serverName > address */
    val host: String? = null,
    /** По умолчанию /.well-known/masque/ip/{target}/{ipproto}/ */
    val path: String? = null,
    /** HTTP Basic. Не может содержать ':' и не сочетается с warp */
    val user: String? = null,
    val pass: String? = null,
    val headers: Map<String, String>? = null,
    /**
     * Подключение к Cloudflare WARP
     *
     * При использовании host фолбечится на cloudflareaccess.com, path - "/", user и pass не используются
     */
    val warp: WarpConfig? = null,
)