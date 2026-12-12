package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.AuthenticatedUser
import com.example.data.DwelloStrings
import com.example.data.DwelloSupportConfig
import com.example.data.PropertyApprovalStatus
import com.example.data.PropertyItem
import com.example.data.RentalPeriod
import com.example.data.SamplePropertyData
import com.example.ui.AsyncResourceState
import com.example.ui.components.DwelloHeader
import com.example.ui.components.DwelloRemotePropertyImage
import com.example.ui.components.ImportantPaymentNoticeCard
import com.example.ui.components.PropertyPhotoLightboxDialog
import com.example.ui.components.PropertySpecificationsCard
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.CardSurfaceWhite
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.VeryLightBlueBackground
import com.example.ui.theme.WarmAmberAccent

@Composable
fun HomeScreen(
  currentLanguage: AppLanguage,
  propertiesState: AsyncResourceState<List<PropertyItem>>,
  favouriteIds: Set<String>,
  favouriteActionIds: Set<String>,
  selectedPropertyDetailState: AsyncResourceState<PropertyItem>?,
  currentUser: AuthenticatedUser?,
  enquirySubmitting: Boolean,
  enquirySubmitError: String?,
  enquirySubmittedSuccess: Boolean,
  onLanguageToggle: () -> Unit,
  onNavigateToFindHouses: (searchQuery: String?) -> Unit,
  onRetryLoadProperties: () -> Unit,
  onToggleFavourite: (String) -> Unit,
  onOpenPropertyDetails: (PropertyItem) -> Unit,
  onClosePropertyDetails: () -> Unit,
  onSubmitEnquiry: (propertyId: String, message: String?, preferredInspectionDate: String?) -> Unit,
  onResetEnquiryState: () -> Unit,
  onRequireAuth: () -> Unit = {},
  onPayRentForProperty: (PropertyItem) -> Unit = {},
  modifier: Modifier = Modifier,
  imageRefreshVersion: Long = 0L
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var selectedArea by remember { mutableStateOf<String?>(null) }
  var showAreaPicker by remember { mutableStateOf(false) }
  var showHelpDialog by remember { mutableStateOf(false) }
  var enquiryProperty by remember { mutableStateOf<PropertyItem?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MainBackgroundWhite)
  ) {
    // 1. Header with Sky Blue branding
    DwelloHeader(
      currentLanguage = currentLanguage,
      onLanguageToggle = onLanguageToggle,
      selectedArea = selectedArea,
      onLocationClick = { showAreaPicker = true }
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("home_screen_scroll"),
      contentPadding = PaddingValues(bottom = 28.dp)
    ) {
      // 2. Welcome Banner & Subtitle in Deep Navy
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MainBackgroundWhite
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 18.dp)
          ) {
            Text(
              text = DwelloStrings.homeWelcome(currentLanguage),
              style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = DeepNavyText,
                lineHeight = 32.sp
              ),
              modifier = Modifier.testTag("welcome_heading_text")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
              text = DwelloStrings.homeSubtitle(currentLanguage),
              style = MaterialTheme.typography.bodyLarge.copy(
                color = NavyTextSecondary,
                fontWeight = FontWeight.Medium,
                lineHeight = 22.sp
              ),
              modifier = Modifier.testTag("welcome_subtitle_text")
            )
          }
        }
      }

      // 3. Search Box with placeholder "Search area or location"
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("search_area_input"),
            placeholder = {
              Text(
                text = DwelloStrings.searchPlaceholder(currentLanguage),
                style = MaterialTheme.typography.bodyLarge.copy(color = NavyTextSecondary.copy(alpha = 0.7f))
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = SkyBluePrimary,
                modifier = Modifier.size(24.dp)
              )
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear",
                    tint = NavyTextSecondary
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = VeryLightBlueBackground,
              unfocusedContainerColor = VeryLightBlueBackground,
              focusedBorderColor = SkyBluePrimary,
              unfocusedBorderColor = SoftBlueBorder,
              focusedTextColor = DeepNavyText,
              unfocusedTextColor = DeepNavyText
            )
          )

          // Area Chips (Popular in Benin City)
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = DwelloStrings.popularAreasTitle(currentLanguage),
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              color = DeepNavyText
            )
          )
          Spacer(modifier = Modifier.height(8.dp))

          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
          ) {
            items(SamplePropertyData.beninAreas) { area ->
              val isSelected = selectedArea == area.name
              Surface(
                modifier = Modifier
                  .clip(RoundedCornerShape(20.dp))
                  .clickable {
                    selectedArea = if (isSelected) null else area.name
                    if (selectedArea != null) {
                      onNavigateToFindHouses(selectedArea)
                    }
                  }
                  .testTag("area_chip_${area.name}"),
                color = if (isSelected) SkyBluePrimary else Color.White,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, if (isSelected) SkyBluePrimary else SoftBlueBorder)
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else SkyBluePrimary,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = area.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      color = if (isSelected) Color.White else DeepNavyText
                    )
                  )
                }
              }
            }
          }
        }
      }

      // 4. PROMINENT TENANT ACTION: FIND A HOUSE (Sky Blue)
      item {
        Spacer(modifier = Modifier.height(20.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Large Button: FIND A HOUSE - Sky Blue with white text
          Button(
            onClick = { onNavigateToFindHouses(searchQuery.ifEmpty { selectedArea }) },
            modifier = Modifier
              .fillMaxWidth()
              .height(64.dp)
              .testTag("find_a_house_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = SkyBluePrimary,
              contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Home,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(24.dp)
                )
              }

              Spacer(modifier = Modifier.width(14.dp))

              Column(horizontalAlignment = Alignment.Start) {
                Text(
                  text = DwelloStrings.findHouseButton(currentLanguage),
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    fontSize = 17.sp,
                    color = Color.White
                  )
                )
                Text(
                  text = DwelloStrings.findHouseSubtext(currentLanguage),
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White.copy(alpha = 0.9f)
                  )
                )
              }
            }
          }
        }
      }

        Spacer(modifier = Modifier.height(18.dp))
        ImportantPaymentNoticeCard(
          currentLanguage = currentLanguage,
          modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
      // 5. Featured Properties Section
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = DwelloStrings.featuredTitle(currentLanguage),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              color = DeepNavyText
            )
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onRetryLoadProperties,
              modifier = Modifier.testTag("home_refresh_properties_button")
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Refresh properties",
                tint = SkyBluePrimary
              )
            }
            TextButton(
              onClick = { onNavigateToFindHouses(null) },
              modifier = Modifier.testTag("see_all_houses_button")
            ) {
              Text(
                text = DwelloStrings.viewAll(currentLanguage),
                color = SkyBluePrimary,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
      }

      when (propertiesState) {
        is AsyncResourceState.Idle,
        is AsyncResourceState.Loading -> {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("home_properties_loading"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
              border = BorderStroke(1.dp, SoftBlueBorder)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                CircularProgressIndicator(
                  color = SkyBluePrimary,
                  modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = DwelloStrings.loadingPropertiesLabel(currentLanguage),
                  style = MaterialTheme.typography.bodyMedium.copy(
                    color = DeepNavyText,
                    fontWeight = FontWeight.Medium
                  )
                )
              }
            }
          }
        }

        is AsyncResourceState.Error -> {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("home_properties_error"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFECACA))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Icon(
                  imageVector = Icons.Default.Warning,
                  contentDescription = null,
                  tint = Color(0xFFDC2626),
                  modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = propertiesState.message,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color(0xFF991B1B),
                    fontWeight = FontWeight.Medium
                  )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                  onClick = onRetryLoadProperties,
                  colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("home_properties_retry_button")
                ) {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(DwelloStrings.retryLabel(currentLanguage), fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        is AsyncResourceState.Success -> {
          val displayedProperties = propertiesState.data
            .filter { it.approvalStatus == PropertyApprovalStatus.APPROVED && it.isAvailable }
            .take(3)
          if (displayedProperties.isEmpty()) {
            item {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
                border = BorderStroke(1.dp, SoftBlueBorder)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = null,
                    tint = SkyBluePrimary,
                    modifier = Modifier.size(34.dp)
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = if (currentLanguage == AppLanguage.ENGLISH)
                      "No approved properties are currently listed."
                    else
                      "Approved houses never show yet.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                      color = DeepNavyText,
                      fontWeight = FontWeight.SemiBold
                    )
                  )
                }
              }
            }
          } else {
            items(displayedProperties, key = { it.id }) { property ->
              PropertyCard(
                property = property,
                currentLanguage = currentLanguage,
                isFavourite = favouriteIds.contains(property.id),
                isFavouriteLoading = favouriteActionIds.contains(property.id),
                onToggleFavourite = {
                  if (currentUser == null) onRequireAuth() else onToggleFavourite(property.id)
                },
                onClick = { onOpenPropertyDetails(property) },
                onEnquiryClick = {
                  if (currentUser == null) {
                    onRequireAuth()
                  } else {
                    onResetEnquiryState()
                    enquiryProperty = property
                  }
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                imageCacheVersion = "${property.updatedAt}#$imageRefreshVersion"
              )
            }
          }
        }
      }

      // 6. Contact Section: "Need help? Contact Dwello Homes."
      item {
        Spacer(modifier = Modifier.height(20.dp))
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("help_contact_section_card"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          border = BorderStroke(1.dp, SoftBlueBorder)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(SkyBluePrimary),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                  contentDescription = "Help",
                  tint = Color.White,
                  modifier = Modifier.size(22.dp)
                )
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column {
                Text(
                  text = DwelloStrings.needHelpTitle(currentLanguage),
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = DeepNavyText
                  )
                )
                Text(
                  text = DwelloStrings.needHelpSubtext(currentLanguage),
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = NavyTextSecondary
                  )
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              // Direct Call to Dwello Homes
              Button(
                onClick = {
                  val intent = Intent(Intent.ACTION_DIAL, Uri.parse(DwelloSupportConfig.SUPPORT_TEL_URI))
                  context.startActivity(intent)
                },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("call_help_desk_button"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = SkyBluePrimary,
                  contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Call,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                  tint = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = DwelloStrings.callDirect(currentLanguage),
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
              }

              // WhatsApp Dwello Homes
              OutlinedButton(
                onClick = { showHelpDialog = true },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("whatsapp_dwello_button"),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = Color.White,
                  contentColor = SkyBluePrimary
                ),
                border = BorderStroke(1.5.dp, SkyBluePrimary),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Security,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                  tint = SkyBluePrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = DwelloStrings.chatWhatsapp(currentLanguage),
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = SkyBluePrimary
                  )
                )
              }
            }
          }
        }
      }
    }
  }

  // Benin City Area Picker Dialog
  if (showAreaPicker) {
    AlertDialog(
      onDismissRequest = { showAreaPicker = false },
      title = {
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Select Area in Benin City" else "Pick Area for Benin City",
          fontWeight = FontWeight.Bold,
          color = DeepNavyText
        )
      },
      text = {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
          items(SamplePropertyData.beninAreas) { area ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  selectedArea = area.name
                  showAreaPicker = false
                  onNavigateToFindHouses(area.name)
                }
                .padding(vertical = 10.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = SkyBluePrimary,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = area.name,
                  style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = DeepNavyText
                  )
                )
                Text(
                  text = if (currentLanguage == AppLanguage.ENGLISH) area.descriptionEn else area.descriptionPidgin,
                  style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                )
              }
            }
            HorizontalDivider(color = SoftBlueBorder.copy(alpha = 0.5f))
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAreaPicker = false }) {
          Text("Close", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
        }
      }
    )
  }

  // Help & Contact Info Dialog
  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = {
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Contact HOMEPADI" else "Reach HOMEPADI Support",
          fontWeight = FontWeight.Bold,
          color = DeepNavyText
        )
      },
      text = {
        Column {
          Text(
            text = if (currentLanguage == AppLanguage.ENGLISH)
              "HOMEPADI connects you with property owners and coordinates physical property inspections in Benin City. Contact our support team for enquiries."
            else
              "HOMEPADI dey connect you with house owner and arrange physical inspection for Benin City. Call our team anytime.",
            style = MaterialTheme.typography.bodyMedium.copy(color = DeepNavyText)
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "Phone: ${DwelloSupportConfig.SUPPORT_PHONE}\nBenin Hub: Ring Road Axis, Edo State",
            style = MaterialTheme.typography.bodySmall.copy(
              color = SkyBlueDark,
              fontWeight = FontWeight.SemiBold,
              lineHeight = 20.sp
            )
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showHelpDialog = false
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse(DwelloSupportConfig.SUPPORT_TEL_URI))
            context.startActivity(intent)
          },
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) {
          Text("Call Now")
        }
      },
      dismissButton = {
        TextButton(onClick = { showHelpDialog = false }) {
          Text("Cancel", color = NavyTextSecondary)
        }
      }
    )
  }

  // Send Enquiry Dialog
  enquiryProperty?.let { prop ->
    EnquirySubmissionDialog(
      property = prop,
      currentLanguage = currentLanguage,
      currentUser = currentUser,
      isSubmitting = enquirySubmitting,
      submitError = enquirySubmitError,
      isSubmitted = enquirySubmittedSuccess,
      onDismiss = {
        onResetEnquiryState()
        enquiryProperty = null
      },
      onSubmit = { preferredDate, message ->
        onSubmitEnquiry(prop.id, message, preferredDate)
      }
    )
  }

  // Property Details Dialog (live fetched via GET /api/properties/{id})
  selectedPropertyDetailState?.let { detailState ->
    PropertyDetailDialog(
      detailState = detailState,
      currentLanguage = currentLanguage,
      onDismiss = onClosePropertyDetails,
      onEnquire = { prop ->
        onClosePropertyDetails()
        if (currentUser == null) {
          onRequireAuth()
        } else {
          onResetEnquiryState()
          enquiryProperty = prop
        }
      },
      onPayRent = { prop ->
        onClosePropertyDetails()
        if (currentUser == null) {
          onRequireAuth()
        } else {
          onPayRentForProperty(prop)
        }
      },
      imageRefreshVersion = imageRefreshVersion
    )
  }
}

