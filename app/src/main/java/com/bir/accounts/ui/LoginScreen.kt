package com.bir.accounts.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(vm: AppVM, onUnlocked: () -> Unit) {
    val first = remember { !vm.store.hasPin() }
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("حسابات البئر والمكينة", style = MaterialTheme.typography.headlineSmall)
        Text(if (first) "أنشئ رمزاً سرياً (PIN) للمالك، 4 أرقام على الأقل" else "أدخل الرمز السري")
        OutlinedTextField(
            value = pin, onValueChange = { pin = it.filter(Char::isDigit) }, label = { Text("الرمز السري") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        if (first) OutlinedTextField(
            value = pin2, onValueChange = { pin2 = it.filter(Char::isDigit) }, label = { Text("تأكيد الرمز") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = {
            if (first) {
                when {
                    pin.length < 4 -> error = "الرمز أقل من 4 أرقام"
                    pin != pin2 -> error = "الرمزان غير متطابقين"
                    else -> { vm.store.setPin(pin); onUnlocked() }
                }
            } else if (vm.store.checkPin(pin)) onUnlocked() else error = "رمز خاطئ"
        }) { Text(if (first) "حفظ ودخول" else "دخول") }
    }
}
