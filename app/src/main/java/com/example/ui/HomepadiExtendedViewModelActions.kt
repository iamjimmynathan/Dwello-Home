package com.example.ui

import androidx.lifecycle.viewModelScope
import com.example.data.AuthAccountRole
import com.example.data.DwelloApiResult
import com.example.data.EnquiryStatus
import com.example.data.PropertyItem
import com.example.data.RentalPeriod
import com.example.data.RoleNavigationRouter
import com.example.data.SelectedPhotoItem
import com.example.network.UpdatePropertyRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// --- TENANT PAYMENTS & VIRTUAL ACCOUNT ACTIONS ---

fun DwelloViewModel.loadTenantPayments() {
  if (currentRole() != AuthAccountRole.TENANT) return
  _uiState.update { it.copy(tenantPaymentsState = AsyncResourceState.Loading) }
  viewModelScope.launch {
    when (val res = repository.getTenantPayments()) {
      is DwelloApiResult.Success -> _uiState.update { it.copy(tenantPaymentsState = AsyncResourceState.Success(res.data)) }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(tenantPaymentsState = AsyncResourceState.Error(res.message)) }
      }
    }
  }
}

fun DwelloViewModel.submitManualPayment(
  propertyId: String,
  amountNaira: Long,
  isPartial: Boolean,
  paymentPurpose: String,
  transactionReference: String,
  receiptUriString: String,
  receiptMimeType: String?,
  receiptFileName: String?
) {
  if (currentRole() != AuthAccountRole.TENANT) return
  if (_uiState.value.paymentSubmitting) return
  _uiState.update {
    it.copy(paymentSubmitting = true, paymentSubmitError = null, paymentSubmittedSuccess = null)
  }
  viewModelScope.launch {
    when (
      val res = repository.submitManualPayment(
        propertyId = propertyId,
        amountNaira = amountNaira,
        isPartial = isPartial,
        paymentPurpose = paymentPurpose,
        transactionReference = transactionReference,
        receiptUriString = receiptUriString,
        receiptMimeType = receiptMimeType,
        receiptFileName = receiptFileName
      )
    ) {
      is DwelloApiResult.Success -> {
        _uiState.update {
          it.copy(paymentSubmitting = false, paymentSubmitError = null, paymentSubmittedSuccess = res.data)
        }
        loadTenantPayments()
      }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(paymentSubmitting = false, paymentSubmitError = res.message) }
      }
    }
  }
}

fun DwelloViewModel.resetManualPaymentSubmission() {
  _uiState.update {
    it.copy(paymentSubmitting = false, paymentSubmitError = null, paymentSubmittedSuccess = null)
  }
}

fun DwelloViewModel.downloadPaymentReceipt(paymentId: String, isAdmin: Boolean = false) {
  _uiState.update { it.copy(receiptLoading = true, receiptError = null, downloadedReceipt = null) }
  viewModelScope.launch {
    when (val res = repository.downloadPaymentReceipt(paymentId, isAdmin)) {
      is DwelloApiResult.Success -> _uiState.update { it.copy(receiptLoading = false, downloadedReceipt = res.data) }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(receiptLoading = false, receiptError = res.message) }
      }
    }
  }
}

fun DwelloViewModel.clearReceiptDialogs() {
  _uiState.update { it.copy(downloadedReceipt = null, receiptError = null, officialRentReceipt = null) }
}

fun DwelloViewModel.loadTenantRentPayments() {
  if (currentRole() != AuthAccountRole.TENANT) return
  _uiState.update { it.copy(rentPaymentsState = AsyncResourceState.Loading) }
  viewModelScope.launch {
    when (val res = repository.getTenantRentPayments()) {
      is DwelloApiResult.Success -> _uiState.update { it.copy(rentPaymentsState = AsyncResourceState.Success(res.data)) }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(rentPaymentsState = AsyncResourceState.Error(res.message)) }
      }
    }
  }
}

fun DwelloViewModel.requestTenantVirtualAccount() {
  if (currentRole() != AuthAccountRole.TENANT) return
  if (_uiState.value.virtualAccountProvisioning) return
  _uiState.update { it.copy(virtualAccountProvisioning = true, receiptError = null) }
  viewModelScope.launch {
    when (val res = repository.requestTenantVirtualAccount()) {
      is DwelloApiResult.Success -> {
        _uiState.update { it.copy(virtualAccountProvisioning = false) }
        loadTenantRentPayments()
      }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(virtualAccountProvisioning = false, receiptError = res.message) }
      }
    }
  }
}

fun DwelloViewModel.openTenantRentReceipt(receiptId: String) {
  _uiState.update { it.copy(receiptLoading = true, receiptError = null) }
  viewModelScope.launch {
    when (val res = repository.getTenantRentReceipt(receiptId)) {
      is DwelloApiResult.Success -> _uiState.update { it.copy(receiptLoading = false, officialRentReceipt = res.data) }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(receiptLoading = false, receiptError = res.message) }
      }
    }
  }
}

