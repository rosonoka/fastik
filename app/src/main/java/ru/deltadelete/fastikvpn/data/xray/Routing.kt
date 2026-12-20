package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Правила маршрутизации
 */
@Serializable
data class Routing(
    /** Стратегия разрешения доменов */
    val domainStrategy: DomainStrategy = DomainStrategy.AsIs,
    val rules: List<Rule> = emptyList(),
    val script: String? = null,
    val balancers: List<Balancer> = emptyList()
)

@Serializable
data class Rule(
    val domain: List<String> = emptyList(),
    val ip: List<String> = emptyList(),
    val port: String? = null,
    val sourcePort: String? = null,
    val network: String? = null,
    val sourceIP: List<String> = emptyList(),
    val localIP: List<String> = emptyList(),
    val user: List<String> = emptyList(),
    val vlessRoute: String? = null,
    val inboundTag: List<String> = emptyList(),
    val protocol: List<String> = emptyList(),
    val attrs: Map<String, String> = emptyMap(),
    val process: List<String> = emptyList(),
    val outboundTag: String? = null,
    val balancerTag: String? = null,
    val ruleTag: String? = null,
    val webhook: Webhook? = null,
)

@Serializable
data class Webhook(
    val url: String,
    val deduplication: Int? = null,
    val headers: Map<String, String> = emptyMap(),
)

@Serializable
data class Balancer(
    val tag: String,
    /** Матчит по префиксу */
    val selector: List<String> = emptyList(),
    val fallbackTag: String? = null,
    val strategy: BalancerStrategy? = null,
)

@Serializable
data class BalancerStrategy(
    val type: BalancerType = BalancerType.Random,
    /** Только при type = leastLoad */
    val settings: BalancerStrategySettings? = null
) {
    init {
        if (type != BalancerType.LeastLoad) {
            require(settings == null) {
                "settings используется только при type = leastLoad"
            }
        }
    }
}

@Serializable
data class BalancerStrategySettings(
    val expected: Int? = null,
    val maxRTT: String? = null,
    val tolerance: Float? = null,
    val baselines: List<String> = emptyList(),
    val costs: List<BalancerCost> = emptyList(),
)

@Serializable
data class BalancerCost(
    val regexp: Boolean? = null,
    val match: String? = null,
    val value: Float? = null,
)

@Serializable
enum class BalancerType {
    @SerialName("random")
    Random,

    @SerialName("roundRobin")
    RoundRobin,

    @SerialName("leastPing")
    LeastPing,

    @SerialName("leastLoad")
    LeastLoad,
}

@Serializable
enum class DomainStrategy {
    /** Как есть, не выполнять разрешение доменных имен */
    AsIs,

    /**
     * Изначально доменные имена не преобразуются в IP-адреса.
     * Если после полного прохода по списку правил ни одно из них не подошло,
     * а целевой адрес содержит доменное имя, Xray выполняет второй проход.
     * В ходе этого прохода, при обнаружении правила, содержащего условие для IP-адреса,
     * Xray использует встроенный DNS-сервер для преобразования доменного имени в IP-адреса,
     * чтобы выполнить сопоставление.
     */
    IPIfNonMatch,

    /**
     * Если целевой объект содержит доменное имя, Xray использует встроенный DNS-сервер
     * для преобразования его в IP-адреса, чтобы выполнить сопоставление, когда встречается правило,
     * содержащее условие по IP-адресу. Если преобразование не удается,
     * для сопоставления используется исходный IP-адрес назначения.
     */
    IPOnDemand
}