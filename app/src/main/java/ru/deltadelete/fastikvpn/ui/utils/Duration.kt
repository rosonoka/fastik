package ru.deltadelete.fastikvpn.ui.utils

import kotlin.time.Duration

fun Duration.formatTime(): String = this.toComponents { hours, minutes, seconds, _ ->
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    if (hours > 0) {
        val hh = hours.toString().padStart(2, '0')
        "$hh:$mm:$ss"
    } else {
        "$mm:$ss"
    }
}