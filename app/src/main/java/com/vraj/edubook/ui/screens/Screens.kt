package com.vraj.edubook.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Minimum time the animated splash is shown, regardless of how quickly auth state resolves.
// Chosen to cover the full animation sequence (logo + text + tagline ≈ 900 ms) plus a
// comfortable hold so users can read the brand name.
private const val MIN_SPLASH_MS = 1_600L

// ── Brand colours ─────────────────────────────────────────────────────────────

private val BrandBlue = Color(0xFF2563EB)
private val BrandTeal = Color(0xFF0D9488)
private val White     = Color.White
private val WhiteDim  = Color.White.copy(alpha = 0.70f)
private val SpineBlue = Color(0xFF2563EB).copy(alpha = 0.55f)

// ── Animated splash screen ────────────────────────────────────────────────────

/**
 * Compose-side animated splash.
 *
 * Timeline (all times relative to first composition, which starts behind the OS splash):
 *   t =   0 ms  OS splash begins fading away; Compose splash gradient becomes visible
 *   t =   0 ms  Logo icon scales up (spring) + fades in
 *   t = 320 ms  "EduBook" text slides up from below + fades in
 *   t = 520 ms  Tagline fades in
 *   t =   ∞     Spark pulses continuously
 *   t = 2 400 ms  Navigate (auth state is stable well before this point)
 */
@Composable
fun SplashScreen(
    isLoggedIn: Boolean,
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    // Always reflects the latest auth value inside coroutines.
    val currentIsLoggedIn by rememberUpdatedState(isLoggedIn)

    // Record when this composable first appeared so we can enforce a minimum display time.
    val startMs = remember { System.currentTimeMillis() }

    // ── Animation values ──────────────────────────────────────────────────────
    val logoAlpha    = remember { Animatable(0f) }
    val logoScale    = remember { Animatable(0.55f) }
    val textOffsetY  = remember { Animatable(28f) }
    val textAlpha    = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }

    // Continuous spark pulse
    val infiniteTransition = rememberInfiniteTransition(label = "spark_pulse")
    val sparkScale by infiniteTransition.animateFloat(
        initialValue   = 1f,
        targetValue    = 1.28f,
        animationSpec  = infiniteRepeatable(
            animation  = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkScale"
    )

    // ── Animation sequence ────────────────────────────────────────────────────
    LaunchedEffect(Unit) {
        // 1. Logo enter — bouncy spring scale + fade
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch { logoAlpha.animateTo(1f, tween(480)) }

        // 2. App name slides up 320 ms after logo starts
        delay(320)
        launch {
            textOffsetY.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
        launch { textAlpha.animateTo(1f, tween(420)) }

        // 3. Tagline fades in 200 ms after text starts
        delay(200)
        taglineAlpha.animateTo(1f, tween(380))
    }

    // ── Navigation ────────────────────────────────────────────────────────────
    // Because NavGraph uses FirebaseAuth.currentUser as the initial value for isLoggedIn,
    // the value is already correct on the very first composition — no race with DataStore.
    //
    // We re-run whenever isLoggedIn changes (covers the edge case where Firebase and
    // DataStore briefly disagree, e.g. session restore completing mid-splash).
    //
    // We always show the splash for at least MIN_SPLASH_MS so the animations play
    // out fully, then navigate immediately once that minimum has passed.
    LaunchedEffect(isLoggedIn) {
        val elapsed   = System.currentTimeMillis() - startMs
        val remaining = (MIN_SPLASH_MS - elapsed).coerceAtLeast(0L)
        delay(remaining)
        if (currentIsLoggedIn) onNavigateToHome() else onNavigateToLogin()
    }

    // ── UI ────────────────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(BrandBlue, BrandTeal),
                    start  = Offset(0f, 0f),
                    end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // ── Logo ──────────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha  = logoAlpha.value
                    },
                contentAlignment = Alignment.Center
            ) {
                EduBookLogoCanvas(
                    sparkScale = sparkScale,
                    modifier   = Modifier.size(148.dp)
                )
            }

            Spacer(Modifier.height(32.dp))

            // ── App name ──────────────────────────────────────────────────────
            Text(
                text       = "EduBook",
                fontSize   = 38.sp,
                fontWeight = FontWeight.Bold,
                color      = White,
                letterSpacing = 0.5.sp,
                modifier   = Modifier.graphicsLayer {
                    translationY = textOffsetY.value.dp.toPx()
                    alpha        = textAlpha.value
                }
            )

            Spacer(Modifier.height(6.dp))

            // ── Tagline ───────────────────────────────────────────────────────
            Text(
                text      = "Your digital library",
                fontSize  = 15.sp,
                color     = WhiteDim,
                textAlign = TextAlign.Center,
                letterSpacing = 0.3.sp,
                modifier  = Modifier.graphicsLayer { alpha = taglineAlpha.value }
            )
        }
    }
}

