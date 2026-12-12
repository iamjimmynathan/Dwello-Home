package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AuthAccountRole
import com.example.data.AuthFormValidator
import com.example.data.AuthenticatedUser
import com.example.data.DwelloStrings
import com.example.data.DwelloSupportConfig
import com.example.data.EnquiryItem
import com.example.data.NigerianPhoneNormalizer
import com.example.data.PropertyApprovalStatus
import com.example.data.PropertyItem
import com.example.data.calculateLandlordStats
import com.example.ui.AsyncResourceState
import com.example.ui.components.DwelloHeader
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

@Composable
fun ProfileScreen(
  currentLanguage: AppLanguage,
  currentUser: AuthenticatedUser?,
  landlordPropertiesState: AsyncResourceState<List<PropertyItem>>,
  landlordEnquiriesState: AsyncResourceState<List<EnquiryItem>>,
  isLoggingOut: Boolean,
  isActionLoading: Boolean,
  profileUpdating: Boolean = false,
  profileUpdateMessage: String? = null,
  profileUpdateError: String? = null,
  onUpdateProfile: (String, String, String?) -> Unit = { _, _, _ -> },
  onClearProfileFeedback: () -> Unit = {},
  onLanguageSelected: (AppLanguage) -> Unit,
  onLanguageToggle: () -> Unit,
  onLogoutClick: () -> Unit,
  onNavigateToLogin: () -> Unit = {},
  onNavigateToRegister: () -> Unit = {},
  onNavigateToFavourites: () -> Unit = {},
  onNavigateToPayRent: () -> Unit = {},
  onNavigateToPaymentHistory: () -> Unit = {},
  onNavigateToRentPayments: () -> Unit = {},
  onNavigateToLandlordDashboard: () -> Unit,
  onNavigateToLandlordEarnings: () -> Unit = {},
  onNavigateToAdminPortal: () -> Unit = {},
  onOpenLegal: (String) -> Unit = {},
  onToggleAvailability: (PropertyItem) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  var isEditingProfile by remember(currentUser?.id) { mutableStateOf(false) }
  var editFullName by remember(currentUser?.fullName) { mutableStateOf(currentUser?.fullName.orEmpty()) }
  var editPhone by remember(currentUser?.phone) { mutableStateOf(currentUser?.phone.orEmpty()) }
  var editEmail by remember(currentUser?.email) { mutableStateOf(currentUser?.email.orEmpty()) }
  var localEditError by remember { mutableStateOf<String?>(null) }

  val landlordProperties = when (landlordPropertiesState) {
    is AsyncResourceState.Success -> landlordPropertiesState.data
    else -> emptyList()
  }
  val landlordEnquiries = when (landlordEnquiriesState) {
    is AsyncResourceState.Success -> landlordEnquiriesState.data
    else -> emptyList()
  }
  val landlordStats = remember(landlordProperties, landlordEnquiries) {
    calculateLandlordStats(landlordProperties, landlordEnquiries)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MainBackgroundWhite)
  ) {
    DwelloHeader(
      currentLanguage = currentLanguage,
      onLanguageToggle = onLanguageToggle
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("profile_scroll_view"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
    ) {
      if (currentUser == null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, CardBorderSubtle)
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(
                text = "Welcome to HOMEPADI",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Sign in or create an account to save favourites, book house inspections, submit rent payments, or list your Benin City property.",
                style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary, lineHeight = 19.sp)
              )
              Spacer(modifier = Modifier.height(14.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = onNavigateToLogin,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("guest_profile_login_button"),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                ) {
                  Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Sign In", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                  onClick = onNavigateToRegister,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("guest_profile_register_button"),
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.5.dp, SkyBluePrimary)
                ) {
                  Icon(Icons.Default.PersonAdd, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Register", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(18.dp))
        }
      } else {
        // 1. Authenticated User Overview & Inline Profile Editor
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, CardBorderSubtle),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                val avatarLetter = currentUser.fullName.trim().firstOrNull()?.uppercaseChar()?.toString()
                  ?: when (currentUser.role) {
                    AuthAccountRole.TENANT -> "T"
                    AuthAccountRole.LANDLORD -> "L"
                    AuthAccountRole.ADMIN -> "A"
                  }

                Box(
                  modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(SkyBluePrimary),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = avatarLetter,
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontWeight = FontWeight.ExtraBold,
                      color = Color.White
                    )
                  )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = currentUser.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      color = DeepNavyText
                    ),
                    modifier = Modifier.testTag("profile_user_name")
                  )
                  Text(
                    text = currentUser.phone,
                    style = MaterialTheme.typography.bodySmall.copy(
                      color = NavyTextSecondary,
                      fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.testTag("profile_user_phone")
                  )
                  if (!currentUser.email.isNullOrBlank()) {
                    Text(
                      text = currentUser.email,
                      style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Surface(color = SoftBlueAccent, shape = RoundedCornerShape(4.dp)) {
                    Text(
                      text = when (currentUser.role) {
                        AuthAccountRole.TENANT -> "TENANT ACCOUNT"
                        AuthAccountRole.LANDLORD -> "LANDLORD ACCOUNT"
                        AuthAccountRole.ADMIN -> "ADMIN ACCOUNT"
                      },
                      modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("profile_user_role_badge"),
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = SkyBluePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                      )
                    )
                  }
                }

                TextButton(
                  onClick = {
                    isEditingProfile = !isEditingProfile
                    localEditError = null
                    onClearProfileFeedback()
                  },
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("profile_edit_toggle_button")
                ) {
                  Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (isEditingProfile) "Cancel" else "Edit", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                }
              }

              if (!profileUpdateMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = profileUpdateMessage,
                  style = MaterialTheme.typography.bodySmall.copy(color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                )
              }
              val errDisplay = localEditError ?: profileUpdateError
              if (!errDisplay.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = errDisplay,
                  style = MaterialTheme.typography.bodySmall.copy(color = ErrorRed, fontWeight = FontWeight.SemiBold)
                )
              }

              if (isEditingProfile) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = SoftBlueBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                  value = editFullName,
                  onValueChange = { editFullName = it; localEditError = null },
                  label = { Text("Full Name") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("profile_edit_name_input"),
                  shape = RoundedCornerShape(10.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                  value = editPhone,
                  onValueChange = { editPhone = it; localEditError = null },
                  label = { Text("Nigerian Phone") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("profile_edit_phone_input"),
                  shape = RoundedCornerShape(10.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                  value = editEmail,
                  onValueChange = { editEmail = it; localEditError = null },
                  label = { Text("Email Address") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("profile_edit_email_input"),
                  shape = RoundedCornerShape(10.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                  onClick = {
                    val trimmedName = editFullName.trim()
                    val normalizedPhone = NigerianPhoneNormalizer.normalizeToE164(editPhone)
                    val trimmedEmail = editEmail.trim()
                    when {
                      trimmedName.length < 2 -> localEditError = "Full name must be at least 2 characters."
                      normalizedPhone == null -> localEditError = "Enter a valid Nigerian phone number."
                      trimmedEmail.isNotEmpty() && !AuthFormValidator.isValidEmail(trimmedEmail) ->
                        localEditError = "Enter a valid email address."
                      else -> {
                        onUpdateProfile(trimmedName, normalizedPhone, trimmedEmail.ifEmpty { null })
                        isEditingProfile = false
                      }
                    }
                  },
                  enabled = !profileUpdating,
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_button"),
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                ) {
                  if (profileUpdating) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                  } else {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                  }
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              OutlinedButton(
                onClick = onLogoutClick,
                enabled = !isLoggingOut,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("profile_open_auth_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, SkyBluePrimary)
              ) {
                if (isLoggingOut) {
                  CircularProgressIndicator(
                    color = SkyBluePrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                } else {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = SkyBluePrimary,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                  text = DwelloStrings.logoutToWelcomeBtn(currentLanguage),
                  style = MaterialTheme.typography.labelLarge.copy(
                    color = SkyBluePrimary,
                    fontWeight = FontWeight.Bold
                  )
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))
        }

        // Role-specific Quick Actions & Payments / Portals
        item {
          when (currentUser.role) {
            AuthAccountRole.TENANT -> {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
                border = BorderStroke(1.dp, SoftBlueBorder)
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Text(
                    text = "Tenant Services & Payments",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Button(
                    onClick = onNavigateToPayRent,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_pay_rent_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                  ) {
                    Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pay Rent & Upload Receipt", fontWeight = FontWeight.Bold)
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = onNavigateToPaymentHistory,
                      modifier = Modifier.weight(1f).height(48.dp).testTag("profile_payment_history_button"),
                      shape = RoundedCornerShape(10.dp),
                      border = BorderStroke(1.dp, SkyBluePrimary)
                    ) {
                      Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Receipts", color = SkyBluePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                      onClick = onNavigateToRentPayments,
                      modifier = Modifier.weight(1f).height(48.dp).testTag("profile_rent_va_button"),
                      shape = RoundedCornerShape(10.dp),
                      border = BorderStroke(1.dp, SkyBluePrimary)
                    ) {
                      Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Virtual Acct", color = SkyBluePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  OutlinedButton(
                    onClick = onNavigateToFavourites,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_favourites_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SoftBlueBorder)
                  ) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Saved Favourites", color = DeepNavyText, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }

            AuthAccountRole.LANDLORD -> {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
                border = BorderStroke(1.dp, SoftBlueBorder)
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Text(
                    text = if (currentLanguage == AppLanguage.ENGLISH) "Landlord Tools & Payouts" else "Landlord Office & Money",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Button(
                    onClick = onNavigateToLandlordEarnings,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_landlord_earnings_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                  ) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Rent, Payouts & Bank Account", fontWeight = FontWeight.Bold)
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  OutlinedButton(
                    onClick = onNavigateToLandlordDashboard,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(50.dp)
                      .testTag("open_landlord_dashboard_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, SkyBluePrimary)
                  ) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Manage My Properties", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }

            AuthAccountRole.ADMIN -> {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
                border = BorderStroke(1.5.dp, SkyBluePrimary)
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Text(
                    text = "HOMEPADI Administration",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Approve listings, review manual payment receipts, manage rent collection, payouts, and user accounts.",
                    style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  Button(
                    onClick = onNavigateToAdminPortal,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_open_admin_portal_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
                  ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Full Admin Portal", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))
        }

        // Landlord Portfolio Quick Summary
        if (currentUser.role == AuthAccountRole.LANDLORD) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
              border = BorderStroke(1.dp, SoftBlueBorder)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text = "Portfolio Summary",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "${landlordStats.totalProperties}", fontWeight = FontWeight.Bold, color = DeepNavyText, fontSize = 18.sp)
                    Text(text = "Total", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "${landlordStats.approvedCount}", fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20), fontSize = 18.sp)
                    Text(text = "Approved", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "${landlordStats.pendingCount}", fontWeight = FontWeight.Bold, color = Color(0xFFB45309), fontSize = 18.sp)
                    Text(text = "Pending", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "${landlordStats.rejectedCount}", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626), fontSize = 18.sp)
                    Text(text = "Rejected", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "${landlordStats.newEnquiriesCount}", fontWeight = FontWeight.Bold, color = SkyBluePrimary, fontSize = 18.sp)
                    Text(text = "Enquiries", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = DwelloStrings.myPropertiesHeading(currentLanguage),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
            )
            Spacer(modifier = Modifier.height(8.dp))
          }

          items(landlordProperties, key = { it.id }) { prop ->
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("profile_landlord_prop_${prop.id}"),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = Color.White),
              border = BorderStroke(1.dp, CardBorderSubtle)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = prop.titleEn,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText),
                    modifier = Modifier.weight(1f)
                  )
                  val (badgeColor, textColor, statusText) = when (prop.approvalStatus) {
                    PropertyApprovalStatus.PENDING_APPROVAL -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "Pending")
                    PropertyApprovalStatus.APPROVED -> Triple(Color(0xFFE8F5E9), Color(0xFF1B5E20), "Approved")
                    PropertyApprovalStatus.REJECTED -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "Rejected")
                    PropertyApprovalStatus.UNAVAILABLE -> Triple(Color(0xFFF1F5F9), Color(0xFF475569), "Unavailable")
                  }
                  Surface(color = badgeColor, shape = RoundedCornerShape(6.dp)) {
                    Text(
                      text = statusText,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = textColor)
                    )
                  }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${prop.area}, Benin City • ${prop.priceFormatted}",
                  style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = onNavigateToLandlordDashboard,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, SkyBluePrimary)
                  ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = SkyBluePrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Manage", fontSize = 12.sp, color = SkyBluePrimary, fontWeight = FontWeight.Bold)
                  }
                  if (prop.approvalStatus == PropertyApprovalStatus.APPROVED) {
                    Button(
                      onClick = { onToggleAvailability(prop) },
                      enabled = !isActionLoading,
                      modifier = Modifier.weight(1.2f).height(48.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9), contentColor = DeepNavyText),
                      shape = RoundedCornerShape(8.dp)
                    ) {
                      Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(14.dp), tint = DeepNavyText)
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Hide Listing", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 3. Language Switcher
      item {
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Choose Language" else "Select Language",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          border = BorderStroke(1.dp, CardBorderSubtle)
        ) {
          Column(modifier = Modifier.padding(8.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onLanguageSelected(AppLanguage.ENGLISH) }
                .background(if (currentLanguage == AppLanguage.ENGLISH) SoftBlueAccent else Color.White)
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("English (Standard English)", style = MaterialTheme.typography.bodyLarge.copy(color = DeepNavyText, fontWeight = FontWeight.SemiBold))
              if (currentLanguage == AppLanguage.ENGLISH) {
                Icon(Icons.Default.Check, contentDescription = "Selected", tint = SkyBluePrimary)
              }
            }
            HorizontalDivider(color = SoftBlueBorder.copy(alpha = 0.5f))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onLanguageSelected(AppLanguage.PIDGIN) }
                .background(if (currentLanguage == AppLanguage.PIDGIN) SoftBlueAccent else Color.White)
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Nigerian Pidgin", style = MaterialTheme.typography.bodyLarge.copy(color = DeepNavyText, fontWeight = FontWeight.SemiBold))
              if (currentLanguage == AppLanguage.PIDGIN) {
                Icon(Icons.Default.Check, contentDescription = "Selected", tint = SkyBluePrimary)
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(18.dp))
      }

      // 4. Legal & Company Policies
      item {
        Text(
          text = "Legal & Platform Policies",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          border = BorderStroke(1.dp, CardBorderSubtle)
        ) {
          Column(modifier = Modifier.padding(8.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenLegal("terms") }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("profile_legal_terms_button"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Gavel, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Text("Terms of Service", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(color = SoftBlueBorder.copy(alpha = 0.5f))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenLegal("privacy") }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("profile_legal_privacy_button"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Description, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Text("Privacy Policy", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
            }
            HorizontalDivider(color = SoftBlueBorder.copy(alpha = 0.5f))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenLegal("company") }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("profile_legal_company_button"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Description, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Text("Company & Operational Policy", color = DeepNavyText, fontWeight = FontWeight.SemiBold)
            }
          }
        }
        Spacer(modifier = Modifier.height(18.dp))
      }

      // 5. Helpline & Support Card (09155259017)
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
          border = BorderStroke(1.dp, SoftBlueBorder)
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = if (currentLanguage == AppLanguage.ENGLISH) "Contact HOMEPADI Support" else "Contact HOMEPADI Help Desk",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (currentLanguage == AppLanguage.ENGLISH)
                "Direct line for house inspections, rent payment verification, and tenancy support in Benin City."
              else
                "Call us if you need help with house inspection, payment, or landlord connection for Benin City.",
              style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(DwelloSupportConfig.SUPPORT_TEL_URI)))
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("profile_call_support_button"),
              colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary, contentColor = Color.White),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = Color.White)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${DwelloSupportConfig.SUPPORT_PHONE} (Benin Support)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "HOMEPADI • Benin City, Edo State",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, color = DeepNavyText)
          )
          Text(
            text = "Connecting Tenants & Landlords Across Benin City",
            style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary.copy(alpha = 0.8f), fontSize = 10.sp)
          )
        }
      }
    }
  }
}
