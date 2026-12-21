package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

object MotionTokens {
    // Material Design 3 Easing Curves
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    // Duration Spec (ms)
    const val MICRO_MS = 160
    const val LIST_ITEM_MS = 220
    const val PANEL_ENTER_MS = 280
    const val PANEL_EXIT_MS = 210
}
