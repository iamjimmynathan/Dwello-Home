package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AdminDashboardOverview
import com.example.data.AdminLogRecord
import com.example.data.AdminRentCollectionData
import com.example.data.AdminUserRecord
import com.example.data.AuthAccountRole
import com.example.data.AuthenticatedUser
import com.example.data.DwelloApiResult
import com.example.data.DwelloRepository
import com.example.data.EnquiryItem
import com.example.data.EnquiryStatus
import com.example.data.LandlordBankOption
import com.example.data.LandlordEarningsDashboard
import com.example.data.LoginOutcome
import com.example.data.OfficialRentReceipt
import com.example.data.PaymentReceiptDownload
import com.example.data.PaymentRecord
import com.example.data.PropertyItem
import com.example.data.PropertyPhotoRecord
import com.example.data.PropertySubmissionResult
import com.example.data.RegistrationOutcome
import com.example.data.RentalPeriod
import com.example.data.RoleNavigationRouter
import com.example.data.SelectedPhotoItem
import com.example.data.TenantRentPaymentsDashboard
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SessionStatus {
  RESTORING,
  UNAUTHENTICATED,
  AUTHENTICATED
}

sealed class AsyncResourceState<out T> {
  data object Idle : AsyncResourceState<Nothing>()
  data object Loading : AsyncResourceState<Nothing>()
  data class Success<T>(val data: T) : AsyncResourceState<T>()
  data class Error(val message: String) : AsyncResourceState<Nothing>()
}

data class AdminPortalState(
  val overviewState: AsyncResourceState<AdminDashboardOverview> = AsyncResourceState.Idle,
  val propertiesState: AsyncResourceState<List<PropertyItem>> = AsyncResourceState.Idle,
  val paymentsState: AsyncResourceState<List<PaymentRecord>> = AsyncResourceState.Idle,
  val rentCollectionState: AsyncResourceState<AdminRentCollectionData> = AsyncResourceState.Idle,
  val usersState: AsyncResourceState<List<AdminUserRecord>> = AsyncResourceState.Idle,
  val landlordsState: AsyncResourceState<List<AdminUserRecord>> = AsyncResourceState.Idle,
  val tenantsState: AsyncResourceState<List<AdminUserRecord>> = AsyncResourceState.Idle,
  val enquiriesState: AsyncResourceState<List<EnquiryItem>> = AsyncResourceState.Idle,
  val logsState: AsyncResourceState<List<AdminLogRecord>> = AsyncResourceState.Idle,
  val selectedPropertyDetail: AsyncResourceState<PropertyItem>? = null,
  val actionLoading: Boolean = false,
  val actionMessage: String? = null,
  val actionError: String? = null
)

data class DwelloUiState(
  val sessionStatus: SessionStatus = SessionStatus.RESTORING,
  val currentUser: AuthenticatedUser? = null,
  val authLoading: Boolean = false,
  val authError: String? = null,
  val authSuccessMessage: String? = null,

  // Email OTP Verification
  val pendingOtpEmail: String? = null,
  val otpLoading: Boolean = false,
  val otpMessage: String? = null,
  val otpError: String? = null,
  val otpResendCooldownSeconds: Int = 0,

  // Forgot Password (3-step Email OTP recovery)
  val forgotPasswordStep: Int = 1,
  val forgotPasswordEmail: String = "",
  val forgotPasswordCode: String = "",
  val forgotPasswordLoading: Boolean = false,
  val forgotPasswordError: String? = null,
  val forgotPasswordMessage: String? = null,

  // Profile Editing
  val profileUpdating: Boolean = false,
  val profileUpdateMessage: String? = null,
  val profileUpdateError: String? = null,

  // Guest & Tenant Discovery & Details
  val approvedPropertiesState: AsyncResourceState<List<PropertyItem>> = AsyncResourceState.Idle,
  val favouritesListState: AsyncResourceState<List<PropertyItem>> = AsyncResourceState.Idle,
  val favouriteIds: Set<String> = emptySet(),
  val favouriteActionIds: Set<String> = emptySet(),
  val favouriteError: String? = null,
  val selectedPropertyDetailState: AsyncResourceState<PropertyItem>? = null,

  // Tenant Enquiries
  val tenantEnquiriesState: AsyncResourceState<List<EnquiryItem>> = AsyncResourceState.Idle,
  val enquirySubmitting: Boolean = false,
  val enquirySubmitError: String? = null,
  val enquirySubmittedSuccess: Boolean = false,

  // Tenant Manual Payments & Automated Rent Virtual Account
  val tenantPaymentsState: AsyncResourceState<List<PaymentRecord>> = AsyncResourceState.Idle,
  val paymentSubmitting: Boolean = false,
  val paymentSubmitError: String? = null,
  val paymentSubmittedSuccess: PaymentRecord? = null,
  val downloadedReceipt: PaymentReceiptDownload? = null,
  val receiptLoading: Boolean = false,
  val receiptError: String? = null,
  val rentPaymentsState: AsyncResourceState<TenantRentPaymentsDashboard> = AsyncResourceState.Idle,
  val virtualAccountProvisioning: Boolean = false,
  val officialRentReceipt: OfficialRentReceipt? = null,

  // Landlord Dashboard & Management
  val landlordPropertiesState: AsyncResourceState<List<PropertyItem>> = AsyncResourceState.Idle,
  val landlordEnquiriesState: AsyncResourceState<List<EnquiryItem>> = AsyncResourceState.Idle,
  val selectedLandlordPropertyDetailState: AsyncResourceState<PropertyItem>? = null,
  val landlordActionLoading: Boolean = false,
  val landlordActionMessage: String? = null,
  val landlordActionError: String? = null,
  val landlordEditSuccessCount: Int = 0,
  val landlordEarningsState: AsyncResourceState<LandlordEarningsDashboard> = AsyncResourceState.Idle,
  val landlordBanks: List<LandlordBankOption> = emptyList(),
  val bankAccountSaving: Boolean = false,
  val bankAccountMessage: String? = null,
  val bankAccountError: String? = null,

  // Image cache-busting token incremented on server sync / upload / delete
  val imageRefreshVersion: Long = 0L,

  // Landlord Post a House
  val postPropertyLoading: Boolean = false,
  val postPropertyUploadProgress: String? = null,
  val postPropertyError: String? = null,
  val postPropertySuccessId: String? = null,
  val pendingUploadPropertyId: String? = null,
  val pendingUploadPhotos: List<SelectedPhotoItem> = emptyList(),
  val pendingUploadNextDisplayOrder: Int = 0,
  val pendingUploadConfirmedImages: List<PropertyPhotoRecord> = emptyList(),

  // Admin Workspace (server-authenticated admin role only)
  val adminState: AdminPortalState = AdminPortalState()
)

