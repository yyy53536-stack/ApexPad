package com.apexpad.app.data

import android.content.Context
import com.apexpad.app.model.DefaultMappings
import com.apexpad.app.model.NormalizedPoint
import com.apexpad.app.model.PadButton

class PreferencesManager(context: Context) {

    private val prefs = context.getSharedPreferences("apexpad_prefs", Context.MODE_PRIVATE)

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) {
            prefs.edit().putBoolean("sound_enabled", value).apply()
        }

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(value) {
            prefs.edit().putBoolean("haptics_enabled", value).apply()
        }

    var useJoystick: Boolean
        get() = prefs.getBoolean("use_joystick", false)
        set(value) {
            prefs.edit().putBoolean("use_joystick", value).apply()
        }

    var showAllApps: Boolean
        get() = prefs.getBoolean("show_all_apps", false)
        set(value) {
            prefs.edit().putBoolean("show_all_apps", value).apply()
        }

    /**
     * true  = Touch Tap (input tap X Y via Accessibility gesture injection)
     * false = KeyEvent (input keyevent — for emulators / native gamepad games)
     */
    var useTouchMode: Boolean
        get() = prefs.getBoolean("use_touch_mode", true)
        set(value) {
            prefs.edit().putBoolean("use_touch_mode", value).apply()
        }

    fun recordLaunch(packageName: String) {
        val count = getLaunchCount(packageName) + 1
        prefs.edit()
            .putInt("launch_count_$packageName", count)
            .putLong("last_played_$packageName", System.currentTimeMillis())
            .apply()
    }

    fun getLaunchCount(packageName: String): Int =
        prefs.getInt("launch_count_$packageName", 0)

    fun getLastPlayed(packageName: String): Long =
        prefs.getLong("last_played_$packageName", 0L)

    fun saveButtonPoint(packageName: String, button: PadButton, point: NormalizedPoint) {
        val key = "map_${packageName}_${button.name}"
        prefs.edit()
            .putFloat("${key}_x", point.xFraction.coerceIn(0.02f, 0.98f))
            .putFloat("${key}_y", point.yFraction.coerceIn(0.02f, 0.98f))
            .apply()
    }

    fun getButtonPoint(packageName: String, button: PadButton): NormalizedPoint {
        val key = "map_${packageName}_${button.name}"
        val fallback = DefaultMappings.points[button] ?: NormalizedPoint(0.5f, 0.25f)
        if (!prefs.contains("${key}_x")) return fallback
        return NormalizedPoint(
            xFraction = prefs.getFloat("${key}_x", fallback.xFraction),
            yFraction = prefs.getFloat("${key}_y", fallback.yFraction)
        )
    }

    fun getAllButtonPoints(packageName: String): Map<PadButton, NormalizedPoint> {
        return DefaultMappings.points.keys.associateWith { getButtonPoint(packageName, it) }
    }


    fun getMappedButtons(packageName: String): Set<PadButton> {
        val key = "mapped_buttons_$packageName"
        if (!prefs.contains(key)) return DefaultMappings.points.keys
        val names = prefs.getStringSet(key, emptySet()).orEmpty()
        return names.mapNotNull { name -> PadButton.values().firstOrNull { it.name == name } }.toSet()
    }

    fun saveMappedButtons(packageName: String, buttons: Set<PadButton>) {
        prefs.edit().putStringSet("mapped_buttons_$packageName", buttons.map { it.name }.toSet()).apply()
    }

    fun resetButtonPoints(packageName: String) {
        val editor = prefs.edit()
        for (btn in DefaultMappings.points.keys) {
            val key = "map_${packageName}_${btn.name}"
            editor.remove("${key}_x").remove("${key}_y")
        }
        editor.apply()
    }
}
