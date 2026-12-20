package ru.deltadelete.fastikvpn.ui.pages.routing

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.ui.graphics.vector.ImageVector
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.xray.Rule

enum class RuleAction(
    val tag: String,
    @StringRes val label: Int,
    val icon: ImageVector,
) {
    Proxy("proxy", R.string.rule_action_proxy, Icons.Rounded.VpnKey),
    Direct("direct", R.string.rule_action_direct, Icons.AutoMirrored.Rounded.ArrowForward),
    Block("block", R.string.rule_action_block, Icons.Rounded.Block);

    companion object {
        fun fromTag(tag: String?): RuleAction = entries.firstOrNull { it.tag == tag } ?: Proxy
    }
}

enum class RuleNetwork(val value: String?, @StringRes val label: Int) {
    All(null, R.string.rule_network_any),
    Tcp("tcp", R.string.rule_network_tcp),
    Udp("udp", R.string.rule_network_udp);

    companion object {
        fun fromValue(value: String?): RuleNetwork {
            val normalized = value?.trim()?.lowercase()
            return entries.firstOrNull { it.value == normalized } ?: All
        }
    }
}

data class ProtocolOption(val tag: String, val label: String)

/** Протоколы, которые Xray определяет через sniffing */
val RuleProtocolOptions = listOf(
    ProtocolOption("http", "HTTP"),
    ProtocolOption("tls", "TLS"),
    ProtocolOption("quic", "QUIC"),
    ProtocolOption("bittorrent", "BitTorrent"),
)

data class FieldError(@StringRes val res: Int, val arg: String? = null)

data class RuleDraftErrors(
    val domains: FieldError? = null,
    val ips: FieldError? = null,
    val port: FieldError? = null,
    val noConditions: Boolean = false,
) {
    val hasErrors: Boolean
        get() = domains != null || ips != null || port != null || noConditions
}

/**
 * Редактируемая копия [Rule].
 *
 * Все в виде строк, чтобы пользователь мог печатать
 * неполные значения, не затрагивая БД
 */
data class RuleDraft(
    val action: RuleAction = RuleAction.Proxy,
    val domains: String = "",
    val ips: String = "",
    val port: String = "",
    val network: RuleNetwork = RuleNetwork.All,
    val protocols: Set<String> = emptySet(),
) {
    private fun domainList() = domains.toEntries()
    private fun ipList() = ips.toEntries()

    private val hasConditions: Boolean
        get() = domainList().isNotEmpty()
                || ipList().isNotEmpty()
                || port.isNotBlank()
                || network != RuleNetwork.All
                || protocols.isNotEmpty()

    fun validate(): RuleDraftErrors = RuleDraftErrors(
        domains = domainList().firstNotNullOfOrNull(::validateDomain),
        ips = ipList().firstNotNullOfOrNull(::validateIp),
        port = validatePort(port),
        // Xray отклоняет правило без единого условия ("no effective fields")
        noConditions = !hasConditions,
    )

    /**
     * Переносит значения в [base], сохраняя поля, которых нет в UI
     * (sourcePort, sourceIP, user, attrs и т.д.).
     */
    fun toRule(base: Rule): Rule = base.copy(
        domain = domainList(),
        ip = ipList(),
        port = port.normalizedPort(),
        network = network.value,
        protocol = protocols.toList(),
        outboundTag = action.tag,
        balancerTag = null,
    )

    companion object {
        fun from(rule: Rule) = RuleDraft(
            action = RuleAction.fromTag(rule.outboundTag),
            domains = rule.domain.joinToString("\n"),
            ips = rule.ip.joinToString("\n"),
            port = rule.port.orEmpty(),
            network = RuleNetwork.fromValue(rule.network),
            protocols = rule.protocol.toSet(),
        )
    }
}

private fun String.toEntries(): List<String> =
    lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

private fun String.normalizedPort(): String? =
    trim().split(',').joinToString(",") { it.trim() }.ifBlank { null }

private val DomainPrefixes = listOf("domain:", "full:", "regexp:", "keyword:", "geosite:", "ext:")
private val GeoCode = Regex("^!?[A-Za-z0-9_-]+$")
private val PortPart = Regex("""^(\d{1,5})(?:-(\d{1,5}))?$""")

private fun validateDomain(line: String): FieldError? {
    val prefix = DomainPrefixes.firstOrNull { line.startsWith(it) }
    if (prefix == null) {
        // Без префикса - подстрока; двоеточие означает опечатку в префиксе
        return if (':' in line || line.any(Char::isWhitespace)) {
            FieldError(R.string.rule_error_domain_format, line)
        } else null
    }
    val body = line.removePrefix(prefix)
    if (body.isEmpty()) return FieldError(R.string.rule_error_domain_format, line)
    if (prefix == "regexp:") {
        return if (runCatching { Regex(body) }.isSuccess) null
        else FieldError(R.string.rule_error_regexp, line)
    }
    return if (prefix != "ext:" && body.any(Char::isWhitespace)) {
        FieldError(R.string.rule_error_domain_format, line)
    } else null
}

private fun validateIp(line: String): FieldError? {
    val error = FieldError(R.string.rule_error_ip, line)
    if (line.startsWith("geoip:")) {
        return if (GeoCode.matches(line.removePrefix("geoip:"))) null else error
    }
    if (line.startsWith("ext:")) {
        return if (line.length > 4 && line.none(Char::isWhitespace)) null else error
    }
    val parts = line.split('/')
    if (parts.size > 2) return error
    val address = parts[0]
    val isV4 = isIpv4(address)
    if (!isV4 && !isIpv6(address)) return error
    if (parts.size == 2) {
        val length = parts[1].toIntOrNull() ?: return error
        if (length !in 0..(if (isV4) 32 else 128)) return error
    }
    return null
}

private fun isIpv4(s: String): Boolean {
    val octets = s.split('.')
    return octets.size == 4 && octets.all { o ->
        o.isNotEmpty() && o.length <= 3 && o.all(Char::isDigit) && o.toInt() <= 255
    }
}

private fun isIpv6(s: String): Boolean =
    s.count { it == ':' } in 2..7 &&
            s.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }

private fun validatePort(raw: String): FieldError? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    for (part in text.split(',').map { it.trim() }) {
        val error = FieldError(R.string.rule_error_port, part)
        val match = PortPart.matchEntire(part) ?: return error
        val from = match.groupValues[1].toInt()
        val to = match.groupValues[2].ifEmpty { null }?.toInt() ?: from
        if (from !in 1..65535 || to !in 1..65535 || from > to) return error
    }
    return null
}