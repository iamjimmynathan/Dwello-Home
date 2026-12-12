package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.DwelloSupportConfig
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.VeryLightBlueBackground

private enum class LegalDocTab(val key: String, val label: String, val icon: ImageVector) {
  TERMS("terms", "Terms", Icons.Default.Gavel),
  PRIVACY("privacy", "Privacy", Icons.Default.PrivacyTip),
  COMPANY("company", "Company Policy", Icons.Default.Policy)
}

@Composable
fun LegalCenterScreen(
  currentLanguage: AppLanguage,
  initialDoc: String = "terms",
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current

  var selectedTab by remember(initialDoc) {
    mutableStateOf(
      when (initialDoc.trim().lowercase()) {
        "privacy" -> LegalDocTab.PRIVACY
        "company", "company-policy", "policy" -> LegalDocTab.COMPANY
        else -> LegalDocTab.TERMS
      }
    )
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
          modifier = Modifier.size(48.dp).testTag("legal_back_button")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepNavyText)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (currentLanguage == AppLanguage.ENGLISH) {
              "HOMEPADI Legal & Policies"
            } else {
              "HOMEPADI Rules & Privacy"
            },
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.ExtraBold,
              color = DeepNavyText
            )
          )
          Text(
            text = "Benin City, Edo State • Verified Platform Governance",
            style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary)
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      LegalDocTab.entries.forEach { tab ->
        val selected = selectedTab == tab
        FilterChip(
          selected = selected,
          onClick = { selectedTab = tab },
          leadingIcon = {
            Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(tab.label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SkyBluePrimary,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White
          ),
          modifier = Modifier.testTag("legal_tab_${tab.key}")
        )
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("legal_content_scroll"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      item {
        Column(modifier = Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          when (selectedTab) {
            LegalDocTab.TERMS -> TermsSections()
            LegalDocTab.PRIVACY -> PrivacySections()
            LegalDocTab.COMPANY -> CompanyPolicySections()
          }

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
            border = BorderStroke(1.dp, SoftBlueBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "HOMEPADI Legal & Support Desk",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Email, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Legal: ${DwelloSupportConfig.LEGAL_EMAIL}  •  Privacy: ${DwelloSupportConfig.PRIVACY_EMAIL}",
                  style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText, fontWeight = FontWeight.Medium)
                )
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse(DwelloSupportConfig.SUPPORT_TEL_URI))
                    runCatching { context.startActivity(intent) }
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("legal_call_support_btn")
                ) {
                  Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(DwelloSupportConfig.SUPPORT_PHONE, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                OutlinedButton(
                  onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DwelloSupportConfig.SUPPORT_WHATSAPP_URI))
                    runCatching { context.startActivity(intent) }
                  },
                  border = BorderStroke(1.dp, SoftBlueBorder),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("legal_whatsapp_btn")
                ) {
                  Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = SkyBluePrimary)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SkyBluePrimary)
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(20.dp))
        }
      }
    }
  }
}

@Composable
private fun TermsSections() {
  LegalCard(
    title = "1. Platform Role & Intermediary Relationship",
    body = "HOMEPADI operates as a verified digital rental marketplace connecting property seekers (Tenants) and property owners/managers (Landlords) primarily within Benin City, Edo State, Nigeria. HOMEPADI coordinates physical property inspections, listing moderation, and payment tracking through approved platform rails."
  )
  LegalCard(
    title = "2. Mandatory Inspection Before Payment",
    body = "Tenants are strongly advised to physically inspect any rental property in person with a HOMEPADI representative before making rent or deposit transfers. Never pay cash directly to unverified individuals outside HOMEPADI's verified Paycom transfer account (${DwelloSupportConfig.PAYCOM_BANK_NAME} • ${DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER} • ${DwelloSupportConfig.PAYCOM_ACCOUNT_NAME}) or your assigned virtual account."
  )
  LegalCard(
    title = "3. Landlord Responsibilities & Accuracy",
    body = "Landlords submitting listings confirm they have lawful authority to rent the property, that photos accurately reflect the current condition, and that quoted rent, caution deposits, and service charges are truthful. Misleading listings are subject to rejection or account suspension."
  )
  LegalCard(
    title = "4. Payments, Receipts & Payouts",
    body = "Manual Paycom transfers require uploading a clear receipt (JPG, PNG, or PDF up to 10 MB) with the transaction reference for admin verification. Automated virtual account payments settle against assigned rent obligations, minus applicable HOMEPADI platform commission, before landlord bank payout."
  )
}

@Composable
private fun PrivacySections() {
  LegalCard(
    title = "1. Information We Collect",
    body = "We collect account registration details (full name, Nigerian phone number, email address, and account role), property listing records and photos uploaded by landlords, inspection enquiries, and payment receipts/bank verification metadata."
  )
  LegalCard(
    title = "2. How Your Data Is Used",
    body = "Your information is used strictly to verify email accounts via OTP, coordinate property inspections, process and audit rent payments, verify landlord settlement accounts, and prevent fraudulent listings on HOMEPADI."
  )
  LegalCard(
    title = "3. Data Protection & NDPR Compliance",
    body = "Session credentials are stored encrypted on-device via Android Keystore, and all API traffic uses HTTPS TLS. We do not sell user personal data to third-party advertisers. For data access or deletion requests, email ${DwelloSupportConfig.PRIVACY_EMAIL}."
  )
}

@Composable
private fun CompanyPolicySections() {
  LegalCard(
    title = "1. Verification & Benin City Service Area",
    body = "HOMEPADI currently verifies residential flats, self-contained apartments, mini flats, duplexes, shortlets, and commercial spaces across Benin City neighbourhoods including GRA, Sapele Road, Airport Road, Ugbowo, Ekosodin, Aduwawa, Ikpoba Hill, Uselu, Ekenwan, New Benin, and Ogida."
  )
  LegalCard(
    title = "2. Admin Moderation & Anti-Fraud Policy",
    body = "Every new or edited landlord listing passes through HOMEPADI administrator review before going live. Duplicate, inflated, or unverified listings are rejected with written feedback. Suspected fraud results in immediate account suspension."
  )
  LegalCard(
    title = "3. Commission & Settlement Transparency",
    body = "Platform commission rates and optional fee caps are disclosed in rent payment instructions and landlord payout receipts. Both tenants and landlords can download official platform receipts for verified records."
  )
}

@Composable
private fun LegalCard(title: String, body: String) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    border = BorderStroke(1.dp, CardBorderSubtle),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
      )
      HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = SoftBlueAccent)
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary, lineHeight = 19.sp)
      )
    }
  }
}
