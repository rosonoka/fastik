package ru.deltadelete.fastikvpn.service

object TrafficStatsParser {
    data class Delta(val uploadBytes: Long, val downloadBytes: Long)

    fun parse(raw: String, outboundTag: String = "proxy"): Delta {
        var upload = 0L
        var download = 0L

        raw.split(';')
            .filter { it.isNotBlank() }
            .map { it.split(',') }
            .filter { it.size == 3 && it[0] == outboundTag }
            .mapNotNull { parts -> parts[2].toLongOrNull()?.let { parts[1] to it } }
            .forEach { (k, v) ->
                when (k) {
                    "uplink" -> upload += v
                    "downlink" -> download += v
                }
            }

        return Delta(upload, download)
    }
}