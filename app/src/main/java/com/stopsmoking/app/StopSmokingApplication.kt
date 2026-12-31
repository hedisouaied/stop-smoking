package com.stopsmoking.app

import android.app.Application

class StopSmokingApplication : Application(), ContainerOwner {
    override val container by lazy { androidContainer(this, BuildConfig.VERSION_NAME) }
}
