package com.procrastilearn.app.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.procrastilearn.app.overlay.theme.OverlayColors
import com.procrastilearn.app.overlay.theme.OverlayDarkColors
import com.procrastilearn.app.overlay.theme.OverlayLightColors

internal fun overlayColor(pick: (OverlayColors) -> Color): ColorProvider =
    ColorProvider(day = pick(OverlayLightColors), night = pick(OverlayDarkColors))
