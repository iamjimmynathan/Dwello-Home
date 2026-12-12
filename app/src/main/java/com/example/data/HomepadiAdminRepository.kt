package com.example.data

import com.example.network.AdminRejectRequest
import com.example.network.AllocateRentPaymentRequest
import com.example.network.CreateCommissionRequest
import com.example.network.CreateRentObligationRequest
import com.example.network.DwelloApiService
import com.example.network.PropertyImageDto
import com.example.network.RejectReasonRequest
import com.example.network.ReorderPropertyImagesRequest
import com.example.network.UpdateAdminUserRequest
import com.example.network.UpdateEnquiryStatusRequest
import com.example.network.UpdatePropertyRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException

/**
 * Modular repository companion handling HOMEPADI Administrator API operations.
 */
class HomepadiAdminRepository(
  private val apiService: DwelloApiService,
  private val imageDataSource: PropertyImageDataSource
) {

  suspend fun getDashboardOverview(): DwelloApiResult<AdminDashboardOverview> = coroutineScope {
    val statsDeferred = async { safeCall { apiService.getAdminStats() } }
    val propsDeferred = async { safeCall { apiService.getAdminProperties() } }
    val statsRes = statsDeferred.await()
    val propsRes = propsDeferred.await()

    if (statsRes is DwelloApiResult.Error && statsRes.isUnauthorized) return@coroutineScope statsRes
    if (propsRes is DwelloApiResult.Error && propsRes.isUnauthorized) return@coroutineScope propsRes
    if (statsRes is DwelloApiResult.Error && propsRes is DwelloApiResult.Error) return@coroutineScope propsRes

    val propsList = when (propsRes) {
      is DwelloApiResult.Success -> (propsRes.data.properties.ifEmpty { propsRes.data.items })
        .map { with(DwelloMappers) { it.toPropertyItem() } }
      else -> emptyList()
    }

    val statsBody = (statsRes as? DwelloApiResult.Success)?.data
    val inner = statsBody?.stats ?: statsBody?.data
    val totalProps = inner?.totalProperties ?: inner?.total_properties ?: statsBody?.totalProperties ?: propsList.size
    val pendingProps = inner?.pendingProperties ?: inner?.pending_properties ?: inner?.pendingApproval
      ?: inner?.pending_approval ?: inner?.pending ?: statsBody?.pendingProperties
      ?: propsList.count { it.approvalStatus == PropertyApprovalStatus.PENDING_APPROVAL }
    val approvedProps = inner?.approvedProperties ?: inner?.approved_properties ?: statsBody?.approvedProperties
      ?: propsList.count { it.approvalStatus == PropertyApprovalStatus.APPROVED }
    val rejectedProps = inner?.rejectedProperties ?: inner?.rejected_properties ?: statsBody?.rejectedProperties
      ?: propsList.count { it.approvalStatus == PropertyApprovalStatus.REJECTED }
    val availProps = inner?.availableProperties ?: inner?.available_properties ?: statsBody?.availableProperties
      ?: propsList.count { it.isAvailable && it.approvalStatus == PropertyApprovalStatus.APPROVED }

    DwelloApiResult.Success(
      AdminDashboardOverview(
        totalProperties = totalProps,
        pendingProperties = pendingProps,
        approvedProperties = approvedProps,
        rejectedProperties = rejectedProps,
        availableProperties = availProps,
        totalLandlords = inner?.totalLandlords ?: inner?.total_landlords ?: statsBody?.totalLandlords ?: 0,
        totalTenants = inner?.totalTenants ?: inner?.total_tenants ?: statsBody?.totalTenants ?: 0,
        totalEnquiries = inner?.totalEnquiries ?: inner?.total_enquiries ?: statsBody?.totalEnquiries ?: 0,
        recentPending = propsList.filter { it.approvalStatus == PropertyApprovalStatus.PENDING_APPROVAL }.take(8)
      )
    )
  }

  suspend fun getAdminProperties(): DwelloApiResult<List<PropertyItem>> {
    return when (val res = safeCall { apiService.getAdminProperties() }) {
      is DwelloApiResult.Success -> {
        val raw = res.data.properties.ifEmpty { res.data.items }
        DwelloApiResult.Success(raw.map { with(DwelloMappers) { it.toPropertyItem() } })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getAdminPropertyDetail(propertyId: String): DwelloApiResult<PropertyItem> {
    return when (val res = safeCall { apiService.getAdminPropertyById(propertyId) }) {
      is DwelloApiResult.Success -> {
        val dto = res.data.property ?: res.data.listing
        if (dto == null) DwelloApiResult.Error("Property not found.")
        else DwelloApiResult.Success(with(DwelloMappers) { dto.toPropertyItem(res.data.images) })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun approveProperty(propertyId: String): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.approveAdminProperty(propertyId) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Property approved and live.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun rejectProperty(propertyId: String, reason: String?): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.rejectAdminProperty(propertyId, AdminRejectRequest(reason?.trim()?.takeIf { it.isNotEmpty() })) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Property rejected.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun toggleAdminPropertyAvailability(propertyId: String, restoreAvailable: Boolean): DwelloApiResult<String> {
    val req = if (restoreAvailable) {
      UpdatePropertyRequest(status = "approved", available = true)
    } else {
      UpdatePropertyRequest(status = "unavailable", available = false)
    }
    return when (val res = safeCall { apiService.updateAdminProperty(propertyId, req) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Property status updated.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun updateAdminProperty(
    propertyId: String,
    request: UpdatePropertyRequest
  ): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.updateAdminProperty(propertyId, request) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Property updated.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun deleteAdminProperty(propertyId: String): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.deleteAdminProperty(propertyId) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Property deleted.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun uploadAdminPropertyImage(
    propertyId: String,
    photo: SelectedPhotoItem,
    displayOrder: Int
  ): DwelloApiResult<PropertyPhotoRecord> {
    val prepared = imageDataSource.readImageForUpload(photo, displayOrder).getOrElse {
      return DwelloApiResult.Error(it.message ?: "Unable to read photo.")
    }
    val mediaType = prepared.mimeType.toMediaTypeOrNull() ?: "image/jpeg".toMediaType()
    val part = MultipartBody.Part.createFormData("images", prepared.fileName, prepared.bytes.toRequestBody(mediaType))
    val orderBody = displayOrder.toString().toRequestBody("text/plain".toMediaType())
    return when (val res = safeCall { apiService.uploadAdminPropertyImage(propertyId, part, orderBody) }) {
      is DwelloApiResult.Success -> {
        val dto = res.data.uploaded.firstOrNull()
          ?: res.data.image
          ?: res.data.images.lastOrNull()
          ?: PropertyImageDto(
            id = res.data.id,
            image_key = res.data.image_key ?: res.data.imageKey,
            url = res.data.url ?: res.data.image_url ?: res.data.imageUrl,
            displayOrder = displayOrder
          )
        val mapped = with(DwelloMappers) { dto.toPhotoRecordOrNull(displayOrder) }
        if (mapped != null) DwelloApiResult.Success(mapped)
        else DwelloApiResult.Error("Image uploaded without URL.")
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun deleteAdminPropertyImage(propertyId: String, imageId: String): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.deleteAdminPropertyImage(propertyId, imageId) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Image removed.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun reorderAdminPropertyImages(propertyId: String, imageIds: List<String>): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.reorderAdminPropertyImages(propertyId, ReorderPropertyImagesRequest(imageIds)) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Image order saved.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getAdminEnquiries(): DwelloApiResult<List<EnquiryItem>> {
    return when (val res = safeCall { apiService.getAdminEnquiries() }) {
      is DwelloApiResult.Success -> {
        val raw = res.data.enquiries.ifEmpty { res.data.items }
        DwelloApiResult.Success(raw.map { with(DwelloMappers) { it.toEnquiryItem() } })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun updateAdminEnquiryStatus(enquiryId: String, status: EnquiryStatus): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.updateAdminEnquiryStatus(enquiryId, UpdateEnquiryStatusRequest(status.apiValue)) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Enquiry updated.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getUsers(role: String? = null, status: String? = null, search: String? = null): DwelloApiResult<List<AdminUserRecord>> {
    return when (
      val res = safeCall {
        apiService.getAdminUsers(
          role = role?.takeIf { it != "all" },
          status = status?.takeIf { it != "all" },
          search = search?.trim()?.takeIf { it.isNotEmpty() }
        )
      }
    ) {
      is DwelloApiResult.Success -> {
        val list = res.data.users.ifEmpty { res.data.items }
        DwelloApiResult.Success(list.map { with(HomepadiExtendedMappers) { it.toAdminUserRecord() } })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getLandlords(): DwelloApiResult<List<AdminUserRecord>> {
    return when (val res = safeCall { apiService.getAdminLandlords() }) {
      is DwelloApiResult.Success -> {
        val list = res.data.landlords.ifEmpty { res.data.users }.ifEmpty { res.data.items }
        DwelloApiResult.Success(list.map { with(HomepadiExtendedMappers) { it.toAdminUserRecord() } })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getTenants(): DwelloApiResult<List<AdminUserRecord>> {
    return when (val res = safeCall { apiService.getAdminTenants() }) {
      is DwelloApiResult.Success -> {
        val list = res.data.tenants.ifEmpty { res.data.users }.ifEmpty { res.data.items }
        DwelloApiResult.Success(list.map { with(HomepadiExtendedMappers) { it.toAdminUserRecord() } })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun updateUser(
    userId: String,
    role: String? = null,
    status: String? = null,
    fullName: String? = null,
    email: String? = null,
    phone: String? = null
  ): DwelloApiResult<AdminUserRecord> {
    return when (
      val res = safeCall {
        apiService.updateAdminUser(
          userId,
          UpdateAdminUserRequest(role = role, status = status, full_name = fullName, email = email, phone = phone)
        )
      }
    ) {
      is DwelloApiResult.Success -> {
        val dto = res.data.user ?: res.data.profile ?: res.data.landlord
        if (dto != null) {
          DwelloApiResult.Success(with(HomepadiExtendedMappers) { dto.toAdminUserRecord() }, res.data.message)
        } else {
          DwelloApiResult.Error("Account updated but user payload missing.")
        }
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun deleteUser(userId: String): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.deleteAdminUser(userId) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "User deleted.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getPayments(statusFilter: String? = null): DwelloApiResult<List<PaymentRecord>> {
    return when (val res = safeCall { apiService.getAdminPayments(statusFilter?.takeIf { it != "all" }) }) {
      is DwelloApiResult.Success -> {
        val list = res.data.payments.ifEmpty { res.data.items }
        DwelloApiResult.Success(list.map { with(HomepadiExtendedMappers) { it.toPaymentRecord() } })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun approvePayment(paymentId: String): DwelloApiResult<PaymentRecord> {
    return when (val res = safeCall { apiService.approveAdminPayment(paymentId) }) {
      is DwelloApiResult.Success -> {
        val dto = res.data.payment
        if (dto != null) {
          DwelloApiResult.Success(with(HomepadiExtendedMappers) { dto.toPaymentRecord() }, res.data.message)
        } else {
          DwelloApiResult.Error("Payment approved without record body.")
        }
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun rejectPayment(paymentId: String, reason: String): DwelloApiResult<PaymentRecord> {
    return when (val res = safeCall { apiService.rejectAdminPayment(paymentId, RejectReasonRequest(reason.trim())) }) {
      is DwelloApiResult.Success -> {
        val dto = res.data.payment
        if (dto != null) {
          DwelloApiResult.Success(with(HomepadiExtendedMappers) { dto.toPaymentRecord() }, res.data.message)
        } else {
          DwelloApiResult.Error("Payment rejected without record body.")
        }
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getRentCollectionData(): DwelloApiResult<AdminRentCollectionData> = coroutineScope {
    val overviewDef = async { safeCall { apiService.getAdminRentOverview() } }
    val commDef = async { safeCall { apiService.getAdminCommissionSettings() } }
    val obsDef = async { safeCall { apiService.getAdminRentObligations(null) } }
    val vaDef = async { safeCall { apiService.getAdminVirtualAccounts() } }
    val payDef = async { safeCall { apiService.getAdminRentPayments(null, null) } }
    val payoutsDef = async { safeCall { apiService.getAdminPayouts(null) } }
    val ledgerDef = async { safeCall { apiService.getAdminLedger(null) } }
    val webhooksDef = async { safeCall { apiService.getAdminWebhookEvents() } }

    val ovRes = overviewDef.await()
    if (ovRes is DwelloApiResult.Error && ovRes.isUnauthorized) return@coroutineScope ovRes

    val ov = (ovRes as? DwelloApiResult.Success)?.data
    val comm = (commDef.await() as? DwelloApiResult.Success)?.data
    val obs = (obsDef.await() as? DwelloApiResult.Success)?.data?.obligations.orEmpty()
    val vas = (vaDef.await() as? DwelloApiResult.Success)?.data?.virtualAccounts.orEmpty()
    val pays = (payDef.await() as? DwelloApiResult.Success)?.data?.payments.orEmpty()
    val payouts = (payoutsDef.await() as? DwelloApiResult.Success)?.data?.payouts.orEmpty()
    val ledger = (ledgerDef.await() as? DwelloApiResult.Success)?.data
    val webhooks = (webhooksDef.await() as? DwelloApiResult.Success)?.data?.events.orEmpty()

    DwelloApiResult.Success(
      AdminRentCollectionData(
        totalGrossKobo = ov?.totalGrossKobo ?: 0L,
        totalCommissionKobo = ov?.totalCommissionKobo ?: 0L,
        totalNetLandlordKobo = ov?.totalNetLandlordKobo ?: 0L,
        totalPaidOutKobo = ov?.totalPaidOutKobo ?: 0L,
        pendingPayoutKobo = ov?.pendingPayoutKobo ?: 0L,
        openObligationsCount = ov?.openObligationsCount ?: obs.size,
        activeVirtualAccountsCount = ov?.activeVirtualAccountsCount ?: vas.size,
        unallocatedPaymentsCount = ov?.unallocatedPaymentsCount ?: 0,
        providerStatus = with(HomepadiExtendedMappers) { ov?.providerStatus.toDomain() },
        currentCommission = with(HomepadiExtendedMappers) { (comm?.current ?: ov?.commission)?.toDomain() },
        commissionHistory = comm?.history.orEmpty().map { with(HomepadiExtendedMappers) { it.toDomain() } },
        obligations = obs.map { with(HomepadiExtendedMappers) { it.toDomain() } },
        virtualAccounts = vas.map { with(HomepadiExtendedMappers) { it.toDomain() } },
        rentPayments = pays.map { with(HomepadiExtendedMappers) { it.toDomain() } },
        payouts = payouts.map { with(HomepadiExtendedMappers) { it.toDomain() } },
        ledgerEntries = ledger?.entries.orEmpty().map { with(HomepadiExtendedMappers) { it.toDomain() } },
        totalCreditsKobo = ledger?.summary?.totalCreditsKobo ?: 0L,
        totalDebitsKobo = ledger?.summary?.totalDebitsKobo ?: 0L,
        webhookEvents = webhooks.map { with(HomepadiExtendedMappers) { it.toDomain() } }
      )
    )
  }

  suspend fun saveCommissionSetting(ratePercent: Double, feeCapNaira: Long?, notes: String?): DwelloApiResult<String> {
    return when (
      val res = safeCall {
        apiService.createAdminCommissionSetting(CreateCommissionRequest(ratePercent, feeCapNaira, notes?.takeIf { it.isNotBlank() }))
      }
    ) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Commission setting updated.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun createRentObligation(
    propertyId: String,
    tenantId: String,
    title: String,
    expectedAmountNaira: Long,
    dueDate: String?,
    billingPeriod: String
  ): DwelloApiResult<String> {
    return when (
      val res = safeCall {
        apiService.createAdminRentObligation(
          CreateRentObligationRequest(propertyId, tenantId, title, expectedAmountNaira, dueDate?.takeIf { it.isNotBlank() }, billingPeriod)
        )
      }
    ) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Rent obligation created.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun retryVirtualAccount(accountId: String): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.retryAdminVirtualAccount(accountId) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Virtual account synced.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun allocateRentPayment(paymentId: String, obligationId: String): DwelloApiResult<String> {
    return when (val res = safeCall { apiService.allocateAdminRentPayment(paymentId, AllocateRentPaymentRequest(obligationId)) }) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Payment allocated.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun handlePayoutAction(payoutId: String, action: String, reason: String? = null): DwelloApiResult<String> {
    val res = when (action) {
      "approve" -> safeCall { apiService.approveAdminPayout(payoutId) }
      "retry" -> safeCall { apiService.retryAdminPayout(payoutId) }
      "verify" -> safeCall { apiService.verifyAdminPayout(payoutId) }
      else -> safeCall { apiService.rejectAdminPayout(payoutId, RejectReasonRequest(reason?.trim())) }
    }
    return when (res) {
      is DwelloApiResult.Success -> DwelloApiResult.Success(res.data.message ?: "Payout updated.")
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getAdminPayoutReceipt(payoutId: String): DwelloApiResult<OfficialRentReceipt> {
    return when (val res = safeCall { apiService.getAdminPayoutReceipt(payoutId) }) {
      is DwelloApiResult.Success -> {
        val dto = res.data.receipt ?: return DwelloApiResult.Error("Receipt not available.")
        DwelloApiResult.Success(with(HomepadiExtendedMappers) { dto.toDomain() })
      }
      is DwelloApiResult.Error -> res
    }
  }

  suspend fun getLogs(action: String? = null): DwelloApiResult<List<AdminLogRecord>> {
    return when (val res = safeCall { apiService.getAdminLogs(action = action?.takeIf { it != "all" }) }) {
      is DwelloApiResult.Success -> {
        val list = res.data.logs.ifEmpty { res.data.items }
        DwelloApiResult.Success(list.map { with(HomepadiExtendedMappers) { it.toDomain() } })
      }
      is DwelloApiResult.Error -> res
    }
  }

  private suspend fun <Dto> safeCall(call: suspend () -> Response<Dto>): DwelloApiResult<Dto> {
    return try {
      val response = call()
      if (response.isSuccessful) {
        val body = response.body()
        if (body != null) DwelloApiResult.Success(body)
        else DwelloApiResult.Error("Empty response from server.", httpCode = response.code())
      } else {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        val msg = raw?.let {
          runCatching {
            val j = JSONObject(it)
            j.optString("message").takeIf { s -> s.isNotBlank() }
              ?: j.optString("error").takeIf { s -> s.isNotBlank() }
          }.getOrNull()
        } ?: "Request failed (${response.code()})."
        DwelloApiResult.Error(msg, httpCode = response.code(), isUnauthorized = response.code() == 401)
      }
    } catch (_: IOException) {
      DwelloApiResult.Error("Network error: please check your internet connection.")
    } catch (e: Exception) {
      DwelloApiResult.Error(e.message ?: "Unexpected server error.")
    }
  }
}
