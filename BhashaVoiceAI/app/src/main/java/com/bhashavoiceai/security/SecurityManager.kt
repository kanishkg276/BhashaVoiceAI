package com.bhashavoiceai.security

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Central security manager for BhashaVoice AI.
 * Provides: root detection, app integrity verification, screen capture blocking,
 * biometric lock, AES-256-GCM encryption for documents, and secure key storage.
 */
class SecurityManager(private val context: Context) {

    private val masterKeyAlias: String by lazy {
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
    }

    private val encryptedPrefs: androidx.security.crypto.EncryptedSharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            "bhashavoiceai_secure_prefs",
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Encrypts document content using AES-256-GCM before storing.
     * Returns base64-encoded ciphertext prepended with IV.
     */
    fun encryptDocument(plaintext: String): String {
        val key = generateOrGetDocumentKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        // IV + ciphertext
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return android.util.Base64.encodeToString(combined, android.util.Base64.NO_WRAP)
    }

    /**
     * Decrypts document content.
     */
    fun decryptDocument(ciphertextB64: String): String {
        val key = generateOrGetDocumentKey()
        val combined = android.util.Base64.decode(ciphertextB64, android.util.Base64.NO_WRAP)
        val iv = ByteArray(12)
        val actualCiphertext = ByteArray(combined.size - 12)
        System.arraycopy(combined, 0, iv, 0, 12)
        System.arraycopy(combined, 12, actualCiphertext, 0, actualCiphertext.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plaintext = cipher.doFinal(actualCiphertext)
        return String(plaintext, Charsets.UTF_8)
    }

    private fun generateOrGetDocumentKey(): SecretKey {
        return encryptedPrefs.getString("doc_key", null)?.let {
            javax.crypto.spec.SecretKeySpec(
                android.util.Base64.decode(it, android.util.Base64.DEFAULT),
                "AES"
            )
        } ?: run {
            val kg = KeyGenerator.getInstance("AES")
            kg.init(256)
            val key = kg.generateKey()
            val encoded = android.util.Base64.encodeToString(key.encoded, android.util.Base64.NO_WRAP)
            encryptedPrefs.edit().putString("doc_key", encoded).apply()
            key
        }
    }

    /**
     * Detects if the device is rooted.
     */
    fun isDeviceRooted(): Boolean {
        val rootIndicators = listOf(
            "/system/app/Superuser.apk",
            "/system/xbin/su",
            "/system/bin/su",
            "/system/xbin/daemonsu",
            "/system/bin/daemonsu",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/data/local/su"
        )
        if (rootIndicators.any { java.io.File(it).exists() }) return true
        // Check for root management apps
        val packages = context.packageManager
            .getInstalledApplications(PackageManager.GET_META_DATA)
            .map { it.packageName }
        val suspiciousPackages = listOf(
            "com.noshufou.android.su",
            "com.noshufou.android.su.ext",
            "com.koushikdutta.superuser",
            "com.zachspong.temprootremove",
            "com.thirdparty.superuser",
            "eu.chainfire.supersu",
            "com.koushikdutta.rommanager",
            "com.koushikdutta.rommanager.license",
            "com.dimonvideo.luckypatcher",
            "com.chelpus.lackypatch",
            "com.ramdroid.appquarantine"
        )
        return packages.any { suspiciousPackages.contains(it) }
    }

    /**
     * Verifies the app's signature matches the expected one (anti-tamper).
     * Call this on app startup; if it fails, exit.
     */
    fun verifyAppSignature(expectedSignature: String?): Boolean {
        if (expectedSignature == null || expectedSignature.isEmpty()) return true // skip in dev
        try {
            val info = context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNATURES
            )
            if (info.signatures == null || info.signatures.isEmpty()) return false
            val sig = info.signatures[0].toByteArray()
            val md = java.security.MessageDigest.getInstance("SHA-256")
            val digest = md.digest(sig)
            val actual = digest.joinToString("") { "%02x".format(it) }
            return actual == expectedSignature
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Blocks screenshots and screen recording on the given activity.
     * Call in onCreate before setContentView.
     */
    fun blockScreenCapture(activity: Activity) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    /**
     * Allows screen capture again.
     */
    fun allowScreenCapture(activity: Activity) {
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    /**
     * Checks if biometric authentication is available.
     */
    fun isBiometricAvailable(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            BiometricManager.from(context).canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        } else false
    }

    /**
     * Stores a flag requiring app lock.
     */
    fun requireAppLock(required: Boolean) {
        encryptedPrefs.edit().putBoolean("require_lock", required).apply()
    }

    fun isAppLockRequired(): Boolean {
        return encryptedPrefs.getBoolean("require_lock", false)
    }

    /**
     * Securely wipes sensitive temporary data.
     */
    fun clearSensitivePrefs() {
        encryptedPrefs.edit().clear().apply()
    }
}
