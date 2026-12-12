package com.example.data

import com.example.network.AdminLogDto
import com.example.network.CommissionSettingDto
import com.example.network.LandlordBankAccountDto
import com.example.network.LandlordBankDto
import com.example.network.LandlordEarningsSummaryDto
import com.example.network.LandlordPayoutDto
import com.example.network.LedgerEntryDto
import com.example.network.PaymentDto
import com.example.network.RentNotificationDto
import com.example.network.RentObligationDto
import com.example.network.RentPaymentRecordDto
import com.example.network.RentProviderStatusDto
import com.example.network.RentReceiptDto
import com.example.network.TransferInstructionsDto
import com.example.network.UserDto
import com.example.network.VirtualAccountDto
import com.example.network.WebhookEventDto

object HomepadiExtendedMappers {

  fun PaymentDto.toPaymentRecord(): PaymentRecord {
    val isPartialBool = when {
      isPartial != null -> isPartial
      is_partial is Boolean -> is_partial
      is_partial is Number -> is_partial.toInt() != 0
      is_partial is String -> is_partial.equals("true", ignoreCase = true) || is_partial == "1"
      else -> false
    }
    return PaymentRecord(
      id = id,
      tenantId = tenantId ?: tenant_id.orEmpty(),
      tenantName = tenantName ?: tenant_name,
      tenantPhone = tenantPhone ?: tenant_phone,
      tenantEmail = tenantEmail ?: tenant_email,
      propertyId = propertyId ?: property_id.orEmpty(),
      propertyTitle = (propertyTitle ?: property_title)?.takeIf { it.isNotBlank() } ?: "Property Listing",
      propertyAddress = propertyAddress ?: property_address.orEmpty(),
      neighbourhood = neighbourhood.orEmpty(),
      expectedRentAmount = expectedRentAmount ?: expected_rent_amount,
      rentPeriod = rentPeriod ?: rent_period ?: "yearly",
      amount = amount,
      isPartial = isPartialBool,
      paymentPurpose = (paymentPurpose ?: payment_purpose)?.takeIf { it.isNotBlank() } ?: "Rent Payment",
      transactionReference = (transactionReference ?: transaction_reference).orEmpty(),
      receiptMimeType = receiptMimeType ?: receipt_mime_type ?: "application/octet-stream",
      receiptOriginalName = receiptOriginalName ?: receipt_original_name,
      hasReceipt = hasReceipt ?: true,
      status = PaymentStatus.fromApi(status),
      submittedAt = submittedAt ?: submitted_at ?: created_at.orEmpty(),
      reviewedByName = reviewedByName ?: reviewed_by_name,
      reviewedAt = reviewedAt ?: reviewed_at,
      rejectionReason = (rejectionReason ?: rejection_reason)?.takeIf { it.isNotBlank() }
    )
  }

  fun RentProviderStatusDto?.toDomain(): RentProviderStatus {
    return RentProviderStatus(
      configured = this?.configured ?: false,
      provider = this?.provider.orEmpty(),
      providerLabel = this?.providerLabel.orEmpty(),
      message = this?.message.orEmpty()
    )
  }

  fun TransferInstructionsDto?.toDomain(): TransferInstructionsInfo {
    return TransferInstructionsInfo(
      bankName = this?.bankName?.takeIf { it.isNotBlank() } ?: DwelloSupportConfig.PAYCOM_BANK_NAME,
      accountName = this?.accountName?.takeIf { it.isNotBlank() } ?: DwelloSupportConfig.PAYCOM_ACCOUNT_NAME,
      accountNumber = this?.accountNumber?.takeIf { it.isNotBlank() } ?: DwelloSupportConfig.PAYCOM_ACCOUNT_NUMBER,
      note = this?.note.orEmpty()
    )
  }

