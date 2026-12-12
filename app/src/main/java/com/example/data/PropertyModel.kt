package com.example.data

import com.example.R
import java.text.NumberFormat
import java.util.Locale

enum class PropertyApprovalStatus {
  PENDING_APPROVAL,
  APPROVED,
  REJECTED,
  UNAVAILABLE
}

enum class RentalPeriod {
  YEARLY,
  MONTHLY
}

enum class EnquiryStatus(val apiValue: String) {
  NEW("new"),
  CONTACTED("contacted"),
  CLOSED("closed");

  companion object {
    fun fromApiValue(raw: String?): EnquiryStatus {
      return when (raw?.trim()?.lowercase()) {
        "contacted", "in_progress", "in progress" -> CONTACTED
        "closed", "resolved" -> CLOSED
        else -> NEW
      }
    }
  }
}

data class PropertyPhotoRecord(
  val id: String? = null,
  val imageKey: String? = null,
  val imageUrl: String,
  val displayOrder: Int = 0
)

object DwelloSupportConfig {
  const val SUPPORT_PHONE = "09155259017"
  const val SUPPORT_TEL_URI = "tel:09155259017"
  const val SUPPORT_WHATSAPP_URI = "https://wa.me/2349155259017"
  const val LEGAL_EMAIL = "legal@homepadi.com.ng"
  const val PRIVACY_EMAIL = "privacy@homepadi.com.ng"
  const val PAYCOM_BANK_NAME = "Paycom"
  const val PAYCOM_ACCOUNT_NAME = "Home Padi"
  const val PAYCOM_ACCOUNT_NUMBER = "9069952829"
}

/**
 * Replicates `[Property Specifications]` parsing & serialization from homepadi.com.ng.
 */
data class ParsedPropertySpecs(
  val cleanDescription: String,
  val rentalCategory: String = "",
  val state: String = "Edo",
  val cityArea: String = "Benin City",
  val cautionDeposit: Long? = null,
  val otherCharges: Long? = null,
  val amenities: List<String> = emptyList()
)

object PropertySpecificationsCodec {
  const val MARKER = "[Property Specifications]"

  private fun parseDigitsAmount(raw: String): Long? {
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return null
    val num = digits.toLongOrNull() ?: return null
    return if (num > 0L) num else null
  }

  fun parse(description: String): ParsedPropertySpecs {
    val text = description.trim()
    val idx = text.indexOf(MARKER)
    if (idx == -1) {
      return ParsedPropertySpecs(cleanDescription = text)
    }

    val cleanDesc = text.substring(0, idx).trim()
    val block = text.substring(idx + MARKER.length).trim()
    var category = ""
    var state = "Edo"
    var cityArea = "Benin City"
    var cautionDeposit: Long? = null
    var otherCharges: Long? = null
    val amenities = mutableListOf<String>()

    block.lineSequence().forEach { line ->
      val trimmed = line.trim()
      val colon = trimmed.indexOf(':')
      if (colon <= 0) return@forEach
      val key = trimmed.substring(0, colon).trim().lowercase(Locale.ROOT)
      val value = trimmed.substring(colon + 1).trim()
      when (key) {
        "category", "rental category" -> category = value
        "state" -> if (value.isNotBlank()) state = value
        "city", "lga", "city / lga" -> if (value.isNotBlank()) cityArea = value
        "state/city", "location" -> {
          val parts = value.split("·").map { it.trim() }
          if (parts.getOrNull(0)?.isNotBlank() == true) state = parts[0]
          if (parts.getOrNull(1)?.isNotBlank() == true) cityArea = parts[1]
        }
        "caution deposit", "deposit" -> cautionDeposit = parseDigitsAmount(value)
        "other charges", "service/other charges" -> otherCharges = parseDigitsAmount(value)
        "amenities" -> {
          amenities.clear()
          value.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { amenities.add(it) }
        }
      }
    }

    return ParsedPropertySpecs(
      cleanDescription = cleanDesc,
      rentalCategory = category,
      state = state,
      cityArea = cityArea,
      cautionDeposit = cautionDeposit,
      otherCharges = otherCharges,
      amenities = amenities
    )
  }

