package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

@Serializable
enum class TargetStrategy {
    AsIs, UseIP, UseIPv6v4, UseIPv6, UseIPv4v6, UseIPv4,
    ForceIP, ForceIPv6v4, ForceIPv6, ForceIPv4v6, ForceIPv4,
}