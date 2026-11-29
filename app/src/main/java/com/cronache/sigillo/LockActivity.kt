package com.cronache.sigillo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.LocalTime
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class LockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val blockedPackage = intent.getStringExtra("pkg") ?: ""
        val appLabel = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(blockedPackage, 0)).toString()
        } catch (e: Exception) {
            "quest'app"
        }
        val store = Store(this)
        val isGlitch = Random.nextInt(8) == 0
        val hour = LocalTime.now().hour
        val isNight = hour >= 22 || hour < 6
        val titleText = if (isGlitch) "ERRORE 0xSAM" else lockTitles.random()
        val quoteText = when {
            isGlitch -> glitchQuotes.random()
            isNight -> (nightQuotes + nightQuotes + dayQuotes).random()
            else -> dayQuotes.random()
        }.replace("{app}", appLabel)

        val limitToday = store.limitToday(blockedPackage)
        val subtitle = when {
            store.isLocked() -> {
                val lastDay = SimpleDateFormat("EEEE d MMMM", Locale.ITALY).format(Date(store.lockUntilMillis - 60_000))
                "Giuramento attivo fino a mezzanotte di $lastDay. Non si torna indietro."
            }
            limitToday == 0 -> "Oggi questa zona è chiusa. Domani si vedrà."
            limitToday != null && limitToday > 0 ->
                "Hai finito i tuoi ${minutesLabel(limitToday)} di oggi. Il tempo riparte a mezzanotte."
            else -> "Questa zona l'hai sigillata tu."
        }
        setContent {
            SigilloTheme { LockScreen(titleText, appLabel, quoteText, subtitle) { goHome() } }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}

val lockTitles = listOf(
    "ZONA SIGILLATA",
    "ACCESSO NEGATO DA ROBY",
    "CHEW A 3 METRI",
    "ZONA INFESTATA",
    "IL SIGILLO TIENE"
)

val dayQuotes = listOf(
    "Un Chew ha mangiato il tuo tempo. Di notte sono ancora più cattivi.",
    "Peter ha provato a hackerare il blocco. Ha scoperto che è scritto bene.",
    "Skibidi Sam scommette che aprirai {app} comunque. Non dargli soddisfazione.",
    "Roby sa cosa stai facendo. Roby c'era già prima di {app}.",
    "Alberto 1v4 contro {app}? Perde. Torna a fare altro.",
    "Denari è sparito per molto meno.",
    "Gebril è caduto dal cielo per salvarti. Torna alla vita vera.",
    "Leonel ha calcolato: apri {app} adesso = ti penti tra 20 minuti.",
    "Occasione Oro: non aprire {app} ti fa guadagnare tempo. Offerta limitata.",
    "Trimpa arriva solo nei momenti disperati. Questo è uno di quelli.",
    "Nico ha aperto un portale per scappare da {app}. Seguilo.",
    "Telefono fa Drin. Rispondi alla vita vera, non a {app}.",
    "Modalità Party disattivata. {app} resta chiusa.",
    "3 Mesi che dici \"solo cinque minuti\" su {app}.",
    "Robot Calico ha analizzato i tuoi dati: su {app} ci sei stato abbastanza.",
    "Chi è Franco? Non si sa, ma non vuole che apri {app}.",
    "Alberto 1v4 Jazz: anche con la musica giusta, {app} resta chiusa.",
    "Dyk Vibes ha spostato le strade. Verso {app} non c'è più nessuna via.",
    "I Laboratori dicono che {app} ti ha già hackerato abbastanza.",
    "Rec Rum era una città piena di gente come te con {app} aperta. Ora è vuota.",
    "Ultima Canzone: è l'ultima volta che ci provi oggi. Forse.",
    "Timer Battle: stavolta il timer l'hai fermato tu, e hai perso."
)

val nightQuotes = listOf(
    "È notte. I Chew sono aggressivi. {app} può aspettare domani.",
    "Di notte i Chew corrotti ti trovano da solo davanti allo schermo. Vai a dormire.",
    "Peter dice che a quest'ora il codice del Diddyverso glitcha. {app} pure.",
    "Roby alle 3 di notte? Roby dorme. Fai come Roby."
)

val glitchQuotes = listOf(
    "Skibidi Sam ha riscritto questa schermata. {app} è comunque chiusa.",
    "Il Diddyverso sta glitchando. Tranquillo, il Sigillo regge. {app} no.",
    "Sam ha provato a sbloccare {app}. Roby ha detto di no."
)

@Composable
fun LockScreen(titleText: String, appLabel: String, quoteText: String, subtitle: String, onLeave: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(darkBackground)
            .systemBarsPadding()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(titleText, color = bloodRed, fontSize = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(appLabel, color = chewYellow, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text(quoteText, color = parchment, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Text(subtitle, color = parchment.copy(alpha = 0.6f), fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))
        Button(onClick = onLeave) { Text("Torna a Dyk Vibes") }
    }
}
