package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AuthenticatedUser
import com.example.data.DwelloStrings
import com.example.data.EnquiryItem
import com.example.data.EnquiryStatus
import com.example.data.PropertyApprovalStatus
import com.example.data.PropertyItem
import com.example.data.PropertyPhotoRecord
import com.example.data.RentalPeriod
import com.example.data.SelectedPhotoItem
import com.example.data.calculateLandlordStats
import com.example.ui.AsyncResourceState
import com.example.ui.components.DwelloHeader
import com.example.ui.components.DwelloRemotePropertyImage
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

enum class LandlordPropertyFilter {
  ALL,
  APPROVED,
  PENDING,
  REJECTED,
  UNAVAILABLE
}

@Composable
fun LandlordDashboardScreen(
  currentLanguage: AppLanguage,
  currentUser: AuthenticatedUser?,
  propertiesState: AsyncResourceState<List<PropertyItem>>,
  enquiriesState: AsyncResourceState<List<EnquiryItem>>,
  selectedPropertyDetailState: AsyncResourceState<PropertyItem>? = null,
  isActionLoading: Boolean,
  actionMessage: String?,
  actionError: String?,
  onLanguageToggle: () -> Unit,
  onRetryLoad: () -> Unit,
  onNavigateToPostHouse: () -> Unit,
  onOpenPropertyDetails: (PropertyItem) -> Unit = {},
  onClosePropertyDetails: () -> Unit = {},
  onUpdateListing: (
    propertyId: String,
    title: String,
    rentAmount: Long,
    neighbourhood: String,
    description: String,
    fullAddress: String?,
    landmark: String?,
    existingImages: List<PropertyPhotoRecord>,
    imageIdsToDelete: List<String>,
    newPhotosToUpload: List<SelectedPhotoItem>
  ) -> Unit,
  onUpdateListingExtended: (
    (
      propertyId: String,
      title: String,
      rentAmount: Long,
      neighbourhood: String,
      description: String,
      fullAddress: String?,
      landmark: String?,
      propertyTypeDisplay: String,
      bedrooms: Int,
      bathrooms: Int,
      rentalPeriod: RentalPeriod,
      existingImages: List<PropertyPhotoRecord>,
      imageIdsToDelete: List<String>,
      newPhotosToUpload: List<SelectedPhotoItem>
    ) -> Unit
  )? = null,
  onReorderPhotos: (propertyId: String, orderedImageIds: List<String>) -> Unit = { _, _ -> },
  onDeleteListing: (String) -> Unit = {},
  onToggleAvailability: (PropertyItem) -> Unit,
  onUpdateEnquiryStatus: (enquiryId: String, status: EnquiryStatus) -> Unit,
  onClearFeedback: () -> Unit,
  onBackToHome: () -> Unit,
  onNavigateToEarnings: () -> Unit = {},
  modifier: Modifier = Modifier,
  imageRefreshVersion: Long = 0L,
  landlordEditSuccessCount: Int = 0
) {
  var selectedFilter by remember { mutableStateOf(LandlordPropertyFilter.ALL) }
  var propertyToEdit by remember { mutableStateOf<PropertyItem?>(null) }
  var propertyToViewDetails by remember { mutableStateOf<PropertyItem?>(null) }
  var propertyToDelete by remember { mutableStateOf<PropertyItem?>(null) }
  var showEnquiriesDialog by remember { mutableStateOf(false) }
  var lastHandledEditSuccessCount by remember { mutableIntStateOf(landlordEditSuccessCount) }

  LaunchedEffect(landlordEditSuccessCount) {
    if (landlordEditSuccessCount != lastHandledEditSuccessCount) {
      lastHandledEditSuccessCount = landlordEditSuccessCount
      propertyToEdit = null
    }
  }

  val landlordProperties = (propertiesState as? AsyncResourceState.Success)?.data ?: emptyList()
  val landlordEnquiries = (enquiriesState as? AsyncResourceState.Success)?.data ?: emptyList()
  val landlordStats = remember(landlordProperties, landlordEnquiries) {
    calculateLandlordStats(landlordProperties, landlordEnquiries)
  }
  val filteredProperties = remember(landlordProperties, selectedFilter) {
    when (selectedFilter) {
      LandlordPropertyFilter.ALL -> landlordProperties
      LandlordPropertyFilter.APPROVED -> landlordProperties.filter { it.approvalStatus == PropertyApprovalStatus.APPROVED }
      LandlordPropertyFilter.PENDING -> landlordProperties.filter { it.approvalStatus == PropertyApprovalStatus.PENDING_APPROVAL }
      LandlordPropertyFilter.REJECTED -> landlordProperties.filter { it.approvalStatus == PropertyApprovalStatus.REJECTED }
      LandlordPropertyFilter.UNAVAILABLE -> landlordProperties.filter { it.approvalStatus == PropertyApprovalStatus.UNAVAILABLE }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MainBackgroundWhite)
  ) {
    DwelloHeader(currentLanguage = currentLanguage, onLanguageToggle = onLanguageToggle)

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("landlord_dashboard_scroll"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .weight(1f)
              .clickable(onClick = onBackToHome)
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = SkyBluePrimary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = DwelloStrings.landlordDashboardTitle(currentLanguage),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = DeepNavyText)
              )
              Text(
                text = "Welcome, ${currentUser?.fullName ?: "Landlord"} • Benin City",
                style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRetryLoad, modifier = Modifier.size(48.dp).testTag("landlord_refresh_button")) {
              Icon(Icons.Default.Refresh, contentDescription = "Refresh dashboard", tint = SkyBluePrimary)
            }
            Surface(color = SoftBlueAccent, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, SoftBlueBorder)) {
              Text(
                text = "LANDLORD",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = SkyBluePrimary, fontSize = 11.sp)
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
          border = BorderStroke(1.dp, SoftBlueBorder)
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Security, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = DwelloStrings.privatePhoneProtectedNotice(currentLanguage),
              style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText, lineHeight = 18.sp, fontSize = 12.sp)
            )
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }

      item {
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Portfolio Statistics" else "House Summary Stats",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DashboardStatCard(DwelloStrings.statTotalProperties(currentLanguage), landlordStats.totalProperties.toString(), SoftBlueAccent, SkyBluePrimary, Modifier.weight(1f), testTag = "stat_total_properties")
          DashboardStatCard(DwelloStrings.statApprovedProperties(currentLanguage), landlordStats.approvedCount.toString(), Color(0xFFE8F5E9), Color(0xFF2E7D32), Modifier.weight(1f), testTag = "stat_approved_properties")
          DashboardStatCard(DwelloStrings.statPendingApproval(currentLanguage), landlordStats.pendingCount.toString(), Color(0xFFFEF3C7), Color(0xFFB45309), Modifier.weight(1f), testTag = "stat_pending_properties")
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          DashboardStatCard(DwelloStrings.statRejectedProperties(currentLanguage), landlordStats.rejectedCount.toString(), Color(0xFFFEE2E2), Color(0xFFDC2626), Modifier.weight(1f), testTag = "stat_rejected_properties")
          DashboardStatCard(DwelloStrings.statNewEnquiries(currentLanguage), landlordStats.newEnquiriesCount.toString(), SoftBlueAccent, SkyBlueDark, Modifier.weight(1f), isClickable = true, onClick = { showEnquiriesDialog = true }, testTag = "stat_new_enquiries")
        }
        Spacer(modifier = Modifier.height(18.dp))
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onNavigateToPostHouse,
            modifier = Modifier.weight(1.4f).height(54.dp).testTag("add_new_property_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary, contentColor = Color.White)
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(DwelloStrings.addNewPropertyButton(currentLanguage), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
          }
          OutlinedButton(
            onClick = onNavigateToEarnings,
            modifier = Modifier.weight(1f).height(54.dp).testTag("dashboard_earnings_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, SkyBluePrimary)
          ) {
            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Earnings", color = SkyBluePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(DwelloStrings.myPropertiesHeading(currentLanguage), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
          Text("${filteredProperties.size} listed", style = MaterialTheme.typography.labelMedium.copy(color = NavyTextSecondary, fontWeight = FontWeight.SemiBold))
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
          items(LandlordPropertyFilter.entries.toTypedArray()) { filter ->
            val isSelected = selectedFilter == filter
            val label = when (filter) {
              LandlordPropertyFilter.ALL -> "${DwelloStrings.filterAll(currentLanguage)} (${landlordProperties.size})"
              LandlordPropertyFilter.APPROVED -> "Approved (${landlordStats.approvedCount})"
              LandlordPropertyFilter.PENDING -> "Pending (${landlordStats.pendingCount})"
              LandlordPropertyFilter.REJECTED -> "Rejected (${landlordStats.rejectedCount})"
              LandlordPropertyFilter.UNAVAILABLE -> "Unavailable (${landlordStats.unavailableCount})"
            }
            Surface(
              modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { selectedFilter = filter }.testTag("filter_chip_${filter.name}"),
              color = if (isSelected) SkyBluePrimary else Color.White,
              shape = RoundedCornerShape(20.dp),
              border = BorderStroke(1.dp, if (isSelected) SkyBluePrimary else SoftBlueBorder)
            ) {
              Text(
                text = label,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color = if (isSelected) Color.White else DeepNavyText
                )
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }

      when (propertiesState) {
        is AsyncResourceState.Idle,
        is AsyncResourceState.Loading -> {
          item {
            Card(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("landlord_properties_loading"),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
              border = BorderStroke(1.dp, SoftBlueBorder)
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = SkyBluePrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Loading your properties...", style = MaterialTheme.typography.bodyMedium.copy(color = DeepNavyText, fontWeight = FontWeight.SemiBold))
              }
            }
          }
        }

        is AsyncResourceState.Error -> {
          item {
            Card(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("landlord_properties_error"),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFECACA))
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(propertiesState.message, style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF991B1B), fontWeight = FontWeight.Medium))
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onRetryLoad, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary), modifier = Modifier.testTag("landlord_retry_button")) {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(DwelloStrings.retryLabel(currentLanguage))
                }
              }
            }
          }
        }

        is AsyncResourceState.Success -> {
          if (filteredProperties.isEmpty()) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VeryLightBlueBackground),
                border = BorderStroke(1.dp, SoftBlueBorder)
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(Icons.Default.Info, contentDescription = null, tint = NavyTextSecondary, modifier = Modifier.size(36.dp))
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = if (landlordProperties.isEmpty()) "You haven't posted any properties yet." else "No properties found in this category",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = DeepNavyText)
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  if (landlordProperties.isEmpty()) {
                    Button(onClick = onNavigateToPostHouse, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
                      Text(DwelloStrings.addNewPropertyButton(currentLanguage), fontWeight = FontWeight.Bold)
                    }
                  } else {
                    OutlinedButton(onClick = { selectedFilter = LandlordPropertyFilter.ALL }, border = BorderStroke(1.dp, SkyBluePrimary)) {
                      Text("Show All Properties", color = SkyBluePrimary)
                    }
                  }
                }
              }
            }
          } else {
            items(filteredProperties, key = { it.id }) { property ->
              LandlordPropertyCard(
                property = property,
                currentLanguage = currentLanguage,
                isActionLoading = isActionLoading,
                imageCacheVersion = "${property.updatedAt}#$imageRefreshVersion",
                onViewDetailsClick = {
                  onOpenPropertyDetails(property)
                  propertyToViewDetails = property
                },
                onEditClick = {
                  onClearFeedback()
                  propertyToEdit = property
                },
                onToggleAvailability = { onToggleAvailability(property) },
                onDeleteClick = { propertyToDelete = property },
                modifier = Modifier.padding(bottom = 16.dp)
              )
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          border = BorderStroke(1.dp, CardBorderSubtle)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Info, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (currentLanguage == AppLanguage.ENGLISH) "HOMEPADI Quality Standards" else "HOMEPADI Rule",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = DwelloStrings.noSelfApprovalNotice(currentLanguage),
              style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary, lineHeight = 18.sp)
            )
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  val effectiveDetailState: AsyncResourceState<PropertyItem>? =
    selectedPropertyDetailState ?: propertyToViewDetails?.let { AsyncResourceState.Success(it) }
  if (effectiveDetailState != null) {
    LandlordPropertyDetailsDialog(
      detailState = effectiveDetailState,
      currentLanguage = currentLanguage,
      imageRefreshVersion = imageRefreshVersion,
      onEditClick = { resolvedProp ->
        propertyToViewDetails = null
        onClosePropertyDetails()
        onClearFeedback()
        propertyToEdit = resolvedProp
      },
      onDismiss = {
        propertyToViewDetails = null
        onClosePropertyDetails()
      }
    )
  }

  val livePropertyToEdit = propertyToEdit?.let { editing -> landlordProperties.find { it.id == editing.id } ?: editing }
  livePropertyToEdit?.let { prop ->
    EditPropertyDialog(
      property = prop,
      currentLanguage = currentLanguage,
      isSaving = isActionLoading,
      saveError = actionError,
      imageCacheVersion = "${prop.updatedAt}#$imageRefreshVersion",
      onDismiss = {
        onClearFeedback()
        propertyToEdit = null
      },
      onSave = { updatedTitle, updatedPrice, updatedArea, updatedDesc, updatedAddress, updatedLandmark, existingImages, imageIdsToDelete, newPhotosToUpload ->
        onUpdateListing(
          prop.id, updatedTitle, updatedPrice, updatedArea, updatedDesc, updatedAddress, updatedLandmark,
          existingImages, imageIdsToDelete, newPhotosToUpload
        )
      },
      onSaveExtended = { updatedTitle, updatedPrice, updatedArea, updatedDesc, updatedAddress, updatedLandmark, propType, beds, baths, period, existingImages, imageIdsToDelete, newPhotosToUpload, reorderedIds ->
        if (reorderedIds != null) {
          onReorderPhotos(prop.id, reorderedIds)
        }
        if (onUpdateListingExtended != null) {
          onUpdateListingExtended.invoke(
            prop.id, updatedTitle, updatedPrice, updatedArea, updatedDesc, updatedAddress, updatedLandmark,
            propType, beds, baths, period, existingImages, imageIdsToDelete, newPhotosToUpload
          )
        } else {
          onUpdateListing(
            prop.id, updatedTitle, updatedPrice, updatedArea, updatedDesc, updatedAddress, updatedLandmark,
            existingImages, imageIdsToDelete, newPhotosToUpload
          )
        }
      }
    )
  }

  propertyToDelete?.let { prop ->
    AlertDialog(
      onDismissRequest = { if (!isActionLoading) propertyToDelete = null },
      title = { Text("Delete Property Listing?", fontWeight = FontWeight.Bold, color = DeepNavyText) },
      text = { Text("Are you sure you want to remove \"${prop.titleEn}\"? This cannot be undone.", color = DeepNavyText) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteListing(prop.id)
            propertyToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
          modifier = Modifier.testTag("confirm_delete_property_button")
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { propertyToDelete = null }) { Text("Cancel") }
      }
    )
  }

  if (showEnquiriesDialog) {
    LandlordEnquiriesDialog(
      currentLanguage = currentLanguage,
      enquiriesState = enquiriesState,
      isActionLoading = isActionLoading,
      onUpdateStatus = onUpdateEnquiryStatus,
      onDismiss = { showEnquiriesDialog = false }
    )
  }

  val feedbackMsg = actionError ?: actionMessage
  val showFeedbackDialog = !feedbackMsg.isNullOrBlank() && (actionError == null || propertyToEdit == null)
  if (showFeedbackDialog) {
    val isErr = actionError != null
    AlertDialog(
      onDismissRequest = onClearFeedback,
      icon = {
        Icon(
          imageVector = if (isErr) Icons.Default.Warning else Icons.Default.CheckCircle,
          contentDescription = null,
          tint = if (isErr) Color(0xFFDC2626) else SkyBluePrimary
        )
      },
      title = {
        Text(
          text = if (isErr) "Action Failed" else "Status Updated",
          fontWeight = FontWeight.Bold,
          color = DeepNavyText
        )
      },
      text = { Text(text = feedbackMsg, style = MaterialTheme.typography.bodyMedium.copy(color = DeepNavyText)) },
      confirmButton = {
        Button(onClick = onClearFeedback, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) { Text("OK") }
      }
    )
  }
}