  fun serialize(
    description: String,
    rentalCategory: String = "",
    state: String = "Edo",
    cityArea: String = "Benin City",
    cautionDeposit: Long? = null,
    otherCharges: Long? = null,
    amenities: List<String> = emptyList()
  ): String {
    val cleanDesc = description.trim()
    val lines = mutableListOf<String>()
    if (rentalCategory.isNotBlank()) {
      lines.add("Category: ${rentalCategory.trim()}")
    }
    lines.add("State/City: ${state.ifBlank { "Edo" }} · ${cityArea.ifBlank { "Benin City" }}")
    if (cautionDeposit != null && cautionDeposit > 0L) {
      val formatted = NumberFormat.getNumberInstance(Locale.US).format(cautionDeposit)
      lines.add("Caution Deposit: ₦$formatted")
    }
    if (otherCharges != null && otherCharges > 0L) {
      val formatted = NumberFormat.getNumberInstance(Locale.US).format(otherCharges)
      lines.add("Other Charges: ₦$formatted")
    }
    if (amenities.isNotEmpty()) {
      lines.add("Amenities: ${amenities.joinToString(", ")}")
    }
    return if (lines.isEmpty()) {
      cleanDesc
    } else {
      "$cleanDesc\n\n$MARKER\n${lines.joinToString("\n")}"
    }
  }
}

/**
 * Enforces HOMEPADI Benin City, Edo State service-area guardrails (dh).
 */
object BeninCityServiceAreaValidator {
  private val blockedTokens = listOf(
    "lagos", "lekki", "eti-osa", "eti osa", "ikoyi", "victoria island", "ikeja",
    "surulere", "yaba", "ajah", "abuja", "fct", "wuse", "maitama", "gwarinpa",
    "asokoro", "port harcourt", "portharcourt", "rivers", "ogun", "oyo", "ibadan",
    "enugu", "kano", "delta", "warri", "asaba", "anambra", "awka", "kaduna",
    "akwa ibom", "uyo", "calabar",
    "benin republic", "republique du benin", "république du bénin", "cotonou",
    "porto-novo", "porto novo", "parakou", "abomey-calavi", "bohicon"
  )

  private val beninRepublicTokens = setOf(
    "benin republic", "republique du benin", "république du bénin",
    "cotonou", "porto-novo", "porto novo", "parakou", "abomey-calavi", "bohicon"
  )

  fun validate(
    state: String = "Edo",
    neighbourhood: String = "",
    fullAddress: String = "",
    landmark: String = "",
    cityArea: String = ""
  ): String? {
    val cleanState = state.trim().lowercase(Locale.ROOT)
    if (cleanState.isNotEmpty() && cleanState != "edo" && cleanState != "edo state") {
      return "HOMEPADI currently serves properties in Benin City, Edo State, Nigeria only."
    }
    val combined = listOf(neighbourhood, fullAddress, landmark, cityArea, state)
      .filter { it.isNotBlank() }
      .joinToString(" ")
      .lowercase(Locale.ROOT)

    for (token in blockedTokens) {
      val regex = Regex("(^|[^a-z])${Regex.escape(token)}([^a-z]|$)", RegexOption.IGNORE_CASE)
      if (regex.containsMatchIn(combined)) {
        return if (token in beninRepublicTokens) {
          "Listings must be located in Benin City, Edo State, Nigeria (not Benin Republic)."
        } else {
          "HOMEPADI currently operates exclusively in Benin City, Edo State, Nigeria."
        }
      }
    }
    return null
  }
}

data class PropertyItem(
  val id: String,
  val titleEn: String,
  val titlePidgin: String,
  val categoryEn: String,
  val categoryPidgin: String,
  val area: String,
  val priceNaira: Long,
  val priceFormatted: String,
  val rentalPeriod: RentalPeriod = RentalPeriod.YEARLY,
  val bedrooms: Int,
  val bathrooms: Int,
  val isGated: Boolean = true,
  val hasBorehole: Boolean = true,
  val hasPrepaidMeter: Boolean = true,
  val landlordName: String,
  val landlordRoleEn: String = "Property Owner",
  val landlordRolePidgin: String = "House Owner",
  val landlordId: String = "",
  val landlordPhone: String? = null,
  val landlordEmail: String? = null,
  val phoneContact: String = DwelloSupportConfig.SUPPORT_PHONE,
  val descriptionEn: String,
  val descriptionPidgin: String,
  val rawDescription: String = descriptionEn,
  val rentalCategory: String = "",
  val stateName: String = "Edo",
  val cityArea: String = "Benin City",
  val cautionDeposit: Long? = null,
  val otherCharges: Long? = null,
  val neighborhoodNote: String,
  val fullAddress: String = "",
  val landmark: String = "",
  val imageResId: Int = R.drawable.img_benin_house_exterior,
  val imageResList: List<Int> = listOf(R.drawable.img_benin_house_exterior),
  val photoUris: List<String> = emptyList(),
  val serverImages: List<PropertyPhotoRecord> = emptyList(),
  val facilities: List<String> = emptyList(),
  val additionalFacilitiesNote: String = "",
  val rentalTerms: String = "1 Year rent advance. Physical inspection coordinated through HOMEPADI.",
  val availabilityStatus: String = "Available for Inspection",
  val isAvailable: Boolean = true,
  val approvalStatus: PropertyApprovalStatus = PropertyApprovalStatus.PENDING_APPROVAL,
  val rejectionReason: String? = null,
  val createdAtDisplay: String = "",
  val updatedAt: String = "",
  val submissionTimestamp: Long = System.currentTimeMillis(),
  val isDemonstrationData: Boolean = false
)

