package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Receipt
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.OfficialRentReceipt
import com.example.data.TenantRentPaymentsDashboard
import com.example.data.formatKoboNaira
import com.example.ui.AsyncResourceState
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.VeryLightBlueBackground

@Composable
fun RentPaymentsScreen(
  currentLanguage: AppLanguage,
  rentState: AsyncResourceState<TenantRentPaymentsDashboard>,
  virtualAccountProvisioning: Boolean,
  officialReceipt: OfficialRentReceipt?,
  onRefresh: () -> Unit,
  onRequestVirtualAccount: () -> Unit,
  onOpenOfficialReceipt: (String) -> Unit,
  onClearReceipt: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current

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
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("rent_payments_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyText)
        }
        Text(
          text = "Rent Obligations & Virtual Account",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText),
          modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = SkyBluePrimary)
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("rent_payments_list"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      when (rentState) {
        is AsyncResourceState.Idle,
        is AsyncResourceState.Loading -> {
          item {
            Column(modifier = Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator(color = SkyBluePrimary)
              Spacer(modifier = Modifier.height(10.dp))
              Text("Loading virtual account & rent schedule...", color = DeepNavyText)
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
                Text(rentState.message, color = Color(0xFF991B1B))
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
                  Text("Retry")
                }
              }
            }
          }
        }
        is AsyncResourceState.Success -> {
          val data = rentState.data

          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
              border = BorderStroke(1.5.dp, SkyBluePrimary)
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SkyBluePrimary)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Dedicated Rent Transfer Account", fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
                }

                val va = data.virtualAccount
                if (va != null) {
                  Text("Bank: ${va.bankName}", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
                  Text("Account Name: ${va.accountName}", color = DeepNavyText)
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(va.accountNumber, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = SkyBluePrimary)
                    OutlinedButton(
                      onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Virtual Account", va.accountNumber))
                        Toast.makeText(context, "Copied ${va.accountNumber}", Toast.LENGTH_SHORT).show()
                      },
                      modifier = Modifier.height(40.dp)
                    ) {
                      Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Copy", color = SkyBluePrimary)
                    }
                  }
                } else {
                  Text(
                    text = data.providerStatus.message.ifBlank {
                      "Generate your dedicated HOMEPADI virtual bank account for instant automated rent settlement."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                  )
                  Button(
                    onClick = onRequestVirtualAccount,
                    enabled = !virtualAccountProvisioning,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("request_virtual_account_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                  ) {
                    if (virtualAccountProvisioning) {
                      CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                      Text("Request Dedicated Virtual Account", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
          }

          if (data.obligations.isNotEmpty()) {
            item {
              Text("Rent Obligations", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
            }
            items(data.obligations, key = { it.id }) { ob ->
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderSubtle)
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ob.title.ifBlank { ob.propertyTitle }, fontWeight = FontWeight.Bold, color = DeepNavyText, modifier = Modifier.weight(1f))
                    Text(ob.status.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SkyBluePrimary)
                  }
                  Text(ob.propertyTitle, style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                  Text(
                    "Expected: ${formatKoboNaira(ob.expectedAmountKobo)} • Paid: ${formatKoboNaira(ob.paidAmountKobo)} • Balance: ${formatKoboNaira(ob.balanceKobo)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, color = DeepNavyText)
                  )
                }
              }
            }
          }

          if (data.payments.isNotEmpty()) {
            item {
              Text("Automated Rent Receipts", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
            }
            items(data.payments, key = { it.id }) { pay ->
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderSubtle)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(pay.propertyTitle.ifBlank { "Rent Payment" }, fontWeight = FontWeight.Bold, color = DeepNavyText)
                    Text("${formatKoboNaira(pay.amountKobo)} • ${pay.reference}", style = MaterialTheme.typography.bodySmall.copy(color = SkyBluePrimary))
                    if (pay.paidAt.isNotBlank()) {
                      Text(pay.paidAt, style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                    }
                  }
                  OutlinedButton(
                    onClick = { onOpenOfficialReceipt(pay.id) },
                    modifier = Modifier.height(44.dp),
                    border = BorderStroke(1.dp, SkyBluePrimary)
                  ) {
                    Icon(Icons.Default.Receipt, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Receipt", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          if (data.notifications.isNotEmpty()) {
            item {
              Text("Rent Notifications", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
            }
            items(data.notifications, key = { it.id }) { note ->
              Surface(
                color = VeryLightBlueBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SoftBlueBorder),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(note.title, fontWeight = FontWeight.Bold, color = DeepNavyText, fontSize = 13.sp)
                  Text(note.message, style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                }
              }
            }
          }
        }
      }
    }
  }

  officialReceipt?.let { rec ->
    OfficialReceiptDialog(receipt = rec, onDismiss = onClearReceipt)
  }
}

@Composable
fun OfficialReceiptDialog(
  receipt: OfficialRentReceipt,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text("Official HOMEPADI Receipt", fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Receipt No: ${receipt.receiptNumber}", fontWeight = FontWeight.Bold, color = SkyBluePrimary)
        Text("Property: ${receipt.propertyTitle}", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
        if (receipt.obligationTitle.isNotBlank()) Text("Period: ${receipt.obligationTitle}", color = NavyTextSecondary)
        Text("Gross Amount: ${formatKoboNaira(receipt.amountKobo)}", fontWeight = FontWeight.Bold, color = DeepNavyText)
        if (receipt.commissionAmountKobo > 0L) {
          Text("Platform Fee: ${formatKoboNaira(receipt.commissionAmountKobo)}", color = NavyTextSecondary)
          Text("Net Landlord Settlement: ${formatKoboNaira(receipt.netAmountKobo)}", color = DeepNavyText)
        }
        Text("Reference: ${receipt.reference}", style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
        Text("Status: ${receipt.status.uppercase()}", fontWeight = FontWeight.Bold, color = DeepNavyText)
        if (receipt.issuedAt.isNotBlank()) Text("Issued: ${receipt.issuedAt}", style = MaterialTheme.typography.labelSmall)
      }
    },
    confirmButton = {
      Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
        Text("Close")
      }
    }
  )
}
