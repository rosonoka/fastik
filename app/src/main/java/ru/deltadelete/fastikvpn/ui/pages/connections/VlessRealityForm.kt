package ru.deltadelete.fastikvpn.ui.pages.connections

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.subscription.ParsedConnection
import ru.deltadelete.fastikvpn.data.xray.Network
import ru.deltadelete.fastikvpn.data.xray.Outbound
import ru.deltadelete.fastikvpn.data.xray.RealitySettings
import ru.deltadelete.fastikvpn.data.xray.Security
import ru.deltadelete.fastikvpn.data.xray.StreamSettings
import ru.deltadelete.fastikvpn.data.xray.VlessSettings
import ru.deltadelete.fastikvpn.database.entity.Connection
import ru.deltadelete.fastikvpn.ui.pages.routing.FieldError

enum class VlessFlow(val value: String?, @StringRes val label: Int) {
    None(null, R.string.flow_none),
    Vision("xtls-rprx-vision", R.string.flow_vision),
}

private val Fingerprints = listOf(
    "chrome", "firefox", "safari", "ios", "android", "edge", "360", "qq", "random", "randomized"
)

/** Публичный ключ x25519 в base64url без паддинга, 43 символа. */
private val PublicKeyRegex = Regex("^[A-Za-z0-9_-]{43}$")

/** Hex-строка четной длины, до 16 символов (может быть пустой). */
private val ShortIdRegex = Regex("^([0-9a-fA-F]{2}){0,8}$")

data class VlessRealityDraft(
    override val name: String = "",
    val address: String = "",
    val port: String = "443",
    val uuid: String = "",
    val flow: VlessFlow = VlessFlow.Vision,
    val serverName: String = "",
    val publicKey: String = "",
    val shortId: String = "",
    val fingerprint: String = "chrome",
    val spiderX: String = "",
    val mldsa65Verify: String = "",
    /**
     * Исходный outbound при редактировании: из него сохраняются поля, которых нет в форме
     * (tag, sendThrough, targetStrategy, encryption, level, sockopt).
     */
    private val base: Outbound.Vless? = null,
) : ConnectionDraft {

    override fun validate(): Map<String, FieldError> = buildMap {
        val host = address.trim()
        if (host.isEmpty() || host.any(Char::isWhitespace) || '/' in host) {
            put(ADDRESS, FieldError(R.string.form_error_address))
        }
        if (port.trim().toIntOrNull() !in 1..65535) {
            put(PORT, FieldError(R.string.form_error_port))
        }
        if (uuid.isBlank() || uuid.any(Char::isWhitespace)) {
            put(UUID, FieldError(R.string.form_error_uuid))
        }
        if (serverName.isBlank() || serverName.any(Char::isWhitespace)) {
            put(SERVER_NAME, FieldError(R.string.form_error_server_name))
        }
        if (!PublicKeyRegex.matches(publicKey.trim())) {
            put(PUBLIC_KEY, FieldError(R.string.form_error_public_key))
        }
        if (!ShortIdRegex.matches(shortId.trim())) {
            put(SHORT_ID, FieldError(R.string.form_error_short_id))
        }
        val spx = spiderX.trim()
        if (spx.isNotEmpty() && !spx.startsWith("/")) {
            put(SPIDER_X, FieldError(R.string.form_error_spider_x))
        }
    }

    override fun build(): ParsedConnection {
        val host = address.trim()
        val portNumber = port.trim().toInt()

        val settings = base?.settings?.copy(
            address = host, port = portNumber, id = uuid.trim(), flow = flow.value
        ) ?: VlessSettings(address = host, port = portNumber, id = uuid.trim(), flow = flow.value)

        val reality = RealitySettings(
            serverName = serverName.trim(),
            password = publicKey.trim(),
            shortId = shortId.trim(),
            fingerprint = fingerprint,
            spiderX = spiderX.trim().ifEmpty { null },
            mldsa65Verify = mldsa65Verify.trim().ifEmpty { null },
        )
        val stream = base?.streamSettings?.copy(realitySettings = reality)
            ?: StreamSettings(method = Network.Raw, security = Security.Reality, realitySettings = reality)

        val outbound = base?.copy(settings = settings, streamSettings = stream)
            ?: Outbound.Vless(settings = settings, streamSettings = stream)

        return ParsedConnection(
            name = name.trim().ifEmpty { "$host:$portNumber" },
            host = host,
            port = portNumber,
            outbound = outbound,
        )
    }

    companion object {
        const val ADDRESS = "address"
        const val PORT = "port"
        const val UUID = "uuid"
        const val SERVER_NAME = "serverName"
        const val PUBLIC_KEY = "publicKey"
        const val SHORT_ID = "shortId"
        const val SPIDER_X = "spiderX"
    }
}