data class LandlordDashboardStats(
  val totalProperties: Int,
  val approvedCount: Int,
  val pendingCount: Int,
  val rejectedCount: Int,
  val unavailableCount: Int,
  val newEnquiriesCount: Int
)

fun calculateLandlordStats(
  properties: List<PropertyItem>,
  enquiries: List<EnquiryItem>
): LandlordDashboardStats {
  val total = properties.size
  val approved = properties.count { it.approvalStatus == PropertyApprovalStatus.APPROVED }
  val pending = properties.count { it.approvalStatus == PropertyApprovalStatus.PENDING_APPROVAL }
  val rejected = properties.count { it.approvalStatus == PropertyApprovalStatus.REJECTED }
  val unavailable = properties.count { it.approvalStatus == PropertyApprovalStatus.UNAVAILABLE }
  val newEnquiries = enquiries.count { it.status == EnquiryStatus.NEW }

  return LandlordDashboardStats(
    totalProperties = total,
    approvedCount = approved,
    pendingCount = pending,
    rejectedCount = rejected,
    unavailableCount = unavailable,
    newEnquiriesCount = newEnquiries
  )
}

data class SelectedPhotoItem(
  val uriString: String,
  val mimeType: String? = null,
  val fileName: String? = null
)

object PropertyPhotoValidator {
  private val supportedMimeTypes = setOf(
    "image/jpeg",
    "image/jpg",
    "image/png",
    "image/webp",
    "image/heic",
    "image/heif"
  )

  private val supportedExtensions = setOf(
    "jpg", "jpeg", "png", "webp", "heic", "heif"
  )

  private val explicitlyUnsupportedExtensions = setOf(
    "pdf", "mp4", "mov", "avi", "mkv", "txt", "doc", "docx", "zip", "apk", "exe", "gif", "svg"
  )

  fun isSupportedImage(uriString: String, mimeType: String?): Boolean {
    val cleanMime = mimeType?.trim()?.lowercase()
    if (!cleanMime.isNullOrBlank()) {
      return cleanMime in supportedMimeTypes
    }
    val cleanUri = uriString.trim().lowercase().substringBefore('?').substringBefore('#')
    val ext = cleanUri.substringAfterLast('.', "")
    if (ext in explicitlyUnsupportedExtensions) return false
    if (ext in supportedExtensions) return true
    return cleanUri.startsWith("content://")
  }

  fun validate(photos: List<SelectedPhotoItem>): String? {
    if (photos.isEmpty()) {
      return "Please select at least 1 property photo (JPG, PNG, or WEBP)."
    }
    val invalid = photos.firstOrNull { !isSupportedImage(it.uriString, it.mimeType) }
    if (invalid != null) {
      return "Unsupported photo file type. Please select JPG, PNG, WEBP, or HEIC images only."
    }
    return null
  }
}

data class PostHouseStep1Validation(
  val isValid: Boolean,
  val titleError: String? = null,
  val typeError: String? = null,
  val descriptionError: String? = null
)

data class PostHouseStep2Validation(
  val isValid: Boolean,
  val cityError: String? = null,
  val neighbourhoodError: String? = null,
  val streetError: String? = null
)

data class PostHouseStep3Validation(
  val isValid: Boolean,
  val rentError: String? = null,
  val bedroomsError: String? = null,
  val bathroomsError: String? = null
)

