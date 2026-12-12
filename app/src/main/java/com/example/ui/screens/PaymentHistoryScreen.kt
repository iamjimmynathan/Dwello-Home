package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.PaymentReceiptDownload
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.ui.AsyncResourceState
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.VeryLightBlueBackground
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PaymentHistoryScreen(
  currentLanguage: AppLanguage,
  paymentsState: AsyncResourceState<List<PaymentRecord>>,
  downloadedReceipt: PaymentReceiptDownload?,
  receiptLoading: Boolean,
  receiptError: String?,
  onRefresh: () -> Unit,
  onViewReceipt: (String) -> Unit,
  onClearReceiptDialog: () -> Unit,
  onResubmitPayment: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MainBackgroundWhite)
  ) {
    Surface(color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("payment_history_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyText)
        }
        Text(
          text = "Payment History & Receipts",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText),
          modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.Refresh, contentDescription = "Refresh payments", tint = SkyBluePrimary)
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("payment_history_list"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      when (paymentsState) {
        is AsyncResourceState.Idle,
        is AsyncResourceState.Loading -> {
          item {
            Column(modifier = Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator(color = SkyBluePrimary)
              Spacer(modifier = Modifier.height(10.dp))
              Text("Loading payment history...", color = DeepNavyText)
            }
          }
        }
        is AsyncResourceState.Error -> {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFECACA))
            ) {
              Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626))
                Spacer(modifier = Modifier.height(6.dp))
                Text(paymentsState.message, color = Color(0xFF991B1B))
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
                  Text("Retry")
                }
              }
            }
          }
        }
        is AsyncResourceState.Success -> {
          val list = paymentsState.data
          if (list.isEmpty()) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth().testTag("payment_history_empty"),
                colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
                border = BorderStroke(1.dp, SoftBlueBorder)
              ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(40.dp))
                  Spacer(modifier = Modifier.height(8.dp))
                  Text("No Payment Submissions Yet", fontWeight = FontWeight.Bold, color = DeepNavyText)
                  Spacer(modifier = Modifier.height(4.dp))
                  Text("Your uploaded bank transfer receipts and approval statuses will appear here.", color = NavyTextSecondary, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          } else {
            items(list, key = { it.id }) { payment ->
              val (bg, fg, label) = when (payment.status) {
                PaymentStatus.APPROVED -> Triple(Color(0xFFE8F5E9), Color(0xFF1B5E20), "Approved")
                PaymentStatus.REJECTED -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "Rejected")
                PaymentStatus.PENDING -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "Pending Verification")
              }
              Card(
                modifier = Modifier.fillMaxWidth().testTag("payment_card_${payment.id}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderSubtle)
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(payment.propertyTitle, fontWeight = FontWeight.Bold, color = DeepNavyText, modifier = Modifier.weight(1f))
                    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
                      Text(label, color = fg, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                  }
                  Text(
                    text = "₦${formatter.format(payment.amount)} • ${payment.paymentPurpose}${if (payment.isPartial) " (Partial)" else ""}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold, color = SkyBluePrimary)
                  )
                  Text("Ref: ${payment.transactionReference}", style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                  if (payment.submittedAt.isNotBlank()) {
                    Text("Submitted: ${payment.submittedAt}", style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                  }
                  if (payment.status == PaymentStatus.REJECTED && !payment.rejectionReason.isNullOrBlank()) {
                    Surface(color = Color(0xFFFEF2F2), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFFFECACA))) {
                      Text(
                        text = "Rejection Reason: ${payment.rejectionReason}",
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B))
                      )
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (payment.hasReceipt) {
                      OutlinedButton(
                        onClick = { onViewReceipt(payment.id) },
                        enabled = !receiptLoading,
                        modifier = Modifier.weight(1f).height(48.dp)
                      ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View Receipt", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                      }
                    }
                    if (payment.status == PaymentStatus.REJECTED) {
                      Button(
                        onClick = { onResubmitPayment(payment.propertyId) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                      ) {
                        Text("Resubmit", fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  downloadedReceipt?.let { rec ->
    val bitmap = remember(rec.bytes) {
      if (rec.mimeType.startsWith("image/")) BitmapFactory.decodeByteArray(rec.bytes, 0, rec.bytes.size) else null
    }
    AlertDialog(
      onDismissRequest = onClearReceiptDialog,
      title = { Text(rec.fileName, fontWeight = FontWeight.Bold, color = DeepNavyText) },
      text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
          if (bitmap != null) {
            Image(
              bitmap = bitmap.asImageBitmap(),
              contentDescription = "Uploaded Receipt",
              modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
              contentScale = ContentScale.Fit
            )
          } else {
            Text(
              text = "Receipt File: ${rec.fileName}\nType: ${rec.mimeType}\nSize: ${rec.bytes.size / 1024} KB",
              color = DeepNavyText
            )
          }
        }
      },
      confirmButton = {
        Button(onClick = onClearReceiptDialog, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
          Text("Close")
        }
      }
    )
  }

  if (!receiptError.isNullOrBlank()) {
    AlertDialog(
      onDismissRequest = onClearReceiptDialog,
      title = { Text("Receipt Unavailable", fontWeight = FontWeight.Bold, color = DeepNavyText) },
      text = { Text(receiptError, color = Color(0xFF991B1B)) },
      confirmButton = {
        TextButton(onClick = onClearReceiptDialog) { Text("OK", color = SkyBluePrimary) }
      }
    )
  }
}
