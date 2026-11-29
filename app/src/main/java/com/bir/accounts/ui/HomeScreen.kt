package com.bir.accounts.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bir.accounts.Screen
import com.bir.accounts.data.IrrRow
import com.bir.accounts.data.TYPE_HOURLY
import com.bir.accounts.data.Wage
import com.bir.accounts.logic.*
import kotlinx.coroutines.delay
import java.util.Calendar

private val TABS = listOf("👥" to "الرعوية", "💧" to "السقي", "🪣" to "الأجلة", "🧰" to "الشقاء", "📊" to "التقارير")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppVM, tab: Int, onTab: (Int) -> Unit, go: (Screen) -> Unit) {
    var addFarmer by remember { mutableStateOf(false) }
    Scaffold(
        topBar = { Bar(TABS[tab].second) { TextButton(onClick = { go(Screen.Settings) }) { Text("⚙ الإعدادات") } } },
        bottomBar = {
            NavigationBar {
                TABS.forEachIndexed { i, (icon, label) ->
                    NavigationBarItem(selected = tab == i, onClick = { onTab(i) }, icon = { Text(icon) }, label = { Text(label) })
                }
            }
        },
        floatingActionButton = {
            when (tab) {
                0 -> ExtendedFloatingActionButton(onClick = { addFarmer = true }) { Text("＋ رعوي جديد") }
                1 -> ExtendedFloatingActionButton(onClick = { go(Screen.Irrigate(null, false)) }) { Text("＋ سقي بالساعة") }
                2 -> ExtendedFloatingActionButton(onClick = { go(Screen.Irrigate(null, true)) }) { Text("＋ بيع أجلة") }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> FarmersTab(vm, go)
                1 -> IrrTab(vm, false, go)
                2 -> IrrTab(vm, true, go)
                3 -> WagesTab(vm)
                else -> ReportsTab(vm)
            }
        }
    }
    if (addFarmer) AddFarmerDialog(vm) { addFarmer = false }
}

@Composable
private fun AddFarmerDialog(vm: AppVM, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var opening by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("إضافة رعوي") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextFieldRtl("الاسم", name, { name = it })
                NumField("رقم الجوال / الواتساب", phone, { phone = it })
                NumField("رصيد (متبقي) سابق بالريال - إن وجد", opening, { opening = it })
                TextFieldRtl("ملاحظات", notes, { notes = it })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) { vm.addFarmer(name, phone, opening.toLongOrNull() ?: 0, notes); onDismiss() }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun FarmersTab(vm: AppVM, go: (Screen) -> Unit) {
    val farmers by vm.farmers.collectAsState()
    if (farmers.isEmpty()) { Box(Modifier.fillMaxSize().padding(24.dp)) { Text("لا يوجد رعوية بعد. اضغط «رعوي جديد».") }; return }
    LazyColumn(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 0.dp)) {
        items(farmers, key = { it.id }) { f ->
            Card(Modifier.fillMaxWidth().clickable { go(Screen.Farmer(f.id)) }) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text(f.name, style = MaterialTheme.typography.titleMedium); if (f.phone.isNotBlank()) Text(f.phone) }
                    Column { Text("المتبقي"); Text(f.remaining.money(), style = MaterialTheme.typography.titleSmall) }
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun IrrTab(vm: AppVM, ajal: Boolean, go: (Screen) -> Unit) {
    val rows by (if (ajal) vm.ajal else vm.hourly).collectAsState()
    val timer = vm.timer
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(timer) { while (timer != null) { now = vm.elapsedMillis(); delay(1000) } }
    val names by vm.farmers.collectAsState()

    LazyColumn(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 0.dp)) {
        if (!ajal && timer != null) item {
            Card(Modifier.fillMaxWidth().clickable { go(Screen.Irrigate(timer.farmerId, false)) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text("سقي جارٍ الآن: ${names.firstOrNull { it.id == timer.farmerId }?.name ?: ""}")
                    Text(clockStr(now), style = MaterialTheme.typography.headlineMedium)
                    Text("اضغط للإنهاء وحساب الوقت")
                }
            }
        }
        if (rows.isEmpty()) item { Text("لا توجد عمليات بعد.") }
        items(rows, key = { it.id }) { r -> IrrCard(r) }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun IrrCard(r: IrrRow) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Line(r.farmerName, r.date.dateStr())
            Line(if (r.type == TYPE_HOURLY) "المدة" else "عدد الأجلة", if (r.type == TYPE_HOURLY) r.minutes.durationStr() else "${r.ajalCount}")
            Line("القيمة", r.total.money())
            Line("الواصل", r.paid.money())
            Line("المتبقي", (r.total - r.paid).money())
        }
    }
}