data class PostHouseStep4Validation(
  val isValid: Boolean,
  val photosError: String? = null
)

data class PropertyValidationResult(
  val isValid: Boolean,
  val titleError: String? = null,
  val typeError: String? = null,
  val rentError: String? = null,
  val bedroomsError: String? = null,
  val neighbourhoodError: String? = null,
  val descriptionError: String? = null,
  val photosError: String? = null
)

object PropertyFormValidator {
  fun validateStep1(
    title: String,
    propertyType: String,
    description: String
  ): PostHouseStep1Validation {
    val titleErr = if (title.trim().isEmpty()) "Property title is required" else null
    val typeErr = if (propertyType.trim().isEmpty()) "Property type is required" else null
    val descErr = if (description.trim().isEmpty()) "Description is required" else null
    return PostHouseStep1Validation(
      isValid = titleErr == null && typeErr == null && descErr == null,
      titleError = titleErr,
      typeError = typeErr,
      descriptionError = descErr
    )
  }

  fun validateStep2(
    city: String,
    neighbourhood: String,
    streetDescription: String,
    state: String = "Edo",
    landmark: String = ""
  ): PostHouseStep2Validation {
    val areaError = BeninCityServiceAreaValidator.validate(
      state = state,
      neighbourhood = neighbourhood,
      fullAddress = streetDescription,
      landmark = landmark,
      cityArea = city
    )
    val cityErr = when {
      city.trim().isEmpty() -> "City is required"
      areaError != null -> areaError
      else -> null
    }
    val neighbourhoodErr = if (neighbourhood.trim().isEmpty()) "Neighbourhood is required" else null
    val streetErr = if (streetDescription.trim().isEmpty()) "Street or area description is required" else null
    return PostHouseStep2Validation(
      isValid = cityErr == null && neighbourhoodErr == null && streetErr == null,
      cityError = cityErr,
      neighbourhoodError = neighbourhoodErr,
      streetError = streetErr
    )
  }

  fun validateStep3(
    rentAmount: Long,
    bedrooms: Int,
    bathrooms: Int
  ): PostHouseStep3Validation {
    val rentErr = if (rentAmount <= 0L) "Rent amount must be greater than ₦0" else null
    val bedroomsErr = if (bedrooms < 1) "Bedrooms must be at least 1" else null
    val bathroomsErr = if (bathrooms < 1) "Bathrooms must be at least 1" else null
    return PostHouseStep3Validation(
      isValid = rentErr == null && bedroomsErr == null && bathroomsErr == null,
      rentError = rentErr,
      bedroomsError = bedroomsErr,
      bathroomsError = bathroomsErr
    )
  }

  fun validateStep4(photos: List<SelectedPhotoItem>): PostHouseStep4Validation {
    val photoErr = PropertyPhotoValidator.validate(photos)
    return PostHouseStep4Validation(
      isValid = photoErr == null,
      photosError = photoErr
    )
  }

  fun validate(
    title: String,
    propertyType: String,
    rentAmount: Long,
    bedrooms: Int,
    neighbourhood: String,
    description: String,
    photoCount: Int
  ): PropertyValidationResult {
    val titleErr = if (title.trim().isEmpty()) "Title is required" else null
    val typeErr = if (propertyType.trim().isEmpty()) "Property type is required" else null
    val rentErr = if (rentAmount <= 0L) "Rent amount must be greater than zero" else null
    val bedroomsErr = if (bedrooms < 1 && propertyType != "Commercial" && propertyType != "Commercial Shop") "Bedrooms must be at least 1" else null
    val neighbourhoodErr = if (neighbourhood.trim().isEmpty()) "Neighbourhood is required" else null
    val descErr = if (description.trim().isEmpty()) "Description is required" else null
    val photosErr = if (photoCount < 1) "At least one photo is required" else null

    val valid = titleErr == null &&
      typeErr == null &&
      rentErr == null &&
      bedroomsErr == null &&
      neighbourhoodErr == null &&
      descErr == null &&
      photosErr == null

    return PropertyValidationResult(
      isValid = valid,
      titleError = titleErr,
      typeError = typeErr,
      rentError = rentErr,
      bedroomsError = bedroomsErr,
      neighbourhoodError = neighbourhoodErr,
      descriptionError = descErr,
      photosError = photosErr
    )
  }
}

data class BeninCityArea(
  val name: String,
  val descriptionEn: String,
  val descriptionPidgin: String,
  val isPopular: Boolean = true
)

