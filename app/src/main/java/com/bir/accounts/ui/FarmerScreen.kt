package com.bir.accounts.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bir.accounts.MainActivity
import com.bir.accounts.Screen
import com.bir.accounts.data.TYPE_HOURLY
import com.bir.accounts.logic.*
import com.bir.accounts.print.Statement
import kotlinx.coroutines.launch

@Composable
fun FarmerScreen(vm: AppVM, activity: MainActivity, id: Long, go: (Screen) -> Unit, back: () -> Unit) {
    val farmers by vm.farmers.collectAsState()
    val farmer = farmers.firstOrNull { it.id == id }
    val irrigations by remember(id) { vm.irrigationsOf(id) }.collectAsState(emptyList())
    val payments by remember(id) { vm.paymentsOf(id) }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var paying by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(topBar = { Bar(farmer?.name ?: "", back) }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!farmer?.phone.isNullOrBlank()) Text("الجوال: ${farmer?.phone}")
                        Text("المتبقي الآن", style = MaterialTheme.typography.labelLarge)
                        Text((farmer?.remaining ?: 0L).money(), style = MaterialTheme.typography.headlineMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { go(Screen.Irrigate(id, false)) }) { Text("سقي بالساعة") }
                            Button(onClick = { go(Screen.Irrigate(id, true)) }) { Text("أجلة") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { paying = true }) { Text("تسجيل سداد") }
                            OutlinedButton(onClick = {
                                scope.launch { vm.statement(id)?.let { Statement.print(activity, it.first, it.second) } }
                            }) { Text("طباعة كشف") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch { vm.statement(id)?.let { Statement.share(activity, it.first, it.third) } }
                            }) { Text("مشاركة الكشف") }
                            TextButton(onClick = { confirmDelete = true }) { Text("حذف الرعوي") }
                        }
                    }
                }
            }
            item { Text("عمليات السقي", style = MaterialTheme.typography.titleMedium) }
            items(irrigations, key = { "i${it.id}" }) { i ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Line(if (i.type == TYPE_HOURLY) i.minutes.durationStr() else "${i.ajalCount} أجل", i.date.dateStr())
                        Line("القيمة", i.total.money())
                        Line("الواصل", i.paid.money())
                        Line("المتبقي", (i.total - i.paid).money())
                        TextButton(onClick = { vm.deleteIrrigation(i.id) }) { Text("حذف") }
                    }
                }
            }
            item { Text("سندات السداد", style = MaterialTheme.typography.titleMedium) }
            items(payments, key = { "p${it.id}" }) { p ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Line(p.date.dateStr(), p.amount.money())
                        if (p.note.isNotBlank()) Text(p.note)
                        TextButton(onClick = { vm.deletePayment(p.id) }) { Text("حذف") }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (paying) AmountDialog("تسجيل سداد", "المبلغ المسدد", { paying = false }) { a, n -> vm.addPayment(id, a, n) }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("حذف الرعوي") },
        text = { Text("سيُحذف الرعوي وكل عملياته وسداداته. هل أنت متأكد؟") },
        confirmButton = { TextButton(onClick = { vm.deleteFarmer(id); confirmDelete = false; back() }) { Text("حذف") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } }
    )
}
