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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AuthFormValidator
import com.example.data.DwelloStrings
import com.example.data.DwelloSupportConfig
import com.example.ui.components.AuthTopBar
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.MainBackgroundWhite
import com.example.ui.theme.NavyTextSecondary
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SoftBlueAccent
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.VeryLightBlueBackground

@Composable
fun ForgotPasswordScreen(
  currentLanguage: AppLanguage,
  step: Int = 1,
  savedEmail: String = "",
  savedCode: String = "",
  isLoading: Boolean = false,
  serverError: String? = null,
  statusMessage: String? = null,
  onLanguageToggle: () -> Unit,
  onSendResetOtp: (String) -> Unit = {},
  onVerifyResetOtp: (String, String) -> Unit = { _, _ -> },
  onCompleteReset: (String, String, String) -> Unit = { _, _, _ -> },
  onBackToLogin: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBackToLogin)

  var emailInput by remember(savedEmail) { mutableStateOf(savedEmail) }
  var codeInput by remember(savedCode) { mutableStateOf(savedCode) }
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var passVisible by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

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
      backTestTag = "forgot_password_back_button"
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Surface(
        modifier = Modifier.size(68.dp),
        shape = RoundedCornerShape(18.dp),
        color = VeryLightBlueBackground,
        border = BorderStroke(1.5.dp, SoftBlueBorder)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.LockReset,
            contentDescription = null,
            tint = SkyBluePrimary,
            modifier = Modifier.size(34.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = DwelloStrings.forgotPasswordTitle(currentLanguage),
        style = MaterialTheme.typography.headlineSmall.copy(
          fontWeight = FontWeight.ExtraBold,
          color = DeepNavyText
        ),
        modifier = Modifier.testTag("forgot_password_title")
      )

      Spacer(modifier = Modifier.height(8.dp))

      val subtitle = when (step) {
        1 -> "Enter the email address registered on your HOMEPADI account to receive a 6-digit reset code."
        2 -> "Enter the 6-digit reset code sent to ${emailInput.ifBlank { savedEmail }}."
        3 -> "Choose a strong new password (at least 8 characters with 1 letter and 1 number)."
        else -> "Your password has been updated. You can now sign in with your new password."
      }
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium.copy(
          color = NavyTextSecondary,
          lineHeight = 20.sp
        ),
        textAlign = TextAlign.Center
      )

      if (!statusMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = Color(0xFFECFDF5),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0xFFA7F3D0))
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(statusMessage, style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF065F46), fontWeight = FontWeight.Medium))
          }
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      when (step) {
        1 -> {
          OutlinedTextField(
            value = emailInput,
            onValueChange = {
              emailInput = it
              localError = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("forgot_password_phone_input"),
            label = { Text("Registered Email Address") },
            placeholder = { Text("e.g. name@example.com") },
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = SkyBluePrimary) },
            isError = localError != null || !serverError.isNullOrBlank(),
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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

          Spacer(modifier = Modifier.height(18.dp))

          Button(
            onClick = {
              val res = AuthFormValidator.validateForgotPasswordEmail(emailInput, currentLanguage)
              if (!res.isValid) {
                localError = res.emailError
              } else {
                onSendResetOtp(res.normalizedEmail!!)
              }
            },
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("forgot_password_continue_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary, contentColor = Color.White)
          ) {
            if (isLoading) {
              CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
            } else {
              Text("Send Reset Code", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
          }
        }

        2 -> {
          OutlinedTextField(
            value = codeInput,
            onValueChange = { raw ->
              codeInput = raw.filter { it.isDigit() }.take(6)
              localError = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("forgot_password_otp_input"),
            label = { Text("6-Digit Reset Code") },
            placeholder = { Text("000000") },
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = Color.White,
              unfocusedContainerColor = Color.White,
              focusedBorderColor = SkyBluePrimary,
              unfocusedBorderColor = SoftBlueBorder,
              errorBorderColor = ErrorRed
            )
          )

          Spacer(modifier = Modifier.height(18.dp))

          Button(
            onClick = {
              val err = AuthFormValidator.validateOtpCode(codeInput)
              if (err != null) {
                localError = err
              } else {
                onVerifyResetOtp(emailInput.ifBlank { savedEmail }, codeInput.trim())
              }
            },
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("forgot_password_verify_otp_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary, contentColor = Color.White)
          ) {
            if (isLoading) {
              CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
            } else {
              Text("Verify Code", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = { onSendResetOtp(emailInput.ifBlank { savedEmail }) },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, SkyBluePrimary)
          ) {
            Text("Resend Reset Code", color = SkyBluePrimary, fontWeight = FontWeight.Bold)
          }
        }

        3 -> {
          OutlinedTextField(
            value = newPassword,
            onValueChange = {
              newPassword = it
              localError = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("forgot_password_new_input"),
            label = { Text("New Password") },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SkyBluePrimary) },
            trailingIcon = {
              IconButton(onClick = { passVisible = !passVisible }, modifier = Modifier.size(48.dp)) {
                Icon(
                  imageVector = if (passVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (passVisible) "Hide password" else "Show password"
                )
              }
            },
            visualTransformation = if (passVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp)
          )

          Spacer(modifier = Modifier.height(14.dp))

          OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
              confirmPassword = it
              localError = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("forgot_password_confirm_input"),
            label = { Text("Confirm New Password") },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SkyBluePrimary) },
            visualTransformation = if (passVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp)
          )

          Spacer(modifier = Modifier.height(18.dp))

          Button(
            onClick = {
              val passErr = AuthFormValidator.validatePasswordStrength(newPassword, currentLanguage)
              if (passErr != null) {
                localError = passErr
              } else if (confirmPassword != newPassword) {
                localError = DwelloStrings.authErrorPasswordMismatch(currentLanguage)
              } else {
                onCompleteReset(emailInput.ifBlank { savedEmail }, codeInput.ifBlank { savedCode }, newPassword)
              }
            },
            enabled = !isLoading,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("forgot_password_reset_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary, contentColor = Color.White)
          ) {
            if (isLoading) {
              CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
            } else {
              Text("Reset Password", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
          }
        }

        else -> {
          Button(
            onClick = onBackToLogin,
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SkyBluePrimary, contentColor = Color.White)
          ) {
            Text("Continue to Login", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
          }
        }
      }

      val errMsg = localError ?: serverError
      if (!errMsg.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("forgot_password_phone_error"),
          color = Color(0xFFFEF2F2),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0xFFFECACA))
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(errMsg, style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B), fontWeight = FontWeight.Medium))
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("forgot_password_backend_notice"),
        color = VeryLightBlueBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SoftBlueBorder)
      ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
          Surface(color = SoftBlueAccent, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(30.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Default.Info, contentDescription = null, tint = SkyBlueDark, modifier = Modifier.size(16.dp))
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Need phone support? Call HOMEPADI Support on ${DwelloSupportConfig.SUPPORT_PHONE} for account recovery help.",
            style = MaterialTheme.typography.bodySmall.copy(color = DeepNavyText, lineHeight = 18.sp)
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      TextButton(
        onClick = onBackToLogin,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("forgot_password_back_to_login_link")
      ) {
        Text(
          text = DwelloStrings.backToLoginLink(currentLanguage),
          style = MaterialTheme.typography.bodyMedium.copy(
            color = SkyBluePrimary,
            fontWeight = FontWeight.Bold
          )
        )
      }
    }
  }
}
