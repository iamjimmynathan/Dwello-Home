package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AuthFormValidator
import com.example.ui.components.AuthTopBar
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VeryLightBlueBackground
import kotlinx.coroutines.delay

@Composable
fun EmailOtpVerificationScreen(
  currentLanguage: AppLanguage,
  email: String,
  isLoading: Boolean,
  statusMessage: String?,
  errorMessage: String?,
  resendCooldownSeconds: Int,
  onLanguageToggle: () -> Unit,
  onVerifyCode: (String) -> Unit,
  onResendCode: () -> Unit,
  onBackToLogin: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBackToLogin)

  var codeInput by remember { mutableStateOf("") }
  var localError by remember { mutableStateOf<String?>(null) }
  var secondsRemaining by remember(resendCooldownSeconds) { mutableIntStateOf(resendCooldownSeconds) }

  LaunchedEffect(secondsRemaining) {
    if (secondsRemaining > 0) {
      delay(1000L)
      secondsRemaining -= 1
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MainBackgroundWhite),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    AuthTopBar(
      currentLanguage = currentLanguage,
      onLanguageToggle = onLanguageToggle,
      onBackClick = onBackToLogin,
      backTestTag = "otp_back_button"
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Surface(
        modifier = Modifier.size(72.dp),
        shape = RoundedCornerShape(18.dp),
        color = VeryLightBlueBackground,
        border = BorderStroke(1.5.dp, SoftBlueBorder)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.MarkEmailRead,
            contentDescription = null,
            tint = SkyBluePrimary,
            modifier = Modifier.size(36.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = if (currentLanguage == AppLanguage.ENGLISH) {
          "Verify Your Email"
        } else {
          "Verify Your Email"
        },
        style = MaterialTheme.typography.headlineSmall.copy(
          fontWeight = FontWeight.ExtraBold,
          color = DeepNavyText
        ),
        modifier = Modifier.testTag("otp_title")
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = if (currentLanguage == AppLanguage.ENGLISH) {
          "Enter the 6-digit verification code sent to $email"
        } else {
          "Put the 6-digit code wey we send enter $email"
        },
        style = MaterialTheme.typography.bodyMedium.copy(
          color = NavyTextSecondary,
          lineHeight = 20.sp
        ),
        textAlign = TextAlign.Center
      )

      if (!statusMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("otp_message_banner"),
          color = Color(0xFFECFDF5),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0xFFA7F3D0))
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = statusMessage,
              style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      OutlinedTextField(
        value = codeInput,
        onValueChange = { raw ->
          val filtered = raw.filter { it.isDigit() }.take(6)
          codeInput = filtered
          localError = null
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("otp_code_input"),
        label = { Text("6-Digit Code") },
        placeholder = { Text("000000") },
        singleLine = true,
        enabled = !isLoading,
        isError = localError != null || !errorMessage.isNullOrBlank(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = Color.White,
          unfocusedContainerColor = Color.White,
          focusedBorderColor = SkyBluePrimary,
          unfocusedBorderColor = SoftBlueBorder,
          errorBorderColor = ErrorRed,
          focusedTextColor = DeepNavyText,
          unfocusedTextColor = DeepNavyText
        )
      )

      val displayError = localError ?: errorMessage
      if (!displayError.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("otp_error_banner"),
          color = Color(0xFFFEF2F2),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0xFFFECACA))
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = displayError,
              style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B), fontWeight = FontWeight.Medium)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Button(
        onClick = {
          val err = AuthFormValidator.validateOtpCode(codeInput)
          if (err != null) {
            localError = err
          } else {
            onVerifyCode(codeInput.trim())
          }
        },
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("otp_verify_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary, contentColor = Color.White)
      ) {
        if (isLoading) {
          CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
        } else {
          Text(
            text = "Verify Email & Continue",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedButton(
        onClick = onResendCode,
        enabled = !isLoading && secondsRemaining <= 0,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("otp_resend_button"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, if (secondsRemaining <= 0) SkyBluePrimary else SoftBlueBorder)
      ) {
        Text(
          text = if (secondsRemaining > 0) "Resend Code (${secondsRemaining}s)" else "Resend Verification Code",
          color = if (secondsRemaining <= 0) SkyBluePrimary else NavyTextSecondary,
          fontWeight = FontWeight.Bold
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      TextButton(
        onClick = onBackToLogin,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("otp_back_to_login_button")
      ) {
        Text("Back to Login", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
      }
    }
  }
}