data class EnquiryItem(
  val id: String,
  val propertyId: String,
  val propertyTitle: String,
  val propertyArea: String,
  val propertyPrice: String,
  val tenantName: String,
  val tenantPhone: String = "",
  val tenantEmail: String? = null,
  val preferredInspectionDate: String,
  val message: String,
  val createdAt: String = "",
  val timestamp: Long = System.currentTimeMillis(),
  val status: EnquiryStatus = EnquiryStatus.NEW,
  val statusEn: String = "New Enquiry",
  val statusPidgin: String = "New Enquiry"
)

// --- MANUAL PAYMENTS, RENT COLLECTION, EARNINGS & ADMIN MODELS ---

enum class PaymentStatus(val apiValue: String) {
  PENDING("pending"),
  APPROVED("approved"),
  REJECTED("rejected");

  companion object {
    fun fromApi(raw: String?): PaymentStatus = when (raw?.trim()?.lowercase(Locale.ROOT)) {
      "approved" -> APPROVED
      "rejected" -> REJECTED
      else -> PENDING
    }
  }
}

data class PaymentRecord(
  val id: String,
  val tenantId: String,
  val tenantName: String? = null,
  val tenantPhone: String? = null,
  val tenantEmail: String? = null,
  val propertyId: String,
  val propertyTitle: String,
  val propertyAddress: String = "",
  val neighbourhood: String = "",
  val expectedRentAmount: Long? = null,
  val rentPeriod: String = "yearly",
  val amount: Long,
  val isPartial: Boolean = false,
  val paymentPurpose: String,
  val transactionReference: String,
  val receiptMimeType: String = "application/octet-stream",
  val receiptOriginalName: String? = null,
  val hasReceipt: Boolean = true,
  val status: PaymentStatus = PaymentStatus.PENDING,
  val submittedAt: String = "",
  val reviewedByName: String? = null,
  val reviewedAt: String? = null,
  val rejectionReason: String? = null
)

data class PaymentReceiptDownload(
  val fileName: String,
  val mimeType: String,
  val bytes: ByteArray
)

data class RentProviderStatus(
  val configured: Boolean,
  val provider: String = "",
  val providerLabel: String = "",
  val message: String = ""
)

data class TransferInstructionsInfo(
  val bankName: String = DwelloSupportConfig.PAYCOM_BANK_NAME,
  val accountName: String = DwelloSupportConfig.PAYCOM_ACCOUNT_NAME,
  val accountNumber: String = DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER,
  val note: String = ""
)

data class VirtualAccountInfo(
  val id: String = "",
  val tenantId: String = "",
  val tenantName: String = "",
  val tenantPhone: String = "",
  val tenantEmail: String = "",
  val accountNumber: String,
  val accountName: String,
  val bankName: String,
  val bankCode: String = "",
  val provider: String = "",
  val status: String = "active",
  val reference: String = "",
  val createdAt: String = ""
)

data class CommissionSettingInfo(
  val id: String = "",
  val rateBps: Int = 0,
  val ratePercent: Double = 0.0,
  val percentageLabel: String = "—",
  val feeCapKobo: Long? = null,
  val effectiveFrom: String = "",
  val updatedByName: String = "",
  val notes: String = "",
  val createdAt: String = ""
)

data class RentObligationItem(
  val id: String,
  val title: String,
  val propertyId: String,
  val propertyTitle: String,
  val propertyAddress: String = "",
  val tenantName: String = "",
  val landlordName: String = "",
  val dueDate: String = "",
  val status: String = "pending",
  val expectedAmountKobo: Long,
  val paidAmountKobo: Long,
  val balanceKobo: Long,
  val commissionAmountKobo: Long = 0L,
  val netLandlordAmountKobo: Long = 0L,
  val billingPeriod: String = "yearly"
)

data class RentPaymentItem(
  val id: String,
  val obligationId: String? = null,
  val obligationTitle: String = "",
  val propertyTitle: String = "",
  val tenantName: String = "",
  val landlordName: String = "",
  val reference: String = "",
  val amountKobo: Long,
  val commissionAmountKobo: Long = 0L,
  val netLandlordAmountKobo: Long = 0L,
  val status: String = "pending",
  val allocationStatus: String = "",
  val senderName: String = "",
  val senderBank: String = "",
  val paidAt: String = ""
)

