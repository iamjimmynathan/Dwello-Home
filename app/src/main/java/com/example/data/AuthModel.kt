package com.example.data

import com.example.DwelloNavScreen

/**
 * Server-validated account roles in HOMEPADI.
 * Registration allows public selection of TENANT or LANDLORD only; ADMIN is granted strictly by server accounts.
 */
enum class AuthAccountRole {
  TENANT,
  LANDLORD,
  ADMIN
}

/**
 * Clean representation of a user profile preview (never holds raw passwords).
 */
data class AuthUserPreview(
  val fullName: String,
  val normalizedPhone: String,
  val email: String? = null,
  val role: AuthAccountRole
)

/**
 * Normalized Nigerian phone number helper.
 * Consistently normalizes valid Nigerian mobile numbers to +234XXXXXXXXXX format.
 */
object NigerianPhoneNormalizer {
  private val SUBSCRIBER_REGEX = Regex("^[789]\\d{9}$")

  fun normalizeToE164(rawInput: String): String? {
    val cleaned = rawInput.trim()
      .replace(" ", "")
      .replace("-", "")
      .replace("(", "")
      .replace(")", "")

    if (cleaned.isEmpty()) return null

    val subscriberDigits = when {
      cleaned.startsWith("+234") -> {
        val rest = cleaned.removePrefix("+234")
        if (rest.startsWith("0")) rest.removePrefix("0") else rest
      }
      cleaned.startsWith("234") -> {
        val rest = cleaned.removePrefix("234")
        if (rest.startsWith("0")) rest.removePrefix("0") else rest
      }
      cleaned.startsWith("0") -> cleaned.removePrefix("0")
      else -> cleaned
    }

    return if (SUBSCRIBER_REGEX.matches(subscriberDigits)) {
      "+234$subscriberDigits"
    } else {
      null
    }
  }

  fun isValidNigerianPhone(rawInput: String): Boolean {
    return normalizeToE164(rawInput) != null
  }
}

data class RegistrationValidationResult(
  val isValid: Boolean,
  val fullNameError: String? = null,
  val phoneError: String? = null,
  val emailError: String? = null,
  val passwordError: String? = null,
  val confirmPasswordError: String? = null,
  val termsError: String? = null,
  val roleError: String? = null,
  val normalizedPhone: String? = null
)

data class LoginValidationResult(
  val isValid: Boolean,
  val identifierError: String? = null,
  val phoneError: String? = null,
  val passwordError: String? = null,
  val resolvedIdentifier: String? = null,
  val normalizedPhone: String? = null,
  val isEmailLogin: Boolean = false
)

data class ForgotPasswordValidationResult(
  val isValid: Boolean,
  val emailError: String? = null,
  val phoneError: String? = null,
  val normalizedEmail: String? = null,
  val normalizedPhone: String? = null
)

/**
 * Stateless validation logic for HOMEPADI Registration (with required email OTP), Login (Email or Phone),
 * and Email Password Recovery.
 */
object AuthFormValidator {
  const val MIN_PASSWORD_LENGTH = 8
  private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

  fun isValidEmail(raw: String): Boolean {
    val clean = raw.trim()
    return clean.isNotEmpty() && EMAIL_REGEX.matches(clean)
  }

  fun validatePasswordStrength(password: String, language: AppLanguage = AppLanguage.ENGLISH): String? {
    return when {
      password.isEmpty() -> DwelloStrings.authErrorPasswordRequired(language)
      password.length < MIN_PASSWORD_LENGTH -> DwelloStrings.authErrorPasswordLength(language)
      !password.any { it.isLetter() } || !password.any { it.isDigit() } ->
        if (language == AppLanguage.ENGLISH) {
          "Password must include at least one letter and one number."
        } else {
          "Make your password get at least one letter and one number."
        }
      else -> null
    }
  }

