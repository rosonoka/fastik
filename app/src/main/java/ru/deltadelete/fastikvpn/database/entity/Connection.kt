package ru.deltadelete.fastikvpn.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.deltadelete.fastikvpn.data.xray.Outbound

@Entity(
    tableName = "connections",
    foreignKeys = [
        ForeignKey(
            entity = Subscription::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("subscriptionId")],
)
data class Connection(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    /** null - добавлено вручную (не из подписки). */
    val subscriptionId: Int? = null,
    val name: String,
    /** Адрес и порт сервера: денормализованы для списка, чтобы UI не разбирал [outbound]. */
    val host: String? = null,
    val port: Int? = null,
    /**
     * Исходная ссылка без фрагмента (#имя). Ключ для синхронизации подписки:
     * по нему обновляем запись на месте и не теряем выбранное подключение.
     */
    val link: String? = null,
    /** Порядок внутри группы (как отдал провайдер). */
    val position: Int = 0,
    val outbound: Outbound,
)