@Composable
fun PropertyCard(
  property: PropertyItem,
  currentLanguage: AppLanguage,
  isFavourite: Boolean,
  isFavouriteLoading: Boolean,
  onToggleFavourite: () -> Unit,
  onClick: () -> Unit,
  onEnquiryClick: () -> Unit,
  modifier: Modifier = Modifier,
  imageCacheVersion: String = property.updatedAt
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("property_card_${property.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = CardSurfaceWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, CardBorderSubtle)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Property Photograph Header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
      ) {
        if (property.photoUris.isNotEmpty()) {
          DwelloRemotePropertyImage(
            imageUrl = property.photoUris.first(),
            cacheVersion = imageCacheVersion,
            placeholderResId = property.imageResId,
            contentDescription = property.titleEn,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        } else {
          Image(
            painter = painterResource(id = property.imageResId),
            contentDescription = property.titleEn,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        }

        // Verified Listing Pill
        Surface(
          modifier = Modifier
            .padding(10.dp)
            .align(Alignment.TopStart),
          color = Color(0xCC263746),
          shape = RoundedCornerShape(6.dp)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Verified,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = DwelloStrings.verifiedListingLabel(currentLanguage),
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = Color.White,
                fontWeight = FontWeight.Medium
              )
            )
          }
        }

        // Category Tag
        Surface(
          modifier = Modifier
            .padding(10.dp)
            .align(Alignment.TopEnd),
          color = SkyBluePrimary,
          shape = RoundedCornerShape(6.dp)
        ) {
          Text(
            text = if (currentLanguage == AppLanguage.ENGLISH) property.categoryEn else property.categoryPidgin,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 11.sp,
              color = Color.White,
              fontWeight = FontWeight.Bold
            )
          )
        }

        // Favourite toggle button
        Surface(
          modifier = Modifier
            .padding(8.dp)
            .align(Alignment.BottomEnd),
          color = Color.White.copy(alpha = 0.92f),
          shape = CircleShape,
          shadowElevation = 2.dp
        ) {
          IconButton(
            onClick = onToggleFavourite,
            enabled = !isFavouriteLoading,
            modifier = Modifier
              .size(40.dp)
              .testTag("home_favourite_btn_${property.id}")
          ) {
            if (isFavouriteLoading) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SkyBluePrimary)
            } else {
              Icon(
                imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavourite) "Remove from saved" else "Save property",
                tint = if (isFavourite) Color(0xFFE11D48) else DeepNavyText,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }

      // Card Body
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Location Badge in soft blue
          Surface(
            color = SoftBlueAccent,
            shape = RoundedCornerShape(8.dp)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = SkyBluePrimary,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = property.area,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = DeepNavyText
                )
              )
            }
          }

          // Price in Sky Blue
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = property.priceFormatted,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = SkyBluePrimary
              )
            )
            Text(
              text = if (property.rentalPeriod == RentalPeriod.MONTHLY)
                DwelloStrings.perMonth(currentLanguage)
              else
                DwelloStrings.perYear(currentLanguage),
              style = MaterialTheme.typography.labelSmall.copy(
                color = NavyTextSecondary
              )
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Title in Deep Navy
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) property.titleEn else property.titlePidgin,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            color = DeepNavyText,
            fontSize = 16.sp
          )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) property.descriptionEn else property.descriptionPidgin,
          style = MaterialTheme.typography.bodySmall.copy(
            color = NavyTextSecondary,
            lineHeight = 18.sp
          ),
          maxLines = 2
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Amenities row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (property.hasBorehole) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.WaterDrop,
                contentDescription = "Running Water",
                tint = SkyBluePrimary,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Water", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
            }
          }
          if (property.hasPrepaidMeter) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.ElectricBolt,
                contentDescription = "Prepaid Meter",
                tint = WarmAmberAccent,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Prepaid Meter", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
            }
          }
          if (property.isGated) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "Gated",
                tint = SkyBlueDark,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Gated", style = MaterialTheme.typography.labelSmall, color = NavyTextSecondary)
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = SoftBlueBorder.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(10.dp))

        // Property owner notice & Intermediary Send Enquiry action
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = property.landlordName,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = DeepNavyText
              )
            )
            Text(
              text = "Via HOMEPADI",
              style = MaterialTheme.typography.labelSmall.copy(color = SkyBluePrimary, fontWeight = FontWeight.SemiBold)
            )
          }

          Button(
            onClick = onEnquiryClick,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = SkyBluePrimary,
              contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            modifier = Modifier.testTag("send_enquiry_btn_${property.id}")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = null,
              modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = DwelloStrings.sendEnquiry(currentLanguage),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
        }
      }
    }
  }
}

