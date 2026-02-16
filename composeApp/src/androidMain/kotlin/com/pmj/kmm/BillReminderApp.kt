package com.pmj.kmm

import android.app.Application
import com.pmj.kmm.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.logger.Level

class BillReminderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        initKoin {
            androidLogger(Level.DEBUG)
            androidContext(this@BillReminderApp)
        }
    }
}
