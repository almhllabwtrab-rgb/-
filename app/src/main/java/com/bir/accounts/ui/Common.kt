package com.bir.accounts.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bir.accounts.data.FarmerBalance

@Composable
fun NumField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.filter { c -> c.isDigit() }) },
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = modifier
    )
}

@Composable
fun TextFieldRtl(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Bar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { if (onBack != null) TextButton(onClick = onBack) { Text("رجوع") } },
        actions = actions
    )
}

@Composable
fun FarmerPicker(farmers: List<FarmerBalance>, selected: Long?, enabled: Boolean, onSelect: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text(farmers.firstOrNull { it.id == selected }?.name ?: "اختر الرعوي")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            farmers.forEach { f -> DropdownMenuItem(text = { Text(f.name) }, onClick = { onSelect(f.id); open = false }) }
        }
    }
}

@Composable
fun AmountDialog(title: String, label: String, onDismiss: () -> Unit, onOk: (Long, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(label, amount, { amount = it })
                TextFieldRtl("ملاحظة", note, { note = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { amount.toLongOrNull()?.takeIf { it > 0 }?.let { onOk(it, note); onDismiss() } }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun Line(a: String, b: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(a); Text(b, style = MaterialTheme.typography.titleSmall)
    }
}
