package com.sanobld.laststats.system.icon

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.sanobld.laststats.MainActivity
import com.sanobld.laststats.R
import com.sanobld.laststats.system.AppIconHost

/**
 * Chooses the launcher icon with activity aliases. Changing an alias can close the app on some launchers,
 * so the change waits in [pending] and is applied when the app goes to the background.
 */
class AndroidAppIcon(private val context: Context) : AppIconHost {
    private companion object {
        /** Every icon, the Nothing ones (with their red dot) included. */
        val ALL = listOf("default", "white", "nothing_black", "nothing_white", "blue", "red", "google", "google_blue", "google_green", "google_yellow")
    }

    override val supported: Boolean = true

    @Volatile
    private var pending: String? = null

    private fun alias(key: String): String = when (key) {
        "white" -> "IconWhite"
        "nothing_black" -> "IconNothingBlack"
        "nothing_white" -> "IconNothingWhite"
        "blue" -> "IconBlue"
        "red" -> "IconRed"
        "google" -> "IconGoogle"
        "google_blue" -> "IconGoogleBlue"
        "google_green" -> "IconGoogleGreen"
        "google_yellow" -> "IconGoogleYellow"
        else -> "IconDefault"
    }

    private fun component(key: String) = ComponentName(context.packageName, "com.sanobld.laststats.${alias(key)}")

    override fun current(): String {
        pending?.let { return it }
        val pm = context.packageManager
        for (k in listOf("white", "nothing_black", "nothing_white", "blue", "red", "google", "google_blue", "google_green", "google_yellow")) {
            if (pm.getComponentEnabledSetting(component(k)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return k
        }
        return "default"
    }

    override fun set(key: String): Boolean {
        pending = if (key in ALL) key else "default"
        applySplashTheme(context, pending ?: "default")
        return true
    }

    /** Called when the activity stops: switches the alias if the person chose another icon. */
    fun applyPending() {
        val key = pending ?: return
        pending = null
        try {
            val pm = context.packageManager
            for (k in ALL) {
                val state = if (k == key) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(component(k), state, PackageManager.DONT_KILL_APP)
            }
        } catch (_: Throwable) {
        }
    }

    override fun pin(key: String): Boolean = try {
        val manager = context.getSystemService(ShortcutManager::class.java)
        if (manager == null || !manager.isRequestPinShortcutSupported) {
            false
        } else {
            val res = when (key) {
                "white" -> R.mipmap.ic_launcher_white
                "nothing_black" -> R.mipmap.ic_launcher_nothing_black
                "nothing_white" -> R.mipmap.ic_launcher_nothing_white
                "blue" -> R.mipmap.ic_launcher_blue
                "red" -> R.mipmap.ic_launcher_red
                "google" -> R.mipmap.ic_launcher_google
                "google_blue" -> R.mipmap.ic_launcher_google_blue
                "google_green" -> R.mipmap.ic_launcher_google_green
                "google_yellow" -> R.mipmap.ic_launcher_google_yellow
                else -> R.mipmap.ic_launcher
            }
            val info = ShortcutInfo.Builder(context, "laststats_$key")
                .setShortLabel("LastStats")
                .setIcon(Icon.createWithResource(context, res))
                .setIntent(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
                .build()
            manager.requestPinShortcut(info, null)
        }
    } catch (_: Throwable) {
        false
    }
}

/** Splash screen theme of a launcher icon: same logo, on black or white with the system theme. */
fun splashThemeFor(key: String): Int = when (key) {
    "white" -> R.style.Theme_LaunchTheme_White
    "nothing_black" -> R.style.Theme_LaunchTheme_NothingBlack
    "nothing_white" -> R.style.Theme_LaunchTheme_NothingWhite
    "blue" -> R.style.Theme_LaunchTheme_Blue
    "red" -> R.style.Theme_LaunchTheme_Red
    "google" -> R.style.Theme_LaunchTheme_Google
    "google_blue" -> R.style.Theme_LaunchTheme_GoogleBlue
    "google_green" -> R.style.Theme_LaunchTheme_GoogleGreen
    "google_yellow" -> R.style.Theme_LaunchTheme_GoogleYellow
    else -> R.style.Theme_LaunchTheme
}

/** The launcher icon enabled now (read from the activity aliases). */
fun enabledIconKey(context: Context): String {
    val pm = context.packageManager
    val keys = mapOf(
        "white" to "IconWhite", "nothing_black" to "IconNothingBlack", "nothing_white" to "IconNothingWhite",
        "blue" to "IconBlue", "red" to "IconRed", "google" to "IconGoogle", "google_blue" to "IconGoogleBlue",
        "google_green" to "IconGoogleGreen", "google_yellow" to "IconGoogleYellow",
    )
    for ((k, alias) in keys) {
        try {
            val c = ComponentName(context.packageName, "com.sanobld.laststats.$alias")
            if (pm.getComponentEnabledSetting(c) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return k
        } catch (_: Throwable) {
        }
    }
    return "default"
}

/**
 * Android 13+ draws the splash before the app runs: the theme chosen here is kept by the
 * system for the next launches. Older versions take the theme set in the activity.
 */
fun applySplashTheme(context: Context, key: String) {
    val activity = com.sanobld.laststats.system.ActivityBridge.activity ?: return
    if (android.os.Build.VERSION.SDK_INT >= 33) {
        try {
            activity.splashScreen.setSplashScreenTheme(splashThemeFor(key))
        } catch (_: Throwable) {
        }
    }
}
