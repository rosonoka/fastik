package ru.deltadelete.fastikvpn.data.xray.builder

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import ru.deltadelete.fastikvpn.data.settings.SettingsRepository
import ru.deltadelete.fastikvpn.data.settings.WarpSettings
import ru.deltadelete.fastikvpn.data.settings.isActive
import ru.deltadelete.fastikvpn.data.xray.Dns
import ru.deltadelete.fastikvpn.data.xray.Inbound
import ru.deltadelete.fastikvpn.data.xray.LogConfig
import ru.deltadelete.fastikvpn.data.xray.LogLevel
import ru.deltadelete.fastikvpn.data.xray.MasqueSettings
import ru.deltadelete.fastikvpn.data.xray.MasqueTransportSettings
import ru.deltadelete.fastikvpn.data.xray.Network
import ru.deltadelete.fastikvpn.data.xray.Outbound
import ru.deltadelete.fastikvpn.data.xray.Policy
import ru.deltadelete.fastikvpn.data.xray.Routing
import ru.deltadelete.fastikvpn.data.xray.Rule
import ru.deltadelete.fastikvpn.data.xray.Security
import ru.deltadelete.fastikvpn.data.xray.Sockopt
import ru.deltadelete.fastikvpn.data.xray.SocksAuth
import ru.deltadelete.fastikvpn.data.xray.SocksSettings
import ru.deltadelete.fastikvpn.data.xray.StreamSettings
import ru.deltadelete.fastikvpn.data.xray.TlsSettings
import ru.deltadelete.fastikvpn.data.xray.WarpConfig
import ru.deltadelete.fastikvpn.data.xray.XrayConfig
import ru.deltadelete.fastikvpn.data.xray.XrayJson
import ru.deltadelete.fastikvpn.database.dao.ConnectionDao
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import javax.inject.Inject
import javax.inject.Singleton

/** Теги outbound-ов. Правила маршрутизации в UI (RuleAction) ссылаются на proxy, direct и block. */
internal const val PROXY_TAG = "proxy"
internal const val WARP_TAG = "warp"

private const val WARP_ENDPOINT = "162.159.198.2"
private const val WARP_PORT = 443
private val WARP_REMOTE_DNS = listOf("1.1.1.1", "2606:4700:4700::1111")

private const val SOCKS_TAG = "inbound-socks"
private const val SOCKS_ADDRESS = "127.0.0.1"
private const val SOCKS_PORT = 1080

@Singleton
class DefaultXrayConfigBuilder @Inject constructor(
    private val settings: SettingsRepository,
    private val connectionDao: ConnectionDao,
    private val routingProfileDao: RoutingProfileDao,
) : XrayConfigBuilder {

    override suspend fun build(): Result<XrayConfig> {
        return try {
            val connection = connectionDao.getOnce(settings.currentConnectionId.first())
                ?: return Result.failure(XrayConfigException.NoConnection())
            val routing = routingProfileDao.getOnce(settings.currentRoutingProfileId.first())?.profile
                ?: Routing()

            Result.success(
                assemble(
                    proxy = connection.outbound,
                    routing = routing,
                    dns = settings.dns.first(),
                    warp = settings.warp.first(),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun toJson(config: XrayConfig): String = XrayJson.encodeToString(config)
}

internal fun assemble(
    proxy: Outbound,
    routing: Routing,
    dns: Dns,
    warp: WarpSettings,
): XrayConfig {
    val useWarp = warp.isActive

    val main = proxy.withTag(PROXY_TAG).let { if (useWarp) it.withDialerProxy(WARP_TAG) else it }

    val outbounds = buildList<Outbound> {
        add(main)
        if (useWarp) add(warpOutbound(warp))
        add(Outbound.Direct)
        add(Outbound.Block)
    }
    val tags = outbounds.mapNotNull { it.tag }.toSet()

    return XrayConfig(
        log = LogConfig(loglevel = LogLevel.Info, access = "none"),
        outbounds = outbounds,
        inbounds = listOf(
            Inbound.Socks(
                tag = SOCKS_TAG,
                address = SOCKS_ADDRESS,
                port = SOCKS_PORT,
                settings = SocksSettings(auth = SocksAuth.NoAuth, udp = true, ip = SOCKS_ADDRESS)
            ),
            Inbound.Tun()
        ),
        routing = routing.copy(rules = routing.rules.filter { it.isUsable(tags) }),
        dns = dns,
        policy = Policy.SYSTEM_STATS_ENABLED,
    )
}

private fun warpOutbound(warp: WarpSettings) = Outbound.Masque(
    tag = WARP_TAG,
    settings = MasqueSettings(
        address = WARP_ENDPOINT,
        port = WARP_PORT,
        remoteDNS = WARP_REMOTE_DNS,
    ),
    streamSettings = StreamSettings(
        method = Network.Masque,
        security = Security.Tls,
        tlsSettings = TlsSettings(
            serverName = warp.sni.trim(),
            alpn = listOf(warp.transport.alpn),
        ),
        masqueSettings = MasqueTransportSettings(
            warp = WarpConfig(
                privateKey = warp.privateKey.trim(),
                publicKey = warp.publicKey.trim(),
                address = warp.addresses.map { it.trim() },
            )
        )
    )
)

private fun Outbound.withTag(tag: String): Outbound = when (this) {
    is Outbound.Vless -> copy(tag = tag)
    is Outbound.Masque -> copy(tag = tag)
    Outbound.Direct, Outbound.Block -> this
}

/** Делает копию outbound, в котором подключение пойдет через [tag] (dialerProxy). */
private fun Outbound.withDialerProxy(tag: String): Outbound = when (this) {
    is Outbound.Vless -> copy(streamSettings = (streamSettings ?: StreamSettings()).withDialerProxy(tag))
    is Outbound.Masque -> copy(streamSettings = streamSettings.withDialerProxy(tag))
    Outbound.Direct, Outbound.Block -> this
}

private fun StreamSettings.withDialerProxy(tag: String): StreamSettings =
    copy(sockopt = (sockopt ?: Sockopt()).copy(dialerProxy = tag))

/**
 * Xray отклоняет весь конфиг, если в нем есть правило без условий или со ссылкой на
 * несуществующий outbound. Такие правила пропускаем, чтобы одно битое правило не ломало подключение.
 */
private fun Rule.isUsable(outboundTags: Set<String>): Boolean {
    val hasCondition = domain.isNotEmpty() || ip.isNotEmpty() || port != null ||
            sourcePort != null || network != null || sourceIP.isNotEmpty() ||
            localIP.isNotEmpty() || user.isNotEmpty() || vlessRoute != null ||
            inboundTag.isNotEmpty() || protocol.isNotEmpty() || attrs.isNotEmpty() ||
            process.isNotEmpty()
    val hasTarget = outboundTag?.let { it in outboundTags } ?: (balancerTag != null)
    return hasCondition && hasTarget
}

@Module
@InstallIn(SingletonComponent::class)
abstract class XrayConfigModule {
    @Binds
    abstract fun bindXrayConfigBuilder(impl: DefaultXrayConfigBuilder): XrayConfigBuilder
}