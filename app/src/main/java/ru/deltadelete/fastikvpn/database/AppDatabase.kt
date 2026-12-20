package ru.deltadelete.fastikvpn.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.database.entity.RoutingProfile

@Database(
    entities = [
        RoutingProfile::class
    ],
    version = 1
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun routingProfileDao(): RoutingProfileDao
}