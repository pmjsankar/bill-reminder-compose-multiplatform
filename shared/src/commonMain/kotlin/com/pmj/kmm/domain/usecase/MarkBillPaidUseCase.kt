package com.pmj.kmm.domain.usecase

import com.pmj.kmm.data.BillRepository
import com.pmj.kmm.domain.model.Bill
import com.pmj.kmm.domain.model.PaymentApp
import kotlinx.datetime.LocalDate

class MarkBillPaidUseCase(
    private val repository: BillRepository,
    private val recurrenceManager: BillRecurrenceManager
) {
    fun execute(bill: Bill, paidDate: LocalDate, paymentApp: PaymentApp) {
        repository.markAsPaid(bill.id, paidDate, paymentApp)
        
        if (bill.isRecurring) {
            val nextBill = recurrenceManager.calculateNextBill(bill)
            if (nextBill != null) {
                repository.insertBill(nextBill)
            }
        }
    }
}
