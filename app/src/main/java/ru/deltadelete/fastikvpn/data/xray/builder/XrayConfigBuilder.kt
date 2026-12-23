package ru.deltadelete.fastikvpn.data.xray.builder

import ru.deltadelete.fastikvpn.data.xray.XrayConfig

private suspend fun useXrayConfigBuilder(
    builder: XrayConfigBuilder
) {
    val json = builder.build().map(builder::toJson).getOrElse {
        // ошибка
    }
    // работаем
}

/**
 * Собирает конфиг Xray из текущих настроек приложения: выбранное подключение,
 * профиль маршрутизации, DNS и WARP.
 *
 * @sample useXrayConfigBuilder
 */
interface XrayConfigBuilder {
    /**
     * Читает актуальные настройки и собирает конфиг.
     * При ошибке [Result.failure] с [XrayConfigException] либо с исходной ошибкой чтения БД/хранилища.
     * @exception XrayConfigException
     */
    suspend fun build(): Result<XrayConfig>

    /** Сериализует конфиг в JSON для передачи ядру. */
    fun toJson(config: XrayConfig): String
}

sealed class XrayConfigException(message: String) : Exception(message) {
    /** Не выбрано подключение или выбранное удалено. */
    class NoConnection : XrayConfigException("No connection selected")
}