data class RentNotificationItem(
  val id: String,
  val title: String,
  val message: String,
  val status: String = "",
  val createdAt: String = ""
)

data class OfficialRentReceipt(
  val id: String,
  val receiptType: String,
  val receiptNumber: String,
  val status: String,
  val amountKobo: Long,
  val commissionAmountKobo: Long,
  val netAmountKobo: Long,
  val propertyTitle: String,
  val propertyAddress: String = "",
  val obligationTitle: String = "",
  val tenantName: String? = null,
  val landlordName: String = "",
  val reference: String = "",
  val bankName: String? = null,
  val accountNumber: String? = null,
  val accountName: String? = null,
  val paidAt: String = "",
  val issuedAt: String = ""
)

data class TenantRentPaymentsDashboard(
  val providerStatus: RentProviderStatus,
  val transferInstructions: TransferInstructionsInfo,
  val virtualAccount: VirtualAccountInfo? = null,
  val commissionPreview: CommissionSettingInfo? = null,
  val obligations: List<RentObligationItem> = emptyList(),
  val payments: List<RentPaymentItem> = emptyList(),
  val notifications: List<RentNotificationItem> = emptyList()
)

data class LandlordBankOption(
  val code: String,
  val name: String
)

data class LandlordBankAccountInfo(
  val id: String = "",
  val bankCode: String,
  val bankName: String,
  val accountNumber: String,
  val accountName: String,
  val verificationStatus: String,
  val verifiedAt: String = ""
)

data class LandlordPayoutItem(
  val id: String,
  val propertyTitle: String,
  val obligationTitle: String,
  val landlordName: String = "",
  val bankName: String = "",
  val accountNumber: String = "",
  val accountName: String = "",
  val grossAmountKobo: Long = 0L,
  val commissionAmountKobo: Long = 0L,
  val netAmountKobo: Long = 0L,
  val status: String = "pending",
  val reference: String = "",
  val failureReason: String? = null,
  val paidAt: String = "",
  val createdAt: String = ""
)

data class LandlordEarningsSummary(
  val totalGrossCollectedKobo: Long = 0L,
  val totalCommissionKobo: Long = 0L,
  val totalNetEarnedKobo: Long = 0L,
  val totalPaidOutKobo: Long = 0L,
  val pendingPayoutKobo: Long = 0L
)

data class LandlordEarningsDashboard(
  val providerStatus: RentProviderStatus,
  val bankAccount: LandlordBankAccountInfo? = null,
  val summary: LandlordEarningsSummary = LandlordEarningsSummary(),
  val obligations: List<RentObligationItem> = emptyList(),
  val collections: List<RentPaymentItem> = emptyList(),
  val payouts: List<LandlordPayoutItem> = emptyList()
)

data class AdminDashboardOverview(
  val totalProperties: Int = 0,
  val pendingProperties: Int = 0,
  val approvedProperties: Int = 0,
  val rejectedProperties: Int = 0,
  val availableProperties: Int = 0,
  val totalLandlords: Int = 0,
  val totalTenants: Int = 0,
  val totalEnquiries: Int = 0,
  val recentPending: List<PropertyItem> = emptyList()
)

data class AdminUserRecord(
  val id: String,
  val fullName: String,
  val phone: String,
  val email: String? = null,
  val role: String,
  val status: String = "active",
  val propertyCount: Int = 0,
  val approvedCount: Int = 0,
  val enquiryCount: Int = 0,
  val favouritesCount: Int = 0,
  val createdAt: String = ""
)

data class AdminLogRecord(
  val id: String,
  val adminName: String,
  val adminPhone: String? = null,
  val propertyId: String? = null,
  val propertyTitle: String? = null,
  val action: String,
  val detailsText: String = "",
  val createdAt: String = ""
)

data class AdminRentCollectionData(
  val totalGrossKobo: Long = 0L,
  val totalCommissionKobo: Long = 0L,
  val totalNetLandlordKobo: Long = 0L,
  val totalPaidOutKobo: Long = 0L,
  val pendingPayoutKobo: Long = 0L,
  val openObligationsCount: Int = 0,
  val activeVirtualAccountsCount: Int = 0,
  val unallocatedPaymentsCount: Int = 0,
  val providerStatus: RentProviderStatus = RentProviderStatus(false),
  val currentCommission: CommissionSettingInfo? = null,
  val commissionHistory: List<CommissionSettingInfo> = emptyList(),
  val obligations: List<RentObligationItem> = emptyList(),
  val virtualAccounts: List<VirtualAccountInfo> = emptyList(),
  val rentPayments: List<RentPaymentItem> = emptyList(),
  val payouts: List<LandlordPayoutItem> = emptyList(),
  val ledgerEntries: List<AdminLedgerEntry> = emptyList(),
  val totalCreditsKobo: Long = 0L,
  val totalDebitsKobo: Long = 0L,
  val webhookEvents: List<AdminWebhookEvent> = emptyList()
)

