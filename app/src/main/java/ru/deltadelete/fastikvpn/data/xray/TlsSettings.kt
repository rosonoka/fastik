package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
data class TlsSettings(
    val serverName: String? = null,
    val verifyPeerCertByName: String? = null,
    val rejectUnknownSni: Boolean? = null,
    val allowInsecure: Boolean? = null,
    val alpn: List<String>? = null,
    val minVersion: String? = null,
    val maxVersion: String? = null,
    val cipherSuites: String? = null,
    val certificates: List<Certificate>? = null,
    val useSystemCA: Boolean? = null,
    val disableSystemRoot: Boolean? = null,
    val enableSessionResumption: Boolean? = null,
    val fingerprint: String? = null,
    val pinnedPeerCertSha256: String? = null,
    val curvePreferences: List<String>? = null,
    val masterKeyLog: String? = null,
    val echServerKeys: String? = null,
    val echConfigList: String? = null,
)