class DwelloViewModel(
  internal val repository: DwelloRepository
) : ViewModel() {

  internal val _uiState = MutableStateFlow(
    DwelloUiState(
      sessionStatus = if (repository.hasStoredSession()) {
        SessionStatus.RESTORING
      } else {
        SessionStatus.UNAUTHENTICATED
      }
    )
  )
  val uiState: StateFlow<DwelloUiState> = _uiState.asStateFlow()

  private val confirmedServerImagesCache = mutableMapOf<String, List<PropertyPhotoRecord>>()

  init {
    if (repository.hasStoredSession()) {
      restoreSession()
    } else {
      loadApprovedProperties(silent = false)
    }
  }

  fun restoreSession() {
    if (!repository.hasStoredSession()) {
      _uiState.update {
        it.copy(
          sessionStatus = SessionStatus.UNAUTHENTICATED,
          currentUser = null
        )
      }
      loadApprovedProperties(silent = true)
      return
    }

    _uiState.update { it.copy(sessionStatus = SessionStatus.RESTORING, authError = null) }
    viewModelScope.launch {
      when (val result = repository.restoreSession()) {
        is DwelloApiResult.Success -> {
          onAuthenticatedSuccess(result.data)
        }
        is DwelloApiResult.Error -> {
          repository.clearLocalSession()
          confirmedServerImagesCache.clear()
          _uiState.update {
            it.copy(
              sessionStatus = SessionStatus.UNAUTHENTICATED,
              currentUser = null,
              authError = if (result.isUnauthorized) null else result.message
            )
          }
          loadApprovedProperties(silent = true)
        }
      }
    }
  }

  fun clearAuthError() {
    _uiState.update { it.copy(authError = null, authSuccessMessage = null, otpError = null) }
  }

  fun registerWithOtp(
    fullName: String,
    normalizedPhone: String,
    email: String,
    passwordChars: CharArray,
    role: AuthAccountRole
  ) {
    if (_uiState.value.authLoading) {
      passwordChars.fill('\u0000')
      return
    }
    _uiState.update {
      it.copy(
        authLoading = true,
        authError = null,
        authSuccessMessage = null,
        otpError = null,
        otpMessage = null
      )
    }
    viewModelScope.launch {
      when (val outcome = repository.registerWithOtp(fullName, normalizedPhone, email, passwordChars, role)) {
        is RegistrationOutcome.Authenticated -> onAuthenticatedSuccess(outcome.user)
        is RegistrationOutcome.RequiresOtpVerification -> {
          _uiState.update {
            it.copy(
              authLoading = false,
              pendingOtpEmail = outcome.email,
              otpMessage = outcome.message,
              otpError = null
            )
          }
        }
        is RegistrationOutcome.Error -> {
          _uiState.update { it.copy(authLoading = false, authError = outcome.message) }
        }
      }
    }
  }

  fun registerAndLogin(
    fullName: String,
    normalizedPhone: String,
    email: String?,
    passwordChars: CharArray,
    role: AuthAccountRole
  ) {
    if (_uiState.value.authLoading) {
      passwordChars.fill('\u0000')
      return
    }
    _uiState.update { it.copy(authLoading = true, authError = null) }
    viewModelScope.launch {
      when (val result = repository.registerAndLogin(fullName, normalizedPhone, email, passwordChars, role)) {
        is DwelloApiResult.Success -> onAuthenticatedSuccess(result.data)
        is DwelloApiResult.Error -> _uiState.update { it.copy(authLoading = false, authError = result.message) }
      }
    }
  }

  fun login(
    identifier: String,
    passwordChars: CharArray
  ) {
    if (_uiState.value.authLoading) {
      passwordChars.fill('\u0000')
      return
    }
    _uiState.update { it.copy(authLoading = true, authError = null, otpError = null, otpMessage = null) }
    viewModelScope.launch {
      when (val outcome = repository.loginWithOutcome(identifier, passwordChars)) {
        is LoginOutcome.Authenticated -> onAuthenticatedSuccess(outcome.user)
        is LoginOutcome.RequiresEmailVerification -> {
          _uiState.update {
            it.copy(
              authLoading = false,
              pendingOtpEmail = outcome.email,
              otpMessage = outcome.message,
              otpError = null
            )
          }
        }
        is LoginOutcome.Error -> {
          _uiState.update { it.copy(authLoading = false, authError = outcome.message) }
        }
      }
    }
  }

  fun verifyEmailOtp(email: String, code: String) {
    if (_uiState.value.otpLoading) return
    _uiState.update { it.copy(otpLoading = true, otpError = null, otpMessage = null) }
    viewModelScope.launch {
      val res = repository.verifyEmailOtp(email, code)
      if (res.success && res.authenticatedUser != null) {
        onAuthenticatedSuccess(res.authenticatedUser)
      } else if (res.success) {
        _uiState.update {
          it.copy(
            otpLoading = false,
            pendingOtpEmail = null,
            authSuccessMessage = res.message
          )
        }
      } else {
        _uiState.update { it.copy(otpLoading = false, otpError = res.message) }
      }
    }
  }

  fun resendEmailOtp(email: String) {
    if (_uiState.value.otpLoading) return
    _uiState.update { it.copy(otpLoading = true, otpError = null, otpMessage = null) }
    viewModelScope.launch {
      val res = repository.resendEmailOtp(email)
      _uiState.update {
        it.copy(
          otpLoading = false,
          otpMessage = if (res.success) res.message else null,
          otpError = if (!res.success) res.message else null,
          otpResendCooldownSeconds = res.cooldownSeconds ?: if (res.success) 60 else 0
        )
      }
    }
  }

  fun clearPendingOtp() {
    _uiState.update { it.copy(pendingOtpEmail = null, otpError = null, otpMessage = null) }
  }

  fun startForgotPassword(email: String) {
    if (_uiState.value.forgotPasswordLoading) return
    val cleanEmail = email.trim().lowercase()
    _uiState.update {
      it.copy(
        forgotPasswordLoading = true,
        forgotPasswordError = null,
        forgotPasswordMessage = null
      )
    }
    viewModelScope.launch {
      val res = repository.forgotPassword(cleanEmail)
      _uiState.update {
        it.copy(
          forgotPasswordLoading = false,
          forgotPasswordEmail = cleanEmail,
          forgotPasswordStep = if (res.success) 2 else it.forgotPasswordStep,
          forgotPasswordMessage = if (res.success) res.message else null,
          forgotPasswordError = if (!res.success) res.message else null
        )
      }
    }
  }

  fun verifyResetOtp(email: String, code: String) {
    if (_uiState.value.forgotPasswordLoading) return
    _uiState.update {
      it.copy(forgotPasswordLoading = true, forgotPasswordError = null, forgotPasswordMessage = null)
    }
    viewModelScope.launch {
      val res = repository.verifyResetOtp(email, code)
      _uiState.update {
        it.copy(
          forgotPasswordLoading = false,
          forgotPasswordCode = code.trim(),
          forgotPasswordStep = if (res.success) 3 else 2,
          forgotPasswordMessage = if (res.success) res.message else null,
          forgotPasswordError = if (!res.success) res.message else null
        )
      }
    }
  }

  fun completePasswordReset(email: String, code: String, newPassword: String) {
    if (_uiState.value.forgotPasswordLoading) return
    _uiState.update {
      it.copy(forgotPasswordLoading = true, forgotPasswordError = null, forgotPasswordMessage = null)
    }
    viewModelScope.launch {
      val res = repository.resetPassword(email, code, newPassword)
      _uiState.update {
        it.copy(
          forgotPasswordLoading = false,
          forgotPasswordStep = if (res.success) 4 else 3,
          forgotPasswordMessage = if (res.success) res.message else null,
          forgotPasswordError = if (!res.success) res.message else null,
          authSuccessMessage = if (res.success) res.message else null
        )
      }
    }
  }

  fun resetForgotPasswordFlow() {
    _uiState.update {
      it.copy(
        forgotPasswordStep = 1,
        forgotPasswordEmail = "",
        forgotPasswordCode = "",
        forgotPasswordLoading = false,
        forgotPasswordError = null,
        forgotPasswordMessage = null
      )
    }
  }

  fun updateProfile(fullName: String, phone: String, email: String?) {
    if (_uiState.value.profileUpdating) return
    _uiState.update { it.copy(profileUpdating = true, profileUpdateError = null, profileUpdateMessage = null) }
    viewModelScope.launch {
      when (val res = repository.updateCurrentUser(fullName, phone, email)) {
        is DwelloApiResult.Success -> {
          _uiState.update {
            it.copy(
              profileUpdating = false,
              currentUser = res.data,
              profileUpdateMessage = res.message ?: "Profile updated."
            )
          }
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(res)) return@launch
          _uiState.update {
            it.copy(profileUpdating = false, profileUpdateError = res.message)
          }
        }
      }
    }
  }

  fun clearProfileFeedback() {
    _uiState.update { it.copy(profileUpdateError = null, profileUpdateMessage = null) }
  }

  fun logout() {
    _uiState.update { it.copy(authLoading = true) }
    viewModelScope.launch {
      repository.logout()
      confirmedServerImagesCache.clear()
      _uiState.value = DwelloUiState(
        sessionStatus = SessionStatus.UNAUTHENTICATED,
        currentUser = null,
        authLoading = false
      )
      loadApprovedProperties(silent = false)
    }
  }

  private fun onAuthenticatedSuccess(user: AuthenticatedUser) {
    confirmedServerImagesCache.clear()
    _uiState.value = DwelloUiState(
      sessionStatus = SessionStatus.AUTHENTICATED,
      currentUser = user,
      authLoading = false,
      authError = null
    )
    when (user.role) {
      AuthAccountRole.TENANT -> loadTenantData()
      AuthAccountRole.LANDLORD -> loadLandlordData()
      AuthAccountRole.ADMIN -> loadAdminOverviewAndQueues()
    }
  }

  internal fun currentRole(): AuthAccountRole? {
    val state = _uiState.value
    return if (state.sessionStatus == SessionStatus.AUTHENTICATED) {
      state.currentUser?.role
    } else {
      null
    }
  }

  private fun mergeConfirmedImages(item: PropertyItem): PropertyItem {
    val userId = _uiState.value.currentUser?.id.orEmpty()
    if (item.photoUris.isNotEmpty()) {
      confirmedServerImagesCache[item.id] = item.serverImages
      if (userId.isNotBlank() && item.serverImages.isNotEmpty()) {
        repository.saveConfirmedImagesForProperty(userId, item.id, item.serverImages)
      }
      return item
    }
    val inMemory = confirmedServerImagesCache[item.id].orEmpty()
    val cached = if (inMemory.isNotEmpty()) {
      inMemory
    } else if (userId.isNotBlank()) {
      repository.getConfirmedImagesForProperty(userId, item.id).also { persisted ->
        if (persisted.isNotEmpty()) {
          confirmedServerImagesCache[item.id] = persisted
        }
      }
    } else {
      emptyList()
    }
    return if (cached.isNotEmpty()) {
      val ordered = cached.sortedBy { it.displayOrder }
      item.copy(
        photoUris = ordered.map { it.imageUrl },
        serverImages = ordered
      )
    } else {
      item
    }
  }

  fun refreshOnForeground() {
    when (currentRole()) {
      AuthAccountRole.TENANT -> loadTenantData(silent = true)
      AuthAccountRole.LANDLORD -> loadLandlordData(silent = true)
      AuthAccountRole.ADMIN -> loadAdminOverviewAndQueues(silent = true)
      null -> loadApprovedProperties(silent = true)
    }
  }

  fun loadTenantData(silent: Boolean = false) {
    val role = currentRole()
    if (!RoleNavigationRouter.canBrowseApprovedProperties(role)) return
    loadApprovedProperties(silent = silent)
    if (role == AuthAccountRole.TENANT) {
      loadFavourites()
      loadTenantEnquiries()
    }
  }

  fun loadApprovedProperties(silent: Boolean = false) {
    if (!RoleNavigationRouter.canBrowseApprovedProperties(currentRole())) return
    val alreadyLoaded = _uiState.value.approvedPropertiesState is AsyncResourceState.Success
    if (!silent || !alreadyLoaded) {
      _uiState.update { it.copy(approvedPropertiesState = AsyncResourceState.Loading) }
    }
    viewModelScope.launch {
      when (val result = repository.getApprovedProperties()) {
        is DwelloApiResult.Success -> {
          _uiState.update { state ->
            state.copy(
              approvedPropertiesState = AsyncResourceState.Success(result.data),
              imageRefreshVersion = state.imageRefreshVersion + 1L
            )
          }
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          if (silent && _uiState.value.approvedPropertiesState is AsyncResourceState.Success) {
            return@launch
          }
          _uiState.update { it.copy(approvedPropertiesState = AsyncResourceState.Error(result.message)) }
        }
      }
    }
  }

  fun loadFavourites() {
    if (currentRole() != AuthAccountRole.TENANT) return
    val alreadyLoaded = _uiState.value.favouritesListState is AsyncResourceState.Success
    if (!alreadyLoaded) {
      _uiState.update { it.copy(favouritesListState = AsyncResourceState.Loading) }
    }
    viewModelScope.launch {
      when (val result = repository.getFavourites()) {
        is DwelloApiResult.Success -> {
          val ids = result.data.map { it.id }.toSet()
          _uiState.update {
            it.copy(
              favouriteIds = ids,
              favouritesListState = AsyncResourceState.Success(result.data),
              favouriteError = null
            )
          }
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update {
            it.copy(
              favouriteError = result.message,
              favouritesListState = AsyncResourceState.Error(result.message)
            )
          }
        }
      }
    }
  }

  fun toggleFavourite(propertyId: String) {
    if (currentRole() != AuthAccountRole.TENANT) return
    if (_uiState.value.favouriteActionIds.contains(propertyId)) return
    val currentlyFav = _uiState.value.favouriteIds.contains(propertyId)
    _uiState.update {
      it.copy(
        favouriteActionIds = it.favouriteActionIds + propertyId,
        favouriteError = null
      )
    }
    viewModelScope.launch {
      val result = if (currentlyFav) {
        repository.removeFavourite(propertyId)
      } else {
        repository.addFavourite(propertyId)
      }
      when (result) {
        is DwelloApiResult.Success -> {
          _uiState.update { state ->
            val nextFavs = if (currentlyFav) state.favouriteIds - propertyId else state.favouriteIds + propertyId
            state.copy(
              favouriteIds = nextFavs,
              favouriteActionIds = state.favouriteActionIds - propertyId
            )
          }
          loadFavourites()
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update { state ->
            state.copy(
              favouriteActionIds = state.favouriteActionIds - propertyId,
              favouriteError = result.message
            )
          }
        }
      }
    }
  }

  fun openPropertyDetails(propertySummary: PropertyItem) {
    val role = currentRole()
    if (!RoleNavigationRouter.canAccessPropertyDetails(role)) {
      // Guest fallback: show listing summary directly without triggering a 403 server call
      _uiState.update { it.copy(selectedPropertyDetailState = AsyncResourceState.Success(propertySummary)) }
      return
    }
    _uiState.update {
      it.copy(selectedPropertyDetailState = AsyncResourceState.Loading)
    }
    viewModelScope.launch {
      when (val result = repository.getPropertyDetails(propertySummary.id)) {
        is DwelloApiResult.Success -> {
          val detail = result.data
          _uiState.update { state ->
            val syncedListState = when (val listState = state.approvedPropertiesState) {
              is AsyncResourceState.Success -> {
                val updatedList = listState.data.map { existing ->
                  if (existing.id == detail.id) detail else existing
                }
                AsyncResourceState.Success(updatedList)
              }
              else -> listState
            }
            state.copy(
              selectedPropertyDetailState = AsyncResourceState.Success(detail),
              approvedPropertiesState = syncedListState,
              imageRefreshVersion = state.imageRefreshVersion + 1L
            )
          }
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update {
            it.copy(selectedPropertyDetailState = AsyncResourceState.Error(result.message))
          }
        }
      }
    }
  }

  fun closePropertyDetails() {
    _uiState.update { it.copy(selectedPropertyDetailState = null) }
  }

  fun openLandlordPropertyDetails(propertySummary: PropertyItem) {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    _uiState.update {
      it.copy(selectedLandlordPropertyDetailState = AsyncResourceState.Loading)
    }
    viewModelScope.launch {
      when (val result = repository.getLandlordPropertyDetails(propertySummary.id)) {
        is DwelloApiResult.Success -> {
          val resolved = mergeConfirmedImages(result.data)
          _uiState.update {
            it.copy(selectedLandlordPropertyDetailState = AsyncResourceState.Success(resolved))
          }
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update {
            it.copy(
              selectedLandlordPropertyDetailState = AsyncResourceState.Success(
                mergeConfirmedImages(propertySummary)
              )
            )
          }
        }
      }
    }
  }

  fun closeLandlordPropertyDetails() {
    _uiState.update { it.copy(selectedLandlordPropertyDetailState = null) }
  }

  fun loadTenantEnquiries() {
    if (!RoleNavigationRouter.canSubmitPropertyEnquiry(currentRole())) return
    _uiState.update { it.copy(tenantEnquiriesState = AsyncResourceState.Loading) }
    viewModelScope.launch {
      when (val result = repository.getTenantEnquiries()) {
        is DwelloApiResult.Success -> {
          _uiState.update { it.copy(tenantEnquiriesState = AsyncResourceState.Success(result.data)) }
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update { it.copy(tenantEnquiriesState = AsyncResourceState.Error(result.message)) }
        }
      }
    }
  }

  fun submitEnquiry(
    propertyId: String,
    message: String?,
    preferredInspectionDate: String?
  ) {
    if (!RoleNavigationRouter.canSubmitPropertyEnquiry(currentRole())) return
    if (_uiState.value.enquirySubmitting) return
    _uiState.update {
      it.copy(enquirySubmitting = true, enquirySubmitError = null, enquirySubmittedSuccess = false)
    }
    viewModelScope.launch {
      when (val result = repository.submitEnquiry(propertyId, message, preferredInspectionDate)) {
        is DwelloApiResult.Success -> {
          _uiState.update {
            it.copy(enquirySubmitting = false, enquirySubmitError = null, enquirySubmittedSuccess = true)
          }
          loadTenantEnquiries()
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update {
            it.copy(enquirySubmitting = false, enquirySubmitError = result.message, enquirySubmittedSuccess = false)
          }
        }
      }
    }
  }

  fun resetEnquirySubmissionState() {
    _uiState.update {
      it.copy(enquirySubmitting = false, enquirySubmitError = null, enquirySubmittedSuccess = false)
    }
  }

  fun loadLandlordData(silent: Boolean = false) {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    val currentState = _uiState.value
    val shouldShowPropsLoading = !silent || currentState.landlordPropertiesState !is AsyncResourceState.Success
    val shouldShowEnquiriesLoading = !silent || currentState.landlordEnquiriesState !is AsyncResourceState.Success
    if (shouldShowPropsLoading || shouldShowEnquiriesLoading) {
      _uiState.update { state ->
        state.copy(
          landlordPropertiesState = if (shouldShowPropsLoading) AsyncResourceState.Loading else state.landlordPropertiesState,
          landlordEnquiriesState = if (shouldShowEnquiriesLoading) AsyncResourceState.Loading else state.landlordEnquiriesState
        )
      }
    }
    val ownerUserId = currentState.currentUser?.id
    viewModelScope.launch {
      val propsDeferred = async { repository.getLandlordProperties(ownerUserId = ownerUserId) }
      val enquiriesDeferred = async { repository.getLandlordEnquiries() }

      val propsResult = propsDeferred.await()
      val enquiriesResult = enquiriesDeferred.await()

      if ((propsResult is DwelloApiResult.Error && handleUnauthorizedIfNeeded(propsResult)) ||
        (enquiriesResult is DwelloApiResult.Error && handleUnauthorizedIfNeeded(enquiriesResult))
      ) {
        return@launch
      }

      _uiState.update { state ->
        val nextPropsState = when (propsResult) {
          is DwelloApiResult.Success -> AsyncResourceState.Success(
            propsResult.data.map { mergeConfirmedImages(it) }
          )
          is DwelloApiResult.Error -> {
            if (silent && state.landlordPropertiesState is AsyncResourceState.Success) {
              state.landlordPropertiesState
            } else {
              AsyncResourceState.Error(propsResult.message)
            }
          }
        }
        val nextEnquiriesState = when (enquiriesResult) {
          is DwelloApiResult.Success -> AsyncResourceState.Success(enquiriesResult.data)
          is DwelloApiResult.Error -> {
            if (silent && state.landlordEnquiriesState is AsyncResourceState.Success) {
              state.landlordEnquiriesState
            } else {
              AsyncResourceState.Error(enquiriesResult.message)
            }
          }
        }
        state.copy(
          landlordPropertiesState = nextPropsState,
          landlordEnquiriesState = nextEnquiriesState,
          imageRefreshVersion = if (propsResult is DwelloApiResult.Success) {
            state.imageRefreshVersion + 1L
          } else {
            state.imageRefreshVersion
          }
        )
      }
    }
  }

  fun loadLandlordEnquiries() {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    _uiState.update { it.copy(landlordEnquiriesState = AsyncResourceState.Loading) }
    viewModelScope.launch {
      when (val result = repository.getLandlordEnquiries()) {
        is DwelloApiResult.Success -> {
          _uiState.update { it.copy(landlordEnquiriesState = AsyncResourceState.Success(result.data)) }
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update { it.copy(landlordEnquiriesState = AsyncResourceState.Error(result.message)) }
        }
      }
    }
  }

  fun createProperty(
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
    selectedPhotos: List<SelectedPhotoItem> = emptyList()
  ) {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    if (_uiState.value.postPropertyLoading) return

    val existingPropertyId = _uiState.value.pendingUploadPropertyId
    val existingPendingPhotos = _uiState.value.pendingUploadPhotos
    val existingNextOrder = _uiState.value.pendingUploadNextDisplayOrder
    val existingConfirmed = _uiState.value.pendingUploadConfirmedImages

    _uiState.update {
      it.copy(
        postPropertyLoading = true,
        postPropertyUploadProgress = if (existingPropertyId != null) {
          "Retrying photo upload..."
        } else {
          "Saving property listing..."
        },
        postPropertyError = null,
        postPropertySuccessId = null
      )
    }

    viewModelScope.launch {
      val result = if (existingPropertyId != null) {
        val retryPhotos = existingPendingPhotos.ifEmpty { selectedPhotos }
        repository.uploadRemainingPropertyImages(
          propertyId = existingPropertyId,
          photos = retryPhotos,
          startDisplayOrder = existingNextOrder,
          alreadyUploaded = existingConfirmed,
          successMessage = "Property and photos submitted for HOMEPADI review.",
          onUploadProgress = { idx, total ->
            _uiState.update {
              it.copy(postPropertyUploadProgress = "Uploading photo $idx of $total...")
            }
          }
        )
      } else {
        repository.createPropertyWithImages(
          title = title,
          propertyTypeDisplay = propertyTypeDisplay,
          bedrooms = bedrooms,
          bathrooms = bathrooms,
          rentAmount = rentAmount,
          rentalPeriod = rentalPeriod,
          description = description,
          neighbourhood = neighbourhood,
          fullAddress = fullAddress,
          landmark = landmark,
          photos = selectedPhotos,
          onUploadProgress = { idx, total ->
            _uiState.update {
              it.copy(postPropertyUploadProgress = "Uploading photo $idx of $total...")
            }
          }
        )
      }

      val activeUserId = _uiState.value.currentUser?.id.orEmpty()
      when (result) {
        is PropertySubmissionResult.Success -> {
          if (result.uploadedImages.isNotEmpty()) {
            val ordered = result.uploadedImages.sortedBy { it.displayOrder }
            confirmedServerImagesCache[result.propertyId] = ordered
            if (activeUserId.isNotBlank()) {
              repository.saveConfirmedImagesForProperty(activeUserId, result.propertyId, ordered)
            }
          }
          _uiState.update { state ->
            state.copy(
              postPropertyLoading = false,
              postPropertyUploadProgress = null,
              postPropertyError = null,
              postPropertySuccessId = result.propertyId.ifBlank { "submitted" },
              pendingUploadPropertyId = null,
              pendingUploadPhotos = emptyList(),
              pendingUploadNextDisplayOrder = 0,
              pendingUploadConfirmedImages = emptyList(),
              imageRefreshVersion = state.imageRefreshVersion + 1L
            )
          }
          loadLandlordData()
        }
        is PropertySubmissionResult.MetadataSavedUploadFailed -> {
          if (result.isUnauthorized) {
            handleUnauthorizedIfNeeded(
              DwelloApiResult.Error(result.message, httpCode = 401, isUnauthorized = true)
            )
            return@launch
          }
          if (result.uploadedImages.isNotEmpty()) {
            val ordered = result.uploadedImages.sortedBy { it.displayOrder }
            confirmedServerImagesCache[result.propertyId] = ordered
            if (activeUserId.isNotBlank()) {
              repository.saveConfirmedImagesForProperty(activeUserId, result.propertyId, ordered)
            }
          }
          _uiState.update { state ->
            state.copy(
              postPropertyLoading = false,
              postPropertyUploadProgress = null,
              postPropertyError = "Property saved (ID: ${result.propertyId}), but photo upload failed: ${result.message}",
              postPropertySuccessId = null,
              pendingUploadPropertyId = result.propertyId,
              pendingUploadPhotos = result.remainingPhotos,
              pendingUploadNextDisplayOrder = result.nextDisplayOrder,
              pendingUploadConfirmedImages = result.uploadedImages,
              imageRefreshVersion = state.imageRefreshVersion + 1L
            )
          }
          loadLandlordData()
        }
        is PropertySubmissionResult.Failure -> {
          if (result.isUnauthorized) {
            handleUnauthorizedIfNeeded(
              DwelloApiResult.Error(result.message, httpCode = 401, isUnauthorized = true)
            )
            return@launch
          }
          _uiState.update {
            it.copy(
              postPropertyLoading = false,
              postPropertyUploadProgress = null,
              postPropertyError = result.message,
              postPropertySuccessId = null
            )
          }
        }
      }
    }
  }

  fun resetPostPropertyState() {
    _uiState.update {
      it.copy(
        postPropertyLoading = false,
        postPropertyUploadProgress = null,
        postPropertyError = null,
        postPropertySuccessId = null,
        pendingUploadPropertyId = null,
        pendingUploadPhotos = emptyList(),
        pendingUploadNextDisplayOrder = 0,
        pendingUploadConfirmedImages = emptyList()
      )
    }
  }

  fun updatePropertyListing(
    propertyId: String,
    title: String,
    rentAmount: Long,
    neighbourhood: String,
    description: String,
    fullAddress: String?,
    landmark: String?,
    existingImages: List<PropertyPhotoRecord> = emptyList(),
    imageIdsToDelete: List<String> = emptyList(),
    newPhotosToUpload: List<SelectedPhotoItem> = emptyList(),
    propertyTypeDisplay: String? = null,
    bedrooms: Int? = null,
    bathrooms: Int? = null,
    rentalPeriod: RentalPeriod? = null
  ) {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    if (_uiState.value.landlordActionLoading) return
    _uiState.update {
      it.copy(landlordActionLoading = true, landlordActionError = null, landlordActionMessage = null)
    }
    viewModelScope.launch {
      val updateResult = repository.updateProperty(
        propertyId = propertyId,
        title = title,
        rentAmount = rentAmount,
        neighbourhood = neighbourhood,
        description = description,
        fullAddress = fullAddress,
        landmark = landmark,
        propertyTypeDisplay = propertyTypeDisplay,
        bedrooms = bedrooms,
        bathrooms = bathrooms,
        rentalPeriod = rentalPeriod
      )

      when (updateResult) {
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(updateResult)) return@launch
          _uiState.update {
            it.copy(landlordActionLoading = false, landlordActionError = updateResult.message)
          }
          return@launch
        }
        is DwelloApiResult.Success -> Unit
      }

      val successfullyDeletedIds = mutableSetOf<String>()
      var photoOperationError: String? = null
      for (imageId in imageIdsToDelete) {
        when (val delRes = repository.deletePropertyImage(propertyId, imageId)) {
          is DwelloApiResult.Success -> successfullyDeletedIds.add(imageId)
          is DwelloApiResult.Error -> {
            if (handleUnauthorizedIfNeeded(delRes)) return@launch
            photoOperationError = "Listing details saved, but failed to remove an existing photo: ${delRes.message}"
            break
          }
        }
      }

      val remainingImages = existingImages
        .filter { record -> record.id == null || !successfullyDeletedIds.contains(record.id) }
        .toMutableList()

      if (photoOperationError == null && newPhotosToUpload.isNotEmpty()) {
        val nextOrder = (remainingImages.maxOfOrNull { it.displayOrder } ?: -1) + 1
        when (
          val uploadRes = repository.uploadRemainingPropertyImages(
            propertyId = propertyId,
            photos = newPhotosToUpload,
            startDisplayOrder = nextOrder,
            alreadyUploaded = emptyList()
          )
        ) {
          is PropertySubmissionResult.Success -> remainingImages.addAll(uploadRes.uploadedImages)
          is PropertySubmissionResult.MetadataSavedUploadFailed -> {
            if (uploadRes.isUnauthorized) {
              handleUnauthorizedIfNeeded(DwelloApiResult.Error(uploadRes.message, 401, true))
              return@launch
            }
            remainingImages.addAll(uploadRes.uploadedImages)
            photoOperationError = "Listing details saved, but photo upload failed: ${uploadRes.message}"
          }
          is PropertySubmissionResult.Failure -> {
            if (uploadRes.isUnauthorized) {
              handleUnauthorizedIfNeeded(DwelloApiResult.Error(uploadRes.message, 401, true))
              return@launch
            }
            photoOperationError = "Listing details saved, but photo upload failed: ${uploadRes.message}"
          }
        }
      }

      val activeUserId = _uiState.value.currentUser?.id.orEmpty()
      if (remainingImages.isNotEmpty()) {
        val ordered = remainingImages.sortedBy { it.displayOrder }
        confirmedServerImagesCache[propertyId] = ordered
        if (activeUserId.isNotBlank()) {
          repository.saveConfirmedImagesForProperty(activeUserId, propertyId, ordered)
        }
      } else if (successfullyDeletedIds.isNotEmpty() && photoOperationError == null) {
        confirmedServerImagesCache.remove(propertyId)
        if (activeUserId.isNotBlank()) {
          repository.removeConfirmedImagesForProperty(activeUserId, propertyId)
        }
      }

      _uiState.update { state ->
        state.copy(
          landlordActionLoading = false,
          landlordActionMessage = if (photoOperationError == null) {
            updateResult.message ?: "Listing updated and sent for HOMEPADI approval."
          } else {
            null
          },
          landlordActionError = photoOperationError,
          landlordEditSuccessCount = if (photoOperationError == null) {
            state.landlordEditSuccessCount + 1
          } else {
            state.landlordEditSuccessCount
          },
          imageRefreshVersion = state.imageRefreshVersion + 1L
        )
      }
      loadLandlordData()
    }
  }

  fun togglePropertyAvailability(property: PropertyItem) {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    if (property.approvalStatus != com.example.data.PropertyApprovalStatus.APPROVED &&
      property.approvalStatus != com.example.data.PropertyApprovalStatus.UNAVAILABLE
    ) {
      return
    }
    if (_uiState.value.landlordActionLoading) return
    val makeAvailable = property.approvalStatus == com.example.data.PropertyApprovalStatus.UNAVAILABLE
    _uiState.update {
      it.copy(landlordActionLoading = true, landlordActionError = null, landlordActionMessage = null)
    }
    viewModelScope.launch {
      when (val result = repository.updatePropertyAvailability(property.id, makeAvailable)) {
        is DwelloApiResult.Success -> {
          val msg = if (makeAvailable) {
            "Property marked as Available."
          } else {
            "Property marked as Unavailable and hidden from tenant searches."
          }
          _uiState.update { it.copy(landlordActionLoading = false, landlordActionMessage = msg) }
          loadLandlordData()
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update { it.copy(landlordActionLoading = false, landlordActionError = result.message) }
        }
      }
    }
  }

  fun deleteLandlordProperty(propertyId: String) {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    if (_uiState.value.landlordActionLoading) return
    _uiState.update {
      it.copy(landlordActionLoading = true, landlordActionError = null, landlordActionMessage = null)
    }
    viewModelScope.launch {
      when (val res = repository.deleteProperty(propertyId)) {
        is DwelloApiResult.Success -> {
          val uid = _uiState.value.currentUser?.id.orEmpty()
          confirmedServerImagesCache.remove(propertyId)
          if (uid.isNotBlank()) repository.removeConfirmedImagesForProperty(uid, propertyId)
          _uiState.update {
            it.copy(landlordActionLoading = false, landlordActionMessage = res.data)
          }
          loadLandlordData()
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(res)) return@launch
          _uiState.update { it.copy(landlordActionLoading = false, landlordActionError = res.message) }
        }
      }
    }
  }

  fun updateEnquiryStatus(enquiryId: String, newStatus: EnquiryStatus) {
    if (!RoleNavigationRouter.canAccessLandlordManagement(currentRole())) return
    if (_uiState.value.landlordActionLoading) return
    _uiState.update {
      it.copy(landlordActionLoading = true, landlordActionError = null, landlordActionMessage = null)
    }
    viewModelScope.launch {
      when (val result = repository.updateEnquiryStatus(enquiryId, newStatus)) {
        is DwelloApiResult.Success -> {
          _uiState.update {
            it.copy(landlordActionLoading = false, landlordActionMessage = "Enquiry marked as ${result.data.apiValue}.")
          }
          loadLandlordEnquiries()
        }
        is DwelloApiResult.Error -> {
          if (handleUnauthorizedIfNeeded(result)) return@launch
          _uiState.update { it.copy(landlordActionLoading = false, landlordActionError = result.message) }
        }
      }
    }
  }

  fun clearLandlordFeedback() {
    _uiState.update {
      it.copy(landlordActionMessage = null, landlordActionError = null, bankAccountMessage = null, bankAccountError = null)
    }
  }

  internal fun handleUnauthorizedIfNeeded(error: DwelloApiResult.Error): Boolean {
    if (error.isUnauthorized) {
      repository.clearLocalSession()
      confirmedServerImagesCache.clear()
      _uiState.value = DwelloUiState(
        sessionStatus = SessionStatus.UNAUTHENTICATED,
        currentUser = null,
        authError = error.message
      )
      loadApprovedProperties(silent = true)
      return true
    }
    return false
  }

  class Factory(private val repository: DwelloRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return DwelloViewModel(repository) as T
    }
  }
}
