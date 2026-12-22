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
        render()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
        if (tab == 2) checkRoot()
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
        listOf("Overview", "Apps", "Startup").forEachIndexed { i, s ->
            val v = txt(s, 13, if (tab == i) bg else muted, true).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { setColor(if (tab == i) accent else panel); cornerRadius = dp(12).toFloat() }
                setPadding(dp(9), dp(12), dp(9), dp(12))
                setOnClickListener { tab = i; render() }
            }
            nav.addView(v, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) marginStart = dp(8) })
        }
        body.removeAllViews()
        when (tab) { 0 -> dashboard(-1f); 1 -> apps(); else -> startup() }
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
        heading("INSTALLED APPS", "User apps on this device")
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
                setOnClickListener { openSettings(item.info.packageName) }
            }
            row.addView(ImageView(this).apply { runCatching { setImageDrawable(item.info.loadIcon(packageManager)) } }, LinearLayout.LayoutParams(dp(40), dp(40)))
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(6), 0) }
            box.addView(txt(item.name, 14, fg, true))
            box.addView(txt(if (item.used > 0) ago(item.used) else "No recent activity", 11, muted).apply { setPadding(0, dp(4), 0, 0) })
            row.addView(box, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(txt("MANAGE", 10, accent, true))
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
        heading("STARTUP MANAGER", "Boot receivers from user-installed apps")
        val c = card()
        c.addView(txt(when (rooted) { true -> "ROOT ACCESS ACTIVE"; false -> "ROOT ACCESS REQUIRED"; null -> "CHECKING ROOT ACCESS" }, 12, if (rooted == true) accent else muted, true))
        c.addView(txt(if (rooted == true) "Receiver switches are enabled." else "Android blocks third-party startup changes without root.", 12, muted).apply { setPadding(0, dp(7), 0, 0) })
        body.addView(c)
        if (rooted == false) {
            val note = card()
            note.addView(txt("Standard Android mode", 14, fg, true))
            note.addView(txt("Use your phone manufacturer's auto-start controls or open an app's system settings.", 12, muted).apply { setPadding(0, dp(7), 0, dp(10)) })
            note.addView(action("OPEN APP SETTINGS") { startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) })
            body.addView(note)
        }
        val entries = bootItems()
        body.addView(txt("${entries.size} startup receivers", 11, muted).apply { setPadding(0, dp(2), 0, dp(10)) })
        if (entries.isEmpty()) body.addView(card().apply { addView(txt("No user-app boot receivers found", 14, fg, true)) })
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
                isEnabled = rooted == true
                buttonTintList = ColorStateList.valueOf(accent)
                setOnCheckedChangeListener { _, checked ->
                    if (rooted != true) { isChecked = !checked; explain(item.pkg) }
                    else {
                        isEnabled = false
                        Thread {
                            val result = runCatching { RustBridge.setReceiverEnabled(item.id, checked) }.getOrDefault("Root command failed")
                            runOnUiThread {
                                if (result == "OK") { Toast.makeText(this@MainActivity, "Startup updated", Toast.LENGTH_SHORT).show(); render() }
                                else { isChecked = !checked; isEnabled = true; Toast.makeText(this@MainActivity, result, Toast.LENGTH_LONG).show() }
                            }
                        }.start()
                    }
                }
            })
            row.setOnClickListener { if (rooted != true) explain(item.pkg) }
            body.addView(row)
        }
        if (rooted == null) checkRoot()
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
    private fun checkRoot() {
        Thread {
            val value = runCatching { RustBridge.rootAvailable() }.getOrDefault(false)
            runOnUiThread { rooted = value; if (tab == 2) render() }
        }.start()
    }
    private fun explain(pkg: String) {
        android.app.AlertDialog.Builder(this).setTitle("Root access required")
            .setMessage("Android does not allow regular apps to change another app's boot receivers. Root access is required.")
            .setPositiveButton("APP SETTINGS") { _, _ -> openSettings(pkg) }
            .setNegativeButton("CLOSE", null).show()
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