@Composable
fun EnquirySubmissionDialog(
  property: PropertyItem,
  currentLanguage: AppLanguage,
  currentUser: AuthenticatedUser?,
  isSubmitting: Boolean,
  submitError: String?,
  isSubmitted: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (preferredDate: String, message: String) -> Unit
) {
  var inspectionDate by remember { mutableStateOf("This Weekend") }
  var additionalMessage by remember { mutableStateOf("") }

  if (!isSubmitted) {
    AlertDialog(
      onDismissRequest = { if (!isSubmitting) onDismiss() },
      title = {
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Send Enquiry via HOMEPADI" else "Send Enquiry to HOMEPADI",
          fontWeight = FontWeight.Bold,
          color = DeepNavyText,
          fontSize = 18.sp
        )
      },
      text = {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Property: ${property.titleEn} (${property.area})",
            style = MaterialTheme.typography.bodyMedium.copy(
              fontWeight = FontWeight.Bold,
              color = SkyBluePrimary
            )
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (currentLanguage == AppLanguage.ENGLISH)
              "HOMEPADI will coordinate your inspection directly with the landlord."
            else
              "HOMEPADI go connect you with the landlord and arrange your inspection date.",
            style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
          )

          if (currentUser != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              color = VeryLightBlueBackground,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, SoftBlueBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = "Account: ${currentUser.fullName}",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = DeepNavyText
                  )
                )
                Text(
                  text = "Phone: ${currentUser.phone}",
                  style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          OutlinedTextField(
            value = inspectionDate,
            onValueChange = { inspectionDate = it },
            label = { Text("Preferred Inspection Time") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isSubmitting,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = VeryLightBlueBackground,
              unfocusedContainerColor = VeryLightBlueBackground,
              focusedBorderColor = SkyBluePrimary,
              unfocusedBorderColor = SoftBlueBorder
            )
          )

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = additionalMessage,
            onValueChange = { additionalMessage = it },
            label = { Text("Message (Optional)") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            enabled = !isSubmitting,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = VeryLightBlueBackground,
              unfocusedContainerColor = VeryLightBlueBackground,
              focusedBorderColor = SkyBluePrimary,
              unfocusedBorderColor = SoftBlueBorder
            )
          )

          if (!submitError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = submitError,
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.testTag("home_enquiry_error")
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { onSubmit(inspectionDate.trim(), additionalMessage.trim()) },
          enabled = !isSubmitting,
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp)
            )
          } else {
            Text("Submit Enquiry")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss, enabled = !isSubmitting) {
          Text("Cancel", color = NavyTextSecondary)
        }
      }
    )
  } else {
    AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SkyBluePrimary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Enquiry Submitted!",
            fontWeight = FontWeight.Bold,
            color = DeepNavyText
          )
        }
      },
      text = {
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH)
            "Your enquiry for ${property.titleEn} in ${property.area} has been sent to HOMEPADI. Track its status anytime in the Enquiries tab."
          else
            "HOMEPADI don receive your enquiry for ${property.titleEn}. You fit check update for Enquiries tab.",
          style = MaterialTheme.typography.bodyMedium.copy(color = DeepNavyText)
        )
      },
      confirmButton = {
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
        ) {
          Text("Done")
        }
      }
    )
  }
}

