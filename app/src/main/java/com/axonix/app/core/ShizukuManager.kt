package com.axonix.app.core

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

enum class ShizukuConnectionState { NOT_INSTALLED, NOT_RUNNING, PERMISSION_REQUIRED, CONNECTED, CONNECTION_LOST, ERROR }

object ShizukuManager {
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val REQUEST_CODE = 1001

    private lateinit var appContext: Context
    private var initialized = false
    private var listenersRegistered = false
    private var previouslyConnected = false

    private val _state = MutableStateFlow(ShizukuConnectionState.NOT_RUNNING)
    val state: StateFlow<ShizukuConnectionState> = _state.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refresh()
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        previouslyConnected = previouslyConnected || _state.value == ShizukuConnectionState.CONNECTED
        _state.value = ShizukuConnectionState.CONNECTION_LOST
    }
    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
        if (requestCode == REQUEST_CODE) {
            refresh()
        }
    }

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
        registerListeners()
        refresh()
    }

    private fun registerListeners() {
        if (listenersRegistered) return
        try {
            Shizuku.addBinderReceivedListener(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
            listenersRegistered = true
        } catch (_: Throwable) {
        }
    }

    fun refresh() {
        if (!initialized) return
        try {
            val installed = try {
                appContext.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            if (!installed) {
                _state.value = ShizukuConnectionState.NOT_INSTALLED
                return
            }
            val binderAlive = try {
                Shizuku.pingBinder()
            } catch (_: Throwable) {
                false
            }
            if (!binderAlive) {
                _state.value = if (previouslyConnected) ShizukuConnectionState.CONNECTION_LOST else ShizukuConnectionState.NOT_RUNNING
                return
            }
            val granted = try {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            } catch (_: Throwable) {
                false
            }
            if (!granted) {
                _state.value = ShizukuConnectionState.PERMISSION_REQUIRED
                return
            }
            previouslyConnected = true
            _state.value = ShizukuConnectionState.CONNECTED
        } catch (_: Throwable) {
            _state.value = ShizukuConnectionState.ERROR
        }
    }

    fun requestPermission() {
        if (!initialized) return
        try {
            if (Shizuku.pingBinder()) {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        } catch (_: Throwable) {
            _state.value = ShizukuConnectionState.ERROR
        }
    }

    fun isReady(): Boolean = _state.value == ShizukuConnectionState.CONNECTED
}
