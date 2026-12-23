package ru.deltadelete.fastikvpn.data.settings

import kotlinx.serialization.Serializable
import ru.deltadelete.fastikvpn.ui.pages.routing.isIpv4
import ru.deltadelete.fastikvpn.ui.pages.routing.isIpv6

/** Транспорт до WARP: определяет ALPN в TLS-рукопожатии. */
@Serializable
enum class WarpTransport(val alpn: String) {
    Http2("h2"),
    Http3("h3"),
}

/** Настройки подключения через Cloudflare WARP. */
@Serializable
data class WarpSettings(
    val enabled: Boolean = false,
    val transport: WarpTransport = WarpTransport.Http3,
    val sni: String = DEFAULT_SNI,
    val privateKey: String = "",
    val publicKey: String = "",
    /** Адреса интерфейса WARP (CIDR). */
    val addresses: List<String> = listOf(DEFAULT_ADDRESS),
) {
    companion object {
        const val DEFAULT_SNI = "www.apple.com"
        const val DEFAULT_ADDRESS = "172.16.0.2/32"
    }
}

enum class WarpField { Sni, PrivateKey, PublicKey, Addresses }

private val KeyRegex = Regex("^[A-Za-z0-9+/_-]{16,}={0,2}$")

/** Чек правильности */
fun WarpSettings.invalidFields(): Set<WarpField> = buildSet {
    if (sni.isBlank() || sni.any(Char::isWhitespace) || '/' in sni) add(WarpField.Sni)
    if (!KeyRegex.matches(privateKey.trim())) add(WarpField.PrivateKey)
    if (!KeyRegex.matches(publicKey.trim())) add(WarpField.PublicKey)
    if (addresses.isEmpty() || addresses.any { !isValidInterfaceAddress(it) }) add(WarpField.Addresses)
}

/** WARP включен пользователем и корректно настроен. */
val WarpSettings.isActive: Boolean
    get() = enabled && invalidFields().isEmpty()

private fun isValidInterfaceAddress(value: String): Boolean {
    val parts = value.trim().split('/')
    if (parts.size > 2) return false
    val address = parts[0]
    val isV4 = isIpv4(address)
    if (!isV4 && !isIpv6(address)) return false
    if (parts.size == 2) {
        val length = parts[1].toIntOrNull() ?: return false
        if (length !in 0..(if (isV4) 32 else 128)) return false
    }
    return true
}
