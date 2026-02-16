package com.pmj.kmm.di

import com.pmj.kmm.data.DriverFactory
import org.koin.dsl.module

actual val platformModule = module {
    single { DriverFactory(get()) }
}