  fun validateRegistration(
    fullName: String,
    phoneNumber: String,
    email: String,
    password: String,
    confirmPassword: String,
    acceptedTerms: Boolean,
    selectedRole: AuthAccountRole?,
    language: AppLanguage = AppLanguage.ENGLISH,
    requireEmail: Boolean = true
  ): RegistrationValidationResult {
    val trimmedName = fullName.trim()
    val fullNameErr = when {
      trimmedName.isEmpty() -> DwelloStrings.authErrorNameRequired(language)
      trimmedName.length < 2 -> DwelloStrings.authErrorNameTooShort(language)
      else -> null
    }

    val normalized = NigerianPhoneNormalizer.normalizeToE164(phoneNumber)
    val phoneErr = when {
      phoneNumber.trim().isEmpty() -> DwelloStrings.authErrorPhoneRequired(language)
      normalized == null -> DwelloStrings.authErrorPhoneInvalid(language)
      else -> null
    }

    val trimmedEmail = email.trim()
    val emailErr = when {
      requireEmail && trimmedEmail.isEmpty() ->
        if (language == AppLanguage.ENGLISH) {
          "Email address is required for verification code."
        } else {
          "Email address dey needed for verification code."
        }
      trimmedEmail.isNotEmpty() && !EMAIL_REGEX.matches(trimmedEmail) ->
        DwelloStrings.authErrorEmailInvalid(language)
      else -> null
    }

    val passwordErr = validatePasswordStrength(password, language)

    val confirmErr = when {
      confirmPassword.isEmpty() -> DwelloStrings.authErrorConfirmPasswordRequired(language)
      confirmPassword != password -> DwelloStrings.authErrorPasswordMismatch(language)
      else -> null
    }

    val termsErr = if (!acceptedTerms) {
      DwelloStrings.authErrorTermsRequired(language)
    } else {
      null
    }

    val roleErr = if (selectedRole == null || selectedRole == AuthAccountRole.ADMIN) {
      DwelloStrings.authErrorRoleRequired(language)
    } else {
      null
    }

    val valid = fullNameErr == null &&
      phoneErr == null &&
      emailErr == null &&
      passwordErr == null &&
      confirmErr == null &&
      termsErr == null &&
      roleErr == null

    return RegistrationValidationResult(
      isValid = valid,
      fullNameError = fullNameErr,
      phoneError = phoneErr,
      emailError = emailErr,
      passwordError = passwordErr,
      confirmPasswordError = confirmErr,
      termsError = termsErr,
      roleError = roleErr,
      normalizedPhone = normalized
    )
  }

  /**
   * Accepts either a valid email address OR a valid Nigerian phone number (replicating web login).
   */
  fun validateLogin(
    identifierInput: String,
    password: String,
    language: AppLanguage = AppLanguage.ENGLISH
  ): LoginValidationResult {
    val raw = identifierInput.trim()
    val isEmailAttempt = raw.contains("@")
    val normalizedPhone = if (!isEmailAttempt) NigerianPhoneNormalizer.normalizeToE164(raw) else null
    val emailValid = isEmailAttempt && EMAIL_REGEX.matches(raw)

    val idErr = when {
      raw.isEmpty() -> if (language == AppLanguage.ENGLISH) {
        "Enter your email address or Nigerian phone number."
      } else {
        "Put your email address or Nigeria phone number."
      }
      isEmailAttempt && !emailValid -> "Enter a valid email address."
      !isEmailAttempt && normalizedPhone == null -> DwelloStrings.authErrorPhoneInvalid(language)
      else -> null
    }

    val passwordErr = when {
      password.isEmpty() -> DwelloStrings.authErrorPasswordRequired(language)
      password.length < MIN_PASSWORD_LENGTH -> DwelloStrings.authErrorPasswordLength(language)
      else -> null
    }

    val resolved = when {
      emailValid -> raw.lowercase()
      normalizedPhone != null -> normalizedPhone
      else -> null
    }

    return LoginValidationResult(
      isValid = idErr == null && passwordErr == null,
      identifierError = idErr,
      phoneError = idErr,
      passwordError = passwordErr,
      resolvedIdentifier = resolved,
      normalizedPhone = normalizedPhone,
      isEmailLogin = emailValid
    )
  }