  fun VirtualAccountDto.toDomain(): VirtualAccountInfo {
    return VirtualAccountInfo(
      id = id.orEmpty(),
      tenantId = tenantId.orEmpty(),
      tenantName = tenantName.orEmpty(),
      tenantPhone = tenantPhone.orEmpty(),
      tenantEmail = tenantEmail.orEmpty(),
      accountNumber = accountNumber ?: account_number.orEmpty(),
      accountName = accountName ?: account_name.orEmpty(),
      bankName = bankName ?: bank_name.orEmpty(),
      bankCode = bankCode.orEmpty(),
      provider = provider.orEmpty(),
      status = status ?: "pending",
      reference = reference ?: providerReference.orEmpty(),
      createdAt = createdAt.orEmpty()
    )
  }

  fun CommissionSettingDto.toDomain(): CommissionSettingInfo {
    val label = percentageLabel?.takeIf { it.isNotBlank() }
      ?: if (ratePercent != null) "$ratePercent%" else if (rateBps != null) "${rateBps / 100.0}%" else "—"
    return CommissionSettingInfo(
      id = id.orEmpty(),
      rateBps = rateBps ?: 0,
      ratePercent = ratePercent ?: ((rateBps ?: 0) / 100.0),
      percentageLabel = label,
      feeCapKobo = feeCapKobo,
      effectiveFrom = effectiveFrom.orEmpty(),
      updatedByName = updatedByName.orEmpty(),
      notes = notes.orEmpty(),
      createdAt = createdAt.orEmpty()
    )
  }

  fun RentObligationDto.toDomain(): RentObligationItem {
    return RentObligationItem(
      id = id,
      title = title?.takeIf { it.isNotBlank() } ?: "Rent Obligation",
      propertyId = propertyId.orEmpty(),
      propertyTitle = propertyTitle?.takeIf { it.isNotBlank() } ?: "Property Listing",
      propertyAddress = propertyAddress.orEmpty(),
      tenantName = tenantName.orEmpty(),
      landlordName = landlordName.orEmpty(),
      dueDate = dueDate.orEmpty(),
      status = status ?: "pending",
      expectedAmountKobo = expectedAmountKobo,
      paidAmountKobo = paidAmountKobo,
      balanceKobo = balanceKobo,
      commissionAmountKobo = commissionAmountKobo,
      netLandlordAmountKobo = netLandlordAmountKobo,
      billingPeriod = billingPeriod ?: "yearly"
    )
  }

  fun RentPaymentRecordDto.toDomain(): RentPaymentItem {
    return RentPaymentItem(
      id = id,
      obligationId = obligationId,
      obligationTitle = obligationTitle.orEmpty(),
      propertyTitle = propertyTitle.orEmpty(),
      tenantName = tenantName.orEmpty(),
      landlordName = landlordName.orEmpty(),
      reference = reference.orEmpty(),
      amountKobo = amountKobo,
      commissionAmountKobo = commissionAmountKobo,
      netLandlordAmountKobo = netLandlordAmountKobo,
      status = status ?: "pending",
      allocationStatus = allocationStatus.orEmpty(),
      senderName = senderName.orEmpty(),
      senderBank = senderBank.orEmpty(),
      paidAt = paidAt ?: createdAt.orEmpty()
    )
  }

  fun RentNotificationDto.toDomain(): RentNotificationItem {
    return RentNotificationItem(
      id = id,
      title = title ?: "Rent Payment Notice",
      message = message.orEmpty(),
      status = status.orEmpty(),
      createdAt = createdAt.orEmpty()
    )
  }

  fun RentReceiptDto.toDomain(): OfficialRentReceipt {
    return OfficialRentReceipt(
      id = id,
      receiptType = receiptType ?: "TENANT_RENT_PAYMENT",
      receiptNumber = receiptNumber ?: id,
      status = status ?: "received",
      amountKobo = amountKobo,
      commissionAmountKobo = commissionAmountKobo,
      netAmountKobo = netAmountKobo,
      propertyTitle = propertyTitle ?: "HOMEPADI Listing",
      propertyAddress = propertyAddress.orEmpty(),
      obligationTitle = obligationTitle ?: "Rent Payment",
      tenantName = tenantName,
      landlordName = landlordName ?: "Property Owner",
      reference = reference.orEmpty(),
      bankName = bankName,
      accountNumber = accountNumber,
      accountName = accountName,
      paidAt = paidAt.orEmpty(),
      issuedAt = issuedAt.orEmpty()
    )
  }

