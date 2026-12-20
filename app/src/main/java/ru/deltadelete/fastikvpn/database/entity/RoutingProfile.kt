package ru.deltadelete.fastikvpn.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.deltadelete.fastikvpn.data.xray.Routing

@Entity(tableName = "routing_profiles")
data class RoutingProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val profile: Routing
)