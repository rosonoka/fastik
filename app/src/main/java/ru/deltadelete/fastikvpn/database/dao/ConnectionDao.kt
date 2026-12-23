package ru.deltadelete.fastikvpn.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.deltadelete.fastikvpn.database.entity.Connection

@Dao
interface ConnectionDao {
    @Query("SELECT * FROM connections ORDER BY subscriptionId, position, id")
    fun getAll(): Flow<List<Connection>>

    @Query("SELECT * FROM connections WHERE id = :id")
    suspend fun getOnce(id: Int): Connection?

    @Query("SELECT COUNT(*) FROM connections WHERE subscriptionId IS NULL AND link = :link")
    suspend fun countManualByLink(link: String): Int

    @Query("SELECT COALESCE(MAX(position), -1) FROM connections WHERE subscriptionId IS NULL")
    suspend fun maxManualPosition(): Int

    @Insert
    suspend fun insert(connection: Connection): Long

    @Update
    suspend fun update(connection: Connection)

    @Query("DELETE FROM connections WHERE id = :id")
    suspend fun deleteById(id: Int)

    /** Добавляет подключения созданные вручную, возвращая число добавленных. */
    @Transaction
    suspend fun addManual(items: List<Connection>): Int {
        var position = maxManualPosition() + 1
        var added = 0
        for (item in items) {
            val link = item.link
            if (link != null && countManualByLink(link) > 0) continue
            insert(item.copy(id = 0, subscriptionId = null, position = position++))
            added++
        }
        return added
    }
}