package com.gamblersnightmare

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * Freezes (suspends) installed apps that look like gambling apps. A frozen app shows greyed out
 * and can't be opened. Matching is by keywords in the app's name and package name, from
 * assets/gambling_app_keywords.txt. assets/app_allowlist.txt lists packages that must never be frozen.
 */
object AppFreezer {
    private const val PREFS = "frozen_apps"
    private const val KEY = "packages"

    private fun readList(context: Context, asset: String): List<String> =
        context.assets.open(asset).bufferedReader().useLines { lines ->
            lines.map { it.substringBefore('#').trim().lowercase() }.filter { it.isNotEmpty() }.toList()
        }

    fun findGamblingApps(context: Context): List<String> {
        val keywords = readList(context, "gambling_app_keywords.txt")
        val allow = readList(context, "app_allowlist.txt").toSet()
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        return pm.getInstalledApplications(PackageManager.GET_META_DATA).filter { app ->
            if (app.packageName == context.packageName) return@filter false
            if (app.packageName.lowercase() in allow) return@filter false
            if (app.flags and ApplicationInfo.FLAG_SYSTEM != 0) return@filter false
            val text = app.packageName.lowercase() + " " + pm.getApplicationLabel(app).toString().lowercase()
            keywords.any { text.contains(it) }
        }.map { it.packageName }
    }

    /** Freezes all matching apps. Returns the packages now frozen. */
    fun freezeGamblingApps(context: Context): Set<String> {
        val targets = findGamblingApps(context)
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = AdminReceiver.component(context)
        val failed = if (targets.isEmpty()) emptyArray()
            else dpm.setPackagesSuspended(admin, targets.toTypedArray(), true)
        val frozen = frozenApps(context) + (targets - failed.toSet())
        save(context, frozen)
        return frozen
    }

    fun frozenApps(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet())!!.toSet()

    fun unfreezeAll(context: Context) {
        val frozen = frozenApps(context)
        if (frozen.isNotEmpty()) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            try {
                dpm.setPackagesSuspended(AdminReceiver.component(context), frozen.toTypedArray(), false)
            } catch (_: Exception) {}
        }
        save(context, emptySet())
    }

    private fun save(context: Context, set: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY, set).apply()
    }
}
