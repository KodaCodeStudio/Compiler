package com.kodacode.taskmanager

import android.app.Activity
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {
    private val bg = 0xFF080D13.toInt()
    private val panel = 0xFF111A24.toInt()
    private val accent = 0xFF69E0C1.toInt()
    private val fg = 0xFFEDF4F8.toInt()
    private val muted = 0xFF8AA0B5.toInt()
    private val stroke = 0xFF263442.toInt()
    private lateinit var nav: LinearLayout
    private lateinit var body: LinearLayout
    private var tab = 0
    private var rooted: Boolean? = null
    private lateinit var admin: AdminShell
    private val handler = Handler(Looper.getMainLooper())

    private data class AppItem(val info: ApplicationInfo, val name: String, val used: Long)
    private data class BootItem(val pkg: String, val cls: String, val name: String, val enabled: Boolean) {
        val id get() = "$pkg/$cls"
    }

    private val refresh = object : Runnable {
        override fun run() {
            Thread {
                val cpu = runCatching { RustBridge.cpuPercent() }.getOrDefault(-1f)
                runOnUiThread { if (tab == 0) { body.removeAllViews(); dashboard(cpu) } }
            }.start()
            handler.postDelayed(this, 5000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val head = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(22), dp(22), dp(12)) }
        head.addView(txt("SYSTEM MONITOR", 10, accent, true))
        head.addView(txt("Task Manager", 27, fg, true).apply { setPadding(0, dp(5), 0, 0) })
        root.addView(head)
        nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(14), dp(8), dp(14), dp(12)) }
        root.addView(nav)
        val scroll = ScrollView(this).apply { clipToPadding = false }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(4), dp(18), dp(24)) }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        admin = AdminShell(this) { handler.post { if (this::admin.isInitialized) render() } }
        render()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
        admin.refresh()
        if (tab == 2) checkRoot()
    }

    override fun onDestroy() {
        if (this::admin.isInitialized) admin.close()
        super.onDestroy()
    }

    override fun onPause() { handler.removeCallbacks(refresh); super.onPause() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun txt(s: String, size: Int, color: Int = fg, bold: Boolean = false) =
        TextView(this).apply {
            text = s; textSize = size.toFloat(); setTextColor(color); includeFontPadding = false
            typeface = if (bold) Typeface.create("sans-serif-medium", 0) else Typeface.create("sans-serif", 0)
        }
    private fun shape(color: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(17).toFloat(); setStroke(dp(1), stroke) }
    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(15), dp(16), dp(15))
        background = shape(panel)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(11) }
    }
    private fun heading(s: String, sub: String) {
        body.addView(txt(s, 16, fg, true).apply { setPadding(dp(2), dp(10), 0, dp(5)) })
        body.addView(txt(sub, 12, muted).apply { setPadding(dp(2), 0, 0, dp(12)) })
    }
    private fun render() {
        nav.removeAllViews()
        listOf("Overview", "Apps", "Startup", "Tweaks", "Services").forEachIndexed { i, s ->
            val v = txt(s, 13, if (tab == i) bg else muted, true).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { setColor(if (tab == i) accent else panel); cornerRadius = dp(12).toFloat() }
                setPadding(dp(9), dp(12), dp(9), dp(12))
                setOnClickListener { tab = i; render() }
            }
            nav.addView(v, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) marginStart = dp(8) })
        }
        body.removeAllViews()
        when (tab) { 0 -> dashboard(-1f); 1 -> apps(); 2 -> startup(); 3 -> renderTweaks(); else -> renderServices() }
    }
    private fun dashboard(cpu: Float) {
        heading("DEVICE HEALTH", "Live system overview")
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val ram = (100L * (mi.totalMem - mi.availMem).coerceAtLeast(0) / mi.totalMem.coerceAtLeast(1)).toInt()
        val c = card()
        c.addView(txt("MEMORY", 11, muted, true))
        c.addView(txt("$ram%", 27, accent, true).apply { setPadding(0, dp(8), 0, dp(5)) })
        c.addView(txt("${bytes(mi.totalMem - mi.availMem)} used  /  ${bytes(mi.totalMem)} total", 12, fg).apply { setPadding(0, 0, 0, dp(10)) })
        c.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = ram; progressTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(stroke)
        }, LinearLayout.LayoutParams(-1, dp(6)))
        body.addView(c)
        val st = StatFs(Environment.getDataDirectory().path)
        val used = st.totalBytes - st.availableBytes
        val pct = (100L * used / st.totalBytes.coerceAtLeast(1)).toInt()
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(metric("CPU LOAD", if (cpu >= 0) "${cpu.toInt()}%" else "…", "Live sample"), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(metric("STORAGE", "$pct%", "${bytes(used)} used"), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(9) })
        body.addView(row)
        heading("QUICK ACCESS", "Installed apps and startup entries")
        listOf("Installed apps" to 1, "Startup entries" to 2).forEach { (name, target) ->
            val item = card().apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                addView(txt(name, 15, fg, true), LinearLayout.LayoutParams(0, -2, 1f))
                addView(txt("VIEW  →", 11, accent, true))
                setOnClickListener { tab = target; render() }
            }
            body.addView(item)
        }
        body.addView(txt("Android limits background process control. Only supported system controls are shown.", 11, muted))
    }
    private fun metric(title: String, value: String, detail: String) = card().apply {
        addView(txt(title, 10, muted, true))
        addView(txt(value, 25, fg, true).apply { setPadding(0, dp(10), 0, dp(5)) })
        addView(txt(detail, 11, muted))
    }
    private fun apps() {
        heading("INSTALLED APPS", "Stop user apps you choose")
        if (!admin.hasAccess()) accessCard()
        if (!usageAllowed()) {
            val c = card()
            c.addView(txt("Usage access", 15, fg, true))
            c.addView(txt("Optional: allow access to sort apps by recent activity.", 12, muted).apply { setPadding(0, dp(7), 0, dp(12)) })
            c.addView(action("GRANT ACCESS") { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) })
            body.addView(c)
        }
        val items = installed()
        body.addView(txt("${items.size} apps", 11, muted).apply { setPadding(0, 0, 0, dp(10)) })
        items.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12)); background = shape(panel)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
            }
            row.addView(ImageView(this).apply { runCatching { setImageDrawable(item.info.loadIcon(packageManager)) } }, LinearLayout.LayoutParams(dp(40), dp(40)))
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(6), 0) }
            box.addView(txt(item.name, 14, fg, true))
            box.addView(txt(if (item.used > 0) ago(item.used) else "No recent activity", 11, muted).apply { setPadding(0, dp(4), 0, 0) })
            row.addView(box, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(action("STOP") { stopSelectedApp(item) })
            row.addView(action("INFO") { openSettings(item.info.packageName) })
            body.addView(row)
        }
    }
    private fun installed(): List<AppItem> {
        val now = System.currentTimeMillis()
        val usage = if (usageAllowed()) runCatching {
            (getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager)
                .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86400000L, now)
                .orEmpty().associate { it.packageName to it.lastTimeUsed }
        }.getOrDefault(emptyMap()) else emptyMap()
        return runCatching { packageManager.getInstalledApplications(0) }.getOrDefault(emptyList())
            .asSequence().filter { it.packageName != packageName && it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            .filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
            .map { AppItem(it, runCatching { it.loadLabel(packageManager).toString() }.getOrDefault(it.packageName), usage[it.packageName] ?: 0L) }
            .sortedWith(compareByDescending<AppItem> { it.used }.thenBy { it.name.lowercase(Locale.ROOT) }).toList()
    }
    private fun startup() {
        heading("STARTUP MANAGER", "Disable boot receivers directly from this app")
        accessCard()
        val entries = bootItems()
        body.addView(txt("${entries.size} startup receivers", 11, muted).apply {
            setPadding(0, dp(2), 0, dp(10))
        })
        if (entries.isEmpty()) {
            body.addView(card().apply {
                addView(txt("No user-app boot receivers found", 14, fg, true))
                addView(txt("Some phone brands use private auto-start controls that Android does not expose.", 11, muted).apply {
                    setPadding(0, dp(6), 0, 0)
                })
            })
        }
        entries.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(12), dp(10), dp(12)); background = shape(panel)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
            }
            val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            labels.addView(txt(item.name, 14, fg, true))
            labels.addView(txt(item.pkg, 10, muted).apply { setPadding(0, dp(4), 0, 0); maxLines = 1 })
            labels.addView(txt(item.cls.substringAfterLast('.'), 10, muted).apply { setPadding(0, dp(3), 0, 0) })
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Switch(this).apply {
                isChecked = item.enabled
                isEnabled = admin.hasAccess()
                buttonTintList = ColorStateList.valueOf(accent)
                setOnCheckedChangeListener { _, checked ->
                    if (!admin.hasAccess()) {
                        isChecked = !checked
                        admin.connect()
                    } else {
                        isEnabled = false
                        val command = if (checked) {
                            "pm enable --user 0 " + item.id
                        } else {
                            "pm disable-user --user 0 " + item.id
                        }
                        admin.executeAsync(command) { result ->
                            if (!result.startsWith("ERROR:")) {
                                Toast.makeText(this@MainActivity, "Startup updated", Toast.LENGTH_SHORT).show()
                                render()
                            } else {
                                isChecked = !checked
                                isEnabled = true
                                Toast.makeText(this@MainActivity, result, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            })
            body.addView(row)
        }
    }

    private fun bootItems(): List<BootItem> {
        val intent = Intent(Intent.ACTION_BOOT_COMPLETED)
        val found = runCatching {
            if (Build.VERSION.SDK_INT >= 33) packageManager.queryBroadcastReceivers(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()))
            else {
                @Suppress("DEPRECATION")
                packageManager.queryBroadcastReceivers(intent, PackageManager.MATCH_DISABLED_COMPONENTS)
            }
        }.getOrDefault(emptyList())
        return found.mapNotNull { info ->
            val r = info.activityInfo ?: return@mapNotNull null
            val app = r.applicationInfo ?: return@mapNotNull null
            if (app.packageName == packageName || app.flags and ApplicationInfo.FLAG_SYSTEM != 0 || r.name.isNullOrBlank()) return@mapNotNull null
            BootItem(app.packageName, r.name, runCatching { app.loadLabel(packageManager).toString() }.getOrDefault(app.packageName), componentEnabled(app.packageName, r.name, r.enabled))
        }.distinctBy { it.id }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }
    private fun componentEnabled(pkg: String, cls: String, default: Boolean): Boolean {
        val state = runCatching { packageManager.getComponentEnabledSetting(ComponentName(pkg, cls)) }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        return when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            else -> default
        }
    }

    private fun accessCard() {
        val status = when {
            admin.isRoot() -> "ROOT ACCESS ACTIVE"
            admin.isShizukuConnected() -> "SHIZUKU ACCESS ACTIVE"
            else -> "ADVANCED ACCESS NOT CONNECTED"
        }
        val c = card()
        c.addView(txt(status, 11, if (admin.hasAccess()) accent else 0xFFF2C36B.toInt(), true))
        c.addView(txt(
            if (admin.hasAccess()) "Advanced controls are connected. Startup and component changes will be applied here."
            else "Connect Shizuku (ADB) or grant root access. You will not be redirected to Android app settings.",
            12, muted
        ).apply { setPadding(0, dp(6), 0, dp(10)) })
        if (!admin.hasAccess()) {
            c.addView(action("CONNECT SHIZUKU") { admin.connect() })
            c.addView(txt(
                "Non-root: install Shizuku, start it with Wireless debugging, then approve Task Manager.",
                10, muted
            ).apply { setPadding(0, dp(8), 0, 0) })
        }
        body.addView(c)
    }

    private fun stopSelectedApp(item: AppItem) {
        if (!admin.hasAccess()) {
            admin.connect()
            return
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Stop " + item.name + "?")
            .setMessage("Force-stop this selected app. Android or the app may start it again later.")
            .setPositiveButton("STOP") { _, _ ->
                admin.executeAsync("am force-stop --user 0 " + item.info.packageName) { result ->
                    Toast.makeText(this, if (result.startsWith("ERROR:")) result else "App stopped", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun renderTweaks() {
        heading("PERFORMANCE TWEAKS", "Reversible settings with no hidden background cleaner")
        accessCard()
        val animations = card()
        animations.addView(txt("UI ANIMATION PROFILE", 12, accent, true))
        animations.addView(txt(
            "Change window and transition animation speed. This makes the interface feel quicker; it does not overclock the CPU.",
            12, muted
        ).apply { setPadding(0, dp(7), 0, dp(12)) })
        animations.addView(action("FAST  ·  0x ANIMATIONS") { applyAnimationProfile("0") })
        animations.addView(action("BALANCED  ·  0.5x") { applyAnimationProfile("0.5") }.apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        })
        animations.addView(action("RESTORE ORIGINAL SETTINGS") { restoreAnimationProfile() }.apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        })
        body.addView(animations)

        val ram = card()
        ram.addView(txt("RAM MANAGEMENT", 12, accent, true))
        ram.addView(txt(
            "Android uses unused RAM as cache and frees it when apps need it. Emptying all RAM repeatedly can slow the phone. Use Apps → STOP to close only an app you select.",
            12, muted
        ).apply { setPadding(0, dp(7), 0, 0) })
        body.addView(ram)

        val guard = card()
        guard.addView(txt("SAFE DEFAULTS", 11, 0xFFF2C36B.toInt(), true))
        guard.addView(txt(
            "Unknown system services, kernel memory values, telephony and core Android processes are not bulk-disabled. That can break calls, notifications or boot.",
            12, muted
        ).apply { setPadding(0, dp(7), 0, 0) })
        body.addView(guard)
    }

    private val animationKeys = listOf(
        "window_animation_scale",
        "transition_animation_scale",
        "animator_duration_scale"
    )

    private fun applyAnimationProfile(scale: String) {
        if (!admin.hasAccess()) {
            admin.connect()
            return
        }
        Thread {
            val prefs = getSharedPreferences("animation_backup", MODE_PRIVATE)
            val editor = prefs.edit()
            animationKeys.forEach { key ->
                if (!prefs.contains(key)) {
                    val current = admin.execute("settings get global " + key).trim()
                    val valid = current.matches(Regex("[0-9]+(\\.[0-9]+)?"))
                    editor.putString(key, if (valid) current else "1")
                }
            }
            editor.apply()
            var failure: String? = null
            animationKeys.forEach { key ->
                val result = admin.execute("settings put global " + key + " " + scale)
                if (result.startsWith("ERROR:")) failure = result
            }
            runOnUiThread {
                Toast.makeText(this, failure ?: "Animation profile applied", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun restoreAnimationProfile() {
        if (!admin.hasAccess()) {
            admin.connect()
            return
        }
        Thread {
            val prefs = getSharedPreferences("animation_backup", MODE_PRIVATE)
            var failure: String? = null
            animationKeys.forEach { key ->
                val saved = prefs.getString(key, "1") ?: "1"
                val safe = if (saved.matches(Regex("[0-9]+(\\.[0-9]+)?"))) saved else "1"
                val result = admin.execute("settings put global " + key + " " + safe)
                if (result.startsWith("ERROR:")) failure = result
            }
            runOnUiThread {
                Toast.makeText(this, failure ?: "Original animation settings restored", Toast.LENGTH_LONG).show()
                if (failure == null) prefs.edit().clear().apply()
            }
        }.start()
    }

    private fun renderServices() {
        heading("APP SERVICES", "Advanced service controls for user-installed apps")
        accessCard()
        val entries = mutableListOf<Triple<String, android.content.pm.ServiceInfo, String>>()
        val packages = runCatching {
            packageManager.getInstalledPackages(PackageManager.GET_SERVICES or PackageManager.MATCH_DISABLED_COMPONENTS)
        }.getOrDefault(emptyList())
        packages.forEach { pkg ->
            val info = pkg.applicationInfo ?: return@forEach
            if (pkg.packageName == packageName || (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return@forEach
            val appName = runCatching { info.loadLabel(packageManager).toString() }.getOrDefault(pkg.packageName)
            pkg.services.orEmpty().forEach { service ->
                if (!service.name.isNullOrBlank()) entries.add(Triple(pkg.packageName, service, appName))
            }
        }
        entries.sortWith(compareBy<Triple<String, android.content.pm.ServiceInfo, String>> { it.third.lowercase(Locale.ROOT) }.thenBy { it.second.name })
        body.addView(txt(entries.size.toString() + " declared services", 11, muted).apply {
            setPadding(0, dp(2), 0, dp(10))
        })
        val warning = card()
        warning.addView(txt("ADVANCED · USE WITH CARE", 11, 0xFFF2C36B.toInt(), true))
        warning.addView(txt(
            "Disabling a service can break notifications, sync, alarms or app features. System services are excluded. Re-enable a service here if an app stops working.",
            12, muted
        ).apply { setPadding(0, dp(6), 0, 0) })
        body.addView(warning)

        entries.forEach { entry ->
            val pkg = entry.first
            val service = entry.second
            val appName = entry.third
            val enabled = componentEnabled(pkg, service.name, service.enabled)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(12), dp(10), dp(12))
                background = shape(panel)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
            }
            val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            labels.addView(txt(appName, 13, fg, true))
            labels.addView(txt(pkg, 10, muted).apply { setPadding(0, dp(4), 0, 0); maxLines = 1 })
            labels.addView(txt(service.name.substringAfterLast('.'), 10, muted).apply { setPadding(0, dp(3), 0, 0) })
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Switch(this).apply {
                isChecked = enabled
                isEnabled = admin.hasAccess()
                buttonTintList = ColorStateList.valueOf(accent)
                setOnCheckedChangeListener { _, checked ->
                    if (!admin.hasAccess()) {
                        isChecked = !checked
                        admin.connect()
                    } else if (!checked) {
                        android.app.AlertDialog.Builder(this@MainActivity)
                            .setTitle("Disable this service?")
                            .setMessage("This may stop a feature of " + appName + ", including sync or notifications.")
                            .setPositiveButton("DISABLE") { _, _ ->
                                changeService(pkg, service.name, false, this)
                            }
                            .setNegativeButton("CANCEL") { _, _ -> isChecked = true }
                            .show()
                    } else {
                        changeService(pkg, service.name, true, this)
                    }
                }
            })
            body.addView(row)
        }
    }

    private fun changeService(pkg: String, cls: String, enabled: Boolean, toggle: Switch) {
        toggle.isEnabled = false
        val component = pkg + "/" + cls
        val command = if (enabled) "pm enable --user 0 " + component
        else "pm disable-user --user 0 " + component
        admin.executeAsync(command) { result ->
            if (!result.startsWith("ERROR:")) {
                Toast.makeText(this, if (enabled) "Service enabled" else "Service disabled", Toast.LENGTH_SHORT).show()
                render()
            } else {
                toggle.isChecked = !enabled
                toggle.isEnabled = true
                Toast.makeText(this, result, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun checkRoot() {
        Thread {
            val value = runCatching { RustBridge.rootAvailable() }.getOrDefault(false)
            runOnUiThread { rooted = value; if (tab == 2) render() }
        }.start()
    }
    private fun openSettings(pkg: String) {
        runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))) }
            .onFailure { Toast.makeText(this, "App settings unavailable", Toast.LENGTH_SHORT).show() }
    }
    private fun usageAllowed(): Boolean = runCatching {
        @Suppress("DEPRECATION")
        (getSystemService(APP_OPS_SERVICE) as AppOpsManager).checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)
    private fun action(s: String, callback: () -> Unit) = txt(s, 11, accent, true).apply {
        setPadding(0, dp(7), 0, dp(3)); setOnClickListener { callback() }
    }
    private fun bytes(value: Long): String {
        val gb = value / 1073741824.0
        return if (gb >= 1) String.format(Locale.US, "%.1f GB", gb) else String.format(Locale.US, "%.0f MB", value / 1048576.0)
    }
    private fun ago(time: Long): String {
        val m = ((System.currentTimeMillis() - time).coerceAtLeast(0) / 60000)
        return when { m < 1 -> "Used just now"; m < 60 -> "Used ${m}m ago"; m < 1440 -> "Used ${m / 60}h ago"; else -> "Last used ${m / 1440}d ago" }
    }
}
