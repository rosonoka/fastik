package ru.deltadelete.fastikvpn.database

import androidx.room.TypeConverter
import ru.deltadelete.fastikvpn.data.xray.Outbound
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

    @TypeConverter
    fun fromOutbound(value: Outbound?): String? {
        return value?.let { XrayJson.encodeToString<Outbound>(it) }
    }

    @TypeConverter
    fun toOutbound(value: String?): Outbound? {
        return value?.let { XrayJson.decodeFromString<Outbound>(it) }
    }
}