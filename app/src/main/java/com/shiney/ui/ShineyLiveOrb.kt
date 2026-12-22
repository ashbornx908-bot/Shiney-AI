package com.shiney.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import com.shiney.ShineyOverlayBus
import com.shiney.ShineyState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lyra-inspired flowing live orb.
 *
 * Built with layered [Box] composables and animated values. Uses only standard
 * Compose modifiers available in this toolchain.
 */
@Composable
fun ShineyLiveOrb(
    state: ShineyState,
    sizeDp: Dp = 260.dp,
    modifier: Modifier = Modifier,
    /** Optional character avatar slot rendered inside the orb. Replace with your custom asset later. */
    characterContent: @Composable (() -> Unit)? = null
) {
    val transition = rememberInfiniteTransition(label = "shiney_orb_flow")
    val rms by ShineyOverlayBus.rms.collectAsState()
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    ShineyState.IDLE -> 3200
                    ShineyState.LISTENING -> 900
                    ShineyState.THINKING -> 1800
                    ShineyState.SPEAKING -> 700
                    ShineyState.ERROR -> 400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_flow_phase"
    )

    val glowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_glow_phase"
    )

    val colors = stateColors(state)
    val auraColors = auraColors(state)
    val coreColor = coreColors(state)

    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        // --- 1. Outer pulsing aura rings (alpha applied to colors) ---
        val auraSize = sizeDp * 2.1f * (0.85f + 0.15f * sin(glowPhase * PI * 2).toFloat())
        val auraAlpha = 0.35f + 0.15f * sin(glowPhase * PI * 2).toFloat()
        Box(
            modifier = Modifier
                .size(auraSize)
                .background(brush = Brush.radialGradient(colors = auraColors))
                .align(Alignment.Center)
        )

        // --- 2. Neon rings with border ---
        for (i in 0 until 3) {
            val ringSize = sizeDp * (0.78f + 0.12f * i + 0.05f * sin(glowPhase * PI * 2 + i).toFloat())
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .border(2.5f.dp, colors[i % colors.size], CircleShape)
                    .align(Alignment.Center)
            )
        }

        // --- 3. Solid core orb ---
        val coreSize = sizeDp * 0.56f * (0.92f + 0.08f * sin(phase * PI * 2).toFloat())
        Box(
            modifier = Modifier
                .size(coreSize)
                .background(brush = Brush.radialGradient(colors = coreColor), shape = CircleShape)
                .align(Alignment.Center)
        )
        Box(
            modifier = Modifier
                .size(sizeDp * 0.54f)
                .border(2f.dp, Color.White, CircleShape)
                .align(Alignment.Center)
        )

        // --- 4. Inner energy glow ---
        val innerSize = sizeDp * 0.42f * (0.9f + 0.1f * sin(glowPhase * PI * 2).toFloat())
        Box(
            modifier = Modifier
                .size(innerSize)
                .background(brush = Brush.radialGradient(
                    colors = listOf(colors[0], Color.Transparent)
                ))
                .align(Alignment.Center)
        )

        // Optional character avatar slot
        if (characterContent != null) {
            Box(modifier = Modifier.size(sizeDp)) {
                characterContent()
            }
        } else {
            // Glowing "Shiney" text at center
            val textColor = textColorForState(state)
            Text(
                text = "Shiney",
                modifier = Modifier.align(Alignment.Center),
                color = textColor,
                fontSize = 16.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        }
    }
}

private fun textColorForState(state: ShineyState): Color =
    when (state) {
        ShineyState.LISTENING -> ShineyCyan
        ShineyState.SPEAKING -> ShineyPink
        ShineyState.THINKING -> ShineyPurple
        ShineyState.ERROR -> ShineyRed
        ShineyState.IDLE -> ShineyCyan
    }

private fun auraColors(state: ShineyState): List<Color> = when (state) {
    ShineyState.IDLE -> listOf(
        ShineyCyan.copy(alpha = 0.25f),
        ShineyPurple.copy(alpha = 0.18f),
        ShineyGold.copy(alpha = 0.12f),
        Color.Transparent
    )
    ShineyState.LISTENING -> listOf(
        ShineyCyan.copy(alpha = 0.45f),
        ShineyPurple.copy(alpha = 0.35f),
        ShineyGold.copy(alpha = 0.25f),
        Color.Transparent
    )
    ShineyState.THINKING -> listOf(
        ShineyPurple.copy(alpha = 0.45f),
        ShineyPink.copy(alpha = 0.35f),
        ShineyCyan.copy(alpha = 0.25f),
        Color.Transparent
    )
    ShineyState.SPEAKING -> listOf(
        ShineyPink.copy(alpha = 0.55f),
        ShineyEmerald.copy(alpha = 0.4f),
        ShineyGold.copy(alpha = 0.3f),
        Color.Transparent
    )
    ShineyState.ERROR -> listOf(
        ShineyRed.copy(alpha = 0.55f),
        ShineyAmber.copy(alpha = 0.4f),
        ShineyPurple.copy(alpha = 0.3f),
        Color.Transparent
    )
}

