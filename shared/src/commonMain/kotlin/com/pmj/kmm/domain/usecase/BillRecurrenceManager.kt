package com.pmj.kmm.domain.usecase

import com.pmj.kmm.domain.model.Bill
import com.pmj.kmm.domain.model.currentLocalDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.DatePeriod

class BillRecurrenceManager {
    
    fun calculateNextBill(bill: Bill): Bill? {
        if (!bill.isRecurring) return null
        
        val nextBillDate = bill.billDate.plus(DatePeriod(months = 1))
        val nextDueDate = bill.dueDate.plus(DatePeriod(months = 1))
        
        // Only create the next bill if it's within the next month from today
        val currentDate = currentLocalDate()
        val nextMonthNumber = if (currentDate.monthNumber == 12) 1 else currentDate.monthNumber + 1
        val nextMonthYear = if (currentDate.monthNumber == 12) currentDate.year + 1 else currentDate.year
        
        // Check if the next bill's due date is beyond next month
        val isBeyondNextMonth = nextDueDate.year > nextMonthYear ||
                                (nextDueDate.year == nextMonthYear && nextDueDate.monthNumber > nextMonthNumber)
        
        if (isBeyondNextMonth) {
            return null // Don't create bills beyond next month
        }
        
        return bill.copy(
            id = 0, // New bill
            billDate = nextBillDate,
            dueDate = nextDueDate,
            isPaid = false,
            paidDate = null,
            parentId = if (bill.parentId == null) bill.id else bill.parentId
        )
    }
}