  fun validateForgotPasswordEmail(
    emailInput: String,
    language: AppLanguage = AppLanguage.ENGLISH
  ): ForgotPasswordValidationResult {
    val clean = emailInput.trim().lowercase()
    val emailErr = when {
      clean.isEmpty() -> if (language == AppLanguage.ENGLISH) {
        "Enter the email address registered on your HOMEPADI account."
      } else {
        "Put the email address wey you take register."
      }
      !EMAIL_REGEX.matches(clean) -> "Enter a valid email address."
      else -> null
    }
    return ForgotPasswordValidationResult(
      isValid = emailErr == null,
      emailError = emailErr,
      normalizedEmail = if (emailErr == null) clean else null
    )
  }

  fun validateForgotPassword(
    phoneNumber: String,
    language: AppLanguage = AppLanguage.ENGLISH
  ): ForgotPasswordValidationResult {
    val clean = phoneNumber.trim()
    if (clean.contains("@")) {
      return validateForgotPasswordEmail(clean, language)
    }
    val normalized = NigerianPhoneNormalizer.normalizeToE164(phoneNumber)
    val phoneErr = when {
      clean.isEmpty() -> DwelloStrings.authErrorPhoneRequired(language)
      normalized == null -> DwelloStrings.authErrorPhoneInvalid(language)
      else -> null
    }

    return ForgotPasswordValidationResult(
      isValid = phoneErr == null,
      phoneError = phoneErr,
      normalizedPhone = normalized
    )
  }

  fun validateOtpCode(rawCode: String): String? {
    val trimmed = rawCode.trim()
    return when {
      trimmed.isEmpty() -> "Enter the 6-digit verification code sent to your email."
      trimmed.length != 6 || !trimmed.all { it.isDigit() } -> "Verification code must be 6 digits."
      else -> null
    }
  }
}

/**
 * Full-parity HOMEPADI mobile navigation & role guard:
 * - Guest (role == null): Can browse public Discover (`HOME`, `FIND_HOUSES`) and Legal/Support + Auth flows.
 *   Auth-gated tabs (`FAVOURITES`, `MESSAGES`, `PAY_RENT`, `PAYMENT_HISTORY`, `RENT_PAYMENTS`) prompt Sign In.
 * - Tenant: Discover (`HOME`), Find Houses (`FIND_HOUSES`), Favourites (`FAVOURITES`), Enquiries (`MESSAGES`),
 *   Profile (`PROFILE`), plus secondary `PAY_RENT`, `PAYMENT_HISTORY`, `RENT_PAYMENTS`, `LEGAL`.
 * - Landlord: Dashboard (`LANDLORD_HOME`), Post House (`POST_HOUSE`), My Properties (`LANDLORD_DASHBOARD`),
 *   Enquiries (`MESSAGES`), Profile (`PROFILE`), plus secondary `LANDLORD_EARNINGS`, `LEGAL`.
 * - Admin (server-verified `role == "admin"`): Full `ADMIN_PORTAL`, `PROFILE`, `LEGAL`.
 */
object RoleNavigationRouter {
  fun isAuthScreen(screen: DwelloNavScreen): Boolean {
    return when (screen) {
      DwelloNavScreen.WELCOME,
      DwelloNavScreen.ACCOUNT_TYPE_SELECTION,
      DwelloNavScreen.REGISTRATION,
      DwelloNavScreen.LOGIN,
      DwelloNavScreen.EMAIL_OTP_VERIFICATION,
      DwelloNavScreen.FORGOT_PASSWORD -> true
      else -> false
    }
  }

  fun isPublicGuestScreen(screen: DwelloNavScreen): Boolean {
    return isAuthScreen(screen) ||
      screen == DwelloNavScreen.HOME ||
      screen == DwelloNavScreen.FIND_HOUSES ||
      screen == DwelloNavScreen.LEGAL
  }

  fun postLoginDestination(role: AuthAccountRole): DwelloNavScreen {
    return when (role) {
      AuthAccountRole.TENANT -> DwelloNavScreen.HOME
      AuthAccountRole.LANDLORD -> DwelloNavScreen.LANDLORD_HOME
      AuthAccountRole.ADMIN -> DwelloNavScreen.ADMIN_PORTAL
    }
  }

