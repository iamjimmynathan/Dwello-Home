package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminLogRecord
import com.example.data.AdminRentCollectionData
import com.example.data.AdminUserRecord
import com.example.data.DwelloSupportConfig
import com.example.data.EnquiryItem
import com.example.data.EnquiryStatus
import com.example.data.PropertyItem
import com.example.data.formatKoboNaira
import com.example.ui.AsyncResourceState
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VeryLightBlueBackground
import com.example.ui.theme.WarmAmberAccent

@Composable
fun AdminRentCollectionSection(
  rentCollectionState: AsyncResourceState<AdminRentCollectionData>,
  allProperties: List<PropertyItem>,
  allUsers: List<AdminUserRecord>,
  isActionLoading: Boolean,
  onRefresh: () -> Unit,
  onSaveCommission: (ratePercent: Double, feeCapNaira: Long?, notes: String?) -> Unit,
  onCreateObligation: (propertyId: String, tenantId: String, title: String, expectedAmountNaira: Long, dueDate: String?, billingPeriod: String) -> Unit,
  onRetryVirtualAccount: (accountId: String) -> Unit,
  onAllocateRentPayment: (paymentId: String, obligationId: String) -> Unit,
  onHandlePayoutAction: (payoutId: String, action: String, reason: String?) -> Unit,
  onOpenPayoutReceipt: (payoutId: String) -> Unit
) {
  var activeSubTab by remember { mutableStateOf("obligations") }
  var showCommissionEditor by remember { mutableStateOf(false) }
  var showCreateObligationDialog by remember { mutableStateOf(false) }
  var rejectPayoutTargetId by remember { mutableStateOf<String?>(null) }
  var rejectPayoutReason by remember { mutableStateOf("") }
  var allocatePaymentId by remember { mutableStateOf<String?>(null) }
  var allocateObligationId by remember { mutableStateOf("") }

  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = "Rent Collection & Payout Hub",
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { showCommissionEditor = true }, shape = RoundedCornerShape(10.dp)) {
        Icon(Icons.Default.Percent, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Commission", fontSize = 12.sp)
      }
      Button(
        onClick = { showCreateObligationDialog = true },
        colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag("admin_create_obligation_btn")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
        Spacer(modifier = Modifier.width(4.dp))
        Text("Obligation", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
      }
    }
  }

  when (rentCollectionState) {
    is AsyncResourceState.Idle,
    is AsyncResourceState.Loading -> {
      Column(modifier = Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = SkyBluePrimary)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Loading rent hub metrics...", color = NavyTextSecondary)
      }
    }
    is AsyncResourceState.Error -> {
      Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle)) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          Text(rentCollectionState.message, color = ErrorRed)
          Spacer(modifier = Modifier.height(8.dp))
          Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Retry", color = Color.White)
          }
        }
      }
    }
    is AsyncResourceState.Success -> {
      val data = rentCollectionState.data
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AdminKpiTile("Gross Rent", formatKoboNaira(data.totalGrossKobo), SkyBluePrimary, Modifier.weight(1f))
          AdminKpiTile("Commission", formatKoboNaira(data.totalCommissionKobo), DeepNavyText, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AdminKpiTile("Paid Out", formatKoboNaira(data.totalPaidOutKobo), SuccessGreen, Modifier.weight(1f))
          AdminKpiTile("Pending Payout", formatKoboNaira(data.pendingPayoutKobo), WarmAmberAccent, Modifier.weight(1f))
        }
        Surface(color = VeryLightBlueBackground, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, SoftBlueBorder), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "Active Commission: ${data.currentCommission?.percentageLabel ?: "Not configured"}  •  Open Obligations: ${data.openObligationsCount}  •  Active VAs: ${data.activeVirtualAccountsCount}",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
            )
            if (data.providerStatus.message.isNotBlank()) {
              Text(data.providerStatus.message, style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            "obligations" to "Obligations (${data.obligations.size})",
            "accounts" to "Virtual Accounts (${data.virtualAccounts.size})",
            "payments" to "Rent Payments (${data.rentPayments.size})",
            "payouts" to "Payouts (${data.payouts.size})",
            "ledger" to "Ledger (${data.ledgerEntries.size})",
            "webhooks" to "Webhooks (${data.webhookEvents.size})"
          ).forEach { (key, label) ->
            FilterChip(
              selected = activeSubTab == key,
              onClick = { activeSubTab = key },
              label = { Text(label, fontSize = 12.sp) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SkyBluePrimary, selectedLabelColor = Color.White)
            )
          }
        }

        when (activeSubTab) {
          "obligations" -> {
            if (data.obligations.isEmpty()) Text("No rent obligations created yet.", color = NavyTextSecondary)
            data.obligations.forEach { ob ->
              Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ob.title.ifBlank { ob.propertyTitle }, fontWeight = FontWeight.Bold, color = DeepNavyText, modifier = Modifier.weight(1f))
                    AdminStatusPill(ob.status.uppercase(), if (ob.status.lowercase() == "paid") SuccessGreen else WarmAmberAccent)
                  }
                  Text("${ob.propertyTitle} • Tenant: ${ob.tenantName.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                  Text("Expected: ${formatKoboNaira(ob.expectedAmountKobo)} • Paid: ${formatKoboNaira(ob.paidAmountKobo)} • Balance: ${formatKoboNaira(ob.balanceKobo)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, color = DeepNavyText))
                }
              }
            }
          }
          "accounts" -> {
            if (data.virtualAccounts.isEmpty()) Text("No tenant virtual accounts provisioned yet.", color = NavyTextSecondary)
            data.virtualAccounts.forEach { va ->
              Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(va.tenantName.ifBlank { va.accountName }, fontWeight = FontWeight.Bold, color = DeepNavyText)
                    AdminStatusPill(va.status.uppercase(), SkyBluePrimary)
                  }
                  Text("${va.bankName} • ${va.accountNumber} (${va.accountName})", style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText))
                  OutlinedButton(onClick = { onRetryVirtualAccount(va.id) }, enabled = !isActionLoading && va.id.isNotBlank()) {
                    Text("Sync / Retry Virtual Account", fontSize = 12.sp)
                  }
                }
              }
            }
          }
          "payments" -> {
            if (data.rentPayments.isEmpty()) Text("No virtual account rent payments logged yet.", color = NavyTextSecondary)
            data.rentPayments.forEach { rp ->
              Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatKoboNaira(rp.amountKobo), fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
                    AdminStatusPill(rp.status.uppercase(), if (rp.status.lowercase() == "allocated") SuccessGreen else WarmAmberAccent)
                  }
                  Text("Tenant: ${rp.tenantName.ifBlank { rp.senderName }} • Ref: ${rp.reference}", style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                  if (rp.obligationId.isNullOrBlank()) {
                    OutlinedButton(onClick = { allocatePaymentId = rp.id }, enabled = !isActionLoading && data.obligations.isNotEmpty()) {
                      Text("Allocate to Obligation", fontSize = 12.sp)
                    }
                  } else {
                    Text("Obligation: ${rp.obligationTitle.ifBlank { rp.obligationId }}", style = MaterialTheme.typography.labelSmall.copy(color = SuccessGreen, fontWeight = FontWeight.Bold))
                  }
                }
              }
            }
          }
          "payouts" -> {
            if (data.payouts.isEmpty()) Text("No landlord payouts queued yet.", color = NavyTextSecondary)
            data.payouts.forEach { payout ->
              Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(payout.landlordName.ifBlank { payout.propertyTitle }, fontWeight = FontWeight.Bold, color = DeepNavyText, modifier = Modifier.weight(1f))
                    AdminStatusPill(payout.status.uppercase(), if (payout.status.lowercase() in listOf("paid", "completed", "success")) SuccessGreen else WarmAmberAccent)
                  }
                  Text("${payout.propertyTitle} • Net: ${formatKoboNaira(payout.netAmountKobo)} (Gross ${formatKoboNaira(payout.grossAmountKobo)})", style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText))
                  Text("${payout.bankName} • ${payout.accountNumber}", style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                  Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onHandlePayoutAction(payout.id, "approve", null) }, enabled = !isActionLoading, colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)) {
                      Text("Approve", fontSize = 11.sp, color = Color.White)
                    }
                    OutlinedButton(onClick = { onHandlePayoutAction(payout.id, "verify", null) }, enabled = !isActionLoading) {
                      Text("Verify", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { onHandlePayoutAction(payout.id, "retry", null) }, enabled = !isActionLoading) {
                      Text("Retry", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { rejectPayoutTargetId = payout.id; rejectPayoutReason = "" }, enabled = !isActionLoading) {
                      Text("Reject", fontSize = 11.sp, color = ErrorRed)
                    }
                    OutlinedButton(onClick = { onOpenPayoutReceipt(payout.id) }) {
                      Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Receipt", fontSize = 11.sp)
                    }
                  }
                }
              }
            }
          }
          "ledger" -> {
            Text("Credits: ${formatKoboNaira(data.totalCreditsKobo)}  •  Debits: ${formatKoboNaira(data.totalDebitsKobo)}", fontWeight = FontWeight.Bold, color = DeepNavyText)
            if (data.ledgerEntries.isEmpty()) Text("No ledger entries recorded.", color = NavyTextSecondary)
            data.ledgerEntries.forEach { entry ->
              Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(entry.description.ifBlank { entry.entryType }, fontWeight = FontWeight.SemiBold, color = DeepNavyText, fontSize = 13.sp)
                    Text("${entry.reference} • ${entry.createdAt}", style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                  }
                  Text(
                    text = "${if (entry.direction.lowercase() == "credit") "+" else "-"}${formatKoboNaira(entry.amountKobo)}",
                    fontWeight = FontWeight.ExtraBold,
                    color = if (entry.direction.lowercase() == "credit") SuccessGreen else ErrorRed
                  )
                }
              }
            }
          }
          "webhooks" -> {
            if (data.webhookEvents.isEmpty()) Text("No webhook events received.", color = NavyTextSecondary)
            data.webhookEvents.forEach { ev ->
              Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(ev.eventType, fontWeight = FontWeight.Bold, color = DeepNavyText, fontSize = 13.sp)
                    Text("${ev.reference} • ${ev.createdAt}", style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                  }
                  AdminStatusPill(ev.status.uppercase(), SkyBluePrimary)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCommissionEditor) {
    var rateInput by remember { mutableStateOf("") }
    var capInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showCommissionEditor = false },
      title = { Text("Update Commission Rate", fontWeight = FontWeight.ExtraBold, color = DeepNavyText) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = rateInput, onValueChange = { rateInput = it }, label = { Text("Rate Percent (e.g. 5.0)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
          OutlinedTextField(value = capInput, onValueChange = { capInput = it.filter(Char::isDigit) }, label = { Text("Optional Fee Cap (₦)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
          OutlinedTextField(value = notesInput, onValueChange = { notesInput = it }, label = { Text("Notes (optional)") }, maxLines = 2)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val rate = rateInput.toDoubleOrNull()
            if (rate != null && rate >= 0.0 && rate <= 50.0) {
              onSaveCommission(rate, capInput.toLongOrNull(), notesInput)
              showCommissionEditor = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) { Text("Save Rate", color = Color.White, fontWeight = FontWeight.Bold) }
      },
      dismissButton = { TextButton(onClick = { showCommissionEditor = false }) { Text("Cancel") } }
    )
  }

  if (showCreateObligationDialog) {
    val tenants = remember(allUsers) { allUsers.filter { it.role.lowercase() == "tenant" } }
    var selectedPropId by remember { mutableStateOf(allProperties.firstOrNull()?.id.orEmpty()) }
    var selectedTenantId by remember { mutableStateOf(tenants.firstOrNull()?.id.orEmpty()) }
    var titleInput by remember { mutableStateOf("Annual Rent Obligation") }
    var amountInput by remember { mutableStateOf(allProperties.firstOrNull()?.priceNaira?.toString().orEmpty()) }
    var periodInput by remember { mutableStateOf("yearly") }

    AlertDialog(
      onDismissRequest = { showCreateObligationDialog = false },
      title = { Text("Create Rent Obligation", fontWeight = FontWeight.ExtraBold, color = DeepNavyText) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = selectedPropId, onValueChange = { selectedPropId = it }, label = { Text("Property ID") }, singleLine = true)
          OutlinedTextField(value = selectedTenantId, onValueChange = { selectedTenantId = it }, label = { Text("Tenant User ID") }, singleLine = true)
          OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Title") }, singleLine = true)
          OutlinedTextField(value = amountInput, onValueChange = { amountInput = it.filter(Char::isDigit) }, label = { Text("Expected Amount (₦)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = periodInput == "yearly", onClick = { periodInput = "yearly" }, label = { Text("Yearly") })
            FilterChip(selected = periodInput == "monthly", onClick = { periodInput = "monthly" }, label = { Text("Monthly") })
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val amt = amountInput.toLongOrNull() ?: 0L
            if (selectedPropId.isNotBlank() && selectedTenantId.isNotBlank() && amt > 0L) {
              onCreateObligation(selectedPropId.trim(), selectedTenantId.trim(), titleInput.trim(), amt, null, periodInput)
              showCreateObligationDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) { Text("Create", color = Color.White, fontWeight = FontWeight.Bold) }
      },
      dismissButton = { TextButton(onClick = { showCreateObligationDialog = false }) { Text("Cancel") } }
    )
  }

  val targetPayId = allocatePaymentId
  if (targetPayId != null && rentCollectionState is AsyncResourceState.Success) {
    val obs = rentCollectionState.data.obligations
    AlertDialog(
      onDismissRequest = { allocatePaymentId = null },
      title = { Text("Allocate Payment", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Enter or pick the Obligation ID to allocate:", fontSize = 13.sp)
          OutlinedTextField(value = allocateObligationId, onValueChange = { allocateObligationId = it }, label = { Text("Obligation ID") }, singleLine = true)
          obs.take(4).forEach { ob ->
            OutlinedButton(onClick = { allocateObligationId = ob.id }, modifier = Modifier.fillMaxWidth()) {
              Text("${ob.title.ifBlank { ob.propertyTitle }} (${formatKoboNaira(ob.balanceKobo)} due)", fontSize = 12.sp)
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (allocateObligationId.isNotBlank()) {
              onAllocateRentPayment(targetPayId, allocateObligationId.trim())
              allocatePaymentId = null
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) { Text("Allocate", color = Color.White) }
      },
      dismissButton = { TextButton(onClick = { allocatePaymentId = null }) { Text("Cancel") } }
    )
  }

  val rejPayoutId = rejectPayoutTargetId
  if (rejPayoutId != null) {
    AlertDialog(
      onDismissRequest = { rejectPayoutTargetId = null },
      title = { Text("Reject Payout", fontWeight = FontWeight.Bold, color = ErrorRed) },
      text = {
        OutlinedTextField(
          value = rejectPayoutReason,
          onValueChange = { rejectPayoutReason = it },
          label = { Text("Reason for rejection") },
          modifier = Modifier.fillMaxWidth()
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onHandlePayoutAction(rejPayoutId, "reject", rejectPayoutReason)
            rejectPayoutTargetId = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
        ) { Text("Confirm Reject", color = Color.White) }
      },
      dismissButton = { TextButton(onClick = { rejectPayoutTargetId = null }) { Text("Cancel") } }
    )
  }
}

@Composable
fun AdminUsersDirectorySection(
  usersState: AsyncResourceState<List<AdminUserRecord>>,
  landlordsState: AsyncResourceState<List<AdminUserRecord>>,
  tenantsState: AsyncResourceState<List<AdminUserRecord>>,
  isActionLoading: Boolean,
  onRefresh: () -> Unit,
  onUpdateUserStatus: (userId: String, newStatus: String) -> Unit,
  onDeleteUser: (userId: String) -> Unit
) {
  var roleFilter by remember { mutableStateOf("all") }
  var searchQuery by remember { mutableStateOf("") }
  var deleteConfirmUser by remember { mutableStateOf<AdminUserRecord?>(null) }

  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    listOf("all" to "All Users", "landlord" to "Landlords", "tenant" to "Tenants").forEach { (key, label) ->
      FilterChip(
        selected = roleFilter == key,
        onClick = { roleFilter = key },
        label = { Text(label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SkyBluePrimary, selectedLabelColor = Color.White)
      )
    }
  }

  OutlinedTextField(
    value = searchQuery,
    onValueChange = { searchQuery = it },
    placeholder = { Text("Search name, email, or phone...") },
    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
    singleLine = true,
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth().testTag("admin_users_search_input")
  )

  val activeState = when (roleFilter) {
    "landlord" -> landlordsState
    "tenant" -> tenantsState
    else -> usersState
  }

  when (activeState) {
    is AsyncResourceState.Idle,
    is AsyncResourceState.Loading -> {
      Column(modifier = Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = SkyBluePrimary)
      }
    }
    is AsyncResourceState.Error -> {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(activeState.message, color = ErrorRed)
        Button(onClick = onRefresh) { Text("Retry") }
      }
    }
    is AsyncResourceState.Success -> {
      val filtered = remember(activeState.data, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeState.data else activeState.data.filter {
          it.fullName.lowercase().contains(q) ||
            it.phone.lowercase().contains(q) ||
            (it.email?.lowercase()?.contains(q) == true)
        }
      }
      if (filtered.isEmpty()) {
        Text("No matching accounts found.", color = NavyTextSecondary)
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          filtered.forEach { user ->
            val isSuspended = user.status.lowercase() == "suspended"
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(user.fullName, fontWeight = FontWeight.Bold, color = DeepNavyText)
                    Text("${user.role.uppercase()} • ${user.phone}", style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                    if (!user.email.isNullOrBlank()) {
                      Text(user.email, style = MaterialTheme.typography.labelSmall.copy(color = SkyBluePrimary))
                    }
                  }
                  AdminStatusPill(user.status.uppercase(), if (isSuspended) ErrorRed else SuccessGreen)
                }
                Text("Listings: ${user.propertyCount} (Approved ${user.approvedCount}) • Enquiries: ${user.enquiryCount}", style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                if (user.role.lowercase() != "admin") {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                      onClick = { onUpdateUserStatus(user.id, if (isSuspended) "active" else "suspended") },
                      enabled = !isActionLoading,
                      shape = RoundedCornerShape(10.dp)
                    ) {
                      Icon(if (isSuspended) Icons.Default.Check else Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(if (isSuspended) "Activate" else "Suspend", fontSize = 12.sp)
                    }
                    OutlinedButton(
                      onClick = { deleteConfirmUser = user },
                      enabled = !isActionLoading,
                      shape = RoundedCornerShape(10.dp)
                    ) {
                      Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Delete", fontSize = 12.sp, color = ErrorRed)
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

  val delUser = deleteConfirmUser
  if (delUser != null) {
    AlertDialog(
      onDismissRequest = { deleteConfirmUser = null },
      title = { Text("Delete Account?", fontWeight = FontWeight.Bold, color = ErrorRed) },
      text = { Text("Permanently remove ${delUser.fullName} (${delUser.role})? This cannot be undone.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteUser(delUser.id)
            deleteConfirmUser = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
        ) { Text("Delete", color = Color.White) }
      },
      dismissButton = { TextButton(onClick = { deleteConfirmUser = null }) { Text("Cancel") } }
    )
  }
}

@Composable
fun AdminEnquiriesSection(
  enquiriesState: AsyncResourceState<List<EnquiryItem>>,
  isActionLoading: Boolean,
  onUpdateEnquiryStatus: (enquiryId: String, status: EnquiryStatus) -> Unit
) {
  var statusFilter by remember { mutableStateOf<EnquiryStatus?>(null) }

  Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All") })
    EnquiryStatus.entries.forEach { st ->
      FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.name) })
    }
  }

  when (enquiriesState) {
    is AsyncResourceState.Idle,
    is AsyncResourceState.Loading -> CircularProgressIndicator(color = SkyBluePrimary)
    is AsyncResourceState.Error -> Text(enquiriesState.message, color = ErrorRed)
    is AsyncResourceState.Success -> {
      val list = remember(enquiriesState.data, statusFilter) {
        if (statusFilter == null) enquiriesState.data else enquiriesState.data.filter { it.status == statusFilter }
      }
      if (list.isEmpty()) {
        Text("No matching enquiries.", color = NavyTextSecondary)
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          list.forEach { enq ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(enq.propertyTitle, fontWeight = FontWeight.Bold, color = DeepNavyText, modifier = Modifier.weight(1f))
                  AdminStatusPill(enq.status.name, if (enq.status == EnquiryStatus.CLOSED) SuccessGreen else SkyBluePrimary)
                }
                Text("Tenant: ${enq.tenantName} • ${enq.tenantPhone}", style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText))
                if (enq.message.isNotBlank()) {
                  Text(enq.message, style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (enq.status != EnquiryStatus.CONTACTED) {
                    OutlinedButton(onClick = { onUpdateEnquiryStatus(enq.id, EnquiryStatus.CONTACTED) }, enabled = !isActionLoading) {
                      Text("Mark Contacted", fontSize = 11.sp)
                    }
                  }
                  if (enq.status != EnquiryStatus.CLOSED) {
                    OutlinedButton(onClick = { onUpdateEnquiryStatus(enq.id, EnquiryStatus.CLOSED) }, enabled = !isActionLoading) {
                      Text("Close Enquiry", fontSize = 11.sp)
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

@Composable
fun AdminLogsAndSupportSection(
  logsState: AsyncResourceState<List<AdminLogRecord>>,
  onOpenLegal: (String) -> Unit
) {
  val context = LocalContext.current
  Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground), border = BorderStroke(1.dp, SoftBlueBorder), modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Platform Support & Governance Settings", fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
      Text("Support Line: ${DwelloSupportConfig.SUPPORT_PHONE}  •  Paycom: ${DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER} (${DwelloSupportConfig.PAYCOM_ACCOUNT_NAME})", style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(DwelloSupportConfig.SUPPORT_TEL_URI))) } },
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) {
          Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Call Support", fontSize = 12.sp, color = Color.White)
        }
        OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DwelloSupportConfig.SUPPORT_WHATSAPP_URI))) } }) {
          Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("WhatsApp", fontSize = 12.sp)
        }
        OutlinedButton(onClick = { onOpenLegal("terms") }) {
          Text("Legal Center", fontSize = 12.sp)
        }
      }
    }
  }

  Text("Recent Admin Activity Logs", fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
  when (logsState) {
    is AsyncResourceState.Idle,
    is AsyncResourceState.Loading -> CircularProgressIndicator(color = SkyBluePrimary)
    is AsyncResourceState.Error -> Text(logsState.message, color = ErrorRed)
    is AsyncResourceState.Success -> {
      if (logsState.data.isEmpty()) {
        Text("No admin activity logs recorded yet.", color = NavyTextSecondary)
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          logsState.data.forEach { log ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(log.action, fontWeight = FontWeight.Bold, color = DeepNavyText, fontSize = 13.sp)
                  Text(log.createdAt, style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                }
                Text("By ${log.adminName}${log.propertyTitle?.let { " • $it" }.orEmpty()}", style = MaterialTheme.typography.bodySmall.copy(color = SkyBluePrimary))
                if (log.detailsText.isNotBlank()) {
                  Text(log.detailsText, style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminKpiTile(label: String, value: String, accentColor: Color, modifier: Modifier = Modifier) {
  Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, CardBorderSubtle), modifier = modifier) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary))
      Spacer(modifier = Modifier.height(4.dp))
      Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = accentColor))
    }
  }
}

@Composable
fun AdminStatusPill(text: String, color: Color) {
  Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = color),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
  }
}
