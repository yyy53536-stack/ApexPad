package com.apexpad.app.model

enum class PadButton(val label: String) {
    DPAD_UP("▲"),
    DPAD_DOWN("▼"),
    DPAD_LEFT("◄"),
    DPAD_RIGHT("►"),
    A("A"),
    B("B"),
    X("X"),
    Y("Y"),
    L1("L1"),
    L2("L2"),
    R1("R1"),
    R2("R2"),
    SELECT("SEL"),
    START("STA"),
    HOME("HOME")
}

data class NormalizedPoint(
    val xFraction: Float,
    val yFraction: Float
)

object DefaultMappings {
    // Coordinates mapped to the top half of the screen (0.0..1.0 width, 0.0..0.48 height)
    val points: Map<PadButton, NormalizedPoint> = mapOf(
        PadButton.DPAD_UP to NormalizedPoint(0.18f, 0.28f),
        PadButton.DPAD_DOWN to NormalizedPoint(0.18f, 0.42f),
        PadButton.DPAD_LEFT to NormalizedPoint(0.10f, 0.35f),
        PadButton.DPAD_RIGHT to NormalizedPoint(0.26f, 0.35f),
        PadButton.A to NormalizedPoint(0.84f, 0.40f),
        PadButton.B to NormalizedPoint(0.92f, 0.34f),
        PadButton.X to NormalizedPoint(0.76f, 0.34f),
        PadButton.Y to NormalizedPoint(0.84f, 0.28f),
        PadButton.L1 to NormalizedPoint(0.14f, 0.14f),
        PadButton.L2 to NormalizedPoint(0.14f, 0.20f),
        PadButton.R1 to NormalizedPoint(0.86f, 0.14f),
        PadButton.R2 to NormalizedPoint(0.86f, 0.20f),
        PadButton.SELECT to NormalizedPoint(0.42f, 0.42f),
        PadButton.START to NormalizedPoint(0.58f, 0.42f)
    )
}
