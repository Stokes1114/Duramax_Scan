package com.duramaxscan.app

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException

class MainActivity : ComponentActivity() {
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) setContent { DuramaxScanApp(this) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            setContent { DuramaxScanApp(this) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DuramaxScanApp(context: Context) {
    val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val adapter: BluetoothAdapter? = bluetoothManager.adapter
    val client = remember { ObdBluetoothClient() }
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf(emptyList<android.bluetooth.BluetoothDevice>()) }
    var status by remember { mutableStateOf("Pair the OBDLink MX in Android Bluetooth settings, then refresh.") }
    var connectedName by remember { mutableStateOf("") }
    var raw by remember { mutableStateOf("No response yet") }
    var rpm by remember { mutableStateOf("--") }
    var speed by remember { mutableStateOf("--") }
    var coolant by remember { mutableStateOf("--") }
    var voltage by remember { mutableStateOf("--") }
    var codes by remember { mutableStateOf("Not queried") }
    var customCommand by remember { mutableStateOf("0100") }
    var customResponse by remember { mutableStateOf("") }
    var logging by remember { mutableStateOf(false) }
    var logText by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) }
    var accentRed by remember { mutableIntStateOf(0xFF.toInt()) }
    var accentGreen by remember { mutableIntStateOf(0x3D) }
    var accentBlue by remember { mutableIntStateOf(0x24) }
    var showRpm by remember { mutableStateOf(true) }
    var showSpeed by remember { mutableStateOf(true) }
    var showCoolant by remember { mutableStateOf(true) }
    var showVoltage by remember { mutableStateOf(true) }

    fun refreshDevices() {
        try {
            devices = adapter?.bondedDevices?.toList()?.sortedBy { it.name ?: it.address } ?: emptyList()
            status = if (devices.isEmpty()) "No paired Bluetooth devices. Pair the OBDLink MX first."
                     else "Select your paired OBDLink MX."
        } catch (e: SecurityException) {
            status = "Bluetooth permission required. Reopen the app and allow Nearby devices."
        }
    }

    fun send(command: String, onResult: (String) -> Unit = {}) {
        scope.launch {
            try {
                val result = client.command(command)
                raw = "$command  →  ${result.ifBlank { "(no response)" }}"
                onResult(result)
            } catch (e: Exception) {
                status = "Command failed: ${e.message}"
            }
        }
    }

    fun connect(device: android.bluetooth.BluetoothDevice) {
        scope.launch {
            try {
                status = "Connecting to ${device.name ?: device.address}..."
                client.connect(device)
                connectedName = device.name ?: device.address
                val init = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATSP2")
                val replies = mutableListOf<String>()
                for (cmd in init) replies += "$cmd: ${client.command(cmd, 4000)}"
                val protocol = client.command("ATDP", 3000)
                status = "Connected. Adapter protocol: $protocol. Initialization complete."
                raw = replies.joinToString("\n")
                // Query support bitmap as a basic OBD-II handshake.
                val support = client.command("0100", 4000)
                raw += "\n0100: $support"
            } catch (e: Exception) {
                client.close()
                connectedName = ""
                status = "Connection/initialization failed: ${e.message}"
            }
        }
    }

    DisposableEffect(Unit) { onDispose { client.close() } }

    val customAccent = Color(
        red = accentRed.coerceIn(0, 255),
        green = accentGreen.coerceIn(0, 255),
        blue = accentBlue.coerceIn(0, 255)
    )
    MaterialTheme(colorScheme = darkColorScheme(
        primary = customAccent,
        secondary = customAccent,
        background = Color(0xFF101216),
        surface = Color(0xFF1A1E24)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Duramax Scan  •  LB7 / Allison") },
                    actions = {
                        Text(if (client.isConnected()) "CONNECTED" else "OFFLINE",
                            color = if (client.isConnected()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(end = 12.dp))
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf("Dashboard", "Connect", "Codes", "PID Lab", "Logger", "Customize").forEachIndexed { i, label ->
                        NavigationBarItem(
                            selected = selectedTab == i,
                            onClick = { selectedTab = i },
                            icon = {},
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize().padding(12.dp)) {
                Text(status, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                when (selectedTab) {
                    0 -> {
                        Text("LIVE DASHBOARD", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        if (showRpm || showSpeed) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (showRpm) MetricCard("Engine RPM", rpm, "rpm", Modifier.weight(1f))
                            if (showSpeed) MetricCard("Vehicle speed", speed, "km/h", Modifier.weight(1f))
                        }
                        if (showCoolant || showVoltage) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (showCoolant) MetricCard("Coolant", coolant, "°C", Modifier.weight(1f))
                            if (showVoltage) MetricCard("Module voltage", voltage, "V", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            enabled = client.isConnected(),
                            onClick = {
                                scope.launch {
                                    while (client.isConnected()) {
                                        try {
                                            val r = client.command("010C")
                                            rpm = ObdProtocol.decodePid("0C", r)?.value ?: "--"
                                            val s = client.command("010D")
                                            speed = ObdProtocol.decodePid("0D", s)?.value ?: "--"
                                            val c = client.command("0105")
                                            coolant = ObdProtocol.decodePid("05", c)?.value ?: "--"
                                            val v = client.command("0142")
                                            voltage = ObdProtocol.decodePid("42", v)?.value ?: "--"
                                            if (logging) logText += "${System.currentTimeMillis()},$rpm,$speed,$coolant,$voltage\n"
                                        } catch (_: Exception) { break }
                                        delay(500)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Start live polling") }
                        Text("Generic PIDs appear only if the ECM supports them. Enhanced LB7 and Allison values are a separate development phase.")
                    }
                    1 -> {
                        Text("BLUETOOTH CONNECTION", style = MaterialTheme.typography.titleMedium)
                        Text("OBDLink MX uses Bluetooth Classic. Pair it in Android Settings first.")
                        Button(onClick = { refreshDevices() }) { Text("Refresh paired devices") }
                        LazyColumn {
                            items(devices) { device ->
                                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(device.name ?: "Unknown device")
                                            Text(device.address, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(onClick = { connect(device) }) { Text("Connect") }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        Text("DIAGNOSTIC CODES", style = MaterialTheme.typography.titleMedium)
                        Text("Standard OBD-II modes: stored (03), pending (07), permanent (0A), clear emissions codes (04).")
                        Button(enabled = client.isConnected(), onClick = {
                            send("03") { codes = it }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Read stored codes") }
                        Button(enabled = client.isConnected(), onClick = {
                            send("07") { codes = "Pending:\n$it" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Read pending codes") }
                        Button(enabled = client.isConnected(), onClick = {
                            send("0A") { codes = "Permanent:\n$it" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Read permanent codes") }
                        OutlinedButton(enabled = client.isConnected(), onClick = {
                            send("04") { codes = "Clear request sent. Re-read codes and verify." }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Clear emissions-related codes") }
                        Text(codes)
                        Text("TCM enhanced codes and clearing require verified GM/Allison-specific service requests; this button does not claim to clear TCM codes.")
                    }
                    3 -> {
                        Text("CUSTOM PID / ADDRESS LAB", style = MaterialTheme.typography.titleMedium)
                        Text("Send a raw ELM/STN command. Begin with read-only requests only.")
                        OutlinedTextField(
                            value = customCommand, onValueChange = { customCommand = it.uppercase() },
                            label = { Text("Command (hex / AT command)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(enabled = client.isConnected(), onClick = {
                            send(customCommand) { customResponse = it }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Send test command") }
                        Text("Response: $customResponse")
                        Text("Raw monitor:")
                        Text(raw, style = MaterialTheme.typography.bodySmall)
                    }
                    4 -> {
                        Text("DATA LOGGER", style = MaterialTheme.typography.titleMedium)
                        Text("Logging records timestamp, RPM, speed, coolant and voltage while live polling runs.")
                        Switch(checked = logging, onCheckedChange = { logging = it })
                        Text(if (logging) "Logging enabled" else "Logging paused")
                        Text("Rows in memory: ${logText.lineSequence().count { it.isNotBlank() }}")
                        Text("CSV export and log playback are planned next; this starter keeps data in memory only.")
                    }
                    5 -> {
                        CustomizationPanel(
                            red = accentRed,
                            green = accentGreen,
                            blue = accentBlue,
                            onRedChange = { accentRed = it },
                            onGreenChange = { accentGreen = it },
                            onBlueChange = { accentBlue = it },
                            showRpm = showRpm,
                            showSpeed = showSpeed,
                            showCoolant = showCoolant,
                            showVoltage = showVoltage,
                            onShowRpm = { showRpm = it },
                            onShowSpeed = { showSpeed = it },
                            onShowCoolant = { showCoolant = it },
                            onShowVoltage = { showVoltage = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Card(modifier.padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(unit, style = MaterialTheme.typography.bodySmall)
        }
    }
}
