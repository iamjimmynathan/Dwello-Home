package com.example.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface DwelloApiService {

  // --- Authentication, OTP & Profile ---
  @POST("api/auth/register")
  suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

  @POST("api/auth/login")
  suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

  @POST("api/auth/verify-email-otp")
  suspend fun verifyEmailOtp(@Body request: VerifyEmailOtpRequest): Response<OtpActionResponse>

  @POST("api/auth/resend-email-otp")
  suspend fun resendEmailOtp(@Body request: ResendEmailOtpRequest): Response<OtpActionResponse>

  @POST("api/auth/forgot-password")
  suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<OtpActionResponse>

  @POST("api/auth/verify-reset-otp")
  suspend fun verifyResetOtp(@Body request: VerifyResetOtpRequest): Response<OtpActionResponse>

  @POST("api/auth/reset-password")
  suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<OtpActionResponse>

  @GET("api/auth/me")
  suspend fun getCurrentUser(): Response<MeResponse>

  @PATCH("api/auth/me")
  suspend fun updateCurrentUser(@Body request: UpdateMeRequest): Response<MeResponse>

  @POST("api/auth/logout")
  suspend fun logout(): Response<ApiMessageResponse>

  // --- Public & Tenant Property Discovery ---
  @GET("api/properties")
  suspend fun getApprovedProperties(
    @Query("search") search: String? = null,
    @Query("neighbourhood") neighbourhood: String? = null,
    @Query("property_type") propertyType: String? = null,
    @Query("min_rent") minRent: Long? = null,
    @Query("max_rent") maxRent: Long? = null,
    @Query("bedrooms") bedrooms: Int? = null,
    @Query("bathrooms") bathrooms: Int? = null,
    @Query("rent_period") rentPeriod: String? = null,
    @Query("sort") sort: String? = null
  ): Response<PropertiesListResponse>

  @GET("api/properties/{id}")
  suspend fun getPropertyById(@Path("id") id: String): Response<PropertyDetailResponse>

  // --- Favourites ---
  @GET("api/favourites")
  suspend fun getFavourites(): Response<PropertiesListResponse>

  @POST("api/favourites/{id}")
  suspend fun addFavourite(@Path("id") propertyId: String): Response<ApiMessageResponse>

  @DELETE("api/favourites/{id}")
  suspend fun removeFavourite(@Path("id") propertyId: String): Response<ApiMessageResponse>

  // --- Tenant Enquiries ---
  @POST("api/enquiries")
  suspend fun submitEnquiry(@Body request: CreateEnquiryRequest): Response<CreateEnquiryResponse>

  @GET("api/tenant/enquiries")
  suspend fun getTenantEnquiries(): Response<EnquiriesListResponse>

  // --- Tenant Manual Payments & Automated Virtual Account ---
  @Multipart
  @POST("api/payments")
  suspend fun submitManualPayment(
    @Part("property_id") propertyId: RequestBody,
    @Part("amount") amount: RequestBody,
    @Part("is_partial") isPartial: RequestBody,
    @Part("payment_purpose") paymentPurpose: RequestBody,
    @Part("transaction_reference") transactionReference: RequestBody,
    @Part receipt: MultipartBody.Part
  ): Response<PaymentResponse>

  @GET("api/tenant/payments")
  suspend fun getTenantPayments(): Response<PaymentsListResponse>

  @GET("api/payments/{id}/receipt")
  suspend fun downloadPaymentReceipt(@Path("id") paymentId: String): Response<ResponseBody>

  @GET("api/tenant/rent-payments")
  suspend fun getTenantRentPayments(): Response<TenantRentPaymentsResponse>

  @POST("api/tenant/virtual-account")
  suspend fun requestTenantVirtualAccount(): Response<VirtualAccountResponse>

  @GET("api/tenant/rent-receipts/{id}")
  suspend fun getTenantRentReceipt(@Path("id") receiptId: String): Response<RentReceiptResponse>

  // --- Landlord Properties, Photos, Enquiries & Earnings ---
  @POST("api/properties")
  suspend fun createProperty(@Body request: CreatePropertyRequest): Response<CreatePropertyResponse>

  @Multipart
  @POST("api/properties/{id}/images")
  suspend fun uploadPropertyImage(
    @Path("id") propertyId: String,
    @Part image: MultipartBody.Part,
    @Part("display_order") displayOrder: RequestBody? = null
  ): Response<UploadPropertyImageResponse>

  @DELETE("api/properties/{id}/images/{imageId}")
  suspend fun deletePropertyImage(
    @Path("id") propertyId: String,
    @Path("imageId") imageId: String
  ): Response<ApiMessageResponse>

  @PATCH("api/properties/{id}/images/reorder")
  suspend fun reorderPropertyImages(
    @Path("id") propertyId: String,
    @Body request: ReorderPropertyImagesRequest
  ): Response<ReorderPropertyImagesResponse>

  @GET("api/landlord/properties")
  suspend fun getLandlordProperties(): Response<PropertiesListResponse>

  @GET("api/landlord/properties/{id}")
  suspend fun getLandlordPropertyById(@Path("id") id: String): Response<PropertyDetailResponse>

  @GET("api/landlord/stats")
  suspend fun getLandlordStats(): Response<LandlordStatsResponse>

  @PATCH("api/properties/{id}")
  suspend fun updateProperty(
    @Path("id") propertyId: String,
    @Body request: UpdatePropertyRequest
  ): Response<UpdatePropertyResponse>

  @PATCH("api/properties/{id}/availability")
  suspend fun updatePropertyAvailability(
    @Path("id") propertyId: String,
    @Body request: UpdateAvailabilityRequest
  ): Response<UpdateAvailabilityResponse>

  @DELETE("api/properties/{id}")
  suspend fun deleteProperty(@Path("id") propertyId: String): Response<ApiMessageResponse>

  @GET("api/landlord/enquiries")
  suspend fun getLandlordEnquiries(): Response<EnquiriesListResponse>

  @PATCH("api/landlord/enquiries/{id}")
  suspend fun updateEnquiryStatus(
    @Path("id") enquiryId: String,
    @Body request: UpdateEnquiryStatusRequest
  ): Response<UpdateEnquiryStatusResponse>

  @GET("api/landlord/rent-earnings")
  suspend fun getLandlordRentEarnings(): Response<LandlordRentEarningsResponse>

  @GET("api/landlord/banks")
  suspend fun getLandlordBanks(): Response<LandlordBanksResponse>

  @POST("api/landlord/bank-account")
  suspend fun saveLandlordBankAccount(@Body request: SaveBankAccountRequest): Response<SaveBankAccountResponse>

  @GET("api/landlord/payouts/{id}/receipt")
  suspend fun getLandlordPayoutReceipt(@Path("id") payoutId: String): Response<RentReceiptResponse>

  // --- Admin Portal ---
  @GET("api/admin/stats")
  suspend fun getAdminStats(): Response<AdminStatsResponse>

  @GET("api/admin/properties")
  suspend fun getAdminProperties(): Response<PropertiesListResponse>

  @GET("api/admin/properties/{id}")
  suspend fun getAdminPropertyById(@Path("id") propertyId: String): Response<PropertyDetailResponse>

  @POST("api/admin/properties/{id}/approve")
  suspend fun approveAdminProperty(@Path("id") propertyId: String): Response<ApiMessageResponse>

  @POST("api/admin/properties/{id}/reject")
  suspend fun rejectAdminProperty(
    @Path("id") propertyId: String,
    @Body request: AdminRejectRequest
  ): Response<ApiMessageResponse>

  @PATCH("api/admin/properties/{id}")
  suspend fun updateAdminProperty(
    @Path("id") propertyId: String,
    @Body request: UpdatePropertyRequest
  ): Response<UpdatePropertyResponse>

  @DELETE("api/admin/properties/{id}")
  suspend fun deleteAdminProperty(@Path("id") propertyId: String): Response<ApiMessageResponse>

  @Multipart
  @POST("api/admin/properties/{id}/images")
  suspend fun uploadAdminPropertyImage(
    @Path("id") propertyId: String,
    @Part image: MultipartBody.Part,
    @Part("display_order") displayOrder: RequestBody? = null
  ): Response<UploadPropertyImageResponse>

  @DELETE("api/admin/properties/{id}/images/{imageId}")
  suspend fun deleteAdminPropertyImage(
    @Path("id") propertyId: String,
    @Path("imageId") imageId: String
  ): Response<ApiMessageResponse>

  @PATCH("api/admin/properties/{id}/images/reorder")
  suspend fun reorderAdminPropertyImages(
    @Path("id") propertyId: String,
    @Body request: ReorderPropertyImagesRequest
  ): Response<ReorderPropertyImagesResponse>

  @GET("api/admin/enquiries")
  suspend fun getAdminEnquiries(): Response<EnquiriesListResponse>

  @PATCH("api/admin/enquiries/{id}")
  suspend fun updateAdminEnquiryStatus(
    @Path("id") enquiryId: String,
    @Body request: UpdateEnquiryStatusRequest
  ): Response<UpdateEnquiryStatusResponse>

  @GET("api/admin/users")
  suspend fun getAdminUsers(
    @Query("page") page: Int = 1,
    @Query("limit") limit: Int = 50,
    @Query("role") role: String? = null,
    @Query("status") status: String? = null,
    @Query("search") search: String? = null
  ): Response<AdminUsersListResponse>

  @GET("api/admin/users/{id}")
  suspend fun getAdminUserById(@Path("id") userId: String): Response<AdminUserDetailResponse>

  @PATCH("api/admin/users/{id}")
  suspend fun updateAdminUser(
    @Path("id") userId: String,
    @Body request: UpdateAdminUserRequest
  ): Response<AdminUserDetailResponse>

  @DELETE("api/admin/users/{id}")
  suspend fun deleteAdminUser(@Path("id") userId: String): Response<ApiMessageResponse>

  @GET("api/admin/landlords")
  suspend fun getAdminLandlords(): Response<AdminUsersListResponse>

  @GET("api/admin/landlords/{id}")
  suspend fun getAdminLandlordById(@Path("id") landlordId: String): Response<AdminUserDetailResponse>

  @PATCH("api/admin/landlords/{id}")
  suspend fun updateAdminLandlord(
    @Path("id") landlordId: String,
    @Body request: UpdateAdminUserRequest
  ): Response<AdminUserDetailResponse>

  @DELETE("api/admin/landlords/{id}")
  suspend fun deleteAdminLandlord(@Path("id") landlordId: String): Response<ApiMessageResponse>

  @GET("api/admin/tenants")
  suspend fun getAdminTenants(): Response<AdminUsersListResponse>

  @GET("api/admin/payments")
  suspend fun getAdminPayments(@Query("status") status: String? = null): Response<PaymentsListResponse>

  @POST("api/admin/payments/{id}/approve")
  suspend fun approveAdminPayment(@Path("id") paymentId: String): Response<PaymentResponse>

  @POST("api/admin/payments/{id}/reject")
  suspend fun rejectAdminPayment(
    @Path("id") paymentId: String,
    @Body request: RejectReasonRequest
  ): Response<PaymentResponse>

  @GET("api/admin/payments/{id}/receipt")
  suspend fun downloadAdminPaymentReceipt(@Path("id") paymentId: String): Response<ResponseBody>

  @GET("api/admin/rent-collection/overview")
  suspend fun getAdminRentOverview(): Response<AdminRentOverviewResponse>

  @GET("api/admin/commission-settings")
  suspend fun getAdminCommissionSettings(): Response<AdminCommissionResponse>

  @POST("api/admin/commission-settings")
  suspend fun createAdminCommissionSetting(@Body request: CreateCommissionRequest): Response<AdminCommissionResponse>

  @GET("api/admin/rent-obligations")
  suspend fun getAdminRentObligations(@Query("status") status: String? = null): Response<AdminRentObligationsResponse>

  @POST("api/admin/rent-obligations")
  suspend fun createAdminRentObligation(@Body request: CreateRentObligationRequest): Response<AdminRentObligationsResponse>

  @GET("api/admin/virtual-accounts")
  suspend fun getAdminVirtualAccounts(): Response<AdminVirtualAccountsResponse>

  @POST("api/admin/virtual-accounts/{id}/retry")
  suspend fun retryAdminVirtualAccount(@Path("id") accountId: String): Response<VirtualAccountResponse>

  @GET("api/admin/rent-payments")
  suspend fun getAdminRentPayments(
    @Query("status") status: String? = null,
    @Query("search") search: String? = null
  ): Response<AdminRentPaymentsResponse>

  @POST("api/admin/rent-payments/{id}/allocate")
  suspend fun allocateAdminRentPayment(
    @Path("id") paymentId: String,
    @Body request: AllocateRentPaymentRequest
  ): Response<ApiMessageResponse>

  @GET("api/admin/payouts")
  suspend fun getAdminPayouts(@Query("status") status: String? = null): Response<AdminPayoutsResponse>

  @POST("api/admin/payouts/{id}/approve")
  suspend fun approveAdminPayout(@Path("id") payoutId: String): Response<AdminPayoutActionResponse>

  @POST("api/admin/payouts/{id}/retry")
  suspend fun retryAdminPayout(@Path("id") payoutId: String): Response<AdminPayoutActionResponse>

  @POST("api/admin/payouts/{id}/verify")
  suspend fun verifyAdminPayout(@Path("id") payoutId: String): Response<AdminPayoutActionResponse>

  @POST("api/admin/payouts/{id}/reject")
  suspend fun rejectAdminPayout(
    @Path("id") payoutId: String,
    @Body request: RejectReasonRequest
  ): Response<AdminPayoutActionResponse>

  @GET("api/admin/payouts/{id}/receipt")
  suspend fun getAdminPayoutReceipt(@Path("id") payoutId: String): Response<RentReceiptResponse>

  @GET("api/admin/ledger")
  suspend fun getAdminLedger(@Query("type") type: String? = null): Response<AdminLedgerResponse>

  @GET("api/admin/logs")
  suspend fun getAdminLogs(
    @Query("page") page: Int = 1,
    @Query("limit") limit: Int = 50,
    @Query("action") action: String? = null
  ): Response<AdminLogsResponse>

  @GET("api/admin/webhook-events")
  suspend fun getAdminWebhookEvents(): Response<AdminWebhookEventsResponse>
}