@Composable
fun PropertyDetailDialog(
  detailState: AsyncResourceState<PropertyItem>,
  currentLanguage: AppLanguage,
  onDismiss: () -> Unit,
  onEnquire: (PropertyItem) -> Unit,
  onPayRent: (PropertyItem) -> Unit = {},
  imageRefreshVersion: Long = 0L
) {
  when (detailState) {
    is AsyncResourceState.Idle,
    is AsyncResourceState.Loading -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Loading Property", fontWeight = FontWeight.Bold, color = DeepNavyText) },
        text = {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            CircularProgressIndicator(color = SkyBluePrimary, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("Fetching full property details...", color = NavyTextSecondary)
          }
        },
        confirmButton = {
          TextButton(onClick = onDismiss) { Text("Close", color = SkyBluePrimary) }
        }
      )
    }

    is AsyncResourceState.Error -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unable to Load Property", fontWeight = FontWeight.Bold, color = DeepNavyText) },
        text = { Text(detailState.message, color = Color(0xFF991B1B)) },
        confirmButton = {
          TextButton(onClick = onDismiss) { Text("Close", color = SkyBluePrimary) }
        }
      )
    }

    is AsyncResourceState.Success -> {
      val property = detailState.data
      var selectedPhotoIndex by remember(property.id, property.photoUris.size) { mutableIntStateOf(0) }
      var showLightbox by remember { mutableStateOf(false) }
      val remoteUrls = property.photoUris
      val safeIndex = if (remoteUrls.isNotEmpty()) selectedPhotoIndex.coerceIn(remoteUrls.indices) else 0
      val imageCacheVersion = "${property.updatedAt}#$imageRefreshVersion"

      AlertDialog(
        onDismissRequest = onDismiss,
        title = {
          Text(
            text = if (currentLanguage == AppLanguage.ENGLISH) property.titleEn else property.titlePidgin,
            fontWeight = FontWeight.Bold,
            color = DeepNavyText,
            fontSize = 18.sp
          )
        },
        text = {
          LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(175.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .clickable(enabled = remoteUrls.isNotEmpty()) { showLightbox = true }
              ) {
                if (remoteUrls.isNotEmpty()) {
                  DwelloRemotePropertyImage(
                    imageUrl = remoteUrls[safeIndex],
                    cacheVersion = imageCacheVersion,
                    placeholderResId = property.imageResId,
                    contentDescription = property.titleEn,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                  Surface(
                    modifier = Modifier
                      .padding(8.dp)
                      .align(Alignment.BottomEnd),
                    color = Color(0xCC000000),
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Text(
                      text = "${safeIndex + 1} / ${remoteUrls.size} Photos",
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                      )
                    )
                  }
                } else {
                  Image(
                    painter = painterResource(id = property.imageResId),
                    contentDescription = property.titleEn,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                }
              }

              if (remoteUrls.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  itemsIndexed(remoteUrls) { index, url ->
                    val isSelected = safeIndex == index
                    Card(
                      modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedPhotoIndex = index }
                        .border(
                          BorderStroke(2.dp, if (isSelected) SkyBluePrimary else SoftBlueBorder),
                          RoundedCornerShape(8.dp)
                        ),
                      shape = RoundedCornerShape(8.dp)
                    ) {
                      DwelloRemotePropertyImage(
                        imageUrl = url,
                        cacheVersion = imageCacheVersion,
                        placeholderResId = property.imageResId,
                        contentDescription = "Photo ${index + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                      )
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Surface(
                color = SoftBlueAccent,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = SkyBluePrimary,
                    modifier = Modifier.size(14.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "${DwelloStrings.verifiedListingLabel(currentLanguage)} - HOMEPADI Benin City",
                    style = MaterialTheme.typography.labelSmall.copy(color = DeepNavyText, fontSize = 11.sp)
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              val periodText = if (property.rentalPeriod == RentalPeriod.MONTHLY) {
                DwelloStrings.perMonth(currentLanguage)
              } else {
                DwelloStrings.perYear(currentLanguage)
              }
              Text(
                text = "${property.priceFormatted} $periodText",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = SkyBluePrimary,
                  fontWeight = FontWeight.ExtraBold
                )
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${property.neighborhoodNote}, ${property.area}, Benin City",
                style = MaterialTheme.typography.bodyMedium.copy(
                  color = NavyTextSecondary,
                  fontWeight = FontWeight.Medium
                )
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = if (currentLanguage == AppLanguage.ENGLISH) property.descriptionEn else property.descriptionPidgin,
                style = MaterialTheme.typography.bodyMedium.copy(
                  color = DeepNavyText,
                  lineHeight = 20.sp
                )
              )
              Spacer(modifier = Modifier.height(12.dp))
              PropertySpecificationsCard(property = property, currentLanguage = currentLanguage)
              Spacer(modifier = Modifier.height(12.dp))
              Surface(
                color = VeryLightBlueBackground,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, SoftBlueBorder)
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = "Property Owner: ${property.landlordName}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = FontWeight.Bold,
                      color = DeepNavyText
                    )
                  )
                  Text(
                    text = "Intermediary: HOMEPADI coordinates all physical inspections and communications directly.",
                    style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
                  )
                }
              }
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedButton(
                onClick = { onPayRent(property) },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.5.dp, SkyBluePrimary)
              ) {
                Icon(Icons.Default.Payment, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pay Rent / Upload Receipt", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = { onEnquire(property) },
            colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(DwelloStrings.sendEnquiry(currentLanguage))
          }
        },
        dismissButton = {
          TextButton(onClick = onDismiss) {
            Text("Close", color = NavyTextSecondary)
          }
        }
      )

      if (showLightbox) {
        PropertyPhotoLightboxDialog(
          imageUrls = remoteUrls,
          initialIndex = safeIndex,
          placeholderResId = property.imageResId,
          cacheVersion = imageCacheVersion,
          onDismiss = { showLightbox = false }
        )
      }
    }
  }
}
