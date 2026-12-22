package com.voluntariado.app

import android.app.Application

class VoluntariadoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
    }
}