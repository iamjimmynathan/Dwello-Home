package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.BeninCityServiceAreaValidator
import com.example.data.DwelloStrings
import com.example.data.EnquiryItem
import com.example.data.EnquiryStatus
import com.example.data.PropertyApprovalStatus
import com.example.data.PropertyItem
import com.example.data.PropertyPhotoRecord
import com.example.data.PropertyPhotoValidator
import com.example.data.PropertySpecificationsCodec
import com.example.data.RentalPeriod
import com.example.data.SamplePropertyData
import com.example.data.SelectedPhotoItem
import com.example.ui.AsyncResourceState
import com.example.ui.components.DwelloRemotePropertyImage
import com.example.ui.components.PropertyPhotoLightboxDialog
import com.example.ui.components.PropertySpecificationsCard
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.VeryLightBlueBackground

@Composable
fun LandlordPropertyDetailsDialog(
  detailState: AsyncResourceState<PropertyItem>,
  currentLanguage: AppLanguage,
  onEditClick: (PropertyItem) -> Unit,
  onDismiss: () -> Unit,
  imageRefreshVersion: Long = 0L
) {
  var showLightbox by remember { mutableStateOf(false) }

  when (detailState) {
    is AsyncResourceState.Idle,
    is AsyncResourceState.Loading -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("landlord_property_details_dialog"),
        title = {
          Text(
            text = if (currentLanguage == AppLanguage.ENGLISH) "Loading Property" else "Dey Load House",
            fontWeight = FontWeight.ExtraBold,
            color = DeepNavyText,
            fontSize = 18.sp
          )
        },
        text = {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            CircularProgressIndicator(color = SkyBluePrimary, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("Loading property photos & details...", color = NavyTextSecondary)
          }
        },
        confirmButton = {
          TextButton(onClick = onDismiss) {
            Text("Close", color = SkyBluePrimary)
          }
        }
      )
    }

    is AsyncResourceState.Error -> {
      AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("landlord_property_details_dialog"),
        title = {
          Text(
            text = "Unable to Load Property",
            fontWeight = FontWeight.ExtraBold,
            color = DeepNavyText,
            fontSize = 18.sp
          )
        },
        text = { Text(detailState.message, color = Color(0xFF991B1B)) },
        confirmButton = {
          TextButton(onClick = onDismiss) {
            Text("Close", color = SkyBluePrimary)
          }
        }
      )
    }

    is AsyncResourceState.Success -> {
      val property = detailState.data
      var selectedPhotoIndex by remember(property.id, property.photoUris.size) { mutableIntStateOf(0) }
      val remoteUrls = property.photoUris
      val safeIndex = if (remoteUrls.isNotEmpty()) selectedPhotoIndex.coerceIn(remoteUrls.indices) else 0
      val imageCacheVersion = "${property.updatedAt}#$imageRefreshVersion"

      AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("landlord_property_details_dialog"),
        title = {
          Text(
            text = property.titleEn,
            fontWeight = FontWeight.ExtraBold,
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
                  .clip(RoundedCornerShape(12.dp))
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
                      .align(Alignment.BottomEnd)
                      .testTag("landlord_details_photo_counter"),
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
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("landlord_details_thumbnails_row")
                ) {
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
                        )
                        .testTag("landlord_details_thumbnail_$index"),
                      shape = RoundedCornerShape(8.dp)
                    ) {
                      DwelloRemotePropertyImage(
                        imageUrl = url,
                        cacheVersion = imageCacheVersion,
                        placeholderResId = property.imageResId,
                        contentDescription = "Property Photo ${index + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                      )
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              val periodText = if (property.rentalPeriod == RentalPeriod.MONTHLY) "/ month" else "/ year"
              Text(
                text = "${property.priceFormatted} $periodText",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.ExtraBold,
                  color = SkyBluePrimary
                )
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${property.categoryEn} • ${property.bedrooms} Bed • ${property.bathrooms} Bath",
                style = MaterialTheme.typography.bodySmall.copy(
                  fontWeight = FontWeight.SemiBold,
                  color = DeepNavyText
                )
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${property.area}, Benin City • ${property.fullAddress.ifBlank { property.neighborhoodNote }}",
                style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${DwelloStrings.submittedDatePrefix(currentLanguage)}: ${property.createdAtDisplay.ifBlank { "Submitted" }}",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = NavyTextSecondary,
                  fontWeight = FontWeight.Bold
                )
              )

              if (property.approvalStatus == PropertyApprovalStatus.REJECTED) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                  color = Color(0xFFFEF2F2),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, Color(0xFFFECACA)),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                      text = DwelloStrings.rejectionReasonTitle(currentLanguage),
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF991B1B)
                      )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = property.rejectionReason?.takeIf { it.isNotBlank() }
                        ?: "Listing rejected by HOMEPADI moderation team.",
                      style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF7F1D1D))
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = property.descriptionEn,
                style = MaterialTheme.typography.bodySmall.copy(
                  color = DeepNavyText,
                  lineHeight = 18.sp
                )
              )
              Spacer(modifier = Modifier.height(10.dp))
              PropertySpecificationsCard(property = property, currentLanguage = currentLanguage)
            }
          }
        },
        confirmButton = {
          Button(
            onClick = { onEditClick(property) },
            colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)
          ) {
            Text(DwelloStrings.editListingButton(currentLanguage))
          }
        },
        dismissButton = {
          TextButton(onClick = onDismiss) {
            Text("Close", color = NavyTextSecondary)
          }
        }
      )

      if (showLightbox && remoteUrls.isNotEmpty()) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditPropertyDialog(
  property: PropertyItem,
  currentLanguage: AppLanguage,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    price: Long,
    area: String,
    description: String,
    fullAddress: String?,
    landmark: String?,
    existingImages: List<PropertyPhotoRecord>,
    imageIdsToDelete: List<String>,
    newPhotosToUpload: List<SelectedPhotoItem>
  ) -> Unit,
  onSaveExtended: (
    (
      title: String,
      price: Long,
      area: String,
      description: String,
      fullAddress: String?,
      landmark: String?,
      propertyTypeDisplay: String,
      bedrooms: Int,
      bathrooms: Int,
      rentalPeriod: RentalPeriod,
      existingImages: List<PropertyPhotoRecord>,
      imageIdsToDelete: List<String>,
      newPhotosToUpload: List<SelectedPhotoItem>,
      reorderedImageIds: List<String>?
    ) -> Unit
  )? = null,
  saveError: String? = null,
  imageCacheVersion: String = property.updatedAt
) {
  val context = LocalContext.current
  val parsed = remember(property.id, property.rawDescription) {
    PropertySpecificationsCodec.parse(property.rawDescription)
  }

  var title by remember(property.id) { mutableStateOf(property.titleEn) }
  var priceString by remember(property.id) { mutableStateOf(property.priceNaira.toString()) }
  var area by remember(property.id) { mutableStateOf(property.area) }
  var description by remember(property.id) { mutableStateOf(parsed.cleanDescription.ifBlank { property.descriptionEn }) }
  var fullAddress by remember(property.id) { mutableStateOf(property.fullAddress) }
  var landmark by remember(property.id) { mutableStateOf(property.landmark) }
  var propertyType by remember(property.id) { mutableStateOf(property.categoryEn.ifBlank { SamplePropertyData.propertyTypesList.first() }) }
  var rentalCategory by remember(property.id) { mutableStateOf(parsed.rentalCategory.ifBlank { property.rentalCategory }) }
  var rentalPeriod by remember(property.id) { mutableStateOf(property.rentalPeriod) }
  var bedroomsText by remember(property.id) { mutableStateOf(property.bedrooms.coerceAtLeast(1).toString()) }
  var bathroomsText by remember(property.id) { mutableStateOf(property.bathrooms.coerceAtLeast(1).toString()) }
  var cautionDepositText by remember(property.id) { mutableStateOf((parsed.cautionDeposit ?: property.cautionDeposit)?.toString().orEmpty()) }
  var otherChargesText by remember(property.id) { mutableStateOf((parsed.otherCharges ?: property.otherCharges)?.toString().orEmpty()) }
  val selectedAmenities = remember(property.id) {
    mutableStateListOf<String>().apply {
      addAll(parsed.amenities.ifEmpty { property.facilities })
    }
  }
  var localGuardError by remember { mutableStateOf<String?>(null) }

  val initialExisting = remember(property.id, property.serverImages, property.photoUris) {
    if (property.serverImages.isNotEmpty()) {
      property.serverImages
    } else {
      property.photoUris.mapIndexed { idx, url ->
        PropertyPhotoRecord(id = null, imageKey = null, imageUrl = url, displayOrder = idx)
      }
    }
  }
  val editableExistingImages = remember(property.id, initialExisting) {
    mutableStateListOf<PropertyPhotoRecord>().apply { addAll(initialExisting) }
  }
  val markedForDeletion = remember(property.id) { mutableStateListOf<String>() }
  val newlySelectedPhotos = remember(property.id) { mutableStateListOf<SelectedPhotoItem>() }
  var photoPickerError by remember { mutableStateOf<String?>(null) }

  val addPhotosLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
  ) { uris: List<Uri> ->
    if (uris.isNotEmpty()) {
      var unsupported = false
      uris.forEach { uri ->
        if (editableExistingImages.size - markedForDeletion.size + newlySelectedPhotos.size >= 12) return@forEach
        val uriStr = uri.toString()
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        if (PropertyPhotoValidator.isSupportedImage(uriStr, mimeType)) {
          if (newlySelectedPhotos.none { it.uriString == uriStr }) {
            val label = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
              ?: "Photo ${newlySelectedPhotos.size + 1}"
            newlySelectedPhotos.add(
              SelectedPhotoItem(uriString = uriStr, mimeType = mimeType, fileName = label)
            )
          }
        } else {
          unsupported = true
        }
      }
      photoPickerError = if (unsupported) {
        "Some files were skipped. Please select JPG, PNG, WEBP, or HEIC images only."
      } else {
        null
      }
    }
  }

  AlertDialog(
    onDismissRequest = { if (!isSaving) onDismiss() },
    modifier = Modifier.testTag("edit_property_dialog"),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Edit, contentDescription = null, tint = SkyBluePrimary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Edit Property Listing" else "Edit House Details",
          fontWeight = FontWeight.Bold,
          color = DeepNavyText,
          fontSize = 18.sp
        )
      }
    },
    text = {
      LazyColumn(modifier = Modifier.fillMaxWidth()) {
        item {
          Text(
            text = "Saving updates submits changes for HOMEPADI moderation review.",
            style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary)
          )
          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Property Title") },
            modifier = Modifier.fillMaxWidth().testTag("edit_title_input"),
            singleLine = true,
            enabled = !isSaving,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = VeryLightBlueBackground,
              unfocusedContainerColor = VeryLightBlueBackground,
              focusedBorderColor = SkyBluePrimary,
              unfocusedBorderColor = SoftBlueBorder
            )
          )

          Spacer(modifier = Modifier.height(8.dp))

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = priceString,
              onValueChange = { priceString = it.filter { ch -> ch.isDigit() } },
              label = { Text("Rent (₦)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f).testTag("edit_price_input"),
              singleLine = true,
              enabled = !isSaving
            )
            OutlinedTextField(
              value = bedroomsText,
              onValueChange = { bedroomsText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Beds") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(0.5f),
              singleLine = true,
              enabled = !isSaving
            )
            OutlinedTextField(
              value = bathroomsText,
              onValueChange = { bathroomsText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Baths") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(0.5f),
              singleLine = true,
              enabled = !isSaving
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = rentalPeriod == RentalPeriod.YEARLY,
              onClick = { rentalPeriod = RentalPeriod.YEARLY },
              enabled = !isSaving,
              label = { Text("Yearly") }
            )
            FilterChip(
              selected = rentalPeriod == RentalPeriod.MONTHLY,
              onClick = { rentalPeriod = RentalPeriod.MONTHLY },
              enabled = !isSaving,
              label = { Text("Monthly") }
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = cautionDepositText,
              onValueChange = { cautionDepositText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Caution Deposit") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f),
              singleLine = true,
              enabled = !isSaving
            )
            OutlinedTextField(
              value = otherChargesText,
              onValueChange = { otherChargesText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Other Charges") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f),
              singleLine = true,
              enabled = !isSaving
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          Text("Rental Category", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SamplePropertyData.rentalCategoriesList.forEach { cat ->
              FilterChip(
                selected = rentalCategory.equals(cat, ignoreCase = true),
                onClick = { rentalCategory = cat },
                enabled = !isSaving,
                label = { Text(cat, fontSize = 11.sp) }
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = area,
            onValueChange = { area = it; localGuardError = null },
            label = { Text("Neighbourhood in Benin City") },
            modifier = Modifier.fillMaxWidth().testTag("edit_area_input"),
            singleLine = true,
            enabled = !isSaving
          )

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = fullAddress,
            onValueChange = { fullAddress = it; localGuardError = null },
            label = { Text("Full Address (Optional)") },
            modifier = Modifier.fillMaxWidth().testTag("edit_address_input"),
            singleLine = true,
            enabled = !isSaving
          )

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = landmark,
            onValueChange = { landmark = it; localGuardError = null },
            label = { Text("Nearby Landmark (Optional)") },
            modifier = Modifier.fillMaxWidth().testTag("edit_landmark_input"),
            singleLine = true,
            enabled = !isSaving
          )

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth().height(96.dp).testTag("edit_description_input"),
            maxLines = 4,
            enabled = !isSaving
          )

          Spacer(modifier = Modifier.height(8.dp))

          Text("Amenities", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = DeepNavyText))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SamplePropertyData.standardFacilitiesList.forEach { amenity ->
              val isSelected = selectedAmenities.contains(amenity)
              FilterChip(
                selected = isSelected,
                onClick = {
                  if (isSelected) selectedAmenities.remove(amenity) else selectedAmenities.add(amenity)
                },
                enabled = !isSaving,
                label = { Text(amenity, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SoftBlueAccent, selectedLabelColor = SkyBluePrimary)
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          Text(
            text = if (currentLanguage == AppLanguage.ENGLISH) "Property Photos (Tap arrows to reorder)" else "House Pictures",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, color = DeepNavyText)
          )
          Spacer(modifier = Modifier.height(6.dp))

          if (editableExistingImages.isNotEmpty()) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().testTag("edit_existing_photos_row")
            ) {
              itemsIndexed(editableExistingImages) { idx, record ->
                val imgId = record.id
                val isMarkedDelete = imgId != null && markedForDeletion.contains(imgId)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Box(
                    modifier = Modifier
                      .size(76.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .border(
                        BorderStroke(1.5.dp, if (isMarkedDelete) Color(0xFFDC2626) else SoftBlueBorder),
                        RoundedCornerShape(10.dp)
                      )
                  ) {
                    DwelloRemotePropertyImage(
                      imageUrl = record.imageUrl,
                      cacheVersion = imageCacheVersion,
                      placeholderResId = property.imageResId,
                      contentDescription = "Saved photo ${idx + 1}",
                      modifier = Modifier.fillMaxSize(),
                      contentScale = ContentScale.Crop
                    )
                    if (isMarkedDelete) {
                      Box(
                        modifier = Modifier.fillMaxSize().background(Color(0x99DC2626)),
                        contentAlignment = Alignment.Center
                      ) {
                        Text("Remove", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                  if (editableExistingImages.size > 1) {
                    Row {
                      IconButton(
                        onClick = {
                          if (idx > 0) {
                            val moved = editableExistingImages.removeAt(idx)
                            editableExistingImages.add(idx - 1, moved)
                          }
                        },
                        enabled = !isSaving && idx > 0,
                        modifier = Modifier.size(32.dp).testTag("edit_move_photo_left_$idx")
                      ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move photo earlier", modifier = Modifier.size(16.dp))
                      }
                      IconButton(
                        onClick = {
                          if (idx < editableExistingImages.lastIndex) {
                            val moved = editableExistingImages.removeAt(idx)
                            editableExistingImages.add(idx + 1, moved)
                          }
                        },
                        enabled = !isSaving && idx < editableExistingImages.lastIndex,
                        modifier = Modifier.size(32.dp).testTag("edit_move_photo_right_$idx")
                      ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move photo later", modifier = Modifier.size(16.dp))
                      }
                    }
                  }
                  if (imgId != null) {
                    TextButton(
                      onClick = {
                        if (isMarkedDelete) markedForDeletion.remove(imgId) else markedForDeletion.add(imgId)
                      },
                      enabled = !isSaving,
                      modifier = Modifier.height(48.dp).testTag("edit_remove_existing_photo_$idx")
                    ) {
                      Text(
                        text = if (isMarkedDelete) "Undo" else "Remove",
                        fontSize = 11.sp,
                        color = if (isMarkedDelete) SkyBluePrimary else Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
          }

          if (newlySelectedPhotos.isNotEmpty()) {
            Text(
              text = "New Photos to Upload (${newlySelectedPhotos.size})",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = SkyBluePrimary)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().testTag("edit_new_photos_row")
            ) {
              itemsIndexed(newlySelectedPhotos) { idx, photo ->
                Box(
                  modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, SkyBluePrimary, RoundedCornerShape(10.dp))
                ) {
                  AsyncImage(
                    model = Uri.parse(photo.uriString),
                    contentDescription = "New photo ${idx + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                  IconButton(
                    onClick = { newlySelectedPhotos.removeAt(idx) },
                    enabled = !isSaving,
                    modifier = Modifier.align(Alignment.TopEnd).size(48.dp).testTag("edit_remove_new_photo_$idx")
                  ) {
                    Surface(color = Color(0xCC000000), shape = CircleShape) {
                      Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove selected photo",
                        tint = Color.White,
                        modifier = Modifier.padding(4.dp).size(16.dp)
                      )
                    }
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
          }

          OutlinedButton(
            onClick = {
              addPhotosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("edit_add_photos_button"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SkyBluePrimary)
          ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = SkyBluePrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (currentLanguage == AppLanguage.ENGLISH) "Add Photos" else "Add Pictures", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
          }

          photoPickerError?.let { err ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(err, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold))
          }

          val activeErr = localGuardError ?: saveError
          if (!activeErr.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              color = Color(0xFFFEF2F2),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, Color(0xFFFECACA)),
              modifier = Modifier.fillMaxWidth().testTag("edit_property_save_error")
            ) {
              Text(
                text = activeErr,
                modifier = Modifier.padding(10.dp),
                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF991B1B), fontWeight = FontWeight.Bold)
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val areaErr = BeninCityServiceAreaValidator.validate(
            state = "Edo",
            neighbourhood = area,
            fullAddress = fullAddress,
            landmark = landmark,
            cityArea = "Benin City"
          )
          if (areaErr != null) {
            localGuardError = areaErr
            return@Button
          }
          val cleanPrice = priceString.filter { it.isDigit() }.toLongOrNull() ?: property.priceNaira
          val cleanBeds = bedroomsText.toIntOrNull()?.coerceAtLeast(1) ?: property.bedrooms.coerceAtLeast(1)
          val cleanBaths = bathroomsText.toIntOrNull()?.coerceAtLeast(1) ?: property.bathrooms.coerceAtLeast(1)
          val serializedDesc = PropertySpecificationsCodec.serialize(
            description = description.trim().ifBlank { property.descriptionEn },
            rentalCategory = rentalCategory,
            state = "Edo",
            cityArea = "Benin City",
            cautionDeposit = cautionDepositText.toLongOrNull()?.takeIf { it > 0L },
            otherCharges = otherChargesText.toLongOrNull()?.takeIf { it > 0L },
            amenities = selectedAmenities.toList()
          )
          val currentOrderIds = editableExistingImages
            .filter { it.id != null && !markedForDeletion.contains(it.id) }
            .mapNotNull { it.id }
          val initialOrderIds = initialExisting
            .filter { it.id != null && !markedForDeletion.contains(it.id) }
            .mapNotNull { it.id }
          val reorderedIds = if (currentOrderIds.size >= 2 && currentOrderIds != initialOrderIds) currentOrderIds else null

          if (onSaveExtended != null) {
            onSaveExtended.invoke(
              title.trim().ifBlank { property.titleEn },
              cleanPrice,
              area.trim().ifBlank { property.area },
              serializedDesc,
              fullAddress.trim().takeIf { it.isNotEmpty() },
              landmark.trim().takeIf { it.isNotEmpty() },
              propertyType,
              cleanBeds,
              cleanBaths,
              rentalPeriod,
              editableExistingImages.toList(),
              markedForDeletion.toList(),
              newlySelectedPhotos.toList(),
              reorderedIds
            )
          } else {
            onSave(
              title.trim().ifBlank { property.titleEn },
              cleanPrice,
              area.trim().ifBlank { property.area },
              serializedDesc,
              fullAddress.trim().takeIf { it.isNotEmpty() },
              landmark.trim().takeIf { it.isNotEmpty() },
              editableExistingImages.toList(),
              markedForDeletion.toList(),
              newlySelectedPhotos.toList()
            )
          }
        },
        enabled = !isSaving,
        colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary),
        modifier = Modifier.testTag("save_listing_changes_button")
      ) {
        if (isSaving) {
          CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Saving...")
        } else {
          Text("Save & Submit")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) {
        Text("Cancel", color = NavyTextSecondary)
      }
    }
  )
}

@Composable
fun LandlordEnquiriesDialog(
  currentLanguage: AppLanguage,
  enquiriesState: AsyncResourceState<List<EnquiryItem>>,
  isActionLoading: Boolean,
  onUpdateStatus: (enquiryId: String, status: EnquiryStatus) -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Mail, contentDescription = null, tint = SkyBluePrimary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (currentLanguage == AppLanguage.ENGLISH) "Tenant Inspection Enquiries" else "Tenant Enquiries",
          fontWeight = FontWeight.Bold,
          color = DeepNavyText,
          fontSize = 18.sp
        )
      }
    },
    text = {
      LazyColumn(modifier = Modifier.fillMaxWidth()) {
        item {
          Surface(
            color = VeryLightBlueBackground,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = if (currentLanguage == AppLanguage.ENGLISH)
                "HOMEPADI coordinates tenant inspections directly. Update enquiry statuses below as inspections progress."
              else
                "HOMEPADI dey coordinate all inspection direct. You fit update enquiry status below.",
              modifier = Modifier.padding(10.dp),
              style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText)
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
        }

        when (enquiriesState) {
          is AsyncResourceState.Idle,
          is AsyncResourceState.Loading -> {
            item {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                CircularProgressIndicator(color = SkyBluePrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Loading enquiries...", color = NavyTextSecondary)
              }
            }
          }

          is AsyncResourceState.Error -> {
            item {
              Text(
                text = enquiriesState.message,
                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B))
              )
            }
          }

          is AsyncResourceState.Success -> {
            val enquiries = enquiriesState.data
            if (enquiries.isEmpty()) {
              item {
                Text("No enquiries received yet.", style = MaterialTheme.typography.bodyMedium.copy(color = NavyTextSecondary))
              }
            } else {
              items(enquiries, key = { it.id }) { enq ->
                Card(
                  modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                  shape = RoundedCornerShape(10.dp),
                  colors = CardDefaults.cardColors(containerColor = Color.White),
                  border = BorderStroke(1.dp, SoftBlueBorder)
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(
                        text = enq.propertyTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepNavyText),
                        modifier = Modifier.weight(1f)
                      )
                      if (enq.propertyPrice.isNotBlank()) {
                        Text(
                          text = enq.propertyPrice,
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = SkyBluePrimary)
                        )
                      }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tenant: ${enq.tenantName}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, color = DeepNavyText))
                    Text("Preferred Date: ${enq.preferredInspectionDate}", style = MaterialTheme.typography.bodySmall.copy(color = NavyTextSecondary))
                    if (enq.message.isNotBlank()) {
                      Text("\"${enq.message}\"", style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(color = SoftBlueAccent, shape = RoundedCornerShape(6.dp)) {
                      Text(
                        text = "Status: ${enq.statusEn}",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(color = SkyBlueDark, fontWeight = FontWeight.Bold)
                      )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      if (enq.status != EnquiryStatus.CONTACTED) {
                        OutlinedButton(
                          onClick = { onUpdateStatus(enq.id, EnquiryStatus.CONTACTED) },
                          enabled = !isActionLoading,
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                          border = BorderStroke(1.dp, SkyBluePrimary)
                        ) {
                          Text("Mark Contacted", fontSize = 11.sp, color = SkyBluePrimary)
                        }
                      }
                      if (enq.status != EnquiryStatus.CLOSED) {
                        OutlinedButton(
                          onClick = { onUpdateStatus(enq.id, EnquiryStatus.CLOSED) },
                          enabled = !isActionLoading,
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                          border = BorderStroke(1.dp, NavyTextSecondary)
                        ) {
                          Text("Close", fontSize = 11.sp, color = NavyTextSecondary)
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
    },
    confirmButton = {
      Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary)) {
        Text("Close")
      }
    }
  )
}
