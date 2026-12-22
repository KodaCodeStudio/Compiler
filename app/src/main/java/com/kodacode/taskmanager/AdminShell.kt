package com.kodacode.taskmanager

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

internal object SafeCommands {
    private val packageName = "[A-Za-z0-9_.]+"
    private val component = "[A-Za-z0-9_.]+/[A-Za-z0-9_.$]+"
    private val animationKey = "(window_animation_scale|transition_animation_scale|animator_duration_scale)"
    private val rules = listOf(
        Regex("pm (disable-user|enable) --user 0 " + packageName),
        Regex("pm (disable-user|enable) --user 0 " + component),
        Regex("am force-stop --user 0 " + packageName),
        Regex("settings get global " + animationKey),
        Regex("settings put global " + animationKey + " [0-9]+(\\.[0-9]+)?")
    )

    fun allows(command: String): Boolean =
        command.length <= 300 && !command.contains(';') && !command.contains('\n') &&
            !command.contains('|') && rules.any { it.matches(command) }
}

internal class AdminShell(
    private val activity: Activity,
    private val onChanged: () -> Unit
) {
    @Volatile private var root = false
    @Volatile private var remote: IPrivilegedShell? = null
    @Volatile private var binding = false
    private val requestCode = 7812

    private val serviceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(activity, ShellUserService::class.java))
            .processNameSuffix("admin")
            .tag("TaskManagerAdmin")
            .version(2)
            .daemon(false)
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remote = IPrivilegedShell.Stub.asInterface(service)
            binding = true
            activity.runOnUiThread { onChanged() }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remote = null
            binding = false
            activity.runOnUiThread { onChanged() }
        }
    }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        activity.runOnUiThread { bindIfAllowed() }
    }

    private val deadListener = Shizuku.OnBinderDeadListener {
        remote = null
        binding = false
        activity.runOnUiThread { onChanged() }
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == requestCode && result == PackageManager.PERMISSION_GRANTED) {
            bindService()
        } else if (code == requestCode) {
            activity.runOnUiThread {
                android.widget.Toast.makeText(activity, "Shizuku permission denied", android.widget.Toast.LENGTH_LONG).show()
                onChanged()
            }
        }
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(deadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        refresh()
    }

    fun hasAccess(): Boolean = root || remote != null
    fun isRoot(): Boolean = root
    fun isShizukuConnected(): Boolean = remote != null

    fun refresh() {
        Thread {
            root = runCatching { RustBridge.rootAvailable() }.getOrDefault(false)
            activity.runOnUiThread {
                bindIfAllowed()
                onChanged()
            }
        }.start()
    }

    fun connect() {
        try {
            if (!Shizuku.pingBinder()) {
                val launch = activity.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (launch != null) {
                    activity.startActivity(launch)
                } else {
                    activity.startActivity(Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://shizuku.rikka.app/download/")
                    ))
                }
                android.widget.Toast.makeText(activity, "Start Shizuku, then return here", android.widget.Toast.LENGTH_LONG).show()
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                bindService()
            } else {
                Shizuku.requestPermission(requestCode)
            }
        } catch (error: Throwable) {
            android.widget.Toast.makeText(
                activity,
                "Shizuku unavailable: " + (error.message ?: "check its setup"),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun bindIfAllowed() {
        try {
            if (Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            ) {
                bindService()
            }
        } catch (_: Throwable) {
        }
    }

    private fun bindService() {
        if (remote != null || binding) return
        try {
            binding = true
            Shizuku.bindUserService(serviceArgs, connection)
        } catch (error: Throwable) {
            binding = false
            remote = null
            android.widget.Toast.makeText(
                activity,
                "Shizuku service error: " + (error.message ?: "not connected"),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    fun execute(command: String): String {
        if (!SafeCommands.allows(command)) return "ERROR: unsafe or unsupported command"
        if (root) return executeRoot(command)
        return try {
            remote?.execute(command) ?: "ERROR: connect Shizuku or grant root access"
        } catch (error: Throwable) {
            "ERROR: " + (error.message ?: "privileged command failed")
        }
    }

    fun executeAsync(command: String, callback: (String) -> Unit) {
        if (!SafeCommands.allows(command)) {
            callback("ERROR: unsafe or unsupported command")
            return
        }
        if (!hasAccess()) {
            connect()
            callback("ERROR: connect Shizuku or grant root access")
            return
        }
        Thread {
            val result = execute(command)
            activity.runOnUiThread { callback(result) }
        }.start()
    }

    private fun executeRoot(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val finished = process.waitFor(10, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "ERROR: command timed out"
            }
            val output = process.inputStream.bufferedReader().readText().trim()
            val error = process.errorStream.bufferedReader().readText().trim()
            if (process.exitValue() == 0) output.ifBlank { "OK" }
            else "ERROR: " + error.ifBlank { output.ifBlank { "command failed" } }
        } catch (error: Throwable) {
            "ERROR: " + (error.message ?: "root command failed")
        }
    }

    fun close() {
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeBinderDeadListener(deadListener)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        if (binding) {
            runCatching { Shizuku.unbindUserService(serviceArgs, connection, true) }
        }
        binding = false
        remote = null
    }
}
