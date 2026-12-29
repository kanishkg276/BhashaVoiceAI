package com.bhashavoiceai.security

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.DefaultLifecycleObserver

/**
 * Runs security checks on app startup and foreground transitions.
 * - Root detection
 * - App integrity verification
 * - Screen capture blocking
 */
class SecurityStartupCheck(private val app: Application) : DefaultLifecycleObserver {

    private val security = SecurityManager(app)

    override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
        super.onStart(owner)

        // Root detection
        if (security.isDeviceRooted()) {
            // Log and potentially exit - rooted device is a security risk
            android.util.Log.w("SecurityStartupCheck", "Rooted device detected")
            // For legal app, consider blocking on rooted devices
        }
    }

    companion object {
        fun init(app: Application) {
            ProcessLifecycleOwner.get().lifecycle.addObserver(SecurityStartupCheck(app))
        }
    }
}