  fun LandlordBankDto.toDomain() = LandlordBankOption(code = code, name = name)

  fun LandlordBankAccountDto.toDomain(): LandlordBankAccountInfo {
    return LandlordBankAccountInfo(
      id = id.orEmpty(),
      bankCode = bankCode.orEmpty(),
      bankName = bankName.orEmpty(),
      accountNumber = accountNumber.orEmpty(),
      accountName = accountName.orEmpty(),
      verificationStatus = verificationStatus ?: status ?: "pending",
      verifiedAt = verifiedAt.orEmpty()
    )
  }

  fun LandlordPayoutDto.toDomain(): LandlordPayoutItem {
    return LandlordPayoutItem(
      id = id,
      propertyTitle = propertyTitle ?: "Property Listing",
      obligationTitle = obligationTitle ?: "Rent Payout",
      landlordName = landlordName.orEmpty(),
      bankName = bankName.orEmpty(),
      accountNumber = accountNumber.orEmpty(),
      accountName = accountName.orEmpty(),
      grossAmountKobo = grossAmountKobo,
      commissionAmountKobo = commissionAmountKobo,
      netAmountKobo = netAmountKobo,
      status = status ?: "pending",
      reference = reference.orEmpty(),
      failureReason = failureReason?.takeIf { it.isNotBlank() },
      paidAt = paidAt.orEmpty(),
      createdAt = createdAt.orEmpty()
    )
  }

  fun LandlordEarningsSummaryDto?.toDomain(): LandlordEarningsSummary {
    return LandlordEarningsSummary(
      totalGrossCollectedKobo = this?.totalGrossCollectedKobo ?: 0L,
      totalCommissionKobo = this?.totalCommissionKobo ?: 0L,
      totalNetEarnedKobo = this?.totalNetEarnedKobo ?: 0L,
      totalPaidOutKobo = this?.totalPaidOutKobo ?: 0L,
      pendingPayoutKobo = this?.pendingPayoutKobo ?: 0L
    )
  }

  fun UserDto.toAdminUserRecord(): AdminUserRecord {
    return AdminUserRecord(
      id = id,
      fullName = resolvedFullName(),
      phone = phone,
      email = email,
      role = role.ifBlank { "tenant" },
      status = status?.takeIf { it.isNotBlank() } ?: "active",
      propertyCount = propertyCount ?: property_count ?: 0,
      approvedCount = approvedCount ?: approved_count ?: 0,
      enquiryCount = enquiryCount ?: enquiry_count ?: 0,
      favouritesCount = favouritesCount ?: favourites_count ?: 0,
      createdAt = createdAt ?: created_at ?: joinedAt ?: joined_at ?: ""
    )
  }

  fun AdminLogDto.toDomain(): AdminLogRecord {
    val detailsStr = rawDetails?.takeIf { it.isNotBlank() }
      ?: details?.toString()?.takeIf { it != "null" && it.isNotBlank() }.orEmpty()
    return AdminLogRecord(
      id = id,
      adminName = adminName ?: admin_name ?: "Administrator",
      adminPhone = adminPhone ?: admin_phone,
      propertyId = propertyId ?: property_id,
      propertyTitle = propertyTitle ?: property_title,
      action = action ?: "action",
      detailsText = detailsStr,
      createdAt = createdAt ?: created_at ?: ""
    )
  }

  fun LedgerEntryDto.toDomain(): AdminLedgerEntry {
    return AdminLedgerEntry(
      id = id,
      entryType = entryType.orEmpty(),
      reference = reference.orEmpty(),
      description = description.orEmpty(),
      amountKobo = amountKobo,
      direction = direction.orEmpty(),
      propertyTitle = propertyTitle.orEmpty(),
      createdAt = createdAt.orEmpty()
    )
  }

  fun WebhookEventDto.toDomain(): AdminWebhookEvent {
    return AdminWebhookEvent(
      id = id,
      eventType = eventType.orEmpty(),
      reference = reference.orEmpty(),
      status = status.orEmpty(),
      createdAt = createdAt.orEmpty()
    )
  }
}
