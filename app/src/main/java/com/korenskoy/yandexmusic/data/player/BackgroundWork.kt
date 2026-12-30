package com.korenskoy.yandexmusic.data.player

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

/**
 * Whether the phone lets the app play on in the background. Phones of some makers close a music app with the screen
 * off to save battery; the journal tells when that happened.
 */
object BackgroundWork {

    /** The phone may close the app in the background: battery optimization is on for it, or its background work is restricted. */
    fun restricted(context: Context): Boolean {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val optimized = power?.isIgnoringBatteryOptimizations(context.packageName) == false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val limited = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && am?.isBackgroundRestricted == true
        return optimized || limited
    }
}
