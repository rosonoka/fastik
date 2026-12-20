package ru.deltadelete.fastikvpn.database

import androidx.room.TypeConverter
import ru.deltadelete.fastikvpn.data.xray.Routing
import ru.deltadelete.fastikvpn.data.xray.XrayJson

class Converters {
    @TypeConverter
    fun fromRouting(value: Routing?): String? {
        return value?.let { XrayJson.encodeToString(it) }
    }

    @TypeConverter
    fun toRouting(value: String?): Routing? {
        return value?.let { XrayJson.decodeFromString(it) }
    }
}