@Composable
fun DashboardStatCard(
  title: String,
  count: String,
  colorBg: Color,
  colorContent: Color,
  modifier: Modifier = Modifier,
  isClickable: Boolean = false,
  onClick: () -> Unit = {},
  testTag: String = ""
) {
  Card(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .then(if (isClickable) Modifier.clickable(onClick = onClick) else Modifier)
      .testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = colorBg),
    border = BorderStroke(1.dp, colorContent.copy(alpha = 0.25f))
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.Start) {
      Text(count, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, color = colorContent, fontSize = 24.sp))
      Spacer(modifier = Modifier.height(2.dp))
      Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, color = DeepNavyText, fontSize = 11.sp, lineHeight = 14.sp), maxLines = 2)
    }
  }
}

@Composable
fun LandlordPropertyCard(
  property: PropertyItem,
  currentLanguage: AppLanguage,
  isActionLoading: Boolean,
  onViewDetailsClick: () -> Unit,
  onEditClick: () -> Unit,
  onToggleAvailability: () -> Unit,
  onDeleteClick: () -> Unit = {},
  modifier: Modifier = Modifier,
  imageCacheVersion: String = property.updatedAt
) {
  Card(
    modifier = modifier.fillMaxWidth().testTag("landlord_property_card_${property.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = CardSurfaceWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, CardBorderSubtle)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(modifier = Modifier.fillMaxWidth().height(140.dp)) {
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
          Image(painter = painterResource(id = property.imageResId), contentDescription = property.titleEn, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }

        val (badgeBg, badgeText, badgeIcon, statusLabel) = when (property.approvalStatus) {
          PropertyApprovalStatus.APPROVED -> Quadruple(Color(0xFFE8F5E9), Color(0xFF1B5E20), Icons.Default.CheckCircle, "APPROVED (LIVE)")
          PropertyApprovalStatus.PENDING_APPROVAL -> Quadruple(Color(0xFFFEF3C7), Color(0xFF92400E), Icons.Default.HourglassTop, "PENDING APPROVAL")
          PropertyApprovalStatus.REJECTED -> Quadruple(Color(0xFFFEE2E2), Color(0xFF991B1B), Icons.Default.Close, "REJECTED")
          PropertyApprovalStatus.UNAVAILABLE -> Quadruple(Color(0xFFF1F5F9), Color(0xFF475569), Icons.Default.VisibilityOff, "UNAVAILABLE")
        }

        Surface(
          modifier = Modifier.padding(10.dp).align(Alignment.TopEnd),
          color = badgeBg,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, badgeText.copy(alpha = 0.3f))
        ) {
          Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(badgeIcon, contentDescription = null, tint = badgeText, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(statusLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, color = badgeText, fontSize = 11.sp))
          }
        }

        Surface(modifier = Modifier.padding(10.dp).align(Alignment.TopStart), color = Color(0xCC263746), shape = RoundedCornerShape(6.dp)) {
          Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(property.area, style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp))
          }
        }

        if (property.photoUris.size > 1) {
          Surface(
            modifier = Modifier.padding(10.dp).align(Alignment.BottomStart).testTag("landlord_card_photo_count_${property.id}"),
            color = Color(0xCC000000),
            shape = RoundedCornerShape(8.dp)
          ) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("${property.photoUris.size} photos", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp))
            }
          }
        }
      }

      Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(property.titleEn, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText), modifier = Modifier.weight(1f))
          val periodShort = if (property.rentalPeriod == RentalPeriod.MONTHLY) "/ mo" else "/ yr"
          Text("${property.priceFormatted} $periodShort", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = SkyBluePrimary))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("${property.neighborhoodNote}, ${property.area}, Benin City", style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${DwelloStrings.submittedDatePrefix(currentLanguage)}: ${property.createdAtDisplay.ifBlank { "Submitted" }}",
          style = MaterialTheme.typography.labelSmall.copy(color = NavyTextSecondary, fontWeight = FontWeight.SemiBold),
          modifier = Modifier.testTag("landlord_property_submitted_date_${property.id}")
        )

        if (property.approvalStatus == PropertyApprovalStatus.REJECTED) {
          val reasonText = property.rejectionReason?.takeIf { it.isNotBlank() }
            ?: "This listing did not meet HOMEPADI verification requirements. Please edit and resubmit."
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            color = Color(0xFFFEF2F2),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFFECACA)),
            modifier = Modifier.fillMaxWidth().testTag("rejection_reason_box_${property.id}")
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(DwelloStrings.rejectionReasonTitle(currentLanguage), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF991B1B)))
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(reasonText, style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF7F1D1D), lineHeight = 18.sp, fontWeight = FontWeight.Medium))
              Spacer(modifier = Modifier.height(6.dp))
              Text(DwelloStrings.rejectionFixHelp(currentLanguage), style = MaterialTheme.typography.labelSmall.copy(color = SkyBluePrimary, fontWeight = FontWeight.SemiBold))
            }
          }
        }

        if (property.approvalStatus == PropertyApprovalStatus.PENDING_APPROVAL) {
          Spacer(modifier = Modifier.height(8.dp))
          Surface(color = Color(0xFFFFFBEB), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Under review by HOMEPADI moderation team in Benin City. Landlords cannot self-approve.", style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF92400E), fontSize = 11.sp))
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = SoftBlueBorder.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onViewDetailsClick,
            enabled = !isActionLoading,
            modifier = Modifier.weight(1f).height(48.dp).testTag("view_landlord_details_button_${property.id}"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, SoftBlueBorder),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = VeryLightBlueBackground, contentColor = DeepNavyText)
          ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = SkyBluePrimary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(DwelloStrings.viewPropertyDetailsBtn(currentLanguage), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText, fontSize = 12.sp))
          }

          val editLabel = when (property.approvalStatus) {
            PropertyApprovalStatus.PENDING_APPROVAL -> DwelloStrings.editPendingListingBtn(currentLanguage)
            PropertyApprovalStatus.REJECTED -> DwelloStrings.editAndResubmitBtn(currentLanguage)
            else -> DwelloStrings.editListingButton(currentLanguage)
          }
          OutlinedButton(
            onClick = onEditClick,
            enabled = !isActionLoading,
            modifier = Modifier.weight(1.2f).height(48.dp).testTag("edit_listing_button_${property.id}"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, SkyBluePrimary),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = SkyBluePrimary)
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = SkyBluePrimary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(editLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = SkyBluePrimary, fontSize = 12.sp))
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (property.approvalStatus == PropertyApprovalStatus.APPROVED || property.approvalStatus == PropertyApprovalStatus.UNAVAILABLE) {
            val isUnavailable = property.approvalStatus == PropertyApprovalStatus.UNAVAILABLE
            Button(
              onClick = onToggleAvailability,
              enabled = !isActionLoading,
              modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_availability_button_${property.id}"),
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9), contentColor = DeepNavyText)
            ) {
              Icon(if (isUnavailable) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = DeepNavyText)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isUnavailable) DwelloStrings.markAvailableButton(currentLanguage) else DwelloStrings.markUnavailableButton(currentLanguage),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp)
              )
            }
          }
          OutlinedButton(
            onClick = onDeleteClick,
            enabled = !isActionLoading,
            modifier = Modifier.height(48.dp).testTag("delete_listing_button_${property.id}"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFFCA5A5))
          ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete listing", tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Delete", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        }
      }
    }
  }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