object VlessRealityForm : ConnectionFormSpec {
    override val id = "vless-reality"
    override val label = R.string.form_vless_reality

    override fun newDraft(): ConnectionDraft = VlessRealityDraft()

    override fun fromConnection(connection: Connection): ConnectionDraft? {
        val vless = connection.outbound as? Outbound.Vless ?: return null
        val stream = vless.streamSettings ?: return null
        val reality = stream.realitySettings ?: return null
        if (stream.security != Security.Reality || (stream.method ?: Network.Raw) != Network.Raw) return null

        return VlessRealityDraft(
            name = connection.name,
            address = vless.settings.address,
            port = vless.settings.port.toString(),
            uuid = vless.settings.id,
            flow = VlessFlow.entries.firstOrNull { it.value == vless.settings.flow } ?: VlessFlow.None,
            serverName = reality.serverName,
            publicKey = reality.password,
            shortId = reality.shortId,
            fingerprint = reality.fingerprint,
            spiderX = reality.spiderX.orEmpty(),
            mldsa65Verify = reality.mldsa65Verify.orEmpty(),
            base = vless,
        )
    }

    @Composable
    override fun Fields(
        draft: ConnectionDraft,
        errors: Map<String, FieldError>,
        onChange: (ConnectionDraft) -> Unit,
    ) {
        val d = draft as? VlessRealityDraft ?: return

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FormTextField(
                value = d.name,
                onValueChange = { onChange(d.copy(name = it)) },
                label = stringResource(R.string.form_field_name),
                hint = stringResource(R.string.form_hint_name),
            )
            FormTextField(
                value = d.address,
                onValueChange = { onChange(d.copy(address = it)) },
                label = stringResource(R.string.form_field_address),
                error = errors[VlessRealityDraft.ADDRESS],
                keyboardType = KeyboardType.Uri,
            )
            FormTextField(
                value = d.port,
                onValueChange = { onChange(d.copy(port = it)) },
                label = stringResource(R.string.form_field_port),
                error = errors[VlessRealityDraft.PORT],
                keyboardType = KeyboardType.Number,
            )
            FormTextField(
                value = d.uuid,
                onValueChange = { onChange(d.copy(uuid = it)) },
                label = stringResource(R.string.form_field_uuid),
                error = errors[VlessRealityDraft.UUID],
                keyboardType = KeyboardType.Ascii,
            )
            DropdownField(
                label = stringResource(R.string.form_field_flow),
                options = VlessFlow.entries,
                selected = d.flow,
                optionLabel = { stringResource(it.label) },
                onSelect = { onChange(d.copy(flow = it)) },
            )
            FormTextField(
                value = d.serverName,
                onValueChange = { onChange(d.copy(serverName = it)) },
                label = stringResource(R.string.form_field_server_name),
                hint = stringResource(R.string.form_hint_server_name),
                error = errors[VlessRealityDraft.SERVER_NAME],
                keyboardType = KeyboardType.Uri,
            )
            FormTextField(
                value = d.publicKey,
                onValueChange = { onChange(d.copy(publicKey = it)) },
                label = stringResource(R.string.form_field_public_key),
                error = errors[VlessRealityDraft.PUBLIC_KEY],
                keyboardType = KeyboardType.Ascii,
            )
            FormTextField(
                value = d.shortId,
                onValueChange = { onChange(d.copy(shortId = it)) },
                label = stringResource(R.string.form_field_short_id),
                hint = stringResource(R.string.form_hint_short_id),
                error = errors[VlessRealityDraft.SHORT_ID],
                keyboardType = KeyboardType.Ascii,
            )
            DropdownField(
                label = stringResource(R.string.form_field_fingerprint),
                options = Fingerprints,
                selected = d.fingerprint,
                optionLabel = { it },
                onSelect = { onChange(d.copy(fingerprint = it)) },
            )
            FormTextField(
                value = d.spiderX,
                onValueChange = { onChange(d.copy(spiderX = it)) },
                label = stringResource(R.string.form_field_spider_x),
                error = errors[VlessRealityDraft.SPIDER_X],
                keyboardType = KeyboardType.Uri,
            )
            FormTextField(
                value = d.mldsa65Verify,
                onValueChange = { onChange(d.copy(mldsa65Verify = it)) },
                label = stringResource(R.string.form_field_mldsa),
                keyboardType = KeyboardType.Ascii,
            )
        }
    }
}