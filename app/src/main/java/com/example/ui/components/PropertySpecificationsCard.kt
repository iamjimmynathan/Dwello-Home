package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.DwelloSupportConfig
import com.example.data.PropertyItem
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.VeryLightBlueBackground
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PropertySpecificationsCard(
  property: PropertyItem,
  currentLanguage: AppLanguage,
  modifier: Modifier = Modifier
) {
  val hasSpecs = property.rentalCategory.isNotBlank() ||
    property.cautionDeposit != null ||
    property.otherCharges != null ||
    property.facilities.isNotEmpty()

  if (!hasSpecs) return

  val nairaFormat = remember { NumberFormat.getNumberInstance(Locale.US) }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
    border = BorderStroke(1.dp, SoftBlueBorder)
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = if (currentLanguage == AppLanguage.ENGLISH) "Property Specifications" else "House Extra Details",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
      )

      if (property.rentalCategory.isNotBlank()) {
        SpecRow("Rental Category", property.rentalCategory)
      }
      SpecRow("Service Area", "${property.cityArea}, ${property.stateName} State")

      property.cautionDeposit?.let { deposit ->
        SpecRow("Caution Deposit", "₦${nairaFormat.format(deposit)}")
      }
      property.otherCharges?.let { charges ->
        SpecRow("Other Charges", "₦${nairaFormat.format(charges)}")
      }

      if (property.facilities.isNotEmpty()) {
        Text(
          text = "Amenities",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          property.facilities.forEach { amenity ->
            Surface(
              color = Color.White,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, CardBorderSubtle)
            ) {
              Text(
                text = amenity,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(color = DeepNavyText, fontWeight = FontWeight.Medium)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SpecRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
    Text(value, style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText, fontWeight = FontWeight.Bold))
  }
}

@Composable
fun ImportantPaymentNoticeCard(
  currentLanguage: AppLanguage,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
    border = BorderStroke(1.dp, Color(0xFFFCD34D))
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top
    ) {
      Surface(
        color = Color(0xFFFEF3C7),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.size(32.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.Security,
            contentDescription = null,
            tint = Color(0xFFB45309),
            modifier = Modifier.size(18.dp)
          )
        }
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) {
            "Important Payment Notice"
          } else {
            "Important Payment Warning"
          },
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF92400E)
          )
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) {
            "Always inspect a property before making payment. Official rent payments must only be sent to ${DwelloSupportConfig.PAYCOM_BANK_NAME} ${DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER} (${DwelloSupportConfig.PAYCOM_ACCOUNT_NAME}) or your assigned virtual account, with your receipt uploaded in-app."
          } else {
            "Inspect house first before you pay money. Only pay rent enter ${DwelloSupportConfig.PAYCOM_BANK_NAME} ${DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER} (${DwelloSupportConfig.PAYCOM_ACCOUNT_NAME}) or your virtual account, then upload receipt for inside app."
          },
          style = MaterialTheme.typography.bodySmall.copy(
            color = Color(0xFF78350F),
            lineHeight = 18.sp
          )
        )
      }
    }
  }
}

@Composable
fun PropertyPhotoLightboxDialog(
  imageUrls: List<String>,
  initialIndex: Int,
  placeholderResId: Int,
  cacheVersion: String,
  onDismiss: () -> Unit
) {
  if (imageUrls.isEmpty()) return
  var currentIndex by remember(initialIndex) {
    mutableIntStateOf(initialIndex.coerceIn(0, imageUrls.lastIndex))
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.94f))
        .padding(16.dp)
    ) {
      DwelloRemotePropertyImage(
        imageUrl = imageUrls[currentIndex],
        cacheVersion = cacheVersion,
        placeholderResId = placeholderResId,
        contentDescription = "Fullscreen property photo ${currentIndex + 1}",
        modifier = Modifier
          .fillMaxSize()
          .align(Alignment.Center),
        contentScale = ContentScale.Fit
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.TopCenter)
          .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(14.dp)
        ) {
          Text(
            text = "${currentIndex + 1} / ${imageUrls.size}",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close photo viewer", tint = Color.White)
        }
      }

      if (imageUrls.size > 1) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .padding(bottom = 16.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          IconButton(
            onClick = {
              currentIndex = if (currentIndex == 0) imageUrls.lastIndex else currentIndex - 1
            },
            modifier = Modifier
              .size(52.dp)
              .background(Color.White.copy(alpha = 0.2f), CircleShape)
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous photo", tint = Color.White)
          }

          IconButton(
            onClick = {
              currentIndex = (currentIndex + 1) % imageUrls.size
            },
            modifier = Modifier
              .size(52.dp)
              .background(Color.White.copy(alpha = 0.2f), CircleShape)
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next photo", tint = Color.White)
          }
        }
      }
    }
  }
}
