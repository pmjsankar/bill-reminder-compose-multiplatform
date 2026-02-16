package com.pmj.kmm.data

import com.pmj.kmm.db.BillDatabase
import com.pmj.kmm.domain.model.Bill
import com.pmj.kmm.domain.model.BillCategory
import com.pmj.kmm.domain.model.PaymentApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import com.pmj.kmm.db.BillEntity
import kotlinx.coroutines.IO

class BillRepository(database: BillDatabase) {
    private val queries = database.billDatabaseQueries

    fun getUpcomingBills(): Flow<List<Bill>> {
        return queries.selectUpcomingBills()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { list -> list.map { it.toDomain() } }
    }

    fun getPaidBills(): Flow<List<Bill>> {
        return queries.selectPaidBills()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { list -> list.map { it.toDomain() } }
    }

    fun getPaymentHistory(parentId: Long): Flow<List<Bill>> {
        return queries.selectPaymentHistory(parentId, parentId)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { list -> list.map { it.toDomain() } }
    }

    fun insertBill(bill: Bill): Long {
        queries.insertBill(
            name = bill.name,
            category = bill.category.name,
            amount = bill.amount,
            billDate = bill.billDate,
            dueDate = bill.dueDate,
            isRecurring = bill.isRecurring,
            paymentApp = bill.paymentApp.name,
            isPaid = bill.isPaid,
            paidDate = bill.paidDate,
            parentId = bill.parentId,
            imagePath = bill.imagePath
        )
        return queries.lastInsertRowId().executeAsOne()
    }

    fun updateBill(bill: Bill) {
        queries.updateBill(
            name = bill.name,
            category = bill.category.name,
            amount = bill.amount,
            billDate = bill.billDate,
            dueDate = bill.dueDate,
            isRecurring = bill.isRecurring,
            paymentApp = bill.paymentApp.name,
            isPaid = bill.isPaid,
            paidDate = bill.paidDate,
            parentId = bill.parentId,
            imagePath = bill.imagePath,
            id = bill.id
        )
    }

    fun markAsPaid(billId: Long, paidDate: kotlinx.datetime.LocalDate, paymentApp: PaymentApp) {
        val bill = queries.selectBillById(billId).executeAsOne()
        queries.updateBill(
            name = bill.name,
            category = bill.category,
            amount = bill.amount,
            billDate = bill.billDate,
            dueDate = bill.dueDate,
            isRecurring = bill.isRecurring,
            paymentApp = paymentApp.name,
            isPaid = true,
            paidDate = paidDate,
            parentId = bill.parentId,
            imagePath = bill.imagePath,
            id = billId
        )
    }

    fun deleteBill(id: Long) {
        queries.deleteBill(id)
    }

    fun cleanupFutureRecurringBills(maxDate: kotlinx.datetime.LocalDate) {
        queries.deleteFutureRecurringBills(maxDate)
    }
}

// Extension to convert SQLDelight entity to Domain model
fun BillEntity.toDomain() = Bill(
    id = id,
    name = name,
    category = BillCategory.valueOf(category),
    amount = amount,
    billDate = billDate,
    dueDate = dueDate,
    isRecurring = isRecurring,
    paymentApp = PaymentApp.valueOf(paymentApp),
    isPaid = isPaid,
    paidDate = paidDate,
    parentId = parentId,
    imagePath = imagePath
)