@Composable
private fun WagesTab(vm: AppVM) {
    val wages by vm.wages.collectAsState()
    val farmers by vm.farmers.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var receiving by remember { mutableStateOf<Wage?>(null) }
    val total = wages.sumOf { it.amount }
    val got = wages.sumOf { it.received }

    LazyColumn(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 0.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("حساب شقاء العامل (مستقل عن حساب الماء)", style = MaterialTheme.typography.titleSmall)
                    Line("إجمالي الشقاء", total.money())
                    Line("المستلم", got.money())
                    Line("المتبقي للعامل", (total - got).money())
                    Button(onClick = { adding = true }) { Text("＋ إضافة شقاء") }
                }
            }
        }
        items(wages, key = { it.id }) { w ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Line(w.farmerName.ifBlank { "بدون تحديد" }, w.date.dateStr())
                    Line("الشقاء", w.amount.money())
                    Line("المستلم", w.received.money())
                    Line("المتبقي", (w.amount - w.received).money())
                    Text(if (w.received >= w.amount) "✅ تمت التصفية" else "⏳ غير مُصفّى")
                    if (w.note.isNotBlank()) Text(w.note)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (w.received < w.amount) OutlinedButton(onClick = { receiving = w }) { Text("تسجيل استلام") }
                        TextButton(onClick = { vm.deleteWage(w) }) { Text("حذف") }
                    }
                }
            }
        }
    }

    if (adding) {
        var farmerId by remember { mutableStateOf<Long?>(null) }
        var amount by remember { mutableStateOf("") }
        var recv by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false }, title = { Text("إضافة شقاء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FarmerPicker(farmers, farmerId, true) { farmerId = it }
                    NumField("الشقاء (يكتبه العامل)", amount, { amount = it })
                    NumField("المستلم حتى الآن", recv, { recv = it })
                    TextFieldRtl("ملاحظة / رقم العملية", note, { note = it })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val a = amount.toLongOrNull() ?: 0
                    if (a > 0) {
                        vm.addWage(farmerId, farmers.firstOrNull { it.id == farmerId }?.name ?: "", a, minOf(a, recv.toLongOrNull() ?: 0), note)
                        adding = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("إلغاء") } }
        )
    }
    receiving?.let { w ->
        AmountDialog("تسجيل استلام شقاء", "المبلغ المستلم", { receiving = null }) { a, _ -> vm.receiveWage(w, a) }
    }
}

@Composable
private fun ReportsTab(vm: AppVM) {
    val cal = remember { Calendar.getInstance() }
    var year by remember { mutableIntStateOf(cal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(cal.get(Calendar.MONTH)) }
    var report by remember { mutableStateOf<Report?>(null) }
    val farmers by vm.farmers.collectAsState()
    val hourly by vm.hourly.collectAsState()
    val ajal by vm.ajal.collectAsState()
    val wages by vm.wages.collectAsState()
    LaunchedEffect(year, month, farmers, hourly, ajal, wages) { report = vm.report(year, month) }

    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { if (month == 0) { month = 11; year-- } else month-- }) { Text("◀ السابق") }
            Text("$year / ${month + 1}", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { if (month == 11) { month = 0; year++ } else month++ }) { Text("التالي ▶") }
        }
        report?.let { r ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("السقي بالساعة", style = MaterialTheme.typography.titleSmall)
                    Line("إجمالي الساعات", r.hourlyMinutes.durationStr())
                    Line("قيمتها", r.hourlyValue.money())
                    HorizontalDivider()
                    Text("الأجلة", style = MaterialTheme.typography.titleSmall)
                    Line("إجمالي الأجل", "${r.ajalCount}")
                    Line("قيمتها", r.ajalValue.money())
                    HorizontalDivider()
                    Line("إجمالي الواصل المحصّل", r.collected.money())
                    HorizontalDivider()
                    Text("شقاء العامل (منفصل)", style = MaterialTheme.typography.titleSmall)
                    Line("إجمالي الشقاء", r.wagesTotal.money())
                    Line("المستلم", r.wagesReceived.money())
                }
            }
        }
    }
}
