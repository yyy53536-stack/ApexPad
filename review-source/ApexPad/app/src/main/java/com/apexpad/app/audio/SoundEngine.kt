package com.apexpad.app.audio

import android.content.Context

enum class SoundEffect {
    DPAD_CLICK, BTN_A, BTN_B, BTN_X, BTN_Y, TRIGGER_CLACK, UI_TICK, THEME_CHIME, GAME_LAUNCH, START_CLICK
}

/** Sound feedback is disabled in ApexPad. Kept as a no-op for source compatibility. */
class SoundEngine(context: Context) {
    var enabled: Boolean = false
    var volume: Float = 0f
    fun play(effect: SoundEffect) = Unit
    fun release() = Unit
}
