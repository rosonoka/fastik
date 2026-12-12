package ru.deltadelete.fastikvpn.service

import ru.deltadelete.fastikvpn.R

class VpnException(
    val error: VpnErrorKind,
    cause: Throwable? = null,
) : Exception(cause?.message, cause)

enum class VpnErrorKind {
    InvalidServerLink,
    BadConfig,
    CoreStartFailed,
    ServerUnreachable,
    Unknown,
    TunnelCreationFailed;

    fun toStringId(): Int {
        return when (this) {
            InvalidServerLink -> R.string.error_kind_invalid_server_link
            BadConfig -> R.string.error_kind_bad_config
            CoreStartFailed -> R.string.error_kind_core_start_failed
            ServerUnreachable -> R.string.error_kind_server_unreachable
            Unknown -> R.string.error_kind_unknown
            TunnelCreationFailed -> R.string.error_kind_tunnel_creation_failed
        }
    }
}