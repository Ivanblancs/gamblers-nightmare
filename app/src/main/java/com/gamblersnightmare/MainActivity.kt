package com.gamblersnightmare

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {

    private lateinit var root: LinearLayout
    private val lock by lazy { LockState(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        root.removeAllViews()
        title("Gambler's Nightmare")

        if (!Protection.isDeviceOwner(this)) {
            renderSetupNeeded()
            return
        }

        val dnsHost = Protection.currentDnsHost(this)
        text(if (dnsHost == Config.FILTER_DNS_HOST)
            "Website blocking: ON (Private DNS = $dnsHost)"
        else
            "Website blocking: OFF")
        text("Frozen gambling apps: ${AppFreezer.frozenApps(this).size}")

        when {
            !lock.isActive -> renderStart()
            !lock.lockPeriodOver() -> renderLocked()
            lock.canRelease() -> renderReleaseReady()
            lock.unlockRequestedAt != 0L -> renderCoolingOff()
            else -> renderLockOver()
        }

        val frozen = AppFreezer.frozenApps(this)
        if (frozen.isNotEmpty()) {
            text("\nFrozen apps:\n" + frozen.sorted().joinToString("\n"))
        }
    }

    private fun renderSetupNeeded() {
        text(
            "This app isn't set up yet.\n\n" +
            "It has to be made the phone's Device Owner once, using a computer. " +
            "Follow the setup guide (SETUP.md) that came with the app. The key step is this command:\n\n" +
            "adb shell dpm set-device-owner com.gamblersnightmare/.AdminReceiver\n\n" +
            "Then open this app again."
        )
    }

    private fun renderStart() {
        text("\nChoose how long protection stays locked. You can't shorten it later, only make it longer.")
        val group = RadioGroup(this)
        Config.LOCK_OPTIONS.forEachIndexed { i, (label, _) ->
            group.addView(RadioButton(this).apply { id = i + 1; text = label })
        }
        group.check(if (Config.LOCK_OPTIONS.size > 4) 2 else 1)
        root.addView(group)

        button("Turn on protection") {
            val (label, ms) = Config.LOCK_OPTIONS[group.checkedRadioButtonId - 1]
            confirm(
                "Lock for $label?",
                "Gambling sites will be blocked and gambling apps frozen. You won't be able to uninstall " +
                "this app or change these settings until the lock ends, plus a " +
                "${hours(Config.COOLING_OFF_MS)}-hour wait after you ask to unlock."
            ) { activate(ms) }
        }
    }

    private fun activate(durationMs: Long) {
        busy("Turning on protection...")
        Thread {
            val error = Protection.applyDns(this)
            if (error == null) {
                Protection.applyLocks(this)
                AppFreezer.freezeGamblingApps(this)
                lock.start(durationMs)
                GuardWorker.schedule(this)
            }
            runOnUiThread {
                if (error != null) AlertDialog.Builder(this).setMessage(error).setPositiveButton("OK", null).show()
                render()
            }
        }.start()
    }

    private fun renderLocked() {
        text("\nProtection is locked until ${date(lock.lockUntil)}.")
        button("Add 30 more days") {
            confirm("Add 30 days?", "This can't be undone.") {
                lock.extend(TimeUnit.DAYS.toMillis(30)); render()
            }
        }
        button("Check for gambling apps now") {
            Thread { AppFreezer.freezeGamblingApps(this); runOnUiThread { render() } }.start()
        }
    }

    private fun renderLockOver() {
        text(
            "\nYour lock period ended on ${date(lock.lockUntil)}.\n\n" +
            "If you ask to unlock, protection will only be removed after a " +
            "${hours(Config.COOLING_OFF_MS)}-hour wait. You can cancel any time during the wait."
        )
        button("Ask to unlock") { lock.requestUnlock(); render() }
        button("Lock again for 30 days") { lock.extend(TimeUnit.DAYS.toMillis(30)); render() }
    }

    private fun renderCoolingOff() {
        text("\nUnlock requested. Protection can be removed after ${date(lock.unlockAvailableAt())}.")
        button("Cancel unlock request") { lock.cancelUnlockRequest(); render() }
    }

    private fun renderReleaseReady() {
        text(
            "\nThe waiting time is over. You can remove protection now.\n\n" +
            "Website blocking (Private DNS) will STAY ON after removal, even if you uninstall the app."
        )
        button("Remove protection") {
            confirm("Remove protection?", "The app can then be uninstalled. Gambling apps will be unfrozen.") {
                Protection.release(this)
                AlertDialog.Builder(this)
                    .setMessage("Protection removed. You can uninstall the app now. Private DNS is still set to ${Config.FILTER_DNS_HOST}.")
                    .setPositiveButton("OK") { _, _ -> render() }
                    .show()
            }
        }
        button("Keep protection for 30 more days") { lock.extend(TimeUnit.DAYS.toMillis(30)); render() }
    }

    // ---- small UI helpers ----

    private fun title(s: String) = root.addView(TextView(this).apply { text = s; textSize = 24f })
    private fun text(s: String) = root.addView(TextView(this).apply { text = s; textSize = 16f; setPadding(0, 16, 0, 16) })
    private fun button(label: String, onClick: () -> Unit) =
        root.addView(Button(this).apply { text = label; setOnClickListener { onClick() } })

    private fun busy(s: String) {
        root.removeAllViews(); title("Gambler's Nightmare"); text(s)
    }

    private fun confirm(title: String, message: String, onYes: () -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message)
            .setPositiveButton("Yes") { _, _ -> onYes() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun date(ms: Long) = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))
    private fun hours(ms: Long) = TimeUnit.MILLISECONDS.toHours(ms).let { if (it == 0L) "0 (test)" else it.toString() }

}
