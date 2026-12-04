package com.gamblersnightmare

import java.util.concurrent.TimeUnit

object Config {
    /**
     * DNS-over-TLS server used for Android "Private DNS".
     * BetBlocker's free, charity-run resolver that blocks gambling domains.
     * This setting is a normal Android system setting, so it STAYS after the app is removed.
     */
    const val FILTER_DNS_HOST = "manual.betblocker.org"

    /** Wait between asking to unlock and protection actually being removed. */
    val COOLING_OFF_MS: Long =
        if (BuildConfig.DEBUG) TimeUnit.MINUTES.toMillis(5) else TimeUnit.HOURS.toMillis(72)

    /** Lock periods offered at setup (label to milliseconds). Short ones only in debug builds for testing. */
    val LOCK_OPTIONS: List<Pair<String, Long>> = buildList {
        if (BuildConfig.DEBUG) add("10 minutes (test build only)" to TimeUnit.MINUTES.toMillis(10))
        add("30 days" to TimeUnit.DAYS.toMillis(30))
        add("90 days" to TimeUnit.DAYS.toMillis(90))
        add("180 days" to TimeUnit.DAYS.toMillis(180))
        add("365 days" to TimeUnit.DAYS.toMillis(365))
    }

    /** Browsers that accept the Chromium "DnsOverHttpsMode" policy. Turning their own secure DNS off
     *  makes them use the phone's Private DNS, so they can't skip the filter. */
    val CHROMIUM_BROWSERS = listOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.microsoft.emmx",
        "com.brave.browser",
    )
}
