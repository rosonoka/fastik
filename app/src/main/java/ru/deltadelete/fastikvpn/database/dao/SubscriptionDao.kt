package ru.deltadelete.fastikvpn.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.deltadelete.fastikvpn.database.entity.Connection
import ru.deltadelete.fastikvpn.database.entity.Subscription

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY id")
    fun getAll(): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getOnce(id: Int): Subscription?

    @Query("SELECT * FROM subscriptions WHERE url = :url LIMIT 1")
    suspend fun getByUrl(url: String): Subscription?

    @Query("SELECT COUNT(*) FROM subscriptions WHERE url = :url")
    suspend fun countByUrl(url: String): Int

    @Insert
    suspend fun insert(subscription: Subscription): Long

    @Update
    suspend fun update(subscription: Subscription)

    /** Подключения удаляются каскадно (ForeignKey.CASCADE). */
    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT * FROM connections WHERE subscriptionId = :subscriptionId")
    suspend fun connectionsOf(subscriptionId: Int): List<Connection>

    @Insert
    suspend fun insertConnection(connection: Connection): Long

    @Update
    suspend fun updateConnection(connection: Connection)

    @Query("DELETE FROM connections WHERE id IN (:ids)")
    suspend fun deleteConnections(ids: List<Int>)

    /** Создает подписку вместе с подключениями одной транзакцией, возвращая число подключений. */
    @Transaction
    suspend fun addWithConnections(subscription: Subscription, incoming: List<Connection>): Int {
        val id = insert(subscription).toInt()
        return applySync(subscription.copy(id = id), incoming)
    }

    /**
     * Обновляет подписку и сводит ее подключения к [incoming]:
     * обновляет существующие подключения, добавляет новые, а пропавшие удаляет.
     * Благодаря этому id подключений сохраняются и выбранное подключение не теряется.
     */
    @Transaction
    suspend fun applySync(subscription: Subscription, incoming: List<Connection>): Int {
        update(subscription)
        val existing = connectionsOf(subscription.id)
        val existingByLink = existing.filter { it.link != null }.associateBy { it.link }

        for (item in incoming) {
            val old = existingByLink[item.link]
            if (old == null) {
                insertConnection(item.copy(id = 0, subscriptionId = subscription.id))
            } else {
                updateConnection(item.copy(id = old.id, subscriptionId = subscription.id))
            }
        }

        val incomingLinks = incoming.mapNotNull { it.link }.toSet()
        val staleIds = existing.filter { it.link == null || it.link !in incomingLinks }.map { it.id }
        // чанки: у SQLite есть ограничение на число параметров в запросе
        staleIds.chunked(500).forEach { deleteConnections(it) }

        return incoming.size
    }
}