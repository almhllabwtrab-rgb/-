package com.bir.accounts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bir.accounts.ui.*

sealed interface Screen {
    data object Home : Screen
    data class Farmer(val id: Long) : Screen
    data class Irrigate(val farmerId: Long?, val ajal: Boolean) : Screen
    data object Settings : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    Surface(Modifier.fillMaxSize()) { AppRoot(this@MainActivity) }
                }
            }
        }
    }
}

@Composable
fun AppRoot(activity: MainActivity) {
    val vm: AppVM = viewModel()
    var unlocked by rememberSaveable { mutableStateOf(false) }
    if (!unlocked) {
        LoginScreen(vm) { unlocked = true }
        return
    }
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = stack.size > 1) { stack.removeAt(stack.lastIndex) }

    when (val s = stack.last()) {
        Screen.Home -> HomeScreen(vm, tab, { tab = it }, { stack.add(it) })
        is Screen.Farmer -> FarmerScreen(vm, activity, s.id, { stack.add(it) }) { stack.removeAt(stack.lastIndex) }
        is Screen.Irrigate -> IrrigateScreen(vm, s.farmerId, s.ajal) { stack.removeAt(stack.lastIndex) }
        Screen.Settings -> SettingsScreen(vm) { stack.removeAt(stack.lastIndex) }
    }
}
