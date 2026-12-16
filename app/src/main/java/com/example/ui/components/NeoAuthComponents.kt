package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalNeoColors
import com.example.ui.theme.PoliceRoyalBlue
import com.example.ui.theme.neoInsetWell
import com.example.ui.theme.neoSurface

@Composable
fun NeoPillTextField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  leadingIcon: @Composable () -> Unit,
  inputTestTag: String,
  modifier: Modifier = Modifier,
  trailingIcon: @Composable (() -> Unit)? = null,
  enabled: Boolean = true,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
  val neo = LocalNeoColors.current
  Row(
    modifier =
      modifier
        .heightIn(min = 56.dp)
        .neoInsetWell(shape = RoundedCornerShape(28.dp))
        .padding(start = 18.dp, end = if (trailingIcon != null) 6.dp else 18.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    leadingIcon()
    Spacer(modifier = Modifier.width(12.dp))
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
      if (value.isEmpty()) {
        Text(
          text = placeholder,
          style = MaterialTheme.typography.bodyLarge,
          color = neo.textSecondary.copy(alpha = 0.78f),
          maxLines = 1,
        )
      }
      BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = neo.textPrimary),
        cursorBrush = SolidColor(PoliceRoyalBlue),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).testTag(inputTestTag),
      )
    }
    if (trailingIcon != null) {
      trailingIcon()
    }
  }
}

@Composable
fun GoogleSignInCapsuleButton(
  enabled: Boolean,
  isLoading: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val neo = LocalNeoColors.current
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .height(54.dp)
        .neoSurface(shape = RoundedCornerShape(27.dp), elevation = 8.dp)
        .clickable(enabled = enabled && !isLoading) { onClick() }
        .padding(horizontal = 18.dp)
        .testTag("google_signin_button"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        color = PoliceRoyalBlue,
        strokeWidth = 2.dp,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
    } else {
      GoogleMarkIcon(modifier = Modifier.size(22.dp))
      Spacer(modifier = Modifier.width(12.dp))
    }
    Text(
      text = stringResource(R.string.action_continue_google),
      style = MaterialTheme.typography.titleMedium,
      color = neo.textPrimary,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun GoogleMarkIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val stroke = size.minDimension * 0.19f
    val inset = stroke / 2f
    val arcSize = Size(size.width - stroke, size.height - stroke)
    val topLeft = Offset(inset, inset)

    // Red top arc
    drawArc(
      color = Color(0xFFEA4335),
      startAngle = 215f,
      sweepAngle = 110f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // Yellow left arc
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 145f,
      sweepAngle = 70f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // Green bottom arc
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 45f,
      sweepAngle = 100f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // Blue right arc + crossbar
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -5f,
      sweepAngle = 55f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    drawLine(
      color = Color(0xFF4285F4),
      start = Offset(size.width * 0.52f, size.height * 0.5f),
      end = Offset(size.width * 0.92f, size.height * 0.5f),
      strokeWidth = stroke,
      cap = StrokeCap.Butt,
    )
  }
}
