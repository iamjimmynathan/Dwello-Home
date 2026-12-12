package com.example.data

import android.content.Context
import com.example.R
import com.example.network.CreateEnquiryRequest
import com.example.network.CreatePropertyRequest
import com.example.network.DwelloApiService
import com.example.network.DwelloNetworkClient
import com.example.network.DwelloNetworkConfig
import com.example.network.EnquiryDto
import com.example.network.ForgotPasswordRequest
import com.example.network.LoginRequest
import com.example.network.PropertyDto
import com.example.network.PropertyImageDto
import com.example.network.RegisterRequest
import com.example.network.ReorderPropertyImagesRequest
import com.example.network.ResendEmailOtpRequest
import com.example.network.ResetPasswordRequest
import com.example.network.SaveBankAccountRequest
import com.example.network.UpdateAvailabilityRequest
import com.example.network.UpdateEnquiryStatusRequest
import com.example.network.UpdateMeRequest
import com.example.network.UpdatePropertyRequest
import com.example.network.UploadPropertyImageResponse
import com.example.network.UserDto
import com.example.network.VerifyEmailOtpRequest
import com.example.network.VerifyResetOtpRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

data class AuthenticatedUser(
  val id: String,
  val fullName: String,
  val phone: String,
  val email: String? = null,
  val role: AuthAccountRole,
  val backendRoleRaw: String
)

sealed class DwelloApiResult<out T> {
  data class Success<T>(val data: T, val message: String? = null) : DwelloApiResult<T>()
  data class Error(
    val message: String,
    val httpCode: Int? = null,
    val isUnauthorized: Boolean = false
  ) : DwelloApiResult<Nothing>()
}

sealed class RegistrationOutcome {
  data class Authenticated(val user: AuthenticatedUser, val message: String) : RegistrationOutcome()
  data class RequiresOtpVerification(val email: String, val message: String) : RegistrationOutcome()
  data class Error(val message: String) : RegistrationOutcome()
}

sealed class LoginOutcome {
  data class Authenticated(val user: AuthenticatedUser, val message: String?) : LoginOutcome()
  data class RequiresEmailVerification(val email: String, val message: String) : LoginOutcome()
  data class Error(val message: String, val isUnauthorized: Boolean = false) : LoginOutcome()
}

data class OtpChallengeResult(
  val success: Boolean,
  val authenticatedUser: AuthenticatedUser? = null,
  val message: String,
  val cooldownSeconds: Int? = null
)

sealed class PropertySubmissionResult {
  data class Success(
    val propertyId: String,
    val uploadedImages: List<PropertyPhotoRecord>,
    val message: String
  ) : PropertySubmissionResult()

  data class MetadataSavedUploadFailed(
    val propertyId: String,
    val uploadedImages: List<PropertyPhotoRecord>,
    val remainingPhotos: List<SelectedPhotoItem>,
    val nextDisplayOrder: Int,
    val message: String,
    val isUnauthorized: Boolean = false
  ) : PropertySubmissionResult()

  data class Failure(
    val message: String,
    val isUnauthorized: Boolean = false
  ) : PropertySubmissionResult()
}

object PropertyTypeSlugMapper {
  private val displayToSlug = linkedMapOf(
    "Apartment" to "apartment",
    "Self-contained" to "self_contained",
    "Mini Flat" to "mini_flat",
    "1 Bedroom" to "1_bedroom",
    "2 Bedroom" to "2_bedroom",
    "3 Bedroom" to "3_bedroom",
    "Duplex" to "duplex",
    "Bungalow" to "bungalow",
    "Detached House" to "detached_house",
    "Semi-Detached" to "semi_detached",
    "Penthouse" to "penthouse",
    "Studio" to "studio",
    "Terrace" to "terrace",
    "Commercial" to "commercial",
    "Shared Accommodation" to "shared_room"
  )

  private val aliasToSlug = mapOf(
    "mini flat" to "mini_flat",
    "self-contain" to "self_contained",
    "self contain" to "self_contained",
    "self_contain" to "self_contained",
    "1-bedroom apartment" to "1_bedroom",
    "2-bedroom apartment" to "2_bedroom",
    "3-bedroom apartment" to "3_bedroom",
    "detached house" to "detached_house",
    "semi-detached" to "semi_detached",
    "shared accommodation" to "shared_room",
    "commercial shop" to "commercial"
  )

  private val slugToDisplay = displayToSlug.entries.associate { (display, slug) -> slug to display }

  fun toApiSlug(displayLabel: String): String {
    val clean = displayLabel.trim()
    displayToSlug.entries.firstOrNull { it.key.equals(clean, ignoreCase = true) }?.let {
      return it.value
    }
    aliasToSlug[clean.lowercase(Locale.ROOT)]?.let { return it }
    return clean.lowercase(Locale.ROOT).replace(" ", "_").replace("-", "_")
  }

  fun toDisplayLabel(slug: String): String {
    val clean = slug.trim().lowercase(Locale.ROOT)
    slugToDisplay[clean]?.let { return it }
    return clean.replace("_", " ").replaceFirstChar {
      if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
    }
  }
}

object DwelloMappers {
  fun parsePublicRole(rawRole: String): AuthAccountRole? {
    return when (rawRole.trim().lowercase(Locale.ROOT)) {
      "tenant" -> AuthAccountRole.TENANT
      "landlord" -> AuthAccountRole.LANDLORD
      "admin" -> AuthAccountRole.ADMIN
      else -> null
    }
  }

  fun UserDto.toAuthenticatedUserOrNull(): AuthenticatedUser? {
    val parsedRole = parsePublicRole(role) ?: return null
    return AuthenticatedUser(
      id = id,
      fullName = resolvedFullName(),
      phone = phone,
      email = email,
      role = parsedRole,
      backendRoleRaw = role
    )
  }

