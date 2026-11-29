package com.cronache.sigillo

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent

class SigilloService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var store: Store
    private var currentPackage: String? = null
    private var enteredAtMillis = 0L
    private var lastBlockMillis = 0L

    private val sealedPackages = setOf(
        "com.android.settings",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller"
    )

    private val ticker = object : Runnable {
        override fun run() {
            enforce()
            handler.postDelayed(this, 5000)
        }
    }

    override fun onServiceConnected() {
        store = Store(this)
        store.cleanOldUsage()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val eventPackage = event.packageName?.toString() ?: return
        if (eventPackage == "com.android.systemui" || eventPackage.contains("inputmethod")) return
        commitUsage()
        currentPackage = if (eventPackage == packageName) null else eventPackage
        enteredAtMillis = System.currentTimeMillis()
        enforce()
    }

    private fun commitUsage() {
        val activePackage = currentPackage ?: return
        val nowMillis = System.currentTimeMillis()
        val screenOn = (getSystemService(POWER_SERVICE) as PowerManager).isInteractive
        if (screenOn && activePackage in store.bannedPackages) {
            store.addUsed(activePackage, nowMillis - enteredAtMillis)
        }
        enteredAtMillis = nowMillis
    }

    private fun enforce() {
        val activePackage = currentPackage ?: return
        commitUsage()
        val settingsSealed = store.isLocked() && store.sealSettings && activePackage in sealedPackages
        if (settingsSealed || store.shouldBlock(activePackage)) block(activePackage)
    }

    private fun block(blockedPackage: String) {
        val nowMillis = System.currentTimeMillis()
        if (nowMillis - lastBlockMillis < 1500) return
        lastBlockMillis = nowMillis
        currentPackage = null
        performGlobalAction(GLOBAL_ACTION_HOME)
        startActivity(
            Intent(this, LockActivity::class.java)
                .putExtra("pkg", blockedPackage)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }
}
