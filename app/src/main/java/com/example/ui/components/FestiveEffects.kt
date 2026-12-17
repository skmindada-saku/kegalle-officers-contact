package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.FestiveCrimson
import com.example.ui.theme.FestiveCrimsonDeep
import com.example.ui.theme.FestiveGold
import com.example.ui.theme.FestiveGoldBright
import com.example.ui.theme.FestiveIvory
import com.example.ui.theme.FestivePine
import com.example.ui.theme.FestiveSilver
import com.example.ui.theme.LocalFestiveUiState
import com.example.ui.theme.LocalNeoColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SnowflakeParticle(
  val startXFraction: Float,
  val startYFraction: Float,
  val radiusDp: Float,
  val speedMultiplier: Float,
  val driftAmplitudeDp: Float,
  val driftPhase: Float,
  val alpha: Float,
  val isCrystal: Boolean,
  val isGoldTint: Boolean,
)

private fun buildSnowflakes(): List<SnowflakeParticle> {
  return List(22) { idx ->
    val f = idx / 22f
    SnowflakeParticle(
      startXFraction = ((idx * 37 + 13) % 100) / 100f,
      startYFraction = ((idx * 53 + 7) % 100) / 100f,
      radiusDp = 1.6f + (idx % 4) * 0.85f,
      speedMultiplier = if (idx % 3 == 0) 1f else if (idx % 3 == 1) 1f else 2f,
      driftAmplitudeDp = 6f + (idx % 5) * 3.5f,
      driftPhase = f * (2f * PI.toFloat()),
      alpha = 0.25f + (idx % 4) * 0.12f,
      isCrystal = idx % 5 == 0,
      isGoldTint = idx % 7 == 0,
    )
  }
}

/**
 * Lightweight snowfall & festive sparkle overlay.
 * Automatically stops continuous animation when Battery Saver or reduced-motion is enabled.
 */
@Composable
fun FestiveSnowfallOverlay(
  modifier: Modifier = Modifier,
  enabled: Boolean = LocalFestiveUiState.current.isFestive,
  animate: Boolean = LocalFestiveUiState.current.animateEffects,
  onHeaderBackground: Boolean = false,
) {
  if (!enabled) return
  val neo = LocalNeoColors.current
  val particles = remember { buildSnowflakes() }

  val phase =
    if (animate) {
      val transition = rememberInfiniteTransition(label = "festive_snowfall")
      val animated by
        transition.animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 15_000, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "snow_phase",
        )
      animated
    } else {
      0.18f
    }

  val baseColor =
    when {
      onHeaderBackground -> Color.White
      neo.isDark -> FestiveSilver
      else -> Color(0xFFB8C7DB)
    }

  Canvas(
    modifier = modifier.fillMaxSize().testTag(if (animate) "festive_snowfall_animated" else "festive_snowfall_static")
  ) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    val count = if (animate) particles.size else 8
    for (i in 0 until count) {
      val p = particles[i]
      val yFrac = (p.startYFraction + phase * p.speedMultiplier) % 1f
      val driftPx = sin((phase * 2f * PI.toFloat()) + p.driftPhase) * p.driftAmplitudeDp.dp.toPx()
      val cx = ((p.startXFraction * w) + driftPx).coerceIn(4f, w - 4f)
      val cy = yFrac * h
      val r = p.radiusDp.dp.toPx()
      val color =
        if (p.isGoldTint) FestiveGold.copy(alpha = (p.alpha * 0.9f).coerceAtMost(0.55f))
        else baseColor.copy(alpha = if (onHeaderBackground) p.alpha * 1.15f else p.alpha)

      if (p.isCrystal) {
        drawSnowflakeCrystal(
          center = Offset(cx, cy),
          radius = r * 1.75f,
          color = color,
          strokeWidth = 1.1.dp.toPx(),
        )
      } else {
        drawCircle(
          color = color,
          radius = r,
          center = Offset(cx, cy),
        )
      }
    }
  }
}

private fun DrawScope.drawSnowflakeCrystal(
  center: Offset,
  radius: Float,
  color: Color,
  strokeWidth: Float,
) {
  for (arm in 0 until 3) {
    val angle = (arm * 60.0) * (PI / 180.0)
    val dx = (cos(angle) * radius).toFloat()
    val dy = (sin(angle) * radius).toFloat()
    drawLine(
      color = color,
      start = Offset(center.x - dx, center.y - dy),
      end = Offset(center.x + dx, center.y + dy),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Round,
    )
  }
}

