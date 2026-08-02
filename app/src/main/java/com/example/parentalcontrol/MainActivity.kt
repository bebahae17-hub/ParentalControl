package com.example.parentalcontrol

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: AppPreferences
    private var pendingUnlock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = AppPreferences(this)
        pendingUnlock = intent.getBooleanExtra(EXTRA_UNLOCK_REQUEST, false)

        if (prefs.getPinHash() == null) {
            showSetPinDialog()
        } else {
            requirePinThenShowDashboard()
        }
    }

    private fun requirePinThenShowDashboard() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.enter_pin_title))
            .setView(input)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.enter)) { _, _ ->
                val hash = PinUtils.sha256(input.text.toString())
                if (hash == prefs.getPinHash()) {
                    if (pendingUnlock) {
                        // Parent successfully unlocked -> turn off lock mode & stop overlay
                        prefs.setLockModeEnabled(false)
                        stopService(Intent(this, LockOverlayService::class.java))
                    }
                    showDashboard()
                } else {
                    Toast.makeText(this, getString(R.string.wrong_pin), Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .show()
    }

    private fun showSetPinDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.set_pin_title))
            .setView(input)
            .setCancelable(false)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                if (input.text.toString().length < 4) {
                    Toast.makeText(this, "استخدم 4 أرقام على الأقل", Toast.LENGTH_SHORT).show()
                    showSetPinDialog()
                    return@setPositiveButton
                }
                prefs.setPinHash(PinUtils.sha256(input.text.toString()))
                showDashboard()
            }
            .show()
    }

    private fun showDashboard() {
        val toggle = findViewById<SwitchMaterial>(R.id.switchLockMode)
        toggle.isChecked = prefs.isLockModeEnabled()
        toggle.setOnCheckedChangeListener { _, checked ->
            if (checked && !hasAllPermissions()) {
                Toast.makeText(this, "يرجى منح كل الصلاحيات المطلوبة أولاً", Toast.LENGTH_LONG).show()
                requestPermissions()
                toggle.isChecked = false
                return@setOnCheckedChangeListener
            }
            prefs.setLockModeEnabled(checked)
            if (checked) {
                ContextCompat.startForegroundService(this, Intent(this, LockOverlayService::class.java))
            } else {
                stopService(Intent(this, LockOverlayService::class.java))
            }
        }

        findViewById<Button>(R.id.btnChooseApps).setOnClickListener {
            startActivity(Intent(this, AppWhitelistActivity::class.java))
        }

        findViewById<Button>(R.id.btnDeviceAdmin).setOnClickListener {
            enableDeviceAdmin()
        }
    }

    private fun hasAllPermissions(): Boolean {
        val overlayOk = Settings.canDrawOverlays(this)
        val accessibilityOk = isAccessibilityServiceEnabled()
        return overlayOk && accessibilityOk
    }

    private fun requestPermissions() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }
        if (!isAccessibilityServiceEnabled()) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = "$packageName/.AppWatcherAccessibilityService"
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        return enabled.contains(expected)
    }

    private fun enableDeviceAdmin() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, DeviceAdminReceiverImpl::class.java)

        if (dpm.isAdminActive(adminComponent)) {
            Toast.makeText(this, "صلاحية مسؤول الجهاز مفعلة بالفعل", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "هذا يمنع الطفل من إلغاء تثبيت تطبيق الرقابة الأبوية."
            )
        }
        startActivity(intent)
    }

    companion object {
        const val EXTRA_UNLOCK_REQUEST = "extra_unlock_request"
    }
}
