package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Soft neomorphic elevated card look: cool outer elevation shadow paired with a crisp
 * top-left-to-bottom-right luminous highlight rim. Works reliably down to API 24.
 */
@Composable
fun Modifier.neoSurface(
  shape: Shape = RoundedCornerShape(22.dp),
  elevation: Dp = 10.dp,
  containerColor: Color? = null,
): Modifier {
  val neo = LocalNeoColors.current
  val fill = containerColor ?: neo.neoCard
  val borderBrush =
    Brush.linearGradient(
      colors =
        listOf(
          neo.shadowLight.copy(alpha = if (neo.isDark) 0.45f else 0.95f),
          neo.hairline.copy(alpha = 0.6f),
        )
    )

  return this
    .shadow(
      elevation = elevation,
      shape = shape,
      ambientColor = neo.shadowDark,
      spotColor = neo.shadowDark,
    )
    .clip(shape)
    .background(fill, shape)
    .border(BorderStroke(1.dp, borderBrush), shape)
}

/**
 * Recessed neomorphic pill well for text inputs and search fields.
 */
@Composable
fun Modifier.neoInsetWell(
  shape: Shape = RoundedCornerShape(28.dp),
  wellColor: Color? = null,
): Modifier {
  val neo = LocalNeoColors.current
  val fill = wellColor ?: neo.neoWell
  val innerGradient =
    Brush.verticalGradient(
      colors =
        listOf(
          neo.shadowDark.copy(alpha = if (neo.isDark) 0.35f else 0.12f),
          fill,
          neo.shadowLight.copy(alpha = if (neo.isDark) 0.08f else 0.65f),
        )
    )
  val borderBrush =
    Brush.linearGradient(
      colors =
        listOf(
          neo.hairline.copy(alpha = 0.9f),
          neo.shadowLight.copy(alpha = if (neo.isDark) 0.35f else 0.95f),
        )
    )

  return this
    .shadow(
      elevation = 3.dp,
      shape = shape,
      ambientColor = neo.shadowDark.copy(alpha = 0.45f),
      spotColor = neo.shadowDark.copy(alpha = 0.45f),
    )
    .clip(shape)
    .background(innerGradient, shape)
    .border(BorderStroke(1.dp, borderBrush), shape)
}

/**
 * Full-bleed atmospheric icy-blue neomorphic canvas with subtle 3D corner arcs and spheres.
 */
@Composable
fun Modifier.neoAtmosphericBackground(): Modifier {
  val neo = LocalNeoColors.current
  return this
    .background(Brush.verticalGradient(listOf(neo.bgTop, neo.bgMid, neo.bgBottom)))
    .drawBehind {
      val w = size.width
      val h = size.height

      // Top-left sweeping soft-lit arc
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                neo.orbSoft.copy(alpha = 0.72f),
                neo.orbAccent.copy(alpha = 0.18f),
                Color.Transparent,
              ),
            center = Offset(w * 0.02f, h * 0.04f),
            radius = w * 0.56f,
          ),
        radius = w * 0.56f,
        center = Offset(w * 0.02f, h * 0.04f),
      )

      // Mid-right floating neomorphic sphere
      drawCircle(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                neo.shadowLight.copy(alpha = if (neo.isDark) 0.18f else 0.75f),
                neo.orbAccent.copy(alpha = 0.36f),
              ),
            start = Offset(w * 0.78f, h * 0.22f),
            end = Offset(w * 1.05f, h * 0.38f),
          ),
        radius = w * 0.18f,
        center = Offset(w * 0.97f, h * 0.30f),
      )

      // Bottom-left soft arc
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                neo.orbAccent.copy(alpha = 0.24f),
                neo.orbSoft.copy(alpha = 0.45f),
                Color.Transparent,
              ),
            center = Offset(w * 0.05f, h * 0.94f),
            radius = w * 0.44f,
          ),
        radius = w * 0.44f,
        center = Offset(w * 0.05f, h * 0.94f),
      )

      // Bottom-right soft curved highlight disc
      drawCircle(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                neo.shadowLight.copy(alpha = if (neo.isDark) 0.15f else 0.85f),
                neo.orbSoft.copy(alpha = 0.65f),
              ),
            start = Offset(w * 0.72f, h * 0.82f),
            end = Offset(w * 1.05f, h * 1.02f),
          ),
        radius = w * 0.32f,
        center = Offset(w * 0.95f, h * 0.94f),
      )
    }
}
