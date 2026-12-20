package ru.deltadelete.fastikvpn.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import ru.deltadelete.fastikvpn.database.entity.RoutingProfile

@Dao
interface RoutingProfileDao {
    @Query("SELECT * FROM routing_profiles")
    fun getAll(): Flow<List<RoutingProfile>>

    @Query("SELECT * FROM routing_profiles WHERE id = :id")
    fun getById(id: Int): Flow<RoutingProfile?>

    @Query("SELECT * FROM routing_profiles WHERE id = :id")
    suspend fun getOnce(id: Int): RoutingProfile?

    @Upsert
    suspend fun upsert(value: RoutingProfile)

    @Update
    suspend fun update(profile: RoutingProfile)

    @Delete
    suspend fun delete(value: RoutingProfile)

    @Query("DELETE FROM routing_profiles WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("UPDATE routing_profiles SET name = :name WHERE id = :id ")
    suspend fun updateName(id: Int, name: String)


    @Transaction
    suspend fun modify(id: Int, block: (RoutingProfile) -> RoutingProfile) {
        val current = getOnce(id) ?: return
        update(block(current))
    }
}