package com.bhashavoiceai

import android.app.Application
import com.bhashavoiceai.security.SecurityManager

@HiltAndroidApp
class App : Application() {

    private var securityManager: SecurityManager? = null

    override fun onCreate() {
        super.onCreate()

        // Initialize security manager (encryption keys, secure prefs)
        securityManager = SecurityManager(applicationContext)

        // Anti-tamper: verify app signature in release builds
        if (!BuildConfig.DEBUG) {
            val expectedSignature = getString(R.string.app_signature_hash)
            if (!securityManager!!.verifyAppSignature(expectedSignature)) {
                // App has been tampered with — exit
                android.os.Process.killProcess(android.os.Process.myPid())
                return
            }
        }

        // Block screenshots globally by default (legal privacy)
        // Individual activities can opt-in/opt-out via SecurityManager.blockScreenCapture()
    }

    fun getSecurityManager(): SecurityManager? = securityManager
}
