package com.example.ui.components

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Christmas season helper: December 1 -> January 5.
 * To preview the snow outside the season, pass `enabled = true` to [SnowfallEffect].
 */
object ChristmasSeason {
    fun isActive(now: Calendar = Calendar.getInstance()): Boolean {
        val month = now.get(Calendar.MONTH)          // Calendar.DECEMBER == 11
        val day = now.get(Calendar.DAY_OF_MONTH)
        return month == Calendar.DECEMBER || (month == Calendar.JANUARY && day <= 5)
    }
}

private class Snowflake(
    val x0: Float,        // starting x, 0..1 of width
    val y0: Float,        // starting y, 0..1 of height
    val radiusDp: Float,  // flake size
    val speed: Float,     // screen-heights per second
    val drift: Float,     // slow wind drift, screen-widths per second
    val swayDp: Float,    // side-to-side sway amplitude
    val swayFreq: Float,  // sway speed (radians per second)
    val phase: Float,     // sway phase offset
    val alpha: Float      // opacity
)

/**
 * Soft, non-interactive snowfall drawn on a single Canvas.
 * - Touches pass straight through to the UI below.
 * - 3 depth layers: far (small, slow, faint) -> near (bigger, faster, brighter).
 * - Only the draw phase is invalidated each frame (no recomposition), so it stays smooth.
 * - Skipped automatically when the user has turned animations off in system settings.
 */
@Composable
fun SnowfallEffect(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    flakeCount: Int = 70,
    snowColor: Color = Color.White,
    seed: Int = 2026
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density

    val animationsAllowed = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) != 0f
    }
    if (!enabled || !animationsAllowed) return

    val flakes = remember(flakeCount, seed) {
        val random = Random(seed)
        List(flakeCount) {
            val depth = random.nextFloat() // 0 = far, 1 = near
            Snowflake(
                x0 = random.nextFloat(),
                y0 = random.nextFloat(),
                radiusDp = 1.1f + depth * 3.2f,
                speed = 0.035f + depth * 0.075f,
                drift = 0.004f + depth * 0.010f,
                swayDp = 6f + random.nextFloat() * 16f,
                swayFreq = 0.5f + random.nextFloat() * 1.1f,
                phase = random.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.30f + depth * 0.55f
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                // clamp so the snow doesn't "jump" after a pause / frame hitch
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                elapsedSec += dt
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = elapsedSec // read here => only the draw phase re-runs each frame
        val w = size.width
        val h = size.height

        for (flake in flakes) {
            val r = flake.radiusDp * density

            // fall: wrap from bottom back to just above the top
            val fall = (flake.y0 + flake.speed * t) % 1f
            val y = fall * (h + r * 4f) - r * 2f

            // wind drift + gentle sway
            val driftX = ((flake.x0 + flake.drift * t) % 1f) * w
            val sway = sin(t * flake.swayFreq + flake.phase) * flake.swayDp * density
            val x = driftX + sway

            val center = Offset(x, y)

            // soft glow for the bigger (near) flakes
            if (flake.radiusDp > 3f) {
                drawCircle(
                    color = snowColor.copy(alpha = flake.alpha * 0.18f),
                    radius = r * 2.2f,
                    center = center
                )
            }
            drawCircle(
                color = snowColor.copy(alpha = flake.alpha),
                radius = r,
                center = center
            )
        }
    }
}
