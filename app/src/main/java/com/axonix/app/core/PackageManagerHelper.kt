package com.axonix.app.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo

data class InstalledApp(
    val packageName: String,
    val label: String,
)

/** Reads real installed applications and launches them through their launcher activity. */
object PackageManagerHelper {

    fun getLaunchableApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = try {
            pm.queryIntentActivities(mainIntent, 0)
        } catch (_: Throwable) {
            emptyList()
        }
        val selfPackage = context.packageName
        val seen = HashSet<String>()
        val apps = ArrayList<InstalledApp>(resolved.size)
        for (info in resolved) {
            val appInfo = info.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName
            if (pkg == selfPackage || !seen.add(pkg)) continue
            val label = try {
                pm.getApplicationLabel(appInfo).toString()
            } catch (_: Throwable) {
                pkg
            }
            apps.add(InstalledApp(pkg, label.ifBlank { pkg }))
        }
        return apps.sortedBy { it.label.lowercase() }
    }

    fun getLabel(context: Context, packageName: String): String? {
        return try {
            val pm = context.packageManager
            val info = pm.getPackageInfo(packageName, 0)
            val appInfo = info.applicationInfo ?: return null
            pm.getApplicationLabel(appInfo).toString().ifBlank { packageName }
        } catch (_: Throwable) {
            null
        }
    }

    fun getVersionName(context: Context, packageName: String): String? {
        return try {
            context.packageManager.getPackageInfo(packageName, 0).versionName
        } catch (_: Throwable) {
            null
        }
    }

    fun isInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    /** Returns null when the app was launched, or a real error message when it could not be launched. */
    fun launchApp(context: Context, packageName: String): String? {
        if (!isInstalled(context, packageName)) {
            return "This app is not installed."
        }
        val launchIntent: Intent? = try {
            context.packageManager.getLaunchIntentForPackage(packageName)
        } catch (_: Throwable) {
            null
        }
        if (launchIntent == null) {
            return "This app has no launchable screen."
        }
        return try {
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
            )
            context.startActivity(launchIntent)
            null
        } catch (_: Throwable) {
            "Could not launch this app."
        }
    }
}
