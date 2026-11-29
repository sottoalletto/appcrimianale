package com.cronache.sigillo

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SigilloTheme { SigilloScreen() } }
    }
}

data class InstalledApp(val packageName: String, val label: String, val icon: ImageBitmap)

fun loadApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(launcherIntent, 0)
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != context.packageName }
        .map {
            InstalledApp(
                it.activityInfo.packageName,
                it.loadLabel(pm).toString(),
                it.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
            )
        }
        .sortedBy { it.label.lowercase() }
}

fun isServiceEnabled(context: Context): Boolean {
    val enabledServices = Settings.Secure.getString(
        context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val component = ComponentName(context, SigilloService::class.java)
    val acceptedNames = listOf(component.flattenToString(), component.flattenToShortString())
    return enabledServices.split(':').any { entry -> acceptedNames.any { it.equals(entry, ignoreCase = true) } }
}

fun formatRemaining(millis: Long): String {
    val totalSeconds = millis / 1000
    return "%02d:%02d:%02d".format(totalSeconds / 3600, (totalSeconds % 3600) / 60, totalSeconds % 60)
}

@Composable
fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardBrown)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun SigilloScreen() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var bannedPackages by remember { mutableStateOf(store.bannedPackages) }
    var limitMinutes by remember { mutableStateOf(store.dailyLimitMinutes) }
    var sealSettings by remember { mutableStateOf(store.sealSettings) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var serviceEnabled by remember { mutableStateOf(false) }
    var pendingLockHours by remember { mutableStateOf<Int?>(null) }
    var apps by remember { mutableStateOf(emptyList<InstalledApp>()) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.Default) { loadApps(context) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            serviceEnabled = isServiceEnabled(context)
            delay(1000)
        }
    }

    val locked = nowMillis < store.lockUntilMillis

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(darkBackground)
            .systemBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                Text("IL SIGILLO DI ROBY", color = chewYellow, fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text("Tenuto insieme da Roby. Rotto solo da te.", color = parchment.copy(alpha = 0.6f), fontSize = 13.sp)
            }
        }
        item {
            SectionCard {
                if (serviceEnabled) {
                    Text("Il Sigillo è intatto. I Chew sono tenuti fuori.", color = chewYellow, fontWeight = FontWeight.Bold)
                } else {
                    Text("Il Sigillo è spezzato", color = bloodRed, fontWeight = FontWeight.Bold)
                    Text("Attiva \"Il Sigillo di Roby\" nell'accessibilità, senza non funziona niente. Se Android lo tiene grigio: Info app → ⋮ → Consenti impostazioni con restrizioni.", fontSize = 13.sp)
                    Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Ripara il Sigillo") }
                }
            }
        }
        item {
            SectionCard {
                Text("Tempo concesso al giorno: " + if (limitMinutes == 0) "mai" else "$limitMinutes min", fontWeight = FontWeight.Bold)
                Slider(
                    value = limitMinutes.toFloat(),
                    onValueChange = {
                        limitMinutes = it.toInt()
                        store.dailyLimitMinutes = limitMinutes
                    },
                    valueRange = 0f..180f,
                    steps = 11,
                    enabled = !locked
                )
                Text("0 = i Chew non ti fanno entrare mai. Vale per tutte le app sigillate.", fontSize = 12.sp, color = parchment.copy(alpha = 0.6f))
            }
        }
        item {
            SectionCard {
                Text("Giuramento di Roby", fontWeight = FontWeight.Bold)
                if (locked) {
                    Text("Giuramento attivo. Ancora ${formatRemaining(store.lockUntilMillis - nowMillis)}", color = bloodRed, fontWeight = FontWeight.Bold)
                    Text("Niente modifiche finché non scade. Pensaci la prossima volta.", fontSize = 12.sp)
                } else {
                    Text("Per tutta la durata le app sigillate restano chiuse del tutto e non puoi toglierle dalla lista.", fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 4, 12, 24).forEach { hours ->
                            OutlinedButton(onClick = { pendingLockHours = hours }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f)) {
                                Text("${hours}h")
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sigilla anche le Impostazioni durante il Giuramento", fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Switch(checked = sealSettings, onCheckedChange = {
                            sealSettings = it
                            store.sealSettings = it
                        })
                    }
                }
            }
        }
        item { Text("Le app da sigillare", color = chewYellow, fontWeight = FontWeight.Bold) }
        items(apps, key = { it.packageName }) { app ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(40.dp))
                Spacer(Modifier.width(12.dp))
                Text(app.label, color = parchment, modifier = Modifier.weight(1f))
                Switch(
                    checked = app.packageName in bannedPackages,
                    enabled = !locked,
                    onCheckedChange = { isChecked ->
                        bannedPackages = if (isChecked) bannedPackages + app.packageName else bannedPackages - app.packageName
                        store.bannedPackages = bannedPackages
                    }
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    pendingLockHours?.let { hours ->
        AlertDialog(
            onDismissRequest = { pendingLockHours = null },
            title = { Text("Giuramento di $hours ore") },
            text = { Text("Per $hours ore non potrai togliere nessuna app dal Sigillo. Nemmeno Roby può aiutarti. Sicuro?") },
            confirmButton = {
                TextButton(onClick = {
                    store.lockUntilMillis = System.currentTimeMillis() + hours * 3_600_000L
                    pendingLockHours = null
                }) { Text("Lo giuro") }
            },
            dismissButton = { TextButton(onClick = { pendingLockHours = null }) { Text("Ci ripenso") } }
        )
    }
}
