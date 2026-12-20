package ru.deltadelete.fastikvpn.ui.navigation

import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.moveToTop
import dev.olshevski.navigation.reimagined.navigate

fun <T> NavController<T>.moveToTopOrNavigate(destination: T) {
    if (!this.moveToTop { it == destination }) {
        this.navigate(destination)
    }
}