  fun formatNaira(amount: Long): String {
    val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount)
    return "₦$formatted"
  }

  fun encodeImageKeyForRoute(imageKey: String): String {
    val clean = imageKey.trim()
      .removePrefix("/")
      .removePrefix("api/images/")
    return URLEncoder.encode(clean, "UTF-8").replace("+", "%20")
  }

  fun resolvePropertyImageUrl(
    rawUrl: String?,
    imageKey: String?,
    baseUrl: String = DwelloNetworkConfig.BASE_URL
  ): String? {
    val cleanBase = baseUrl.trimEnd('/')
    val candidateUrl = rawUrl?.trim()?.takeIf { it.isNotEmpty() }
    if (candidateUrl != null) {
      return when {
        candidateUrl.startsWith("https://", ignoreCase = true) ||
          candidateUrl.startsWith("http://", ignoreCase = true) -> {
          candidateUrl.replace(" ", "%20")
        }
        candidateUrl.startsWith("/api/", ignoreCase = true) -> {
          "$cleanBase${candidateUrl.replace(" ", "%20")}"
        }
        candidateUrl.startsWith("api/", ignoreCase = true) -> {
          "$cleanBase/${candidateUrl.replace(" ", "%20")}"
        }
        candidateUrl.startsWith("/") -> {
          "$cleanBase${candidateUrl.replace(" ", "%20")}"
        }
        else -> {
          "$cleanBase/api/images/${encodeImageKeyForRoute(candidateUrl)}"
        }
      }
    }

    val candidateKey = imageKey?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (candidateKey.startsWith("https://", ignoreCase = true) ||
      candidateKey.startsWith("http://", ignoreCase = true)
    ) {
      return candidateKey.replace(" ", "%20")
    }
    return "$cleanBase/api/images/${encodeImageKeyForRoute(candidateKey)}"
  }

  fun PropertyImageDto.toPhotoRecordOrNull(
    fallbackOrder: Int,
    baseUrl: String = DwelloNetworkConfig.BASE_URL
  ): PropertyPhotoRecord? {
    val cleanKey = resolvedImageKey()
    val resolvedUrl = resolvePropertyImageUrl(
      rawUrl = resolvedRawUrl(),
      imageKey = cleanKey,
      baseUrl = baseUrl
    ) ?: return null

    return PropertyPhotoRecord(
      id = id?.takeIf { it.isNotBlank() },
      imageKey = cleanKey,
      imageUrl = resolvedUrl,
      displayOrder = resolvedDisplayOrder() ?: fallbackOrder
    )
  }

  fun PropertyDto.toPropertyItem(
    images: List<PropertyImageDto> = emptyList(),
    baseUrl: String = DwelloNetworkConfig.BASE_URL
  ): PropertyItem {
    val effectiveType = property_type.takeIf { it.isNotBlank() } ?: propertyType.orEmpty().ifBlank { "self_contained" }
    val effectiveRent = if (rent_amount > 0L) rent_amount else (rentAmount ?: rent_amount)
    val effectivePeriod = rent_period.takeIf { it.isNotBlank() } ?: rentPeriod.orEmpty().ifBlank { "yearly" }
    val effectiveFullAddress = full_address ?: fullAddress ?: property_address ?: propertyAddress
    val effectiveModeration = moderation_status ?: moderationStatus ?: status
    val effectiveAvailability = availability_status ?: availabilityStatus
    val effectiveRejection = rejection_reason ?: rejectionReason
    val effectiveCreatedAt = created_at ?: createdAt
    val effectiveUpdatedAt = (updated_at ?: updatedAt)?.trim()?.takeIf { it.isNotEmpty() }
      ?: effectiveCreatedAt?.trim().orEmpty()
    val effectiveLandlordId = landlord_id ?: landlordId.orEmpty()
    val effectiveLandlordName = landlord_name ?: landlordName
    val effectiveLandlordPhone = landlord_phone ?: landlordPhone
    val effectiveLandlordEmail = landlord_email ?: landlordEmail

    val displayType = PropertyTypeSlugMapper.toDisplayLabel(effectiveType)
    val period = if (effectivePeriod.equals("monthly", ignoreCase = true)) {
      RentalPeriod.MONTHLY
    } else {
      RentalPeriod.YEARLY
    }

    val isAvailableFlag = (available ?: true) &&
      (effectiveAvailability.isNullOrBlank() || effectiveAvailability.equals("available", ignoreCase = true)) &&
      !effectiveModeration.equals("unavailable", ignoreCase = true)

    val status = when {
      !isAvailableFlag -> PropertyApprovalStatus.UNAVAILABLE
      effectiveModeration.equals("approved", ignoreCase = true) -> PropertyApprovalStatus.APPROVED
      effectiveModeration.equals("rejected", ignoreCase = true) -> PropertyApprovalStatus.REJECTED
      else -> PropertyApprovalStatus.PENDING_APPROVAL
    }

    val availabilityLabel = when (status) {
      PropertyApprovalStatus.UNAVAILABLE -> "Unavailable / Occupied"
      PropertyApprovalStatus.APPROVED -> "Available for Inspection"
      PropertyApprovalStatus.REJECTED -> "Listing Not Approved"
      PropertyApprovalStatus.PENDING_APPROVAL -> "Under Review by HOMEPADI"
    }

    val formattedDate = effectiveCreatedAt?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
      raw.substringBefore("T").ifBlank { raw }
    } ?: "Submitted"

    val parsedSpecs = PropertySpecificationsCodec.parse(description)
    val cleanDescription = parsedSpecs.cleanDescription.ifBlank { description }

    val note = listOfNotNull(
      landmark?.trim()?.takeIf { it.isNotEmpty() },
      effectiveFullAddress?.trim()?.takeIf { it.isNotEmpty() }
    ).firstOrNull() ?: if (neighbourhood.isNotBlank()) "$neighbourhood, Benin City" else "Benin City"

    // Prefer detailed imageRecords (with id, imageKey, displayOrder) over bare string URL arrays in `images`
    val rawImageDtos = when {
      images.isNotEmpty() -> images
      this.imageRecords.isNotEmpty() -> this.imageRecords
      this.property_images.isNotEmpty() -> this.property_images
      this.propertyImages.isNotEmpty() -> this.propertyImages
      this.images.isNotEmpty() -> this.images
      else -> emptyList()
    }

    val effectiveCoverUrl = cover_image_url ?: coverImageUrl
      ?: primary_image_url ?: primaryImageUrl
      ?: image_url ?: imageUrl
      ?: thumbnail_url ?: thumbnailUrl
    val effectiveCoverKey = cover_image_key ?: coverImageKey ?: image_key ?: imageKey

    val orderedRecords = rawImageDtos
      .withIndex()
      .sortedWith(compareBy({ it.value.resolvedDisplayOrder() ?: Int.MAX_VALUE }, { it.index }))
      .mapNotNull { (idx, dto) -> dto.toPhotoRecordOrNull(fallbackOrder = idx, baseUrl = baseUrl) }
      .distinctBy { it.imageUrl }
      .ifEmpty {
        val coverUrl = resolvePropertyImageUrl(
          rawUrl = effectiveCoverUrl,
          imageKey = effectiveCoverKey,
          baseUrl = baseUrl
        )
        if (coverUrl != null) {
          listOf(
            PropertyPhotoRecord(
              id = null,
              imageKey = effectiveCoverKey,
              imageUrl = coverUrl,
              displayOrder = 0
            )
          )
        } else {
          emptyList()
        }
      }

    val imageUrls = orderedRecords.map { it.imageUrl }

    val fallbackRes = when (effectiveType.lowercase(Locale.ROOT)) {
      "duplex", "detached_house", "3_bedroom", "penthouse", "terrace" -> R.drawable.img_benin_house_modern_1794407034302
      "2_bedroom", "apartment", "semi_detached" -> R.drawable.img_benin_house_interior
      "mini_flat", "studio" -> R.drawable.img_benin_flat_interior_1794407048683
      else -> R.drawable.img_benin_house_exterior
    }

    val periodText = if (period == RentalPeriod.MONTHLY) "Monthly" else "1 Year"

    val inferredFacilities = if (parsedSpecs.amenities.isNotEmpty()) {
      parsedSpecs.amenities
    } else {
      buildList {
        if (description.contains("water", ignoreCase = true)) add("Water")
        if (description.contains("borehole", ignoreCase = true)) add("Borehole / Clean Water")
        if (description.contains("electricity", ignoreCase = true) || description.contains("prepaid", ignoreCase = true) || description.contains("power", ignoreCase = true)) add("24/7 Power Supply")
        if (description.contains("parking", ignoreCase = true)) add("Parking Space")
        if (description.contains("security", ignoreCase = true) || description.contains("gate", ignoreCase = true)) add("Security / Gatehouse")
        if (description.contains("kitchen", ignoreCase = true)) add("Fitted Kitchen")
        if (isEmpty()) add("Verified Benin City Listing")
      }
    }

    return PropertyItem(
      id = id,
      titleEn = title,
      titlePidgin = title,
      categoryEn = displayType,
      categoryPidgin = displayType,
      area = neighbourhood.ifBlank { "Benin City" },
      priceNaira = effectiveRent,
      priceFormatted = formatNaira(effectiveRent),
      rentalPeriod = period,
      bedrooms = bedrooms.coerceAtLeast(0),
      bathrooms = bathrooms.coerceAtLeast(0),
      isGated = description.contains("gate", ignoreCase = true) || description.contains("security", ignoreCase = true),
      hasBorehole = description.contains("water", ignoreCase = true) || description.contains("borehole", ignoreCase = true),
      hasPrepaidMeter = description.contains("prepaid", ignoreCase = true) || description.contains("power", ignoreCase = true) || description.contains("electricity", ignoreCase = true),
      landlordName = effectiveLandlordName?.trim()?.takeIf { it.isNotEmpty() } ?: "Verified Property Owner",
      landlordRoleEn = "Property Owner",
      landlordRolePidgin = "House Owner",
      landlordId = effectiveLandlordId,
      landlordPhone = effectiveLandlordPhone,
      landlordEmail = effectiveLandlordEmail,
      phoneContact = effectiveLandlordPhone?.takeIf { it.isNotBlank() } ?: DwelloSupportConfig.SUPPORT_PHONE,
      descriptionEn = cleanDescription,
      descriptionPidgin = cleanDescription,
      rawDescription = description,
      rentalCategory = parsedSpecs.rentalCategory,
      stateName = parsedSpecs.state,
      cityArea = parsedSpecs.cityArea,
      cautionDeposit = parsedSpecs.cautionDeposit,
      otherCharges = parsedSpecs.otherCharges,
      neighborhoodNote = note,
      fullAddress = effectiveFullAddress?.trim().orEmpty(),
      landmark = landmark?.trim().orEmpty(),
      imageResId = fallbackRes,
      imageResList = listOf(fallbackRes),
      photoUris = imageUrls,
      serverImages = orderedRecords,
      facilities = inferredFacilities,
      rentalTerms = "$periodText rent term. Physical inspection coordinated through HOMEPADI.",
      availabilityStatus = availabilityLabel,
      isAvailable = isAvailableFlag,
      approvalStatus = status,
      rejectionReason = effectiveRejection?.takeIf { it.isNotBlank() },
      createdAtDisplay = formattedDate,
      updatedAt = effectiveUpdatedAt,
      isDemonstrationData = false
    )
  }

  fun EnquiryDto.toEnquiryItem(): EnquiryItem {
    val normalizedStatus = EnquiryStatus.fromApiValue(status)
    val (labelEn, labelPidgin) = when (normalizedStatus) {
      EnquiryStatus.NEW -> "New Enquiry" to "New Enquiry"
      EnquiryStatus.CONTACTED -> "Contacted" to "HOMEPADI Don Contact"
      EnquiryStatus.CLOSED -> "Closed" to "Don Close"
    }

    val resolvedTitle = property_title?.takeIf { it.isNotBlank() }
      ?: propertyTitle?.takeIf { it.isNotBlank() }
      ?: "HOMEPADI Property Listing"
    val resolvedArea = neighbourhood?.takeIf { it.isNotBlank() }
      ?: property_address?.takeIf { it.isNotBlank() }
      ?: propertyAddress?.takeIf { it.isNotBlank() }
      ?: "Benin City"
    val resolvedRent = rent_amount ?: rentAmount

    return EnquiryItem(
      id = id,
      propertyId = property_id ?: propertyId.orEmpty(),
      propertyTitle = resolvedTitle,
      propertyArea = resolvedArea,
      propertyPrice = resolvedRent?.let { formatNaira(it) } ?: "",
      tenantName = (tenant_name ?: tenantName)?.takeIf { it.isNotBlank() } ?: "HOMEPADI Tenant",
      tenantPhone = (tenant_phone ?: tenantPhone).orEmpty(),
      tenantEmail = tenant_email ?: tenantEmail,
      preferredInspectionDate = (preferred_inspection_date ?: preferredInspectionDate)?.takeIf { it.isNotBlank() } ?: "Flexible",
      message = (message ?: notes)?.trim().orEmpty(),
      createdAt = (created_at ?: createdAt)?.trim().orEmpty(),
      status = normalizedStatus,
      statusEn = labelEn,
      statusPidgin = labelPidgin
    )
  }
}

