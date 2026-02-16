package com.pmj.kmm.notification

import com.pmj.kmm.domain.model.Bill

interface NotificationScheduler {
    fun scheduleReminder(bill: Bill, daysBefore: Int)
    fun cancelReminder(billId: Long)
}
