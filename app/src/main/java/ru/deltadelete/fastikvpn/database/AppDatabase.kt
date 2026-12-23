package ru.deltadelete.fastikvpn.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.deltadelete.fastikvpn.database.dao.ConnectionDao
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.database.dao.SubscriptionDao
import ru.deltadelete.fastikvpn.database.entity.Connection
import ru.deltadelete.fastikvpn.database.entity.RoutingProfile
import ru.deltadelete.fastikvpn.database.entity.Subscription

@Database(
    entities = [
        RoutingProfile::class,
        Subscription::class,
        Connection::class
    ],
    version = 2
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun routingProfileDao(): RoutingProfileDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun connectionDao(): ConnectionDao
}