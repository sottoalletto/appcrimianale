package com.cronache.sigillo

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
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
import java.util.Date
import java.util.Locale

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
        val quoteText = chronicleQuotes.random().replace("{app}", appLabel)
        val subtitle = if (store.isLocked()) {
            val untilText = SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(store.lockUntilMillis))
            "Giuramento attivo fino alle $untilText. Non si torna indietro."
        } else {
            "Questa zona l'hai sigillata tu. Chiediti perché."
        }
        setContent {
            SigilloTheme { LockScreen(appLabel, quoteText, subtitle) { goHome() } }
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

val chronicleQuotes = listOf(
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
    "Nico ha aperto un portale per scappare da {app}. Seguilo."
)

@Composable
fun LockScreen(appLabel: String, quoteText: String, subtitle: String, onLeave: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(darkBackground)
            .systemBarsPadding()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("ZONA SIGILLATA", color = bloodRed, fontSize = 32.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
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
