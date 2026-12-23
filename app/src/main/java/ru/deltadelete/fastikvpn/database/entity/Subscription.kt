package ru.deltadelete.fastikvpn.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val url: String,
    /** Время последнего успешного обновления, Unix ms */
    val updatedAt: Long? = null,
    /** Из заголовка subscription-userinfo (upload + download). null - провайдер не отдаёт. */
    val usedBytes: Long? = null,
    val totalBytes: Long? = null,
    /** Дата окончания подписки, Unix ms. */
    val expireAt: Long? = null,
)
 