open class DwelloRepository(
  private val apiService: DwelloApiService,
  private val tokenStore: SessionTokenStore,
  private val imageDataSource: PropertyImageDataSource = InMemoryPropertyImageDataSource(),
  private val confirmedImagesStore: ConfirmedPropertyImagesStore = InMemoryConfirmedPropertyImagesStore()
) {

  val admin: HomepadiAdminRepository by lazy {
    HomepadiAdminRepository(apiService = apiService, imageDataSource = imageDataSource)
  }

  fun getConfirmedImagesForProperty(userId: String, propertyId: String): List<PropertyPhotoRecord> {
    return confirmedImagesStore.getConfirmedImages(userId, propertyId)
  }

  fun saveConfirmedImagesForProperty(
    userId: String,
    propertyId: String,
    images: List<PropertyPhotoRecord>
  ) {
    confirmedImagesStore.saveConfirmedImages(userId, propertyId, images)
  }

  fun removeConfirmedImagesForProperty(userId: String, propertyId: String) {
    confirmedImagesStore.removeConfirmedImages(userId, propertyId)
  }

  fun hasStoredSession(): Boolean {
    return !tokenStore.getSessionToken().isNullOrBlank()
  }

  fun clearLocalSession() {
    tokenStore.clearSession()
  }

  suspend fun restoreSession(): DwelloApiResult<AuthenticatedUser> {
    if (!hasStoredSession()) {
      return DwelloApiResult.Error("No active session.", httpCode = 401, isUnauthorized = true)
    }
    return safeApiCall(
      call = { apiService.getCurrentUser() },
      onSuccess = { body ->
        val dto = body.user
        val mapped = dto?.let { with(DwelloMappers) { it.toAuthenticatedUserOrNull() } }
        if (mapped == null) {
          tokenStore.clearSession()
          val roleDesc = dto?.role?.trim()?.takeIf { it.isNotEmpty() } ?: "missing"
          DwelloApiResult.Error(
            message = if (dto != null) {
              "Account verification required: account role '$roleDesc' is not valid. Please sign in with a verified HOMEPADI account."
            } else {
              "Unable to verify your HOMEPADI account details. Please log in again."
            },
            httpCode = 403,
            isUnauthorized = false
          )
        } else {
          DwelloApiResult.Success(mapped, body.message)
        }
      }
    ).also { result ->
      if (result is DwelloApiResult.Error && result.isUnauthorized) {
        tokenStore.clearSession()
      }
    }
  }

  suspend fun updateCurrentUser(
    fullName: String,
    phone: String,
    email: String?
  ): DwelloApiResult<AuthenticatedUser> {
    return safeApiCall(
      call = {
        apiService.updateCurrentUser(
          UpdateMeRequest(
            full_name = fullName.trim(),
            phone = phone.trim(),
            email = email?.trim()?.takeIf { it.isNotEmpty() }
          )
        )
      },
      onSuccess = { body ->
        val mapped = body.user?.let { with(DwelloMappers) { it.toAuthenticatedUserOrNull() } }
        if (mapped == null) {
          DwelloApiResult.Error(body.message ?: "Profile updated without user payload.")
        } else {
          DwelloApiResult.Success(mapped, body.message ?: "Profile updated successfully.")
        }
      }
    )
  }

  suspend fun registerWithOtp(
    fullName: String,
    normalizedPhone: String,
    email: String,
    passwordChars: CharArray,
    role: AuthAccountRole
  ): RegistrationOutcome {
    val passwordStr = String(passwordChars)
    return try {
      val roleStr = when (role) {
        AuthAccountRole.TENANT -> "tenant"
        AuthAccountRole.LANDLORD -> "landlord"
        AuthAccountRole.ADMIN -> "tenant"
      }
      val regResult = safeApiCall(
        call = {
          apiService.register(
            RegisterRequest(
              full_name = fullName.trim(),
              phone = normalizedPhone,
              email = email.trim().lowercase(Locale.ROOT),
              password = passwordStr,
              role = roleStr,
              require_email_otp = true,
              platform = "android"
            )
          )
        },
        onSuccess = { body -> DwelloApiResult.Success(body, body.message) }
      )

      when (regResult) {
        is DwelloApiResult.Error -> RegistrationOutcome.Error(regResult.message)
        is DwelloApiResult.Success -> {
          val body = regResult.data
          val needsOtp = body.requiresEmailVerification ?: true
          val resolvedEmail = body.email?.trim()?.takeIf { it.isNotEmpty() } ?: email.trim().lowercase(Locale.ROOT)
          if (needsOtp) {
            RegistrationOutcome.RequiresOtpVerification(
              email = resolvedEmail,
              message = body.message ?: "Account created. Enter the 6-digit verification code sent to $resolvedEmail."
            )
          } else {
            when (val loginRes = loginInternal(normalizedPhone, passwordStr)) {
              is LoginOutcome.Authenticated -> RegistrationOutcome.Authenticated(
                loginRes.user,
                loginRes.message ?: "Account created! Welcome to HOMEPADI."
              )
              is LoginOutcome.RequiresEmailVerification -> RegistrationOutcome.RequiresOtpVerification(
                email = loginRes.email,
                message = loginRes.message
              )
              is LoginOutcome.Error -> RegistrationOutcome.Error(loginRes.message)
            }
          }
        }
      }
    } finally {
      passwordChars.fill('\u0000')
    }
  }

  /**
   * Preserves legacy registration + auto-login path used by existing unit tests.
   */
  suspend fun registerAndLogin(
    fullName: String,
    normalizedPhone: String,
    email: String?,
    passwordChars: CharArray,
    role: AuthAccountRole
  ): DwelloApiResult<AuthenticatedUser> {
    val passwordStr = String(passwordChars)
    return try {
      val roleStr = when (role) {
        AuthAccountRole.TENANT -> "tenant"
        AuthAccountRole.LANDLORD -> "landlord"
        AuthAccountRole.ADMIN -> "tenant"
      }
      val regResult = safeApiCall(
        call = {
          apiService.register(
            RegisterRequest(
              full_name = fullName.trim(),
              phone = normalizedPhone,
              email = email?.trim()?.takeIf { it.isNotEmpty() },
              password = passwordStr,
              role = roleStr,
              require_email_otp = false,
              platform = "android"
            )
          )
        },
        onSuccess = { body ->
          DwelloApiResult.Success(body.message ?: "Registration successful", body.message)
        }
      )

      when (regResult) {
        is DwelloApiResult.Error -> regResult
        is DwelloApiResult.Success -> {
          when (val res = loginInternal(normalizedPhone, passwordStr)) {
            is LoginOutcome.Authenticated -> DwelloApiResult.Success(res.user, res.message)
            is LoginOutcome.RequiresEmailVerification -> DwelloApiResult.Error(res.message)
            is LoginOutcome.Error -> DwelloApiResult.Error(res.message, isUnauthorized = res.isUnauthorized)
          }
        }
      }
    } finally {
      passwordChars.fill('\u0000')
    }
  }

  suspend fun loginWithOutcome(
    identifier: String,
    passwordChars: CharArray
  ): LoginOutcome {
    val passwordStr = String(passwordChars)
    return try {
      loginInternal(identifier, passwordStr)
    } finally {
      passwordChars.fill('\u0000')
    }
  }

  suspend fun login(
    normalizedPhone: String,
    passwordChars: CharArray
  ): DwelloApiResult<AuthenticatedUser> {
    return when (val outcome = loginWithOutcome(normalizedPhone, passwordChars)) {
      is LoginOutcome.Authenticated -> DwelloApiResult.Success(outcome.user, outcome.message)
      is LoginOutcome.RequiresEmailVerification -> DwelloApiResult.Error(outcome.message)
      is LoginOutcome.Error -> DwelloApiResult.Error(outcome.message, isUnauthorized = outcome.isUnauthorized)
    }
  }

  private suspend fun loginInternal(
    identifier: String,
    password: String
  ): LoginOutcome {
    val cleanId = identifier.trim()
    val isEmail = cleanId.contains("@")
    val request = LoginRequest(
      identifier = cleanId,
      phone = if (isEmail) null else cleanId,
      email = if (isEmail) cleanId.lowercase(Locale.ROOT) else null,
      password = password
    )
    return try {
      val response = apiService.login(request)
      if (response.isSuccessful) {
        val body = response.body() ?: return LoginOutcome.Error("Empty response from server.")
        if (body.requiresEmailVerification == true) {
          val targetEmail = body.email?.trim()?.takeIf { it.isNotEmpty() } ?: cleanId
          return LoginOutcome.RequiresEmailVerification(
            email = targetEmail,
            message = body.message ?: "Please verify your email address with the 6-digit code sent to you."
          )
        }
        val token = body.token
        val userDto = body.user
        val mappedUser = userDto?.let { with(DwelloMappers) { it.toAuthenticatedUserOrNull() } }
        if (token.isNullOrBlank() || mappedUser == null) {
          tokenStore.clearSession()
          val msg = if (userDto != null && mappedUser == null) {
            val roleDesc = userDto.role.trim().ifEmpty { "missing" }
            "Account verification required: account role '$roleDesc' is not valid. Please use a verified HOMEPADI account."
          } else {
            body.message ?: body.error ?: "Login succeeded without valid session credentials."
          }
          LoginOutcome.Error(msg)
        } else {
          tokenStore.saveSessionToken(token, body.expires_at)
          LoginOutcome.Authenticated(mappedUser, body.message)
        }
      } else {
        val rawErr = runCatching { response.errorBody()?.string() }.getOrNull()
        val json = rawErr?.let { runCatching { JSONObject(it) }.getOrNull() }
        if (json?.optBoolean("requiresEmailVerification", false) == true) {
          val emailVal = json.optString("email").takeIf { it.isNotBlank() } ?: cleanId
          val msg = json.optString("message").takeIf { it.isNotBlank() }
            ?: "Please verify your email address before signing in."
          return LoginOutcome.RequiresEmailVerification(emailVal, msg)
        }
        val parsedMsg = json?.optString("message")?.takeIf { it.isNotBlank() }
          ?: json?.optString("error")?.takeIf { it.isNotBlank() }
          ?: parseErrorMessage(response)
        LoginOutcome.Error(parsedMsg, isUnauthorized = response.code() == 401)
      }
    } catch (_: IOException) {
      LoginOutcome.Error("Network error: please check your internet connection and try again.")
    } catch (e: Exception) {
      LoginOutcome.Error(e.message ?: "Unable to sign in right now.")
    }
  }

  suspend fun verifyEmailOtp(email: String, code: String): OtpChallengeResult {
    return safeApiCall(
      call = { apiService.verifyEmailOtp(VerifyEmailOtpRequest(email.trim().lowercase(Locale.ROOT), code.trim())) },
      onSuccess = { body ->
        val token = body.token
        val user = body.user?.let { with(DwelloMappers) { it.toAuthenticatedUserOrNull() } }
        if (!token.isNullOrBlank() && user != null) {
          tokenStore.saveSessionToken(token, body.expires_at)
          DwelloApiResult.Success(
            OtpChallengeResult(
              success = true,
              authenticatedUser = user,
              message = body.message ?: "Email verified! Welcome to HOMEPADI."
            )
          )
        } else {
          DwelloApiResult.Success(
            OtpChallengeResult(
              success = true,
              authenticatedUser = null,
              message = body.message ?: "Email verified! Please sign in."
            )
          )
        }
      }
    ).let {
      when (it) {
        is DwelloApiResult.Success -> it.data
        is DwelloApiResult.Error -> OtpChallengeResult(false, message = it.message)
      }
    }
  }

  suspend fun resendEmailOtp(email: String, purpose: String = "register_verify"): OtpChallengeResult {
    return safeApiCall(
      call = { apiService.resendEmailOtp(ResendEmailOtpRequest(email.trim().lowercase(Locale.ROOT), purpose)) },
      onSuccess = { body ->
        DwelloApiResult.Success(
          OtpChallengeResult(
            success = true,
            message = body.message ?: "A new 6-digit verification code has been sent to your email.",
            cooldownSeconds = body.cooldownSeconds
          )
        )
      }
    ).let {
      when (it) {
        is DwelloApiResult.Success -> it.data
        is DwelloApiResult.Error -> OtpChallengeResult(false, message = it.message)
      }
    }
  }

  suspend fun forgotPassword(email: String): OtpChallengeResult {
    return safeApiCall(
      call = { apiService.forgotPassword(ForgotPasswordRequest(email.trim().lowercase(Locale.ROOT))) },
      onSuccess = { body ->
        DwelloApiResult.Success(
          OtpChallengeResult(
            success = true,
            message = body.message ?: "If an active account matches that email, a 6-digit reset code has been sent.",
            cooldownSeconds = body.cooldownSeconds
          )
        )
      }
    ).let {
      when (it) {
        is DwelloApiResult.Success -> it.data
        is DwelloApiResult.Error -> OtpChallengeResult(false, message = it.message)
      }
    }
  }

  suspend fun verifyResetOtp(email: String, code: String): OtpChallengeResult {
    return safeApiCall(
      call = { apiService.verifyResetOtp(VerifyResetOtpRequest(email.trim().lowercase(Locale.ROOT), code.trim())) },
      onSuccess = { body ->
        DwelloApiResult.Success(
          OtpChallengeResult(
            success = true,
            message = body.message ?: "Code confirmed. Choose your new password."
          )
        )
      }
    ).let {
      when (it) {
        is DwelloApiResult.Success -> it.data
        is DwelloApiResult.Error -> OtpChallengeResult(false, message = it.message)
      }
    }
  }

  suspend fun resetPassword(email: String, code: String, newPassword: String): OtpChallengeResult {
    return safeApiCall(
      call = { apiService.resetPassword(ResetPasswordRequest(email.trim().lowercase(Locale.ROOT), code.trim(), newPassword)) },
      onSuccess = { body ->
        DwelloApiResult.Success(
          OtpChallengeResult(
            success = true,
            message = body.message ?: "Your password has been updated. Please sign in with your new password."
          )
        )
      }
    ).let {
      when (it) {
        is DwelloApiResult.Success -> it.data
        is DwelloApiResult.Error -> OtpChallengeResult(false, message = it.message)
      }
    }
  }

  suspend fun logout(): DwelloApiResult<Unit> {
    val hasToken = hasStoredSession()
    val remoteResult = if (hasToken) {
      safeApiCall(
        call = { apiService.logout() },
        onSuccess = { body -> DwelloApiResult.Success(Unit, body.message) }
      )
    } else {
      DwelloApiResult.Success(Unit)
    }
    tokenStore.clearSession()
    return remoteResult
  }

  suspend fun getApprovedProperties(
    search: String? = null,
    neighbourhood: String? = null,
    propertyType: String? = null,
    minRent: Long? = null,
    maxRent: Long? = null,
    bedrooms: Int? = null,
    bathrooms: Int? = null,
    rentPeriod: String? = null,
    sort: String? = null
  ): DwelloApiResult<List<PropertyItem>> {
    val listResult = safeApiCall(
      call = {
        apiService.getApprovedProperties(
          search = search?.trim()?.takeIf { it.isNotEmpty() },
          neighbourhood = neighbourhood?.trim()?.takeIf { it.isNotEmpty() },
          propertyType = propertyType?.trim()?.takeIf { it.isNotEmpty() },
          minRent = minRent?.takeIf { it > 0L },
          maxRent = maxRent?.takeIf { it > 0L },
          bedrooms = bedrooms?.takeIf { it > 0 },
          bathrooms = bathrooms?.takeIf { it > 0 },
          rentPeriod = rentPeriod?.trim()?.takeIf { it.isNotEmpty() },
          sort = sort?.trim()?.takeIf { it.isNotEmpty() }
        )
      },
      onSuccess = { body ->
        val raw = body.properties.ifEmpty { body.items }
        val mapped = raw
          .map { with(DwelloMappers) { it.toPropertyItem() } }
          .filter { it.approvalStatus == PropertyApprovalStatus.APPROVED && it.isAvailable }
        DwelloApiResult.Success(mapped, body.message)
      }
    )
    return when (listResult) {
      is DwelloApiResult.Success -> {
        DwelloApiResult.Success(hydrateMissingImagesIfNeeded(listResult.data), listResult.message)
      }
      is DwelloApiResult.Error -> listResult
    }
  }

  suspend fun getPropertyDetails(propertyId: String): DwelloApiResult<PropertyItem> {
    return safeApiCall(
      call = { apiService.getPropertyById(propertyId) },
      onSuccess = { body ->
        val propDto = body.property ?: body.listing
        if (propDto == null) {
          DwelloApiResult.Error(body.message ?: "Property not found.")
        } else {
          val item = with(DwelloMappers) { propDto.toPropertyItem(body.images) }
          DwelloApiResult.Success(item, body.message)
        }
      }
    )
  }

  suspend fun getLandlordPropertyDetails(propertyId: String): DwelloApiResult<PropertyItem> {
    val landlordRes = safeApiCall(
      call = { apiService.getLandlordPropertyById(propertyId) },
      onSuccess = { body ->
        val propDto = body.property ?: body.listing
        if (propDto == null) DwelloApiResult.Error("Property not found.")
        else DwelloApiResult.Success(with(DwelloMappers) { propDto.toPropertyItem(body.images) }, body.message)
      }
    )
    if (landlordRes is DwelloApiResult.Success) return landlordRes
    return getPropertyDetails(propertyId)
  }

  suspend fun getFavourites(): DwelloApiResult<List<PropertyItem>> {
    val favResult = safeApiCall(
      call = { apiService.getFavourites() },
      onSuccess = { body ->
        val raw = body.properties.ifEmpty { body.favourites }.ifEmpty { body.items }
        val mapped = raw.map { with(DwelloMappers) { it.toPropertyItem() } }
        DwelloApiResult.Success(mapped, body.message)
      }
    )
    return when (favResult) {
      is DwelloApiResult.Success -> {
        DwelloApiResult.Success(hydrateMissingImagesIfNeeded(favResult.data), favResult.message)
      }
      is DwelloApiResult.Error -> favResult
    }
  }

  suspend fun addFavourite(propertyId: String): DwelloApiResult<String> {
    return safeApiCall(
      call = { apiService.addFavourite(propertyId) },
      onSuccess = { body ->
        DwelloApiResult.Success(body.message ?: "Property added to favourites", body.message)
      }
    )
  }

  suspend fun removeFavourite(propertyId: String): DwelloApiResult<String> {
    return safeApiCall(
      call = { apiService.removeFavourite(propertyId) },
      onSuccess = { body ->
        DwelloApiResult.Success(body.message ?: "Favourite removed", body.message)
      }
    )
  }

  suspend fun submitEnquiry(
    propertyId: String,
    message: String?,
    preferredInspectionDate: String?
  ): DwelloApiResult<String> {
    return safeApiCall(
      call = {
        apiService.submitEnquiry(
          CreateEnquiryRequest(
            property_id = propertyId,
            message = message?.trim()?.takeIf { it.isNotEmpty() },
            preferred_inspection_date = preferredInspectionDate?.trim()?.takeIf { it.isNotEmpty() }
          )
        )
      },
      onSuccess = { body ->
        DwelloApiResult.Success(
          data = body.enquiry_id ?: "",
          message = body.message ?: "Enquiry submitted successfully."
        )
      }
    )
  }

  suspend fun getTenantEnquiries(): DwelloApiResult<List<EnquiryItem>> {
    return safeApiCall(
      call = { apiService.getTenantEnquiries() },
      onSuccess = { body ->
        val raw = body.enquiries.ifEmpty { body.items }
        val mapped = raw.map { with(DwelloMappers) { it.toEnquiryItem() } }
        DwelloApiResult.Success(mapped, body.message)
      }
    )
  }

  // --- TENANT MANUAL PAYMENTS & VIRTUAL ACCOUNT ---

  suspend fun submitManualPayment(
    propertyId: String,
    amountNaira: Long,
    isPartial: Boolean,
    paymentPurpose: String,
    transactionReference: String,
    receiptUriString: String,
    receiptMimeType: String?,
    receiptFileName: String?
  ): DwelloApiResult<PaymentRecord> {
    val prepared = imageDataSource.readReceiptForUpload(receiptUriString, receiptMimeType, receiptFileName)
      .getOrElse { err ->
        return DwelloApiResult.Error(err.message ?: "Unable to read payment receipt file.")
      }
    val textPlain = "text/plain".toMediaType()
    val mediaType = prepared.mimeType.toMediaTypeOrNull() ?: "application/octet-stream".toMediaType()
    val receiptPart = MultipartBody.Part.createFormData(
      "receipt",
      prepared.fileName,
      prepared.bytes.toRequestBody(mediaType)
    )
    return safeApiCall(
      call = {
        apiService.submitManualPayment(
          propertyId = propertyId.toRequestBody(textPlain),
          amount = amountNaira.toString().toRequestBody(textPlain),
          isPartial = (if (isPartial) "true" else "false").toRequestBody(textPlain),
          paymentPurpose = paymentPurpose.trim().toRequestBody(textPlain),
          transactionReference = transactionReference.trim().toRequestBody(textPlain),
          receipt = receiptPart
        )
      },
      onSuccess = { body ->
        val dto = body.payment
        if (dto == null) {
          DwelloApiResult.Error(body.message ?: "Payment submitted without record.")
        } else {
          DwelloApiResult.Success(
            with(HomepadiExtendedMappers) { dto.toPaymentRecord() },
            body.message ?: "Payment receipt submitted. Awaiting verification."
          )
        }
      }
    )
  }

  suspend fun getTenantPayments(): DwelloApiResult<List<PaymentRecord>> {
    return safeApiCall(
      call = { apiService.getTenantPayments() },
      onSuccess = { body ->
        val list = body.payments.ifEmpty { body.items }
        DwelloApiResult.Success(list.map { with(HomepadiExtendedMappers) { it.toPaymentRecord() } }, body.message)
      }
    )
  }

  suspend fun downloadPaymentReceipt(paymentId: String, isAdmin: Boolean = false): DwelloApiResult<PaymentReceiptDownload> {
    return try {
      val response = if (isAdmin) {
        apiService.downloadAdminPaymentReceipt(paymentId)
      } else {
        apiService.downloadPaymentReceipt(paymentId)
      }
      if (response.isSuccessful) {
        val body = response.body() ?: return DwelloApiResult.Error("Empty receipt response.")
        val mime = response.headers()["Content-Type"] ?: "application/octet-stream"
        val cd = response.headers()["Content-Disposition"].orEmpty()
        val ext = when {
          mime.contains("pdf", ignoreCase = true) -> "pdf"
          mime.contains("png", ignoreCase = true) -> "png"
          else -> "jpg"
        }
        val match = Regex("filename=\"?([^\"]+)\"?", RegexOption.IGNORE_CASE).find(cd)
        val fileName = match?.groupValues?.getOrNull(1) ?: "homepadi-receipt-$paymentId.$ext"
        DwelloApiResult.Success(PaymentReceiptDownload(fileName, mime, body.bytes()))
      } else {
        DwelloApiResult.Error(parseErrorMessage(response), httpCode = response.code(), isUnauthorized = response.code() == 401)
      }
    } catch (_: IOException) {
      DwelloApiResult.Error("Network error loading receipt.")
    } catch (e: Exception) {
      DwelloApiResult.Error(e.message ?: "Could not load payment receipt.")
    }
  }

  suspend fun getTenantRentPayments(): DwelloApiResult<TenantRentPaymentsDashboard> {
    return safeApiCall(
      call = { apiService.getTenantRentPayments() },
      onSuccess = { body ->
        DwelloApiResult.Success(
          TenantRentPaymentsDashboard(
            providerStatus = with(HomepadiExtendedMappers) { body.providerStatus.toDomain() },
            transferInstructions = with(HomepadiExtendedMappers) { body.transferInstructions.toDomain() },
            virtualAccount = body.virtualAccount?.let { with(HomepadiExtendedMappers) { it.toDomain() } },
            commissionPreview = body.commissionPreview?.let { with(HomepadiExtendedMappers) { it.toDomain() } },
            obligations = body.obligations.map { with(HomepadiExtendedMappers) { it.toDomain() } },
            payments = body.payments.map { with(HomepadiExtendedMappers) { it.toDomain() } },
            notifications = body.notifications.map { with(HomepadiExtendedMappers) { it.toDomain() } }
          )
        )
      }
    )
  }

  suspend fun requestTenantVirtualAccount(): DwelloApiResult<VirtualAccountInfo> {
    return safeApiCall(
      call = { apiService.requestTenantVirtualAccount() },
      onSuccess = { body ->
        val va = body.virtualAccount
        if (va == null) {
          DwelloApiResult.Error(body.message ?: "Virtual account provisioning pending.")
        } else {
          DwelloApiResult.Success(
            with(HomepadiExtendedMappers) { va.toDomain() },
            body.message ?: "Dedicated rent account ready."
          )
        }
      }
    )
  }

  suspend fun getTenantRentReceipt(receiptId: String): DwelloApiResult<OfficialRentReceipt> {
    return safeApiCall(
      call = { apiService.getTenantRentReceipt(receiptId) },
      onSuccess = { body ->
        val dto = body.receipt ?: return@safeApiCall DwelloApiResult.Error("Receipt not found.")
        DwelloApiResult.Success(with(HomepadiExtendedMappers) { dto.toDomain() })
      }
    )
  }

  // --- LANDLORD PROPERTIES, PHOTOS, ENQUIRIES & EARNINGS ---

  suspend fun createProperty(
    title: String,
    propertyTypeDisplay: String,
    bedrooms: Int,
    bathrooms: Int,
    rentAmount: Long,
    rentalPeriod: RentalPeriod,
    description: String,
    neighbourhood: String,
    fullAddress: String,
    landmark: String?
  ): DwelloApiResult<String> {
    return safeApiCall(
      call = {
        apiService.createProperty(
          CreatePropertyRequest(
            title = title.trim(),
            property_type = PropertyTypeSlugMapper.toApiSlug(propertyTypeDisplay),
            bedrooms = bedrooms.coerceAtLeast(1),
            bathrooms = bathrooms.coerceAtLeast(1),
            rent_amount = rentAmount,
            rent_period = if (rentalPeriod == RentalPeriod.MONTHLY) "monthly" else "yearly",
            description = description.trim(),
            neighbourhood = neighbourhood.trim(),
            full_address = fullAddress.trim(),
            landmark = landmark?.trim()?.takeIf { it.isNotEmpty() }
          )
        )
      },
      onSuccess = { body ->
        val propId = (body.property_id ?: body.id)?.trim().orEmpty()
        if (propId.isEmpty()) {
          DwelloApiResult.Error(body.message ?: "Server created property without returning a property ID.")
        } else {
          DwelloApiResult.Success(
            data = propId,
            message = body.message ?: "Property submitted for HOMEPADI review."
          )
        }
      }
    )
  }

  suspend fun createPropertyWithImages(
    title: String,
    propertyTypeDisplay: String,
    bedrooms: Int,
    bathrooms: Int,
    rentAmount: Long,
    rentalPeriod: RentalPeriod,
    description: String,
    neighbourhood: String,
    fullAddress: String,
    landmark: String?,
    photos: List<SelectedPhotoItem>,
    onUploadProgress: (currentIndex: Int, total: Int) -> Unit = { _, _ -> }
  ): PropertySubmissionResult {
    val createResult = createProperty(
      title = title,
      propertyTypeDisplay = propertyTypeDisplay,
      bedrooms = bedrooms,
      bathrooms = bathrooms,
      rentAmount = rentAmount,
      rentalPeriod = rentalPeriod,
      description = description,
      neighbourhood = neighbourhood,
      fullAddress = fullAddress,
      landmark = landmark
    )

    val propertyId = when (createResult) {
      is DwelloApiResult.Error -> {
        return PropertySubmissionResult.Failure(
          message = createResult.message,
          isUnauthorized = createResult.isUnauthorized
        )
      }
      is DwelloApiResult.Success -> createResult.data
    }

    if (photos.isEmpty()) {
      return PropertySubmissionResult.Success(
        propertyId = propertyId,
        uploadedImages = emptyList(),
        message = createResult.message ?: "Property submitted for HOMEPADI review."
      )
    }

    return uploadRemainingPropertyImages(
      propertyId = propertyId,
      photos = photos,
      startDisplayOrder = 0,
      alreadyUploaded = emptyList(),
      successMessage = createResult.message ?: "Property and photos submitted for HOMEPADI review.",
      onUploadProgress = onUploadProgress
    )
  }

  suspend fun uploadRemainingPropertyImages(
    propertyId: String,
    photos: List<SelectedPhotoItem>,
    startDisplayOrder: Int = 0,
    alreadyUploaded: List<PropertyPhotoRecord> = emptyList(),
    successMessage: String = "Property photos uploaded successfully.",
    onUploadProgress: (currentIndex: Int, total: Int) -> Unit = { _, _ -> }
  ): PropertySubmissionResult {
    val uploaded = alreadyUploaded.toMutableList()
    photos.forEachIndexed { idx, photo ->
      val order = startDisplayOrder + idx
      onUploadProgress(idx + 1, photos.size)
      when (val uploadRes = uploadSinglePropertyImage(propertyId, photo, order)) {
        is DwelloApiResult.Success -> uploaded.add(uploadRes.data)
        is DwelloApiResult.Error -> {
          return PropertySubmissionResult.MetadataSavedUploadFailed(
            propertyId = propertyId,
            uploadedImages = uploaded.toList(),
            remainingPhotos = photos.drop(idx),
            nextDisplayOrder = order,
            message = uploadRes.message,
            isUnauthorized = uploadRes.isUnauthorized
          )
        }
      }
    }
    return PropertySubmissionResult.Success(
      propertyId = propertyId,
      uploadedImages = uploaded.toList(),
      message = successMessage
    )
  }

  suspend fun uploadPropertyImages(
    propertyId: String,
    photos: List<SelectedPhotoItem>,
    startDisplayOrder: Int = 0,
    onUploadProgress: (currentIndex: Int, total: Int) -> Unit = { _, _ -> }
  ): DwelloApiResult<List<PropertyPhotoRecord>> {
    val uploaded = mutableListOf<PropertyPhotoRecord>()
    photos.forEachIndexed { idx, photo ->
      onUploadProgress(idx + 1, photos.size)
      when (val res = uploadSinglePropertyImage(propertyId, photo, startDisplayOrder + idx)) {
        is DwelloApiResult.Success -> uploaded.add(res.data)
        is DwelloApiResult.Error -> return res
      }
    }
    return DwelloApiResult.Success(uploaded)
  }

  suspend fun uploadSinglePropertyImage(
    propertyId: String,
    photo: SelectedPhotoItem,
    displayOrder: Int
  ): DwelloApiResult<PropertyPhotoRecord> {
    val preparedResult = imageDataSource.readImageForUpload(photo, displayOrder)
    val prepared = preparedResult.getOrElse { err ->
      return DwelloApiResult.Error(
        err.message ?: "Unable to read selected image file for upload."
      )
    }

    val primary = executeUploadCall(propertyId, prepared, displayOrder, partFieldName = "image")
    if (primary is DwelloApiResult.Error && primary.httpCode == 400) {
      val msgLower = primary.message.lowercase(Locale.ROOT)
      val alternateField = when {
        msgLower.contains("images") -> "images"
        msgLower.contains("file") -> "file"
        else -> null
      }
      if (alternateField != null) {
        return executeUploadCall(propertyId, prepared, displayOrder, partFieldName = alternateField)
      }
    }
    return primary
  }

  private suspend fun executeUploadCall(
    propertyId: String,
    prepared: PreparedUploadImage,
    displayOrder: Int,
    partFieldName: String
  ): DwelloApiResult<PropertyPhotoRecord> {
    val mediaType = prepared.mimeType.toMediaTypeOrNull() ?: "image/jpeg".toMediaType()
    val fileBody = prepared.bytes.toRequestBody(mediaType)
    val part = MultipartBody.Part.createFormData(partFieldName, prepared.fileName, fileBody)
    val orderBody = displayOrder.toString().toRequestBody("text/plain".toMediaType())

    val firstAttempt = safeApiCall(
      call = { apiService.uploadPropertyImage(propertyId = propertyId, image = part, displayOrder = orderBody) },
      onSuccess = { body ->
        val record = extractUploadedPhotoRecord(body, displayOrder)
        if (record == null) {
          DwelloApiResult.Error(
            body.message ?: body.error ?: "Image upload succeeded without a valid image URL or key."
          )
        } else {
          DwelloApiResult.Success(record, body.message ?: "Image uploaded.")
        }
      }
    )

    if (firstAttempt is DwelloApiResult.Error && firstAttempt.httpCode == null) {
      delay(250L)
      val retryBody = prepared.bytes.toRequestBody(mediaType)
      val retryPart = MultipartBody.Part.createFormData(partFieldName, prepared.fileName, retryBody)
      val retryOrderBody = displayOrder.toString().toRequestBody("text/plain".toMediaType())
      return safeApiCall(
        call = { apiService.uploadPropertyImage(propertyId = propertyId, image = retryPart, displayOrder = retryOrderBody) },
        onSuccess = { body ->
          val record = extractUploadedPhotoRecord(body, displayOrder)
          if (record == null) {
            DwelloApiResult.Error(
              body.message ?: body.error ?: "Image upload succeeded without a valid image URL or key."
            )
          } else {
            DwelloApiResult.Success(record, body.message ?: "Image uploaded.")
          }
        }
      )
    }

    return firstAttempt
  }

  private fun extractUploadedPhotoRecord(
    body: UploadPropertyImageResponse,
    fallbackDisplayOrder: Int
  ): PropertyPhotoRecord? {
    val nested = body.uploaded.firstOrNull()
      ?: body.image
      ?: body.images.firstOrNull { it.resolvedDisplayOrder() == fallbackDisplayOrder }
      ?: body.images.lastOrNull()
    if (nested != null) {
      val mapped = with(DwelloMappers) { nested.toPhotoRecordOrNull(fallbackDisplayOrder) }
      if (mapped != null) return mapped
    }
    val directDto = PropertyImageDto(
      id = body.id,
      property_id = body.property_id ?: body.propertyId,
      image_key = body.image_key ?: body.imageKey,
      image_url = body.image_url ?: body.imageUrl,
      url = body.url,
      display_order = body.display_order ?: body.displayOrder ?: fallbackDisplayOrder,
      created_at = body.created_at ?: body.createdAt
    )
    return with(DwelloMappers) { directDto.toPhotoRecordOrNull(fallbackDisplayOrder) }
  }

  suspend fun deletePropertyImage(
    propertyId: String,
    imageId: String
  ): DwelloApiResult<Unit> {
    return safeApiCall(
      call = { apiService.deletePropertyImage(propertyId, imageId) },
      onSuccess = { body -> DwelloApiResult.Success(Unit, body.message) }
    )
  }

  suspend fun reorderPropertyImages(
    propertyId: String,
    imageIds: List<String>
  ): DwelloApiResult<List<PropertyPhotoRecord>> {
    return safeApiCall(
      call = { apiService.reorderPropertyImages(propertyId, ReorderPropertyImagesRequest(imageIds)) },
      onSuccess = { body ->
        val records = body.images.mapIndexedNotNull { idx, dto ->
          with(DwelloMappers) { dto.toPhotoRecordOrNull(idx) }
        }
        DwelloApiResult.Success(records, body.message ?: "Image order updated.")
      }
    )
  }

  suspend fun getLandlordProperties(ownerUserId: String? = null): DwelloApiResult<List<PropertyItem>> {
    val listResult = safeApiCall(
      call = { apiService.getLandlordProperties() },
      onSuccess = { body ->
        val raw = body.properties.ifEmpty { body.items }
        val mapped = raw.map { with(DwelloMappers) { it.toPropertyItem() } }
        DwelloApiResult.Success(mapped, body.message)
      }
    )
    return when (listResult) {
      is DwelloApiResult.Success -> {
        val hydrated = hydrateMissingImagesIfNeeded(
          items = listResult.data,
          ownerUserId = ownerUserId
        )
        DwelloApiResult.Success(hydrated, listResult.message)
      }
      is DwelloApiResult.Error -> listResult
    }
  }

  private suspend fun hydrateMissingImagesIfNeeded(
    items: List<PropertyItem>,
    ownerUserId: String? = null
  ): List<PropertyItem> {
    if (items.all { it.photoUris.isNotEmpty() }) {
      if (!ownerUserId.isNullOrBlank()) {
        items.forEach { item ->
          if (item.serverImages.isNotEmpty()) {
            confirmedImagesStore.saveConfirmedImages(ownerUserId, item.id, item.serverImages)
          }
        }
      }
      return items
    }
    return coroutineScope {
      items.map { item ->
        if (item.photoUris.isNotEmpty()) {
          if (!ownerUserId.isNullOrBlank() && item.serverImages.isNotEmpty()) {
            confirmedImagesStore.saveConfirmedImages(ownerUserId, item.id, item.serverImages)
          }
          async { item }
        } else {
          async {
            val detail = runCatching {
              if (!ownerUserId.isNullOrBlank()) {
                val landlordResp = apiService.getLandlordPropertyById(item.id)
                if (landlordResp.isSuccessful) landlordResp else apiService.getPropertyById(item.id)
              } else {
                apiService.getPropertyById(item.id)
              }
            }.getOrNull()
            val body = if (detail?.isSuccessful == true) detail.body() else null
            val detailProp = body?.property ?: body?.listing
            val serverHydrated: PropertyItem? = if (detailProp != null) {
              val hydrated = with(DwelloMappers) { detailProp.toPropertyItem(body.images) }
              if (hydrated.photoUris.isNotEmpty()) {
                item.copy(
                  photoUris = hydrated.photoUris,
                  serverImages = hydrated.serverImages,
                  updatedAt = hydrated.updatedAt.ifBlank { item.updatedAt }
                )
              } else {
                null
              }
            } else if (body != null && body.images.isNotEmpty()) {
              val ordered = body.images
                .withIndex()
                .sortedWith(compareBy({ it.value.resolvedDisplayOrder() ?: Int.MAX_VALUE }, { it.index }))
                .mapNotNull { (idx, dto) ->
                  with(DwelloMappers) { dto.toPhotoRecordOrNull(idx) }
                }
                .distinctBy { it.imageUrl }
              if (ordered.isNotEmpty()) {
                item.copy(
                  photoUris = ordered.map { it.imageUrl },
                  serverImages = ordered
                )
              } else {
                null
              }
            } else {
              null
            }

            if (serverHydrated != null) {
              if (!ownerUserId.isNullOrBlank() && serverHydrated.serverImages.isNotEmpty()) {
                confirmedImagesStore.saveConfirmedImages(ownerUserId, item.id, serverHydrated.serverImages)
              }
              serverHydrated
            } else if (!ownerUserId.isNullOrBlank()) {
              val persisted = confirmedImagesStore.getConfirmedImages(ownerUserId, item.id)
              if (persisted.isNotEmpty()) {
                val ordered = persisted.sortedBy { it.displayOrder }
                item.copy(
                  photoUris = ordered.map { it.imageUrl },
                  serverImages = ordered
                )
              } else {
                item
              }
            } else {
              item
            }
          }
        }
      }.awaitAll()
    }
  }

  suspend fun updateProperty(
    propertyId: String,
    title: String,
    rentAmount: Long,
    neighbourhood: String,
    description: String,
    fullAddress: String?,
    landmark: String?,
    propertyTypeDisplay: String? = null,
    bedrooms: Int? = null,
    bathrooms: Int? = null,
    rentalPeriod: RentalPeriod? = null
  ): DwelloApiResult<String> {
    return safeApiCall(
      call = {
        apiService.updateProperty(
          propertyId = propertyId,
          request = UpdatePropertyRequest(
            title = title.trim(),
            property_type = propertyTypeDisplay?.let { PropertyTypeSlugMapper.toApiSlug(it) },
            bedrooms = bedrooms,
            bathrooms = bathrooms,
            rent_amount = rentAmount,
            rent_period = rentalPeriod?.let { if (it == RentalPeriod.MONTHLY) "monthly" else "yearly" },
            neighbourhood = neighbourhood.trim(),
            description = description.trim(),
            full_address = fullAddress?.trim()?.takeIf { it.isNotEmpty() },
            landmark = landmark?.trim()?.takeIf { it.isNotEmpty() }
          )
        )
      },
      onSuccess = { body ->
        DwelloApiResult.Success(
          data = body.moderation_status ?: "pending_approval",
          message = body.message ?: "Property updated and returned for admin approval."
        )
      }
    )
  }

  suspend fun updatePropertyAvailability(
    propertyId: String,
    makeAvailable: Boolean
  ): DwelloApiResult<String> {
    val targetStatus = if (makeAvailable) "available" else "unavailable"
    return safeApiCall(
      call = {
        apiService.updatePropertyAvailability(
          propertyId = propertyId,
          request = UpdateAvailabilityRequest(availability_status = targetStatus)
        )
      },
      onSuccess = { body ->
        DwelloApiResult.Success(
          data = body.availability_status ?: targetStatus,
          message = body.message ?: "Property availability updated."
        )
      }
    )
  }

  suspend fun deleteProperty(propertyId: String): DwelloApiResult<String> {
    return safeApiCall(
      call = { apiService.deleteProperty(propertyId) },
      onSuccess = { body ->
        DwelloApiResult.Success(body.message ?: "Property deleted.", body.message)
      }
    )
  }

  suspend fun getLandlordEnquiries(): DwelloApiResult<List<EnquiryItem>> {
    return safeApiCall(
      call = { apiService.getLandlordEnquiries() },
      onSuccess = { body ->
        val raw = body.enquiries.ifEmpty { body.items }
        val mapped = raw.map { with(DwelloMappers) { it.toEnquiryItem() } }
        DwelloApiResult.Success(mapped, body.message)
      }
    )
  }

  suspend fun updateEnquiryStatus(
    enquiryId: String,
    status: EnquiryStatus
  ): DwelloApiResult<EnquiryStatus> {
    return safeApiCall(
      call = {
        apiService.updateEnquiryStatus(
          enquiryId = enquiryId,
          request = UpdateEnquiryStatusRequest(status = status.apiValue)
        )
      },
      onSuccess = { body ->
        val returned = body.status?.let { EnquiryStatus.fromApiValue(it) } ?: status
        DwelloApiResult.Success(returned, body.message)
      }
    )
  }

  suspend fun getLandlordRentEarnings(): DwelloApiResult<LandlordEarningsDashboard> {
    return safeApiCall(
      call = { apiService.getLandlordRentEarnings() },
      onSuccess = { body ->
        DwelloApiResult.Success(
          LandlordEarningsDashboard(
            providerStatus = with(HomepadiExtendedMappers) { body.providerStatus.toDomain() },
            bankAccount = body.bankAccount?.let { with(HomepadiExtendedMappers) { it.toDomain() } },
            summary = with(HomepadiExtendedMappers) { body.summary.toDomain() },
            obligations = body.obligations.map { with(HomepadiExtendedMappers) { it.toDomain() } },
            collections = body.collections.map { with(HomepadiExtendedMappers) { it.toDomain() } },
            payouts = body.payouts.map { with(HomepadiExtendedMappers) { it.toDomain() } }
          )
        )
      }
    )
  }

  suspend fun getLandlordBanks(): DwelloApiResult<List<LandlordBankOption>> {
    return safeApiCall(
      call = { apiService.getLandlordBanks() },
      onSuccess = { body ->
        if (!body.configured) {
          DwelloApiResult.Error(body.message ?: "Bank verification service is not configured yet.")
        } else {
          DwelloApiResult.Success(body.banks.map { with(HomepadiExtendedMappers) { it.toDomain() } })
        }
      }
    )
  }

  suspend fun saveLandlordBankAccount(
    bankCode: String,
    bankName: String,
    accountNumber: String,
    accountName: String? = null
  ): DwelloApiResult<LandlordBankAccountInfo> {
    return safeApiCall(
      call = {
        apiService.saveLandlordBankAccount(
          SaveBankAccountRequest(
            bankCode = bankCode.trim(),
            bankName = bankName.trim(),
            accountNumber = accountNumber.trim(),
            accountName = accountName?.trim()?.takeIf { it.isNotEmpty() }
          )
        )
      },
      onSuccess = { body ->
        val acc = body.bankAccount ?: return@safeApiCall DwelloApiResult.Error(
          body.message ?: "Could not verify bank account."
        )
        DwelloApiResult.Success(
          with(HomepadiExtendedMappers) { acc.toDomain() },
          body.message ?: "Bank account verified and saved."
        )
      }
    )
  }

  suspend fun getLandlordPayoutReceipt(payoutId: String): DwelloApiResult<OfficialRentReceipt> {
    return safeApiCall(
      call = { apiService.getLandlordPayoutReceipt(payoutId) },
      onSuccess = { body ->
        val dto = body.receipt ?: return@safeApiCall DwelloApiResult.Error("Receipt not available.")
        DwelloApiResult.Success(with(HomepadiExtendedMappers) { dto.toDomain() })
      }
    )
  }

  private suspend fun <Dto, Out> safeApiCall(
    call: suspend () -> Response<Dto>,
    onSuccess: (Dto) -> DwelloApiResult<Out>
  ): DwelloApiResult<Out> {
    return try {
      val response = call()
      if (response.isSuccessful) {
        val body = response.body()
        if (body != null) {
          onSuccess(body)
        } else {
          DwelloApiResult.Error("Empty response from server.", httpCode = response.code())
        }
      } else {
        val errMsg = parseErrorMessage(response)
        DwelloApiResult.Error(
          message = errMsg,
          httpCode = response.code(),
          isUnauthorized = response.code() == 401
        )
      }
    } catch (_: IOException) {
      DwelloApiResult.Error("Network error: please check your internet connection and try again.")
    } catch (e: Exception) {
      DwelloApiResult.Error(e.message ?: "Unexpected error communicating with HOMEPADI.")
    }
  }

  private fun parseErrorMessage(response: Response<*>): String {
    val rawError = runCatching { response.errorBody()?.string() }.getOrNull()
    if (!rawError.isNullOrBlank()) {
      val parsed = runCatching {
        val json = JSONObject(rawError)
        json.optString("message").takeIf { it.isNotBlank() }
          ?: json.optString("error").takeIf { it.isNotBlank() }
      }.getOrNull()
      if (!parsed.isNullOrBlank()) return parsed
    }
    return when (response.code()) {
      400 -> "Please check your details and try again."
      401 -> "Your session has expired. Please log in again."
      403 -> "You do not have permission to perform this action."
      404 -> "The requested item was not found."
      409 -> "This record already exists."
      in 500..599 -> "HOMEPADI server is temporarily unavailable. Please try again."
      else -> "Request failed (${response.code()})."
    }
  }

  companion object {
    fun createDefault(
      tokenStore: SessionTokenStore,
      context: Context? = null
    ): DwelloRepository {
      val apiService = DwelloNetworkClient.createApiService(tokenStore = tokenStore)
      val imageSource = if (context != null) {
        AndroidContentResolverImageDataSource(context.applicationContext)
      } else {
        InMemoryPropertyImageDataSource()
      }
      val confirmedImagesStore = if (context != null) {
        SharedPreferencesConfirmedPropertyImagesStore(context.applicationContext)
      } else {
        InMemoryConfirmedPropertyImagesStore()
      }
      return DwelloRepository(
        apiService = apiService,
        tokenStore = tokenStore,
        imageDataSource = imageSource,
        confirmedImagesStore = confirmedImagesStore
      )
    }
  }
}
