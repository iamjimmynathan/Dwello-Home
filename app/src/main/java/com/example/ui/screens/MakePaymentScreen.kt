package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.DwelloSupportConfig
import com.example.data.PaymentRecord
import com.example.data.PropertyItem
import com.example.data.SamplePropertyData
import com.example.ui.components.ImportantPaymentNoticeCard
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VeryLightBlueBackground

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MakePaymentScreen(
  currentLanguage: AppLanguage,
  availableProperties: List<PropertyItem>,
  preselectedProperty: PropertyItem?,
  isSubmitting: Boolean,
  submitError: String?,
  submittedPayment: PaymentRecord?,
  onSubmitPayment: (
    propertyId: String,
    amountNaira: Long,
    isPartial: Boolean,
    paymentPurpose: String,
    transactionReference: String,
    receiptUriString: String,
    receiptMimeType: String?,
    receiptFileName: String?
  ) -> Unit,
  onResetSubmission: () -> Unit,
  onOpenPaymentHistory: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current

  var selectedProperty by remember(preselectedProperty, availableProperties) {
    mutableStateOf(preselectedProperty ?: availableProperties.firstOrNull())
  }
  var showPropertyDropdown by remember { mutableStateOf(false) }
  var amountInput by remember(selectedProperty?.id) {
    mutableStateOf(selectedProperty?.priceNaira?.toString().orEmpty())
  }
  var isPartialPayment by remember { mutableStateOf(false) }
  var selectedPurpose by remember { mutableStateOf(SamplePropertyData.paymentPurposesList.first()) }
  var transactionRef by remember { mutableStateOf("") }
  var receiptUri by remember { mutableStateOf<String?>(null) }
  var receiptMime by remember { mutableStateOf<String?>(null) }
  var receiptName by remember { mutableStateOf<String?>(null) }
  var localError by remember { mutableStateOf<String?>(null) }

  val receiptPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      receiptUri = uri.toString()
      receiptMime = context.contentResolver.getType(uri)
      var name: String? = null
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) name = cursor.getString(idx)
        }
      }
      receiptName = name ?: "receipt_${System.currentTimeMillis()}"
      localError = null
    }
  }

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
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("pay_rent_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyText)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Pay Rent & Upload Receipt",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
          )
          Text(
            text = "Transfer via Paycom & submit receipt for review",
            style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary)
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("pay_rent_scroll"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      if (submittedPayment != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("payment_submitted_success_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
            border = BorderStroke(1.5.dp, SuccessGreen)
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Payment Receipt Submitted!",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = Color(0xFF065F46))
                )
              }
              Text(
                text = "Your receipt for ${submittedPayment.propertyTitle} (₦${submittedPayment.amount}, Ref: ${submittedPayment.transactionReference}) is now Pending Verification by HOMEPADI Admin.",
                style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText, lineHeight = 19.sp)
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = {
                    onResetSubmission()
                    onOpenPaymentHistory()
                  },
                  modifier = Modifier.weight(1f).height(48.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                ) {
                  Text("View Payment History", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                  onClick = {
                    transactionRef = ""
                    receiptUri = null
                    receiptName = null
                    onResetSubmission()
                  },
                  modifier = Modifier.weight(1f).height(48.dp)
                ) {
                  Text("Submit Another", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // Paycom Transfer Instructions Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("paycom_instructions_card"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
          border = BorderStroke(1.5.dp, SkyBluePrimary)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SkyBluePrimary)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Official HOMEPADI Transfer Account",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
              )
            }
            Text("Bank: ${DwelloSupportConfig.PAYCOM_BANK_NAME}", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
            Text("Account Name: ${DwelloSupportConfig.PAYCOM_ACCOUNT_NAME}", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Account Number: ${DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = SkyBluePrimary)
              )
              OutlinedButton(
                onClick = {
                  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                  clipboard.setPrimaryClip(ClipData.newPlainText("HOMEPADI Account", DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER))
                  Toast.makeText(context, "Copied ${DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER}", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.height(40.dp).testTag("copy_paycom_account_button"),
                border = BorderStroke(1.dp, SkyBluePrimary)
              ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy account number", tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      item {
        ImportantPaymentNoticeCard(currentLanguage = currentLanguage)
      }

      // Select Property
      item {
        Text("Select Property", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { showPropertyDropdown = true }
            .testTag("payment_property_selector"),
          color = Color.White,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, SoftBlueBorder)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = selectedProperty?.titleEn ?: "Choose a verified Benin City property",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
            )
            selectedProperty?.let { p ->
              Text(
                text = "${p.area} • ${p.priceFormatted}",
                style = MaterialTheme.typography.labelSmall.copy(color = SkyBluePrimary)
              )
            }
          }
        }
        DropdownMenu(
          expanded = showPropertyDropdown,
          onDismissRequest = { showPropertyDropdown = false }
        ) {
          availableProperties.forEach { prop ->
            DropdownMenuItem(
              text = { Text("${prop.titleEn} (${prop.priceFormatted})") },
              onClick = {
                selectedProperty = prop
                showPropertyDropdown = false
              }
            )
          }
        }
      }

      // Amount & Partial Toggle
      item {
        OutlinedTextField(
          value = amountInput,
          onValueChange = { amountInput = it.filter { ch -> ch.isDigit() }; localError = null },
          label = { Text("Amount Paid (₦)") },
          placeholder = { Text("e.g. 450000") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
          shape = RoundedCornerShape(12.dp)
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { isPartialPayment = !isPartialPayment },
          verticalAlignment = Alignment.CenterVertically
        ) {
          Checkbox(checked = isPartialPayment, onCheckedChange = { isPartialPayment = it })
          Text("This is a partial / instalment payment", style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText))
        }
      }

      // Payment Purpose
      item {
        Text("Payment Purpose", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SamplePropertyData.paymentPurposesList.forEach { purpose ->
            val selected = selectedPurpose == purpose
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable { selectedPurpose = purpose },
              color = if (selected) SkyBluePrimary else SoftBlueAccent,
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.dp, if (selected) SkyBluePrimary else SoftBlueBorder)
            ) {
              Text(
                text = purpose,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                style = MaterialTheme.typography.labelMedium.copy(
                  color = if (selected) Color.White else DeepNavyText,
                  fontWeight = FontWeight.SemiBold
                )
              )
            }
          }
        }
      }

      // Transaction Reference & Receipt Upload
      item {
        OutlinedTextField(
          value = transactionRef,
          onValueChange = { transactionRef = it; localError = null },
          label = { Text("Bank Transfer / Transaction Reference") },
          placeholder = { Text("e.g. OPAY-20261212-88421") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("payment_reference_input"),
          shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
          border = BorderStroke(1.dp, SoftBlueBorder)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Upload Transfer Receipt (JPG, PNG, or PDF up to 10MB)", fontWeight = FontWeight.Bold, color = DeepNavyText, fontSize = 13.sp)
            OutlinedButton(
              onClick = {
                receiptPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp", "application/pdf"))
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("payment_pick_receipt_button"),
              border = BorderStroke(1.5.dp, SkyBluePrimary),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(Icons.Default.UploadFile, contentDescription = null, tint = SkyBluePrimary)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = receiptName ?: "Choose Receipt File",
                color = SkyBluePrimary,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      val errDisplay = localError ?: submitError
      if (!errDisplay.isNullOrBlank()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("payment_submit_error"),
            color = Color(0xFFFEF2F2),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFFECACA))
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = ErrorRed)
              Spacer(modifier = Modifier.width(8.dp))
              Text(errDisplay, color = Color(0xFF991B1B), style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }

      item {
        Button(
          onClick = {
            val prop = selectedProperty
            val amt = amountInput.toLongOrNull() ?: 0L
            when {
              prop == null -> localError = "Please select a property first."
              amt <= 0L -> localError = "Enter a valid amount greater than ₦0."
              transactionRef.trim().isEmpty() -> localError = "Enter your bank transaction reference."
              receiptUri == null -> localError = "Please attach your transfer receipt (JPG, PNG, or PDF)."
              else -> onSubmitPayment(
                prop.id,
                amt,
                isPartialPayment,
                selectedPurpose,
                transactionRef.trim(),
                receiptUri!!,
                receiptMime,
                receiptName
              )
            }
          },
          enabled = !isSubmitting,
          modifier = Modifier.fillMaxWidth().height(56.dp).testTag("submit_payment_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
          } else {
            Text("Submit Payment for Review", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
          }
        }
      }
    }
  }
}
