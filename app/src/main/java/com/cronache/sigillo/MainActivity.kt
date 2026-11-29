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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SigilloTheme { SigilloScreen() } }
    }
}

data class InstalledApp(val packageName: String, val label: String, val icon: ImageBitmap)

val dayNames = listOf("Lunedì", "Martedì", "Mercoledì", "Giovedì", "Venerdì", "Sabato", "Domenica")
val presetMinutes = listOf(0, 15, 30, 60, 120, 240, 360, 720)
val taglines = listOf(
    "Tenuto insieme da Roby. Rotto solo da te.",
    "Roby conosce i segreti. Anche il tuo tempo schermo.",
    "Dyk Vibes cambia strada. I tuoi limiti no.",
    "Peter ha controllato il codice: il Sigillo è pulito.",
    "Occasione Oro: il tempo che non sprechi."
)

fun minutesLabel(minutes: Int): String = when {
    minutes == 0 -> "Chiusa"
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

fun nextPreset(current: Int): Int = presetMinutes[(presetMinutes.indexOf(current) + 1) % presetMinutes.size]

fun summarize(limits: IntArray): String =
    if (limits.all { it == limits[0] }) {
        when {
            limits[0] < 0 -> "Libera tutti i giorni"
            limits[0] == 0 -> "Chiusa sempre"
            else -> "${minutesLabel(limits[0])} al giorno"
        }
    } else {
        "Orari diversi per giorno"
    }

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
    var rules by remember { mutableStateOf(store.rules) }
    var sealSettings by remember { mutableStateOf(store.sealSettings) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var serviceEnabled by remember { mutableStateOf(false) }
    var pendingLockDays by remember { mutableStateOf<Int?>(null) }
    var editingPackage by remember { mutableStateOf<String?>(null) }
    var apps by remember { mutableStateOf(emptyList<InstalledApp>()) }
    val tagline = remember { taglines.random() }

    fun updateLimit(packageName: String, dayIndex: Int, minutes: Int) {
        val current = rules[packageName] ?: return
        val updated = current.copyOf().also { it[dayIndex] = minutes }
        rules = rules + (packageName to updated)
        store.rules = rules
    }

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
    val hour = LocalTime.now().hour
    val isNight = hour >= 22 || hour < 6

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
                Text(tagline, color = parchment.copy(alpha = 0.6f), fontSize = 13.sp)
            }
        }
        item {
            SectionCard {
                if (serviceEnabled) {
                    Text("Il Sigillo è intatto. I Chew restano a Rec Rum.", color = chewYellow, fontWeight = FontWeight.Bold)
                } else {
                    Text("Il Sigillo è spezzato. Skibidi Sam ci sta lavorando.", color = bloodRed, fontWeight = FontWeight.Bold)
                    Text("Attiva \"Il Sigillo di Roby\" nell'accessibilità, senza non funziona niente. Se Android lo tiene grigio: Info app → ⋮ → Consenti impostazioni con restrizioni.", fontSize = 13.sp)
                    Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Ripara il Sigillo") }
                }
                Text(
                    if (isNight) "È notte: i Chew sono aggressivi. Stai al sicuro." else "È giorno: i Chew sono pacifici. Per ora.",
                    fontSize = 12.sp,
                    color = parchment.copy(alpha = 0.6f)
                )
            }
        }
        item {
            SectionCard {
                Text("Il Giuramento di Roby", fontWeight = FontWeight.Bold)
                if (locked) {
                    Text("Giuramento attivo. Ancora ${formatRemaining(store.lockUntilMillis - nowMillis)}", color = bloodRed, fontWeight = FontWeight.Bold)
                    Text("Niente modifiche finché non scade a mezzanotte. Pensaci la prossima volta.", fontSize = 12.sp)
                } else {
                    Text("Come Timer Battle, ma al contrario: il tempo lo fermi tu. Le zone sigillate restano chiuse del tutto fino a mezzanotte e non puoi cambiare niente.", fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "Oggi", 2 to "2 gg", 3 to "3 gg", 7 to "7 gg").forEach { (days, label) ->
                            OutlinedButton(onClick = { pendingLockDays = days }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f)) {
                                Text(label)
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
        item {
            Column {
                Text("Le zone da sigillare", color = chewYellow, fontWeight = FontWeight.Bold)
                Text("Accendi lo switch per sigillare, tocca la zona per decidere giorni e tempi come direbbe Leonel. Il conteggio riparte a mezzanotte.", fontSize = 12.sp, color = parchment.copy(alpha = 0.6f))
            }
        }
        items(apps, key = { it.packageName }) { app ->
            val limits = rules[app.packageName]
            val usedMinutes = store.usedMillis(app.packageName) / 60_000L
            val todayLimit = limits?.get(store.todayIndex())
            val subtitle = when {
                limits == null -> ""
                todayLimit == null || todayLimit < 0 -> "${summarize(limits)} · oggi libera"
                todayLimit == 0 -> "${summarize(limits)} · oggi chiusa"
                else -> "${summarize(limits)} · oggi $usedMinutes / $todayLimit min"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = limits != null && !locked) { editingPackage = app.packageName }
                    .padding(vertical = 4.dp)
            ) {
                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(40.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, color = parchment)
                    if (subtitle.isNotEmpty()) Text(subtitle, fontSize = 11.sp, color = chewYellow.copy(alpha = 0.8f))
                }
                Switch(
                    checked = limits != null,
                    enabled = !locked,
                    onCheckedChange = { isChecked ->
                        rules = if (isChecked) rules + (app.packageName to IntArray(7) { 0 }) else rules - app.packageName
                        store.rules = rules
                    }
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    editingPackage?.let { packageName ->
        val limits = rules[packageName]
        val appLabel = apps.firstOrNull { it.packageName == packageName }?.label ?: packageName
        if (limits != null) {
            AlertDialog(
                onDismissRequest = { editingPackage = null },
                title = { Text("Cronaca di $appLabel") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Scegli in che giorni la zona è sigillata e quanto tempo concedi. Tocca il tempo per cambiarlo.", fontSize = 12.sp)
                        dayNames.forEachIndexed { index, dayName ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(dayName, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = limits[index] >= 0,
                                    onCheckedChange = { isOn -> updateLimit(packageName, index, if (isOn) 60 else -1) }
                                )
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { updateLimit(packageName, index, nextPreset(limits[index])) },
                                    enabled = limits[index] >= 0,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.width(84.dp)
                                ) {
                                    Text(if (limits[index] >= 0) minutesLabel(limits[index]) else "Libera", fontSize = 12.sp)
                                }
                            }
                        }
                        TextButton(onClick = {
                            rules = rules + (packageName to IntArray(7) { limits[0] })
                            store.rules = rules
                        }) { Text("Copia il lunedì su tutti i giorni") }
                    }
                },
                confirmButton = { TextButton(onClick = { editingPackage = null }) { Text("Fatto") } }
            )
        }
    }

    pendingLockDays?.let { days ->
        val lastDayText = LocalDate.now().plusDays((days - 1).toLong())
            .format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALY))
        AlertDialog(
            onDismissRequest = { pendingLockDays = null },
            title = { Text("Giuramento di Roby") },
            text = { Text("Fino a mezzanotte di $lastDayText tutte le zone sigillate restano chiuse del tutto e non puoi cambiare niente. Nemmeno Roby può aiutarti. Sicuro?") },
            confirmButton = {
                TextButton(onClick = {
                    store.lockUntilMillis = store.midnightAfterDays(days)
                    pendingLockDays = null
                }) { Text("Lo giuro") }
            },
            dismissButton = { TextButton(onClick = { pendingLockDays = null }) { Text("Ci ripenso") } }
        )
    }
}
