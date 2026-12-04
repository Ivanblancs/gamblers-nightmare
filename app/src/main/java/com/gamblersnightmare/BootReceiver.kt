package com.gamblersnightmare

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** After a restart or app update, re-check the protection and keep the background check scheduled. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        GuardWorker.schedule(context)
        GuardWorker.runNow(context)
    }
}
