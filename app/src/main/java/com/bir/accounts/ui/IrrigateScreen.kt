package com.bir.accounts.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bir.accounts.data.TYPE_AJAL
import com.bir.accounts.data.TYPE_HOURLY
import com.bir.accounts.logic.*
import kotlinx.coroutines.delay

@Composable
fun IrrigateScreen(vm: AppVM, presetFarmer: Long?, ajal: Boolean, onDone: () -> Unit) {
    val farmers by vm.farmers.collectAsState()
    val timer = vm.timer
    var farmerId by remember { mutableStateOf(if (!ajal && timer != null) timer.farmerId else presetFarmer) }
    var manual by remember { mutableStateOf(false) }
    var hours by remember { mutableStateOf("") }
    var mins by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var timedMinutes by remember { mutableStateOf<Long?>(null) }
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(timer) { while (timer != null) { now = vm.elapsedMillis(); delay(1000) } }

    val price = if (ajal) vm.store.ajalPrice else vm.store.hourPrice
    val minutes = if (manual) (hours.toLongOrNull() ?: 0) * 60 + (mins.toLongOrNull() ?: 0) else (timedMinutes ?: 0)
    val ajalCount = count.toIntOrNull() ?: 0
    val total = if (ajal) ajalCount * price else (minutes * price + 30) / 60
    val paidAmount = paid.toLongOrNull() ?: 0
    val ready = farmerId != null && (if (ajal) ajalCount > 0 else minutes > 0) && timer == null

    Scaffold(topBar = { Bar(if (ajal) "بيع أجلة" else "سقي بالساعة", onDone) }) { pad ->
        Column(Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FarmerPicker(farmers, farmerId, enabled = timer == null) { farmerId = it }
            Text("السعر: ${price.money()} ${if (ajal) "للأجلة" else "للساعة"}")

            if (ajal) {
                NumField("عدد الأجل", count, { count = it })
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !manual, onClick = { manual = false }, label = { Text("مؤقت تلقائي") }, enabled = timer == null)
                    FilterChip(selected = manual, onClick = { manual = true }, label = { Text("إدخال يدوي") }, enabled = timer == null)
                }
                if (!manual) {
                    if (timer != null) {
                        Text(clockStr(now), style = MaterialTheme.typography.displaySmall)
                        Text("المؤقت يعمل حتى لو أُغلق التطبيق أو انطفأت الشاشة.")
                        Button(onClick = { timedMinutes = vm.finishTimer() }) { Text("إنهاء وحساب الوقت") }
                        TextButton(onClick = { vm.cancelTimer() }) { Text("إلغاء المؤقت") }
                    } else if (timedMinutes == null) {
                        Button(enabled = farmerId != null, onClick = { farmerId?.let { vm.startTimer(it) } }) { Text("بدء السقي") }
                    } else {
                        Text("المدة المحسوبة: ${minutes.durationStr()}")
                        TextButton(onClick = { timedMinutes = null }) { Text("إعادة القياس") }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField("ساعات", hours, { hours = it }, Modifier.weight(1f))
                        NumField("دقائق", mins, { mins = it }, Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider()
            Line("قيمة الماء", total.money())
            NumField("الواصل (المبلغ المدفوع الآن)", paid, { paid = it })
            Line("المتبقي", (total - paidAmount).money())
            TextFieldRtl("ملاحظة", note, { note = it })

            Button(enabled = ready, modifier = Modifier.fillMaxWidth(), onClick = {
                vm.saveIrrigation(farmerId!!, if (ajal) TYPE_AJAL else TYPE_HOURLY, minutes, ajalCount, paidAmount, note)
                onDone()
            }) { Text("حفظ العملية") }
        }
    }
}
