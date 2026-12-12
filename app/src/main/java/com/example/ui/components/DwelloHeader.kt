package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.DwelloStrings
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent

/**
 * Exact vector logo mark matching https://homepadi.com.ng/favicon.svg
 * (#168BE8 rounded container + white house outline + #D5EAFE doorway arch).
 */
@Composable
fun HomepadiLogoMark(
  size: Dp = 40.dp,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val s = this.size.minDimension / 36f
      drawRoundRect(
        color = SkyBluePrimary,
        cornerRadius = CornerRadius(9f * s, 9f * s)
      )
      val housePath = Path().apply {
        moveTo(8.5f * s, 16.5f * s)
        lineTo(18f * s, 8.5f * s)
        lineTo(27.5f * s, 16.5f * s)
        lineTo(27.5f * s, 26.5f * s)
        quadraticTo(27.5f * s, 27.5f * s, 26.5f * s, 27.5f * s)
        lineTo(9.5f * s, 27.5f * s)
        quadraticTo(8.5f * s, 27.5f * s, 8.5f * s, 26.5f * s)
        close()
      }
      drawPath(
        path = housePath,
        color = Color.White,
        style = Stroke(width = 2.4f * s, join = StrokeJoin.Round)
      )
      val doorPath = Path().apply {
        moveTo(15f * s, 27.5f * s)
        lineTo(15f * s, 20.5f * s)
        quadraticTo(15f * s, 19.5f * s, 16f * s, 19.5f * s)
        lineTo(20f * s, 19.5f * s)
        quadraticTo(21f * s, 19.5f * s, 21f * s, 20.5f * s)
        lineTo(21f * s, 27.5f * s)
      }
      drawPath(
        path = doorPath,
        color = SoftBlueAccent,
        style = Stroke(width = 2.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
      )
    }
  }
}

@Composable
fun DwelloHeader(
  currentLanguage: AppLanguage,
  onLanguageToggle: () -> Unit,
  selectedArea: String? = null,
  subtitleOverride: String? = null,
  onLocationClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = SkyBluePrimary,
    shadowElevation = 3.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.testTag("app_brand_logo_row")
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
          ) {
            HomepadiLogoMark(size = 38.dp)
          }

          Spacer(modifier = Modifier.width(10.dp))

          Column {
            Text(
              text = "HOMEPADI",
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                color = Color.White
              )
            )
            Text(
              text = subtitleOverride ?: "BENIN CITY RENTALS",
              style = MaterialTheme.typography.labelSmall.copy(
                color = SoftBlueAccent,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
              )
            )
          }
        }

        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onLanguageToggle)
            .testTag("language_toggle_button"),
          color = SkyBlueDark,
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Translate,
              contentDescription = "Change Language",
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (currentLanguage == AppLanguage.ENGLISH) "Pidgin" else "English",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(8.dp))
          .clickable(enabled = onLocationClick != null) { onLocationClick?.invoke() }
          .testTag("location_indicator_bar"),
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = "Location",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = selectedArea?.let { "$it • Benin City, Edo State" }
              ?: DwelloStrings.initialLocation(currentLanguage),
            style = MaterialTheme.typography.bodyMedium.copy(
              color = Color.White,
              fontWeight = FontWeight.SemiBold
            )
          )
        }
      }
    }
  }
}
