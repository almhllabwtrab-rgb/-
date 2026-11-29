package com.bir.accounts.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(vm: AppVM, back: () -> Unit) {
    var hour by remember { mutableStateOf(vm.store.hourPrice.toString()) }
    var ajal by remember { mutableStateOf(vm.store.ajalPrice.toString()) }
    var newPin by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { Bar("الإعدادات", back) }) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NumField("سعر ساعة السقي (ريال يمني)", hour, { hour = it })
            NumField("سعر الأجلة (ريال يمني)", ajal, { ajal = it })
            NumField("تغيير الرمز السري (اتركه فارغاً لإبقائه)", newPin, { newPin = it })
            Button(onClick = {
                val h = hour.toLongOrNull(); val a = ajal.toLongOrNull()
                when {
                    h == null || a == null || h <= 0 || a <= 0 -> msg = "أدخل أسعاراً صحيحة"
                    newPin.isNotEmpty() && newPin.length < 4 -> msg = "الرمز أقل من 4 أرقام"
                    else -> {
                        vm.store.hourPrice = h; vm.store.ajalPrice = a
                        if (newPin.isNotEmpty()) { vm.store.setPin(newPin); newPin = "" }
                        msg = "تم الحفظ. الأسعار الجديدة تسري على العمليات القادمة فقط."
                    }
                }
            }) { Text("حفظ") }
            msg?.let { Text(it) }
            Text("ملاحظة: المفتاح السري لقاعدة البيانات محفوظ داخل الهاتف؛ حذف بيانات التطبيق أو إلغاء تثبيته يفقد كل الحسابات. استخدم «مشاركة الكشف» لحفظ نسخ.")
        }
    }
}