// ── Logo canvas ───────────────────────────────────────────────────────────────

/**
 * Draws the EduBook open-book icon using the same vector paths as the SVG reference.
 *
 * Source SVG viewBox: 380×380. Artwork centre: (190, 180).
 * Target canvas: [size] dp square, centred.
 *
 * Scale: 80 / 180 = 0.4444  (artwork width 180 → 80dp within a ~148dp canvas).
 * Transform: x' = (size/2) + (svgX − 190) × scale
 *            y' = (size/2) + (svgY − 180) × scale
 *
 * Result bounds inside 148dp canvas: x 20–100dp, y 23–91dp — well-centred.
 */
@Composable
private fun EduBookLogoCanvas(sparkScale: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx    = size.width  / 2f
        val cy    = size.height / 2f
        val scale = (size.width * 80f / 148f) / 180f   // normalises regardless of actual dp density

        fun sx(x: Float) = cx + (x - 190f) * scale
        fun sy(y: Float) = cy + (y - 180f) * scale

        // ── Left page ─────────────────────────────────────────────────────────
        val leftPage = Path().apply {
            moveTo(sx(190f), sy(148f))
            quadraticTo(sx(104f), sy(158f), sx(100f), sy(172f))
            lineTo(sx(100f), sy(252f))
            quadraticTo(sx(100f), sy(264f), sx(190f), sy(250f))
            close()
        }
        drawPath(leftPage, White)

        // ── Right page ────────────────────────────────────────────────────────
        val rightPage = Path().apply {
            moveTo(sx(190f), sy(148f))
            quadraticTo(sx(276f), sy(158f), sx(280f), sy(172f))
            lineTo(sx(280f), sy(252f))
            quadraticTo(sx(280f), sy(264f), sx(190f), sy(250f))
            close()
        }
        drawPath(rightPage, White)

        // ── Spine accent (semi-transparent blue over the white pages) ─────────
        drawLine(
            color       = SpineBlue,
            start       = Offset(sx(190f), sy(150f)),
            end         = Offset(sx(190f), sy(250f)),
            strokeWidth = (1.2f * scale * 180f / 80f).coerceAtLeast(1.5f),
            cap         = StrokeCap.Round
        )

        // ── Spark / star (pulsing) ────────────────────────────────────────────
        drawSpark(sparkScale = sparkScale, sx = ::sx, sy = ::sy)
    }
}

private fun DrawScope.drawSpark(
    sparkScale: Float,
    sx: (Float) -> Float,
    sy: (Float) -> Float
) {
    val sparkPath = Path().apply {
        moveTo(sx(190f), sy(96f))
        lineTo(sx(196f), sy(112f))
        lineTo(sx(212f), sy(118f))
        lineTo(sx(196f), sy(124f))
        lineTo(sx(190f), sy(140f))
        lineTo(sx(184f), sy(124f))
        lineTo(sx(168f), sy(118f))
        lineTo(sx(184f), sy(112f))
        close()
    }
    // Pivot at the centre of the spark shape
    val pivotX = sx(190f)
    val pivotY = (sy(96f) + sy(140f)) / 2f

    withTransform({
        scale(sparkScale, sparkScale, Offset(pivotX, pivotY))
    }) {
        drawPath(sparkPath, White)
    }
}
