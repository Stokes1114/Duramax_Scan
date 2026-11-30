package com.duramaxscan.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CustomizationPanel(
    red: Int,
    green: Int,
    blue: Int,
    onRedChange: (Int) -> Unit,
    onGreenChange: (Int) -> Unit,
    onBlueChange: (Int) -> Unit,
    showRpm: Boolean,
    showSpeed: Boolean,
    showCoolant: Boolean,
    showVoltage: Boolean,
    onShowRpm: (Boolean) -> Unit,
    onShowSpeed: (Boolean) -> Unit,
    onShowCoolant: (Boolean) -> Unit,
    onShowVoltage: (Boolean) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SETTINGS", style = MaterialTheme.typography.titleLarge)
        Text("Appearance and dashboard preferences", style = MaterialTheme.typography.bodyMedium)
        Text("APPEARANCE", style = MaterialTheme.typography.titleMedium)
        Text("Accent color • RGB controls", style = MaterialTheme.typography.titleSmall)
        Text("Red: $red")
        Slider(value = red.toFloat(), onValueChange = { onRedChange(it.toInt()) }, valueRange = 0f..255f)
        Text("Green: $green")
        Slider(value = green.toFloat(), onValueChange = { onGreenChange(it.toInt()) }, valueRange = 0f..255f)
        Text("Blue: $blue")
        Slider(value = blue.toFloat(), onValueChange = { onBlueChange(it.toInt()) }, valueRange = 0f..255f)

        Text("DASHBOARD", style = MaterialTheme.typography.titleMedium)
        Text("Visible gauges", style = MaterialTheme.typography.titleSmall)
        Text("Choose which live readings appear on the dashboard.")
        GaugeToggle("Engine RPM", showRpm, onShowRpm)
        GaugeToggle("Vehicle speed", showSpeed, onShowSpeed)
        GaugeToggle("Coolant temperature", showCoolant, onShowCoolant)
        GaugeToggle("Module voltage", showVoltage, onShowVoltage)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("More customization is planned", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text("Next: gauge size and type, dashboard pages, saved layouts, warning thresholds, and background/text colors.")
            }
        }
    }
}

@Composable
private fun GaugeToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.padding(top = 12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
