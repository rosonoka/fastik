package ru.deltadelete.fastikvpn.data.subscription

import android.net.Uri
import ru.deltadelete.fastikvpn.data.xray.Outbound
import androidx.core.net.toUri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.deltadelete.fastikvpn.data.xray.Network
import ru.deltadelete.fastikvpn.data.xray.RealitySettings
import ru.deltadelete.fastikvpn.data.xray.Security
import ru.deltadelete.fastikvpn.data.xray.StreamSettings
import ru.deltadelete.fastikvpn.data.xray.TlsSettings
import ru.deltadelete.fastikvpn.data.xray.VlessSettings
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedConnection(
    val name: String,
    val host: String,
    val port: Int,
    val outbound: Outbound,
)

interface ShareLinkParser {
    /** null - ссылка не поддерживается или некорректна */
    fun parse(link: String): ParsedConnection?
}

/** Разобранная ссылка вида scheme://userInfo@host:port?params#name */
internal data class ShareLink(
    val scheme: String,
    val userInfo: String?,
    val host: String,
    val port: Int,
    val params: Map<String, String>,
    val name: String,
)

internal fun parseShareLink(link: String): ShareLink? {
    val uri = runCatching {
        link.substringBefore('#').toUri()
    }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    val host = uri.host?.removeSurrounding("[", "]")?.takeIf {
        it.isNotEmpty()
    } ?: return null
    val port = uri.port.takeIf {
        it in 1..65535
    } ?: return null
    val params = runCatching {
        uri.queryParameterNames.associateWith { uri.getQueryParameter(it).orEmpty() }
    }.getOrDefault(emptyMap())
    val name = Uri.decode(link.substringAfter('#', "")).trim().ifEmpty { "$host:$port" }
    return ShareLink(scheme, uri.userInfo, host, port, params, name)
}

@Singleton
class DefaultShareLinkParser @Inject constructor() : ShareLinkParser {
    override fun parse(link: String): ParsedConnection? {
        val share = parseShareLink(link) ?: return null
        val outbound: Outbound = when (share.scheme) {
            "vless" -> toVless(share)
            else -> null
        } ?: return null
        return ParsedConnection(share.name, share.host, share.port, outbound)
    }

    /**
     * vless://uuid@host:port?type=tcp&security=reality&sni=...&pbk=...&sid=...&fp=...&flow=...#name
     *
     * Поддерживается транспорт tcp (raw) с security none / tls / reality.
     * Остальное возвращает null (подключение пропускается, а не импортируется с потерей настроек).
     */
    private fun toVless(share: ShareLink): Outbound.Vless? {
        val params = share.params
        val id = share.userInfo?.takeIf { it.isNotBlank() } ?: return null

        val type = (params["type"] ?: "tcp").lowercase()
        if (type != "tcp" && type != "raw") return null
        if (params["headerType"].equals("http", ignoreCase = true)) return null

        val security = when ((params["security"] ?: "none").lowercase()) {
            "", "none" -> Security.None
            "tls" -> Security.Tls
            "reality" -> Security.Reality
            else -> return null
        }

        val sni = params["sni"].orNullIfBlank()
        val fingerprint = params["fp"].orNullIfBlank()

        val tls = if (security == Security.Tls) {
            TlsSettings(
                serverName = sni,
                fingerprint = fingerprint,
                alpn = params["alpn"]
                    ?.split(',')
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?.takeIf { it.isNotEmpty() },
                allowInsecure = if (params.flag("allowInsecure") || params.flag("insecure")) true else null,
            )
        } else null

        val reality = if (security == Security.Reality) {
            // В RealitySettings публичный ключ называется password; без него подключение невозможно
            val publicKey = params["pbk"].orNullIfBlank() ?: return null
            RealitySettings(
                serverName = sni ?: share.host,
                password = publicKey,
                shortId = params["sid"].orEmpty(),
                fingerprint = fingerprint ?: "chrome",
                spiderX = params["spx"].orNullIfBlank(),
                mldsa65Verify = params["pqv"].orNullIfBlank(),
            )
        } else null

        return Outbound.Vless(
            settings = VlessSettings(
                address = share.host,
                port = share.port,
                id = id,
                // flow допустим только для raw + tls/reality (по документации модели)
                flow = params["flow"].orNullIfBlank()?.takeIf { security != Security.None },
                encryption = params["encryption"].orNullIfBlank() ?: "none",
            ),
            streamSettings = StreamSettings(
                method = Network.Raw,
                security = security,
                tlsSettings = tls,
                realitySettings = reality,
            ),
        )
    }

    private fun String?.orNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun Map<String, String>.flag(key: String): Boolean =
        this[key] == "1" || this[key].equals("true", ignoreCase = true)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ShareLinkModule {
    @Binds
    abstract fun bindShareLinkParser(impl: DefaultShareLinkParser): ShareLinkParser
}