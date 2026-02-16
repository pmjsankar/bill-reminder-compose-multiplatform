package com.pmj.kmm.di

import com.pmj.kmm.data.BillRepository
import com.pmj.kmm.data.DriverFactory
import com.pmj.kmm.db.BillDatabase
import com.pmj.kmm.db.BillEntity
import com.pmj.kmm.db.localDateAdapter
import com.pmj.kmm.db.booleanAdapter
import com.pmj.kmm.domain.usecase.BillRecurrenceManager
import com.pmj.kmm.domain.usecase.MarkBillPaidUseCase
import com.pmj.kmm.ui.BillViewModel
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

fun initKoin(appDeclaration: KoinAppDeclaration = {}) =
    startKoin {
        appDeclaration()
        modules(platformModule, commonModule)
    }

// called by iOS
fun initKoin() = initKoin {}

val commonModule = module {
    single { BillRecurrenceManager() }
    single { MarkBillPaidUseCase(get(), get()) }
    single { BillRepository(get()) }
    single { BillViewModel(get(), get()) }
    single { 
        BillDatabase(
            driver = get<DriverFactory>().createDriver(),
            BillEntityAdapter = BillEntity.Adapter(
                billDateAdapter = localDateAdapter,
                dueDateAdapter = localDateAdapter,
                paidDateAdapter = localDateAdapter
            )
        ) 
    }
}