// --- LANDLORD EARNINGS, BANKS & PAYOUT RECEIPTS ---

fun DwelloViewModel.loadLandlordEarningsAndBanks() {
  if (currentRole() != AuthAccountRole.LANDLORD) return
  _uiState.update { it.copy(landlordEarningsState = AsyncResourceState.Loading) }
  viewModelScope.launch {
    val earningsDef = async { repository.getLandlordRentEarnings() }
    val banksDef = async { repository.getLandlordBanks() }
    val earningsRes = earningsDef.await()
    val banksRes = banksDef.await()

    if (earningsRes is DwelloApiResult.Error && handleUnauthorizedIfNeeded(earningsRes)) return@launch

    _uiState.update { state ->
      state.copy(
        landlordEarningsState = when (earningsRes) {
          is DwelloApiResult.Success -> AsyncResourceState.Success(earningsRes.data)
          is DwelloApiResult.Error -> AsyncResourceState.Error(earningsRes.message)
        },
        landlordBanks = (banksRes as? DwelloApiResult.Success)?.data ?: state.landlordBanks
      )
    }
  }
}

fun DwelloViewModel.saveLandlordBankAccount(
  bankCode: String,
  bankName: String,
  accountNumber: String,
  accountName: String? = null
) {
  if (currentRole() != AuthAccountRole.LANDLORD) return
  if (_uiState.value.bankAccountSaving) return
  _uiState.update { it.copy(bankAccountSaving = true, bankAccountError = null, bankAccountMessage = null) }
  viewModelScope.launch {
    when (val res = repository.saveLandlordBankAccount(bankCode, bankName, accountNumber, accountName)) {
      is DwelloApiResult.Success -> {
        _uiState.update {
          it.copy(
            bankAccountSaving = false,
            bankAccountMessage = res.message ?: "Bank account verified (${res.data.accountName})."
          )
        }
        loadLandlordEarningsAndBanks()
      }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(bankAccountSaving = false, bankAccountError = res.message) }
      }
    }
  }
}

fun DwelloViewModel.openLandlordPayoutReceipt(payoutId: String) {
  _uiState.update { it.copy(receiptLoading = true, receiptError = null) }
  viewModelScope.launch {
    when (val res = repository.getLandlordPayoutReceipt(payoutId)) {
      is DwelloApiResult.Success -> _uiState.update { it.copy(receiptLoading = false, officialRentReceipt = res.data) }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(receiptLoading = false, receiptError = res.message) }
      }
    }
  }
}

fun DwelloViewModel.reorderLandlordPropertyPhotos(propertyId: String, orderedImageIds: List<String>) {
  if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
  if (orderedImageIds.size < 2) return
  viewModelScope.launch {
    when (val res = repository.reorderPropertyImages(propertyId, orderedImageIds)) {
      is DwelloApiResult.Success -> {
        _uiState.update { it.copy(imageRefreshVersion = it.imageRefreshVersion + 1L) }
        loadLandlordData(silent = true)
      }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(landlordActionError = res.message) }
      }
    }
  }
}

// --- ADMIN PORTAL ACTIONS (ONLY WHEN SERVER ROLE == ADMIN) ---

