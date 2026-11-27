package com.tamilnaatkaatti.pro

import android.app.Application
import com.tamilnaatkaatti.pro.di.AppContainer

class TamilNaatkaattiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
