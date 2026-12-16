package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PoliceAzure
import com.example.ui.theme.PoliceGold
import com.example.ui.theme.PoliceRoyalBlue
import com.example.ui.theme.neoSurface

/**
 * Interactive 3D animated Kegalle Police emblem with perspective rotation,
 * floating motion, metallic specular sheen sweep, and a glowing blue-gold
 * holographic pedestal ring underneath.
 */
@Composable
fun Animated3DPoliceLogo(
  contentDescription: String,
  modifier: Modifier = Modifier,
  logoSize: Dp = 104.dp,
  showPedestal: Boolean = true,
) {
  var tapSpinCount by remember { mutableIntStateOf(0) }
  val infiniteTransition = rememberInfiniteTransition(label = "police_3d_logo")

  val floatOffsetY by
    infiniteTransition.animateFloat(
      initialValue = -3.5f,
      targetValue = 3.5f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "float_y",
    )

  val swayRotationY by
    infiniteTransition.animateFloat(
      initialValue = -8f,
      targetValue = 8f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "sway_y",
    )

  val swayRotationX by
    infiniteTransition.animateFloat(
      initialValue = 4f,
      targetValue = -4f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "sway_x",
    )

  val sheenProgress by
    infiniteTransition.animateFloat(
      initialValue = -0.6f,
      targetValue = 1.6f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 3200, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sheen",
    )

  val ringRotation by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 6000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "ring_spin",
    )

  val interactiveSpin by
    animateFloatAsState(
      targetValue = tapSpinCount * 360f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessLow,
        ),
      label = "tap_spin",
    )

  val density = LocalDensity.current.density
  val interactionSource = remember { MutableInteractionSource() }

  Column(
    modifier =
      modifier
        .clickable(
          interactionSource = interactionSource,
          indication = null,
        ) {
          tapSpinCount += 1
        }
        .testTag("animated_3d_logo"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(logoSize)
          .graphicsLayer {
            translationY = floatOffsetY * density
            rotationY = swayRotationY + interactiveSpin
            rotationX = swayRotationX
            cameraDistance = 12f * density
          }
          .neoSurface(shape = RoundedCornerShape(28.dp), elevation = 14.dp)
          .padding(5.dp),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_kegalle_3d_logo_1797320147444),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxSize()
            .clip(RoundedCornerShape(23.dp))
            .drawWithContent {
              drawContent()
              val startX = size.width * sheenProgress
              drawRect(
                brush =
                  Brush.linearGradient(
                    colors =
                      listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.28f),
                        Color(0xFFFFE082).copy(alpha = 0.22f),
                        Color.Transparent,
                      ),
                    start = Offset(startX - size.width * 0.35f, 0f),
                    end = Offset(startX + size.width * 0.35f, size.height),
                  )
              )
            },
      )
    }

    if (showPedestal) {
      // Glowing 3D Holographic Blue & Gold Energy Ring Pedestal
      Canvas(
        modifier = Modifier.fillMaxWidth().height(24.dp),
      ) {
        val cx = size.width / 2f
        val cy = size.height * 0.52f
        val rx = (logoSize.toPx() * 0.72f).coerceAtMost(size.width * 0.45f)
        val ry = size.height * 0.30f

        // Soft floor glow
        drawOval(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  PoliceAzure.copy(alpha = 0.42f),
                  PoliceRoyalBlue.copy(alpha = 0.16f),
                  Color.Transparent,
                ),
              center = Offset(cx, cy),
              radius = rx * 1.1f,
            ),
          topLeft = Offset(cx - rx * 1.05f, cy - ry * 1.25f),
          size = Size(rx * 2.1f, ry * 2.5f),
        )

        // Outer electric blue holographic ring
        drawOval(
          color = PoliceAzure.copy(alpha = 0.75f),
          topLeft = Offset(cx - rx, cy - ry),
          size = Size(rx * 2f, ry * 2f),
          style = Stroke(width = 2.dp.toPx()),
        )

        // Rotating metallic gold energy arc
        drawArc(
          brush =
            Brush.horizontalGradient(
              colors = listOf(Color(0xFFFFE082), PoliceGold, Color(0xFFFFF8E1))
            ),
          startAngle = ringRotation,
          sweepAngle = 150f,
          useCenter = false,
          topLeft = Offset(cx - rx * 0.82f, cy - ry * 0.78f),
          size = Size(rx * 1.64f, ry * 1.56f),
          style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )

        // Center star core flare
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color.White, PoliceAzure.copy(alpha = 0.65f), Color.Transparent),
              center = Offset(cx, cy),
              radius = 9.dp.toPx(),
            ),
          radius = 9.dp.toPx(),
          center = Offset(cx, cy),
        )
      }
    }
  }
}