fun DwelloViewModel.loadAdminOverviewAndQueues(silent: Boolean = false) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  if (!silent) {
    _uiState.update {
      it.copy(
        adminState = it.adminState.copy(
          overviewState = AsyncResourceState.Loading,
          propertiesState = AsyncResourceState.Loading
        )
      )
    }
  }
  viewModelScope.launch {
    val ovDef = async { repository.admin.getDashboardOverview() }
    val propsDef = async { repository.admin.getAdminProperties() }
    val payDef = async { repository.admin.getPayments(null) }
    val enqDef = async { repository.admin.getAdminEnquiries() }

    val ovRes = ovDef.await()
    val propsRes = propsDef.await()
    val payRes = payDef.await()
    val enqRes = enqDef.await()

    if (ovRes is DwelloApiResult.Error && handleUnauthorizedIfNeeded(ovRes)) return@launch
    if (propsRes is DwelloApiResult.Error && handleUnauthorizedIfNeeded(propsRes)) return@launch

    _uiState.update { state ->
      state.copy(
        adminState = state.adminState.copy(
          overviewState = when (ovRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(ovRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(ovRes.message)
          },
          propertiesState = when (propsRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(propsRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(propsRes.message)
          },
          paymentsState = when (payRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(payRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(payRes.message)
          },
          enquiriesState = when (enqRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(enqRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(enqRes.message)
          }
        )
      )
    }
  }
}

fun DwelloViewModel.loadAdminRentCollection() {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  _uiState.update { it.copy(adminState = it.adminState.copy(rentCollectionState = AsyncResourceState.Loading)) }
  viewModelScope.launch {
    when (val res = repository.admin.getRentCollectionData()) {
      is DwelloApiResult.Success -> _uiState.update {
        it.copy(adminState = it.adminState.copy(rentCollectionState = AsyncResourceState.Success(res.data)))
      }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update { it.copy(adminState = it.adminState.copy(rentCollectionState = AsyncResourceState.Error(res.message))) }
      }
    }
  }
}

fun DwelloViewModel.loadAdminDirectoryAndLogs() {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  viewModelScope.launch {
    val usersDef = async { repository.admin.getUsers() }
    val landlordsDef = async { repository.admin.getLandlords() }
    val tenantsDef = async { repository.admin.getTenants() }
    val logsDef = async { repository.admin.getLogs() }

    val uRes = usersDef.await()
    val lRes = landlordsDef.await()
    val tRes = tenantsDef.await()
    val logRes = logsDef.await()

    _uiState.update { state ->
      state.copy(
        adminState = state.adminState.copy(
          usersState = when (uRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(uRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(uRes.message)
          },
          landlordsState = when (lRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(lRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(lRes.message)
          },
          tenantsState = when (tRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(tRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(tRes.message)
          },
          logsState = when (logRes) {
            is DwelloApiResult.Success -> AsyncResourceState.Success(logRes.data)
            is DwelloApiResult.Error -> AsyncResourceState.Error(logRes.message)
          }
        )
      )
    }
  }
}

fun DwelloViewModel.adminApproveProperty(propertyId: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.approveProperty(propertyId).also { loadAdminOverviewAndQueues(silent = true) }
  }
}

fun DwelloViewModel.adminRejectProperty(propertyId: String, reason: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.rejectProperty(propertyId, reason).also { loadAdminOverviewAndQueues(silent = true) }
  }
}

fun DwelloViewModel.adminTogglePropertyAvailability(property: PropertyItem) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  val restore = property.approvalStatus == com.example.data.PropertyApprovalStatus.UNAVAILABLE || !property.isAvailable
  runAdminMutation {
    repository.admin.toggleAdminPropertyAvailability(property.id, restore).also { loadAdminOverviewAndQueues(silent = true) }
  }
}

fun DwelloViewModel.adminUpdatePropertyAndImages(
  propertyId: String,
  title: String,
  rentAmount: Long,
  neighbourhood: String,
  description: String,
  fullAddress: String?,
  landmark: String?,
  rentalPeriod: RentalPeriod,
  bedrooms: Int,
  bathrooms: Int,
  propertyTypeDisplay: String,
  newPhotos: List<SelectedPhotoItem>,
  imageIdsToDelete: List<String>
) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    val req = UpdatePropertyRequest(
      title = title.trim(),
      property_type = com.example.data.PropertyTypeSlugMapper.toApiSlug(propertyTypeDisplay),
      bedrooms = bedrooms,
      bathrooms = bathrooms,
      rent_amount = rentAmount,
      rent_period = if (rentalPeriod == RentalPeriod.MONTHLY) "monthly" else "yearly",
      neighbourhood = neighbourhood.trim(),
      description = description.trim(),
      full_address = fullAddress?.trim()?.takeIf { it.isNotEmpty() },
      landmark = landmark?.trim()?.takeIf { it.isNotEmpty() }
    )
    val res = repository.admin.updateAdminProperty(propertyId, req)
    if (res is DwelloApiResult.Success) {
      imageIdsToDelete.forEach { imgId -> repository.admin.deleteAdminPropertyImage(propertyId, imgId) }
      newPhotos.forEachIndexed { idx, photo -> repository.admin.uploadAdminPropertyImage(propertyId, photo, idx) }
      loadAdminOverviewAndQueues(silent = true)
    }
    res
  }
}

fun DwelloViewModel.adminDeleteProperty(propertyId: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.deleteAdminProperty(propertyId).also { loadAdminOverviewAndQueues(silent = true) }
  }
}

fun DwelloViewModel.adminApprovePayment(paymentId: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    when (val res = repository.admin.approvePayment(paymentId)) {
      is DwelloApiResult.Success -> {
        loadAdminOverviewAndQueues(silent = true)
        DwelloApiResult.Success(res.message ?: "Payment approved.")
      }
      is DwelloApiResult.Error -> res
    }
  }
}

fun DwelloViewModel.adminRejectPayment(paymentId: String, reason: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    when (val res = repository.admin.rejectPayment(paymentId, reason)) {
      is DwelloApiResult.Success -> {
        loadAdminOverviewAndQueues(silent = true)
        DwelloApiResult.Success(res.message ?: "Payment rejected.")
      }
      is DwelloApiResult.Error -> res
    }
  }
}

