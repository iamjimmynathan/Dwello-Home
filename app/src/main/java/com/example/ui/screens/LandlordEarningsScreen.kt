package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.LandlordBankOption
import com.example.data.LandlordEarningsDashboard
import com.example.data.OfficialRentReceipt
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
fun LandlordEarningsScreen(
  currentLanguage: AppLanguage,
  earningsState: AsyncResourceState<LandlordEarningsDashboard>,
  banks: List<LandlordBankOption>,
  bankAccountSaving: Boolean,
  bankAccountMessage: String?,
  bankAccountError: String?,
  officialReceipt: OfficialRentReceipt?,
  onRefresh: () -> Unit,
  onSaveBankAccount: (bankCode: String, bankName: String, accountNumber: String, accountName: String?) -> Unit,
  onOpenPayoutReceipt: (String) -> Unit,
  onClearReceipt: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  var showBankForm by remember { mutableStateOf(false) }
  var showBankPickerDialog by remember { mutableStateOf(false) }
  var bankSearchQuery by remember { mutableStateOf("") }
  var selectedBank by remember { mutableStateOf<LandlordBankOption?>(null) }
  var accountNumber by remember { mutableStateOf("") }
  var accountName by remember { mutableStateOf("") }
  var localValidationError by remember { mutableStateOf<String?>(null) }

  val currentBank = (earningsState as? AsyncResourceState.Success)?.data?.bankAccount
  LaunchedEffect(currentBank) {
    if (currentBank != null && accountNumber.isBlank()) {
      accountNumber = currentBank.accountNumber
      accountName = currentBank.accountName
      if (selectedBank == null && currentBank.bankCode.isNotBlank()) {
        selectedBank = LandlordBankOption(currentBank.bankCode, currentBank.bankName)
      }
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
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .size(48.dp)
            .testTag("landlord_earnings_back_button")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyText)
        }
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Rent & Earnings" else "Rent & Payouts",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText),
          modifier = Modifier.weight(1f)
        )
        IconButton(
          onClick = onRefresh,
          modifier = Modifier
            .size(48.dp)
            .testTag("landlord_earnings_refresh_button")
        ) {
          Icon(Icons.Default.Refresh, contentDescription = "Refresh earnings", tint = SkyBluePrimary)
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("landlord_earnings_list"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      when (earningsState) {
        is AsyncResourceState.Idle,
        is AsyncResourceState.Loading -> {
          item {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              CircularProgressIndicator(color = SkyBluePrimary)
              Spacer(modifier = Modifier.height(10.dp))
              Text("Loading rent collections & payout summary...", color = DeepNavyText)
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
                Text(earningsState.message, color = Color(0xFF991B1B))
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
                  Text("Retry")
                }
              }
            }
          }
        }

        is AsyncResourceState.Success -> {
          val data = earningsState.data
          val summary = data.summary

          // KPI Summary Cards
          item {
            Text(
              text = "Earnings Overview",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              EarningsKpiCard(
                label = "Gross Collected",
                amount = formatKoboNaira(summary.totalGrossCollectedKobo),
                bgColor = VeryLightBlueBackground,
                accentColor = SkyBluePrimary,
                modifier = Modifier.weight(1f)
              )
              EarningsKpiCard(
                label = "Net Earned",
                amount = formatKoboNaira(summary.totalNetEarnedKobo),
                bgColor = Color(0xFFE8F5E9),
                accentColor = Color(0xFF1B5E20),
                modifier = Modifier.weight(1f)
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              EarningsKpiCard(
                label = "Paid Out",
                amount = formatKoboNaira(summary.totalPaidOutKobo),
                bgColor = Color(0xFFF1F5F9),
                accentColor = DeepNavyText,
                modifier = Modifier.weight(1f)
              )
              EarningsKpiCard(
                label = "Pending Payout",
                amount = formatKoboNaira(summary.pendingPayoutKobo),
                bgColor = Color(0xFFFEF3C7),
                accentColor = Color(0xFF92400E),
                modifier = Modifier.weight(1f)
              )
            }
            if (summary.totalCommissionKobo > 0L) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Platform Commission Deducted: ${formatKoboNaira(summary.totalCommissionKobo)}",
                style = MaterialTheme.typography.labelMedium.copy(color = NavyTextSecondary)
              )
            }
          }

          // Bank Account Payout Setup Card
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
              border = BorderStroke(1.5.dp, SoftBlueBorder)
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SkyBluePrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Payout Bank Account", fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
                  }
                  TextButton(
                    onClick = { showBankForm = !showBankForm },
                    modifier = Modifier.testTag("toggle_bank_account_form_button")
                  ) {
                    Text(
                      text = if (showBankForm) "Hide" else if (currentBank != null) "Update" else "Add Bank",
                      color = SkyBluePrimary,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }

                if (currentBank != null) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "${currentBank.bankName} • ${currentBank.accountNumber} (${currentBank.accountName})",
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, color = DeepNavyText)
                    )
                  }
                  Text(
                    text = "Verification: ${currentBank.verificationStatus.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary)
                  )
                } else {
                  Text(
                    text = data.providerStatus.message.ifBlank {
                      "Add a Nigerian bank account to receive automated rent payouts."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                  )
                }

                if (!bankAccountMessage.isNullOrBlank()) {
                  Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(bankAccountMessage, color = Color(0xFF166534), modifier = Modifier.padding(10.dp), fontSize = 12.sp)
                  }
                }
                val errBanner = localValidationError ?: bankAccountError
                if (!errBanner.isNullOrBlank()) {
                  Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(errBanner, color = Color(0xFF991B1B), modifier = Modifier.padding(10.dp), fontSize = 12.sp)
                  }
                }

                if (showBankForm || currentBank == null) {
                  OutlinedButton(
                    onClick = { showBankPickerDialog = true },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(48.dp)
                      .testTag("select_bank_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SoftBlueBorder)
                  ) {
                    Text(
                      text = selectedBank?.name ?: "Select Nigerian Bank",
                      color = DeepNavyText,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Choose bank", tint = SkyBluePrimary)
                  }

                  OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { input ->
                      accountNumber = input.filter { it.isDigit() }.take(10)
                      localValidationError = null
                    },
                    label = { Text("10-Digit Account Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("bank_account_number_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = Color.White,
                      unfocusedContainerColor = Color.White,
                      focusedBorderColor = SkyBluePrimary,
                      unfocusedBorderColor = SoftBlueBorder
                    )
                  )

                  OutlinedTextField(
                    value = accountName,
                    onValueChange = { accountName = it },
                    label = { Text("Account Name (Optional / Auto-Verified)") },
                    singleLine = true,
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("bank_account_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = Color.White,
                      unfocusedContainerColor = Color.White,
                      focusedBorderColor = SkyBluePrimary,
                      unfocusedBorderColor = SoftBlueBorder
                    )
                  )

                  Button(
                    onClick = {
                      val bank = selectedBank
                      when {
                        bank == null -> localValidationError = "Please select your bank."
                        accountNumber.length != 10 -> localValidationError = "Enter a valid 10-digit account number."
                        else -> {
                          localValidationError = null
                          onSaveBankAccount(bank.code, bank.name, accountNumber, accountName.takeIf { it.isNotBlank() })
                        }
                      }
                    },
                    enabled = !bankAccountSaving,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(48.dp)
                      .testTag("save_bank_account_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                  ) {
                    if (bankAccountSaving) {
                      CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                      Text("Verify & Save Bank Account", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
          }

          // Payout History
          item {
            Text(
              text = "Payouts (${data.payouts.size})",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
            )
          }
          if (data.payouts.isEmpty()) {
            item {
              Text(
                text = "No payouts recorded yet. Once tenant rent payments settle, payouts appear here.",
                style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
              )
            }
          } else {
            items(data.payouts, key = { it.id }) { payout ->
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderSubtle)
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(payout.propertyTitle.ifBlank { payout.obligationTitle }, fontWeight = FontWeight.Bold, color = DeepNavyText, modifier = Modifier.weight(1f))
                    Surface(color = VeryLightBlueBackground, shape = RoundedCornerShape(8.dp)) {
                      Text(
                        text = payout.status.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkyBluePrimary
                      )
                    }
                  }
                  Text("Net Payout: ${formatKoboNaira(payout.netAmountKobo)} (Gross: ${formatKoboNaira(payout.grossAmountKobo)})", fontWeight = FontWeight.SemiBold, color = DeepNavyText, fontSize = 13.sp)
                  if (payout.bankName.isNotBlank()) {
                    Text("${payout.bankName} • ${payout.accountNumber}", style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                  }
                  if (!payout.failureReason.isNullOrBlank()) {
                    Text("Note: ${payout.failureReason}", color = Color(0xFF991B1B), fontSize = 12.sp)
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  OutlinedButton(
                    onClick = { onOpenPayoutReceipt(payout.id) },
                    modifier = Modifier.height(44.dp),
                    border = BorderStroke(1.dp, SkyBluePrimary)
                  ) {
                    Icon(Icons.Default.Receipt, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Official Payout Receipt", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          // Rent Collections & Obligations
          if (data.collections.isNotEmpty()) {
            item {
              Text(
                text = "Rent Collections (${data.collections.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
              )
            }
            items(data.collections, key = { it.id }) { col ->
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderSubtle)
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(col.propertyTitle.ifBlank { "Rent Collection" }, fontWeight = FontWeight.Bold, color = DeepNavyText)
                  if (col.tenantName.isNotBlank()) Text("Tenant: ${col.tenantName}", fontSize = 12.sp, color = NavyTextSecondary)
                  Text("Gross: ${formatKoboNaira(col.amountKobo)} • Net: ${formatKoboNaira(col.netLandlordAmountKobo)}", fontWeight = FontWeight.SemiBold, color = SkyBluePrimary, fontSize = 13.sp)
                  Text("Ref: ${col.reference} • ${col.status.uppercase()}", fontSize = 11.sp, color = NavyTextSecondary)
                }
              }
            }
          }

          if (data.obligations.isNotEmpty()) {
            item {
              Text(
                text = "Active Rent Schedules (${data.obligations.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
              )
            }
            items(data.obligations, key = { it.id }) { ob ->
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderSubtle)
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(ob.title.ifBlank { ob.propertyTitle }, fontWeight = FontWeight.Bold, color = DeepNavyText)
                  Text("Expected: ${formatKoboNaira(ob.expectedAmountKobo)} • Paid: ${formatKoboNaira(ob.paidAmountKobo)} • Balance: ${formatKoboNaira(ob.balanceKobo)}", fontSize = 12.sp, color = DeepNavyText)
                  Text("Status: ${ob.status.uppercase()}", fontSize = 11.sp, color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showBankPickerDialog) {
    val filteredBanks = remember(banks, bankSearchQuery) {
      if (bankSearchQuery.isBlank()) banks
      else banks.filter { it.name.contains(bankSearchQuery.trim(), ignoreCase = true) }
    }
    AlertDialog(
      onDismissRequest = { showBankPickerDialog = false },
      title = { Text("Select Payout Bank", fontWeight = FontWeight.Bold, color = DeepNavyText) },
      text = {
        Column(modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = bankSearchQuery,
            onValueChange = { bankSearchQuery = it },
            placeholder = { Text("Search bank name...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyColumn(modifier = Modifier.height(240.dp)) {
            if (filteredBanks.isEmpty()) {
              item {
                Text("No banks matched. Try refreshing earnings.", color = NavyTextSecondary, modifier = Modifier.padding(12.dp))
              }
            } else {
              items(filteredBanks, key = { "${it.code}-${it.name}" }) { bank ->
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      selectedBank = bank
                      showBankPickerDialog = false
                    }
                    .padding(vertical = 10.dp, horizontal = 4.dp)
                ) {
                  Text(bank.name, fontWeight = FontWeight.SemiBold, color = DeepNavyText)
                  HorizontalDivider(color = CardBorderSubtle, modifier = Modifier.padding(top = 8.dp))
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showBankPickerDialog = false }) { Text("Close") }
      }
    )
  }

  officialReceipt?.let { rec ->
    OfficialReceiptDialog(receipt = rec, onDismiss = onClearReceipt)
  }
}

@Composable
private fun EarningsKpiCard(
  label: String,
  amount: String,
  bgColor: Color,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = bgColor),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.2f))
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(amount, fontWeight = FontWeight.ExtraBold, color = accentColor, fontSize = 18.sp)
      Spacer(modifier = Modifier.height(2.dp))
      Text(label, style = MaterialTheme.typography.labelSmall.copy(color = DeepNavyText, fontWeight = FontWeight.SemiBold))
    }
  }
}
