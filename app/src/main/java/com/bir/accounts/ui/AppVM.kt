package com.bir.accounts.ui

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bir.accounts.WellApp
import com.bir.accounts.data.*
import com.bir.accounts.logic.ClockUtil
import com.bir.accounts.logic.monthRange
import com.bir.accounts.print.Statement
import com.bir.accounts.security.TimerState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Report(
    val hourlyMinutes: Long, val hourlyValue: Long, val ajalCount: Long, val ajalValue: Long,
    val collected: Long, val wagesTotal: Long, val wagesReceived: Long
)

class AppVM(app: Application) : AndroidViewModel(app) {
    private val w = app as WellApp
    private val db = w.db
    val store = w.store

    private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.hot() =
        stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val farmers = db.farmerDao().observeBalances().hot()
    val hourly = db.irrigationDao().observeRows(TYPE_HOURLY).hot()
    val ajal = db.irrigationDao().observeRows(TYPE_AJAL).hot()
    val wages = db.wageDao().observeAll().hot()

    fun irrigationsOf(id: Long) = db.irrigationDao().observeFor(id)
    fun paymentsOf(id: Long) = db.paymentDao().observeFor(id)

    // ---------- المؤقت ----------
    var timer by mutableStateOf(store.loadTimer()); private set

    fun startTimer(farmerId: Long) {
        val s = TimerState(farmerId, SystemClock.elapsedRealtime(), System.currentTimeMillis(), ClockUtil.bootCount(w))
        store.saveTimer(s); timer = s
    }

    fun elapsedMillis(): Long = timer?.let { ClockUtil.elapsed(w, it) } ?: 0L

    /** ينهي المؤقت ويعيد المدة بالدقائق (دقيقة على الأقل). */
    fun finishTimer(): Long {
        val ms = elapsedMillis()
        store.clearTimer(); timer = null
        return maxOf(1L, (ms + 30_000) / 60_000)
    }

    fun cancelTimer() { store.clearTimer(); timer = null }

    // ---------- الرعوية ----------
    fun addFarmer(name: String, phone: String, opening: Long, notes: String) = viewModelScope.launch {
        db.farmerDao().insert(Farmer(name = name.trim(), phone = phone.trim(), openingBalance = opening, notes = notes.trim()))
    }

    fun deleteFarmer(id: Long) = viewModelScope.launch {
        db.farmerDao().get(id)?.let { db.farmerDao().delete(it) }
    }

    // ---------- السقي والسداد ----------
    fun saveIrrigation(farmerId: Long, type: Int, minutes: Long, ajalCount: Int, paid: Long, note: String) =
        viewModelScope.launch {
            val price = if (type == TYPE_HOURLY) store.hourPrice else store.ajalPrice
            val total = if (type == TYPE_HOURLY) (minutes * price + 30) / 60 else ajalCount * price
            db.irrigationDao().insert(
                Irrigation(
                    farmerId = farmerId, type = type, date = System.currentTimeMillis(), minutes = minutes,
                    ajalCount = ajalCount, unitPrice = price, total = total, paid = paid, note = note
                )
            )
        }

    fun deleteIrrigation(id: Long) = viewModelScope.launch { db.irrigationDao().deleteById(id) }

    fun addPayment(farmerId: Long, amount: Long, note: String) = viewModelScope.launch {
        db.paymentDao().insert(Payment(farmerId = farmerId, date = System.currentTimeMillis(), amount = amount, note = note))
    }

    fun deletePayment(id: Long) = viewModelScope.launch { db.paymentDao().deleteById(id) }

    // ---------- شقاء العامل (مستقل) ----------
    fun addWage(farmerId: Long?, farmerName: String, amount: Long, received: Long, note: String) = viewModelScope.launch {
        db.wageDao().insert(
            Wage(farmerId = farmerId, farmerName = farmerName, date = System.currentTimeMillis(),
                amount = amount, received = received, note = note)
        )
    }

    fun receiveWage(w: Wage, extra: Long) = viewModelScope.launch {
        db.wageDao().update(w.copy(received = minOf(w.amount, w.received + extra)))
    }

    fun deleteWage(w: Wage) = viewModelScope.launch { db.wageDao().delete(w) }

    // ---------- التقارير والكشوفات ----------
    suspend fun report(year: Int, month: Int): Report {
        val (f, t) = monthRange(year, month)
        val ir = db.irrigationDao()
        return Report(
            hourlyMinutes = ir.minutesBetween(f, t),
            hourlyValue = ir.valueBetween(TYPE_HOURLY, f, t),
            ajalCount = ir.ajalBetween(f, t),
            ajalValue = ir.valueBetween(TYPE_AJAL, f, t),
            collected = ir.paidBetween(f, t) + db.paymentDao().sumBetween(f, t),
            wagesTotal = db.wageDao().amountBetween(f, t),
            wagesReceived = db.wageDao().receivedBetween(f, t)
        )
    }

    /** يعيد (العنوان، HTML للطباعة، نص للمشاركة). */
    suspend fun statement(farmerId: Long): Triple<String, String, String>? {
        val f = db.farmerDao().get(farmerId) ?: return null
        val ir = db.irrigationDao().listFor(farmerId)
        val pay = db.paymentDao().listFor(farmerId)
        val remaining = f.openingBalance + ir.sumOf { it.total - it.paid } - pay.sumOf { it.amount }
        return Triple("كشف حساب ${f.name}", Statement.html(f, ir, pay, remaining), Statement.text(f, ir, pay, remaining))
    }
}