@Composable
fun FestiveSnowflakeIcon(
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val radius = size.minDimension * 0.44f
    val stroke = (size.minDimension * 0.09f).coerceAtLeast(1.2f)
    val center = Offset(size.width / 2f, size.height / 2f)
    for (arm in 0 until 6) {
      val angle = (arm * 60.0) * (PI / 180.0)
      val endX = center.x + (cos(angle) * radius).toFloat()
      val endY = center.y + (sin(angle) * radius).toFloat()
      drawLine(
        color = tint,
        start = center,
        end = Offset(endX, endY),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
      )
      // Tiny crystal branch near tip
      val branchOriginX = center.x + (cos(angle) * radius * 0.62f).toFloat()
      val branchOriginY = center.y + (sin(angle) * radius * 0.62f).toFloat()
      val branchLen = radius * 0.28f
      for (side in listOf(-0.6, 0.6)) {
        val bAngle = angle + side
        drawLine(
          color = tint,
          start = Offset(branchOriginX, branchOriginY),
          end =
            Offset(
              branchOriginX + (cos(bAngle) * branchLen).toFloat(),
              branchOriginY + (sin(bAngle) * branchLen).toFloat(),
            ),
          strokeWidth = stroke * 0.85f,
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

/**
 * Small, crisp Christmas hat vector badge perched beside the Police emblem frame
 * without distorting or covering the official Sri Lankan Police crest.
 */
@Composable
fun FestiveSantaHatBadge(
  modifier: Modifier = Modifier,
  hatSize: Dp = 28.dp,
) {
  Canvas(modifier = modifier.size(hatSize)) {
    val w = size.width
    val h = size.height

    // Red hat body curving gently to the right
    val hatPath =
      Path().apply {
        moveTo(w * 0.14f, h * 0.72f)
        cubicTo(
          w * 0.22f,
          h * 0.16f,
          w * 0.62f,
          h * 0.10f,
          w * 0.88f,
          h * 0.44f,
        )
        lineTo(w * 0.78f, h * 0.56f)
        cubicTo(
          w * 0.62f,
          h * 0.46f,
          w * 0.58f,
          h * 0.58f,
          w * 0.72f,
          h * 0.72f,
        )
        close()
      }
    drawPath(path = hatPath, color = FestiveCrimson)
    drawPath(
      path = hatPath,
      color = FestiveCrimsonDeep,
      style = Stroke(width = 1.dp.toPx()),
    )

    // Gold holly ribbon accent along brim
    drawLine(
      color = FestiveGold,
      start = Offset(w * 0.14f, h * 0.69f),
      end = Offset(w * 0.72f, h * 0.69f),
      strokeWidth = (h * 0.08f).coerceAtLeast(1.5f),
      cap = StrokeCap.Round,
    )

    // Fluffy ivory-white fur trim brim
    drawLine(
      color = FestiveIvory,
      start = Offset(w * 0.12f, h * 0.75f),
      end = Offset(w * 0.74f, h * 0.75f),
      strokeWidth = (h * 0.19f).coerceAtLeast(3f),
      cap = StrokeCap.Round,
    )

    // Pom-pom
    drawCircle(
      color = FestiveIvory,
      radius = w * 0.13f,
      center = Offset(w * 0.86f, h * 0.50f),
    )
    drawCircle(
      color = FestiveGold.copy(alpha = 0.45f),
      radius = w * 0.13f,
      center = Offset(w * 0.86f, h * 0.50f),
      style = Stroke(width = 0.8.dp.toPx()),
    )
  }
}

@Composable
fun Festive2027GreetingPill(
  modifier: Modifier = Modifier,
) {
  if (!LocalFestiveUiState.current.isFestive) return
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(FestivePine.copy(alpha = 0.88f))
        .border(1.dp, FestiveGold.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
        .padding(horizontal = 10.dp, vertical = 4.dp)
        .testTag("festive_2027_badge"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    FestiveSnowflakeIcon(
      tint = FestiveGoldBright,
      modifier = Modifier.size(12.dp),
    )
    Text(
      text = stringResource(R.string.festive_2027_badge),
      style = MaterialTheme.typography.labelMedium,
      fontSize = 10.5.sp,
      color = FestiveIvory,
      fontWeight = FontWeight.Bold,
    )
  }
}