private fun coreColors(state: ShineyState): List<Color> = when (state) {
    ShineyState.IDLE -> listOf(
        ShineyCyan.copy(alpha = 0.85f),
        ShineyPurple.copy(alpha = 0.6f),
        ShineyGold.copy(alpha = 0.4f)
    )
    ShineyState.LISTENING -> listOf(
        ShineyCyan.copy(alpha = 0.95f),
        ShineyBlue.copy(alpha = 0.7f),
        ShineyPurple.copy(alpha = 0.5f)
    )
    ShineyState.THINKING -> listOf(
        ShineyPurple.copy(alpha = 0.95f),
        ShineyPink.copy(alpha = 0.7f),
        ShineyCyan.copy(alpha = 0.5f)
    )
    ShineyState.SPEAKING -> listOf(
        ShineyPink.copy(alpha = 0.95f),
        ShineyEmerald.copy(alpha = 0.7f),
        ShineyGold.copy(alpha = 0.5f)
    )
    ShineyState.ERROR -> listOf(
        ShineyRed.copy(alpha = 0.95f),
        ShineyAmber.copy(alpha = 0.7f),
        ShineyPurple.copy(alpha = 0.5f)
    )
}

private fun stateColors(state: ShineyState): List<Color> = when (state) {
    ShineyState.IDLE -> listOf(ShineyCyan, ShineyPurple, ShineyGold)
    ShineyState.LISTENING -> listOf(ShineyCyan, ShineyBlue, ShineyPurple)
    ShineyState.THINKING -> listOf(ShineyPurple, ShineyPink, ShineyCyan)
    ShineyState.SPEAKING -> listOf(ShineyPink, ShineyEmerald, ShineyGold)
    ShineyState.ERROR -> listOf(ShineyRed, ShineyAmber, ShineyPurple)
}

/** Optional character avatar placeholder composable. Replace with your custom asset later. */
@Composable
fun ShineyCharacterAvatarPlaceholder(
    state: ShineyState,
    sizeDp: Dp = 110.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "shiney_avatar_slot")
    val rms by ShineyOverlayBus.rms.collectAsState()
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    ShineyState.IDLE -> 2400
                    ShineyState.LISTENING -> 900
                    ShineyState.THINKING -> 1600
                    ShineyState.SPEAKING -> 700
                    ShineyState.ERROR -> 400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "avatar_slot_phase"
    )

    val colors = stateColors(state)
    val listeningBoost = if (state == ShineyState.LISTENING) 0.55f + 0.45f * rms else 1f

    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        // Placeholder face glow
        Box(
            modifier = Modifier
                .size(sizeDp * 1.5f * listeningBoost)
                .background(brush = Brush.radialGradient(
                    colors = listOf(colors[0].copy(alpha = 0.35f), colors[1].copy(alpha = 0.15f), Color.Transparent)
                ))
                .align(Alignment.Center)
        )

        // Placeholder face disc
        Box(
            modifier = Modifier
                .size(sizeDp * 0.72f * listeningBoost)
                .background(brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1C2540), Color(0xFF2A3350))
                ))
                .align(Alignment.Center)
        )

        // Rotating ring (using border for circle, rotation skipped for compatibility)
        Box(
            modifier = Modifier
                .size(sizeDp * 0.85f * listeningBoost)
                .border(3.dp, colors[0], CircleShape)
                .align(Alignment.Center)
        )

        // Eyes
        val eyeSize = sizeDp * 0.085f * listeningBoost
        Box(
            modifier = Modifier
                .size(eyeSize)
                .background(Color(0xFFE2E8F0))
                .align(Alignment.Center)
        )
        Box(
            modifier = Modifier
                .size(eyeSize)
                .background(Color(0xFFE2E8F0))
                .align(Alignment.Center)
        )

        // Speaking mouth pulse
        val speakingPulse = if (state == ShineyState.SPEAKING) abs(sin(phase * PI * 2)).toFloat() else 0f
        val mouthSize = sizeDp * (0.14f + speakingPulse * 0.1f) * listeningBoost
        Box(
            modifier = Modifier
                .size(mouthSize)
                .background(ShineyGold.copy(alpha = 0.9f), shape = CircleShape)
                .align(Alignment.Center)
        )

        // "Character" label
        Text(
            text = "Character",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
            color = ShineyMuted.copy(alpha = 0.8f),
            fontSize = 10.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
        )
    }
}
