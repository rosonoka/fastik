package ru.deltadelete.fastikvpn.data.xray

import kotlinx.serialization.Serializable

/**
 * Локальные политики позволяют устанавливать различным уровням пользователей
 * соответствующие настройки политик, например тайм-ауты подключений.
 *
 * Под пользователем понимается входящее подключение (inbound).
 * Уровнем по-умолчанию является "0".
 *
 * @see <a href="https://xtls.github.io/en/config/policy.html">Xray Documentation</a>
 */
@Serializable
data class Policy(
    val levels: Map<String, LevelPolicy> = emptyMap(),
    val system: SystemPolicy? = null,
) {
    companion object {
        const val LEVEL_DEFAULT = "0"
        val SYSTEM_STATS_ENABLED = Policy(
            system = SystemPolicy(
                statsOutboundUplink = true,
                statsOutboundDownlink = true,
            )
        )
    }
}

@Serializable
data class LevelPolicy(
    /** Максимальное время на завершение рукопожатия (handshake) при установке соединения */
    val handshake: Int? = null,
    /** Тайм-аут простоя - сколько времени соединение может оставаться открытым без передачи данных. */
    val connIdle: Int? = null,
    /** Тайм-аут закрытия соединения после того, как клиент закрыл передачу данных со своей стороны (сервер при этом еще может отправлять данные). */
    val uplinkOnly: Int? = null,
    /** Тайм-аут закрытия соединения после того, как сервер закрыл передачу данных со своей стороны. */
    val downlinkOnly: Int? = null,
    /** Включает подсчет исходящего трафика для конкретного пользователя (требует включенного объекта stats в конфиге). */
    val statsUserUplink: Boolean? = null,
    /** Включает подсчет входящего трафика для конкретного пользователя (требует включенного объекта stats в конфиге). */
    val statsUserDownlink: Boolean? = null,
    /** Размер внутреннего буфера на одно соединение. Значение 0 отключает буферизацию; если параметр не задан, используется значение по умолчанию от ядра. */
    val bufferSize: Int? = null,
)

/**
 * Настройки политик системного уровня
 */
@Serializable
data class SystemPolicy(
    /** Включает статистику исходящего трафика для входящих подключений */
    val statsInboundUplink: Boolean? = null,
    /** Включает статистику входящего трафика для входящих подключений */
    val statsInboundDownlink: Boolean? = null,
    /** Включает статистику исходящего трафика для исходящих подключений */
    val statsOutboundUplink: Boolean? = null,
    /** Включает статистику входящего трафика для исходящих подключений */
    val statsOutboundDownlink: Boolean? = null,
)