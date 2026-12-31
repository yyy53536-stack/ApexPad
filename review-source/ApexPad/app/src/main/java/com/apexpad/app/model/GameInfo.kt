package com.apexpad.app.model

import android.graphics.drawable.Drawable

data class GameInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isGame: Boolean,
    val launchCount: Int = 0,
    val lastPlayed: Long = 0L
)
