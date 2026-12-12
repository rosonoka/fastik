package ru.deltadelete.fastikvpn

import android.app.Application
import android.content.Context
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FastikVPNApplication : Application() {

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        application = this
    }

    companion object {
        lateinit var application: FastikVPNApplication
    }
}