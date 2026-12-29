package com.axonix.app.core

/**
 * Best-effort Shizuku connection check without adding the Shizuku library.
 * Shizuku registers a binder service named "shizuku" in the Android service manager
 * while it is running. When the lookup fails, the status is reported as disconnected.
 */
object ShizukuStatus {

    fun isConnected(): Boolean {
        return try {
            val serviceManager = Class.forName("android.os.ServiceManager")
            val getService = serviceManager.getMethod("getService", String::class.java)
            getService.invoke(null, "shizuku") != null
        } catch (_: Throwable) {
            false
        }
    }
}