  fun bottomNavScreensForRole(role: AuthAccountRole?): List<DwelloNavScreen> {
    return when (role) {
      null -> listOf(
        DwelloNavScreen.HOME,
        DwelloNavScreen.FIND_HOUSES,
        DwelloNavScreen.FAVOURITES,
        DwelloNavScreen.MESSAGES,
        DwelloNavScreen.PROFILE
      )
      AuthAccountRole.TENANT -> listOf(
        DwelloNavScreen.HOME,
        DwelloNavScreen.FIND_HOUSES,
        DwelloNavScreen.FAVOURITES,
        DwelloNavScreen.MESSAGES,
        DwelloNavScreen.PROFILE
      )
      AuthAccountRole.LANDLORD -> listOf(
        DwelloNavScreen.LANDLORD_HOME,
        DwelloNavScreen.POST_HOUSE,
        DwelloNavScreen.LANDLORD_DASHBOARD,
        DwelloNavScreen.MESSAGES,
        DwelloNavScreen.PROFILE
      )
      AuthAccountRole.ADMIN -> listOf(
        DwelloNavScreen.ADMIN_PORTAL,
        DwelloNavScreen.PROFILE
      )
    }
  }

  fun canAccessScreen(role: AuthAccountRole?, screen: DwelloNavScreen): Boolean {
    if (isAuthScreen(screen) || screen == DwelloNavScreen.LEGAL) return true
    if (role == null) {
      return screen == DwelloNavScreen.HOME ||
        screen == DwelloNavScreen.FIND_HOUSES ||
        screen == DwelloNavScreen.PROFILE
    }

    return when (screen) {
      DwelloNavScreen.PROFILE,
      DwelloNavScreen.LEGAL -> true

      DwelloNavScreen.MESSAGES ->
        role == AuthAccountRole.TENANT || role == AuthAccountRole.LANDLORD

      DwelloNavScreen.HOME,
      DwelloNavScreen.FIND_HOUSES,
      DwelloNavScreen.FAVOURITES,
      DwelloNavScreen.PAY_RENT,
      DwelloNavScreen.PAYMENT_HISTORY,
      DwelloNavScreen.RENT_PAYMENTS ->
        role == AuthAccountRole.TENANT

      DwelloNavScreen.LANDLORD_HOME,
      DwelloNavScreen.LANDLORD_DASHBOARD,
      DwelloNavScreen.POST_HOUSE,
      DwelloNavScreen.LANDLORD_EARNINGS ->
        role == AuthAccountRole.LANDLORD

      DwelloNavScreen.ADMIN_PORTAL ->
        role == AuthAccountRole.ADMIN

      DwelloNavScreen.WELCOME,
      DwelloNavScreen.ACCOUNT_TYPE_SELECTION,
      DwelloNavScreen.REGISTRATION,
      DwelloNavScreen.LOGIN,
      DwelloNavScreen.EMAIL_OTP_VERIFICATION,
      DwelloNavScreen.FORGOT_PASSWORD -> true
    }
  }

  /**
   * Public discovery (`GET /api/properties`) is available to guests and tenants.
   */
  fun canBrowseApprovedProperties(role: AuthAccountRole?): Boolean {
    return role == null || role == AuthAccountRole.TENANT || role == AuthAccountRole.ADMIN
  }

  fun canAccessPropertyDetails(role: AuthAccountRole?): Boolean {
    return role == AuthAccountRole.TENANT || role == AuthAccountRole.ADMIN
  }

  fun canSubmitPropertyEnquiry(role: AuthAccountRole?): Boolean {
    return role == AuthAccountRole.TENANT
  }

  fun canUseTenantPayments(role: AuthAccountRole?): Boolean {
    return role == AuthAccountRole.TENANT
  }

  fun canAccessLandlordManagement(role: AuthAccountRole?): Boolean {
    return role == AuthAccountRole.LANDLORD
  }

  fun canApproveOrRejectListings(role: AuthAccountRole?): Boolean {
    return role == AuthAccountRole.ADMIN
  }

  fun redirectUnauthenticatedTarget(
    role: AuthAccountRole?,
    requestedScreen: DwelloNavScreen
  ): DwelloNavScreen {
    if (role == null && !canAccessScreen(null, requestedScreen)) {
      return DwelloNavScreen.LOGIN
    }
    return requestedScreen
  }
}