data class AdminLedgerEntry(
  val id: String,
  val entryType: String,
  val reference: String,
  val description: String,
  val amountKobo: Long,
  val direction: String,
  val propertyTitle: String,
  val createdAt: String
)

data class AdminWebhookEvent(
  val id: String,
  val eventType: String,
  val reference: String,
  val status: String,
  val createdAt: String
)

fun formatKoboNaira(amountKobo: Long): String {
  val isNegative = amountKobo < 0L
  val absKobo = kotlin.math.abs(amountKobo)
  val naira = absKobo / 100.0
  val hasKobo = (absKobo % 100L) != 0L
  val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = if (hasKobo) 2 else 0
    maximumFractionDigits = 2
  }
  val prefix = if (isNegative) "-₦" else "₦"
  return "$prefix${formatter.format(naira)}"
}

object SamplePropertyData {
  val beninAreas = listOf(
    BeninCityArea("GRA (Benin City)", "Quiet, upscale residential with good roads", "Quiet and clean area, good roads"),
    BeninCityArea("Ugbowo", "Close to UNIBEN, UBTH and Uselu Market", "Near UNIBEN main gate and UBTH"),
    BeninCityArea("Sapele Road", "Serene living along bypass and Country Home", "Cool area with fine compounds"),
    BeninCityArea("Airport Road", "Prime central location, reliable power", "Main road axis, good light"),
    BeninCityArea("Ikpoba Hill", "High elevation, scenic views, commercial", "Up hill area with busy markets"),
    BeninCityArea("Uselu", "Busy residential & commercial hub near Uselu Market", "Busy road with quick transport"),
    BeninCityArea("Ekenwan Road", "Affordable student and family living", "Good area for students and family"),
    BeninCityArea("Oregbeni", "Accessible residential quarter on Ikpoba Slope", "Accessible residential quarter"),
    BeninCityArea("Ring Road", "Central Benin City commercial & transit hub", "Heart of Benin City"),
    BeninCityArea("Aduwawa", "Fast developing residential area", "Developing area with modern houses"),
    BeninCityArea("GRA", "Quiet, upscale residential with good roads", "Quiet and clean area, good roads", isPopular = false),
    BeninCityArea("Ekosodin", "Vibrant student community beside UNIBEN", "Student area right beside school", isPopular = false),
    BeninCityArea("New Benin", "Commercial and central residential hub", "Central area near market", isPopular = false),
    BeninCityArea("Ogida", "Accessible residential quarter near Siluko", "Accessible area near Siluko axis", isPopular = false),
    BeninCityArea("Other", "Other serene locations across Benin City", "Other places inside Benin", isPopular = false)
  )

  val popularBeninAreas = beninAreas.filter { it.isPopular }

  val propertyTypesList = listOf(
    "Apartment",
    "Self-contained",
    "Mini Flat",
    "1 Bedroom",
    "2 Bedroom",
    "3 Bedroom",
    "Duplex",
    "Bungalow",
    "Detached House",
    "Semi-Detached",
    "Penthouse",
    "Studio",
    "Terrace",
    "Commercial"
  )

  val rentalCategoriesList = listOf(
    "Residential Rent",
    "Shortlet",
    "Shared Apartment",
    "Commercial Lease"
  )

  val standardFacilitiesList = listOf(
    "24/7 Power Supply",
    "Borehole / Clean Water",
    "Security / Gatehouse",
    "Parking Space",
    "Fitted Kitchen",
    "Air Conditioning",
    "Balcony / Terrace",
    "Serviced Estate",
    "Furnished",
    "Swimming Pool",
    "Gym Access",
    "Fibre / Wi-Fi Ready"
  )

  val paymentPurposesList = listOf(
    "Annual Rent",
    "First Rent Payment",
    "Monthly Rent",
    "Caution Deposit",
    "Rent Balance / Top-up"
  )
}
