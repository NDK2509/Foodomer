package com.example.foodomer.utils

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a soft rounded shadow behind the composable without per-frame Paint allocations.
 * Uses [BlurMaskFilter] on API 28+ where hardware acceleration supports it reliably.
 */
fun Modifier.shadow(
    color: Color = Color.Black.copy(alpha = 0.16f),
    offsetX: Dp = 0.dp,
    offsetY: Dp = 4.dp,
    blurRadius: Dp = 8.dp,
    borderRadius: Float = 0f
): Modifier = composed {
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }
    val leftPx = with(density) { offsetX.toPx() }
    val topPx = with(density) { offsetY.toPx() }
    val argb = color.toArgb()

    val paint = remember(argb, blurPx) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            this.color = argb
            if (blurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
    }

    drawBehind {
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawRoundRect(
                leftPx,
                topPx,
                size.width + leftPx,
                size.height + topPx,
                borderRadius,
                borderRadius,
                paint
            )
        }
    }
}
