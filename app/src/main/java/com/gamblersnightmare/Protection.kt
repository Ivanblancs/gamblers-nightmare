package com.gamblersnightmare

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import android.util.Log

/**
 * Everything that needs Device Owner rights.
 *
 * What the user can't do while protection is on:
 *  - uninstall this app
 *  - change Private DNS (the gambling filter) or set up a VPN to get around it
 *  - change the date/time (to skip the lock period)
 *  - factory reset from Settings, use safe mode, add users or work/clone/private profiles
 *  - install apps from outside the Play Store, or use developer options / USB debugging
 */
object Protection {
    private const val TAG = "Protection"

    private fun restrictions(): List<String> = buildList {
        add(UserManager.DISALLOW_CONFIG_PRIVATE_DNS)
        add(UserManager.DISALLOW_CONFIG_VPN)
        add(UserManager.DISALLOW_CONFIG_DATE_TIME)
        add(UserManager.DISALLOW_FACTORY_RESET)
        add(UserManager.DISALLOW_SAFE_BOOT)
        add(UserManager.DISALLOW_ADD_USER)
        add(UserManager.DISALLOW_ADD_MANAGED_PROFILE)
        add(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES)
        add(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY)
        add(UserManager.DISALLOW_DEBUGGING_FEATURES)
        if (Build.VERSION.SDK_INT >= 34) add("no_add_clone_profile")   // UserManager.DISALLOW_ADD_CLONE_PROFILE
        if (Build.VERSION.SDK_INT >= 35) add("no_add_private_profile") // UserManager.DISALLOW_ADD_PRIVATE_PROFILE
    }

    private fun dpm(context: Context) =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    fun isDeviceOwner(context: Context): Boolean =
        dpm(context).isDeviceOwnerApp(context.packageName)

    /** Current Private DNS host if it is set to "provider hostname" mode, otherwise null. */
    fun currentDnsHost(context: Context): String? {
        if (!isDeviceOwner(context)) return null
        val dpm = dpm(context)
        val admin = AdminReceiver.component(context)
        return if (dpm.getGlobalPrivateDnsMode(admin) == DevicePolicyManager.PRIVATE_DNS_MODE_PROVIDER_HOSTNAME)
            dpm.getGlobalPrivateDnsHost(admin) else null
    }

    /**
     * Sets Private DNS to the gambling filter. This can take several seconds because Android
     * checks the server first, so NEVER call it on the main thread.
     * Returns null on success, or an error message.
     */
    fun applyDns(context: Context): String? {
        if (currentDnsHost(context) == Config.FILTER_DNS_HOST) return null
        val result = dpm(context).setGlobalPrivateDnsModeSpecifiedHost(
            AdminReceiver.component(context), Config.FILTER_DNS_HOST
        )
        return when (result) {
            DevicePolicyManager.PRIVATE_DNS_SET_NO_ERROR -> null
            DevicePolicyManager.PRIVATE_DNS_SET_ERROR_HOST_NOT_SERVING ->
                "The filter server ${Config.FILTER_DNS_HOST} didn't answer. Check your internet and try again."
            else -> "Couldn't set Private DNS (error $result)."
        }
    }

    /** Applies all locks. Safe to call again and again; the background check does exactly that. */
    fun applyLocks(context: Context) {
        val dpm = dpm(context)
        val admin = AdminReceiver.component(context)

        dpm.setUninstallBlocked(admin, context.packageName, true)
        for (r in restrictions()) {
            try { dpm.addUserRestriction(admin, r) } catch (e: Exception) { Log.w(TAG, "restriction $r", e) }
        }
        // Force automatic time so the lock period can't be skipped by changing the clock.
        if (Build.VERSION.SDK_INT >= 30) {
            dpm.setAutoTimeEnabled(admin, true)
        } else {
            @Suppress("DEPRECATION")
            dpm.setAutoTimeRequired(admin, true)
        }

        // Stop browsers from using their own secure DNS, which would skip the filter.
        val policy = Bundle().apply { putString("DnsOverHttpsMode", "off") }
        for (pkg in Config.CHROMIUM_BROWSERS) {
            try { dpm.setApplicationRestrictions(admin, pkg, policy) } catch (e: Exception) { Log.w(TAG, pkg, e) }
        }
    }

    /**
     * Removes every lock and gives up Device Owner, so the app can be uninstalled.
     * Private DNS is deliberately LEFT ON, so gambling sites stay blocked after uninstall.
     */
    fun release(context: Context) {
        val dpm = dpm(context)
        val admin = AdminReceiver.component(context)

        AppFreezer.unfreezeAll(context)
        for (pkg in Config.CHROMIUM_BROWSERS) {
            try { dpm.setApplicationRestrictions(admin, pkg, Bundle()) } catch (_: Exception) {}
        }
        for (r in restrictions()) {
            try { dpm.clearUserRestriction(admin, r) } catch (_: Exception) {}
        }
        dpm.setUninstallBlocked(admin, context.packageName, false)
        GuardWorker.cancel(context)
        LockState(context).clear()
        @Suppress("DEPRECATION")
        dpm.clearDeviceOwnerApp(context.packageName)
    }
}
