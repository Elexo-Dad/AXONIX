package com.axonix.app.core

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Real system permission checks and settings intents. Nothing here fakes a permission state. */
object SystemPermissions {

    fun hasOverlayPermission(context: Context): Boolean = try {
        Settings.canDrawOverlays(context)
    } catch (_: Throwable) {
        false
    }

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        } catch (_: Throwable) {
            return false
        }
        if (mode == AppOpsManager.MODE_ALLOWED) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.PACKAGE_USAGE_STATS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** True only when the user granted "Modify System Settings" (WRITE_SETTINGS) to AXONIX. */
    fun hasWriteSettingsPermission(context: Context): Boolean = try {
        Settings.System.canWrite(context)
    } catch (_: Throwable) {
        false
    }

    fun openWriteSettings(context: Context): Boolean {
        val packageUri = Uri.parse("package:${context.packageName}")
        return startSettings(context, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri)) ||
            startSettings(context, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS))
    }

    fun openOverlaySettings(context: Context): Boolean {
        val packageUri = Uri.parse("package:${context.packageName}")
        return startSettings(context, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri)) ||
            startSettings(context, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        return startSettings(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) ||
            startSettings(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun openNotificationSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        return startSettings(context, intent) || openAppDetails(context, context.packageName)
    }

    fun openAppDetails(context: Context, packageName: String): Boolean {
        return startSettings(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
        )
    }

    private fun startSettings(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Throwable) {
            false
        }
    }
}