fun DwelloViewModel.adminSaveCommission(ratePercent: Double, feeCapNaira: Long?, notes: String?) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.saveCommissionSetting(ratePercent, feeCapNaira, notes).also { loadAdminRentCollection() }
  }
}

fun DwelloViewModel.adminCreateObligation(
  propertyId: String,
  tenantId: String,
  title: String,
  expectedAmountNaira: Long,
  dueDate: String?,
  billingPeriod: String
) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.createRentObligation(propertyId, tenantId, title, expectedAmountNaira, dueDate, billingPeriod)
      .also { loadAdminRentCollection() }
  }
}

fun DwelloViewModel.adminHandlePayoutAction(payoutId: String, action: String, reason: String? = null) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.handlePayoutAction(payoutId, action, reason).also { loadAdminRentCollection() }
  }
}

fun DwelloViewModel.adminOpenPayoutReceipt(payoutId: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  _uiState.update { it.copy(receiptLoading = true, receiptError = null) }
  viewModelScope.launch {
    when (val res = repository.admin.getAdminPayoutReceipt(payoutId)) {
      is DwelloApiResult.Success -> _uiState.update { it.copy(receiptLoading = false, officialRentReceipt = res.data) }
      is DwelloApiResult.Error -> _uiState.update { it.copy(receiptLoading = false, receiptError = res.message) }
    }
  }
}

fun DwelloViewModel.adminUpdateUserStatus(userId: String, newStatus: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    when (val res = repository.admin.updateUser(userId, status = newStatus)) {
      is DwelloApiResult.Success -> {
        loadAdminDirectoryAndLogs()
        DwelloApiResult.Success(res.message ?: "User updated.")
      }
      is DwelloApiResult.Error -> res
    }
  }
}

fun DwelloViewModel.adminDeleteUser(userId: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.deleteUser(userId).also { loadAdminDirectoryAndLogs() }
  }
}

fun DwelloViewModel.adminUpdateEnquiryStatus(enquiryId: String, status: EnquiryStatus) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.updateAdminEnquiryStatus(enquiryId, status).also { loadAdminOverviewAndQueues(silent = true) }
  }
}

fun DwelloViewModel.adminOpenPropertyDetails(propertySummary: PropertyItem) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  _uiState.update {
    it.copy(adminState = it.adminState.copy(selectedPropertyDetail = AsyncResourceState.Success(propertySummary)))
  }
  viewModelScope.launch {
    when (val res = repository.admin.getAdminPropertyDetail(propertySummary.id)) {
      is DwelloApiResult.Success -> _uiState.update {
        it.copy(adminState = it.adminState.copy(selectedPropertyDetail = AsyncResourceState.Success(res.data)))
      }
      is DwelloApiResult.Error -> Unit
    }
  }
}

fun DwelloViewModel.adminClosePropertyDetails() {
  _uiState.update { it.copy(adminState = it.adminState.copy(selectedPropertyDetail = null)) }
}

fun DwelloViewModel.adminReorderPropertyImages(propertyId: String, imageIds: List<String>) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  if (imageIds.size < 2) return
  runAdminMutation {
    repository.admin.reorderAdminPropertyImages(propertyId, imageIds).also {
      _uiState.update { st -> st.copy(imageRefreshVersion = st.imageRefreshVersion + 1L) }
      loadAdminOverviewAndQueues(silent = true)
    }
  }
}

fun DwelloViewModel.adminRetryVirtualAccount(accountId: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.retryVirtualAccount(accountId).also { loadAdminRentCollection() }
  }
}

fun DwelloViewModel.adminAllocateRentPayment(paymentId: String, obligationId: String) {
  if (!RoleNavigationRouter.canApproveOrRejectListings(currentRole())) return
  runAdminMutation {
    repository.admin.allocateRentPayment(paymentId, obligationId).also { loadAdminRentCollection() }
  }
}

fun DwelloViewModel.clearAdminFeedback() {
  _uiState.update { it.copy(adminState = it.adminState.copy(actionMessage = null, actionError = null)) }
}

private fun DwelloViewModel.runAdminMutation(block: suspend () -> DwelloApiResult<String>) {
  if (_uiState.value.adminState.actionLoading) return
  _uiState.update {
    it.copy(adminState = it.adminState.copy(actionLoading = true, actionMessage = null, actionError = null))
  }
  viewModelScope.launch {
    when (val res = block()) {
      is DwelloApiResult.Success -> {
        _uiState.update {
          it.copy(adminState = it.adminState.copy(actionLoading = false, actionMessage = res.data))
        }
      }
      is DwelloApiResult.Error -> {
        if (handleUnauthorizedIfNeeded(res)) return@launch
        _uiState.update {
          it.copy(adminState = it.adminState.copy(actionLoading = false, actionError = res.message))
        }
      }
    }
  }
}
