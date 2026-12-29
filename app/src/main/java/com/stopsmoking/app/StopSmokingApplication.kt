package com.stopsmoking.app

import android.app.Application

class StopSmokingApplication : Application() {
    val container by lazy { androidContainer(this, BuildConfig.VERSION_NAME) }
}
