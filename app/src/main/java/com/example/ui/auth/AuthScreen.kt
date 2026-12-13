package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.components.SchoolOfficialLogoImage
import com.example.ui.components.SchoolSocialContactsRow
import com.example.ui.theme.LocalSchoolColors
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val schoolColors = LocalSchoolColors.current

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors =
              listOf(
                schoolColors.navyBannerStart,
                schoolColors.navyBannerEnd,
                MaterialTheme.colorScheme.background,
              )
          )
        )
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.14f),
                radius = size.minDimension * 0.55f,
              ),
            radius = size.minDimension * 0.55f,
            center = Offset(size.width * 0.5f, size.height * 0.14f),
          )
        }
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 440.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      SchoolOfficialLogoImage(
        modifier = Modifier.size(92.dp),
      )

      Spacer(Modifier.height(16.dp))

      Text(
        text = stringResource(R.string.school_title_bn),
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f),
      ) {
        Text(
          text = stringResource(R.string.school_location_bn),
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.92f),
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }

      Spacer(Modifier.height(20.dp))

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "বিদ্যালয় সমন্বিত পোর্টাল",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = "প্রধান শিক্ষক, সাধারণ শিক্ষক, অভিভাবক এবং সর্বসাধারণ — সবার জন্য উন্মুক্ত ব্যবহার। আপনার Google অ্যাকাউন্ট দিয়ে লগইন করুন।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(20.dp))

          Button(
            onClick = {
              errorMessage = null
              isLoading = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isLoading = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isLoading = false
                  errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = { isLoading = false },
              )
            },
            enabled = !isLoading,
            modifier =
              Modifier.fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp,
              )
              Spacer(Modifier.width(12.dp))
              Text("লগইন হচ্ছে...")
            } else {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.action_sign_in_google),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }

          AnimatedVisibility(
            visible = errorMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
          ) {
            Column {
              Spacer(Modifier.height(14.dp))
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("auth_error_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = errorMessage ?: "",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(20.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(Modifier.height(16.dp))

          FeatureHighlightRow(
            icon = Icons.Rounded.VerifiedUser,
            label = "প্রধান শিক্ষক: সকল তথ্য সম্পাদনা, অনুমোদন ও লাইভ পর্যবেক্ষণ",
          )
          Spacer(Modifier.height(10.dp))
          FeatureHighlightRow(
            icon = Icons.Rounded.CheckCircle,
            label = "সাধারণ শিক্ষক: নিজ Gmail থেকে সরাসরি দৈনিক হাজিরা গ্রহণ",
          )
          Spacer(Modifier.height(10.dp))
          FeatureHighlightRow(
            icon = Icons.Rounded.Groups,
            label = "অভিভাবক ও সর্বসাধারণ: সন্তানের উপস্থিতি যাচাই, ফলাফল ও PDF ডাউনলোড, নোটিশ এবং ক্লাস রুটিন",
          )
          Spacer(Modifier.height(16.dp))
          SchoolSocialContactsRow(onFeedback = {})
        }
      }
    }
  }
}

@Composable
private fun FeatureHighlightRow(
  icon: ImageVector,
  label: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(34.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun StaffPinLockScreen(
  pinSettings: com.example.data.StaffPinSettings,
  onVerifyPin: suspend (String) -> com.example.data.PinVerifyResult,
  onBiometricUnlocked: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val schoolColors = LocalSchoolColors.current
  var pin by rememberSaveable { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }
  var isVerifying by remember { mutableStateOf(false) }

  var lockoutSecondsRemaining by remember {
    mutableStateOf(
      ((pinSettings.lockoutUntilMillis - System.currentTimeMillis() + 999L) / 1000L)
        .coerceAtLeast(0L)
    )
  }

  androidx.compose.runtime.LaunchedEffect(pinSettings.lockoutUntilMillis) {
    while (true) {
      val rem =
        ((pinSettings.lockoutUntilMillis - System.currentTimeMillis() + 999L) / 1000L)
          .coerceAtLeast(0L)
      lockoutSecondsRemaining = rem
      if (rem <= 0L) break
      kotlinx.coroutines.delay(1000L)
    }
  }

  val deviceCredentialLauncher =
    androidx.activity.compose.rememberLauncherForActivityResult(
      androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
      if (result.resultCode == android.app.Activity.RESULT_OK) {
        onBiometricUnlocked()
      } else {
        error = "ডিভাইস লক যাচাই সম্পন্ন হয়নি।"
      }
    }

  val canUseDeviceUnlock =
    remember(context, pinSettings.biometricUnlockEnabled) {
      pinSettings.biometricUnlockEnabled &&
        com.example.security.DeviceSecurityHelper.canAuthenticateWithBiometricOrDevice(context)
    }

  val triggerBiometricOrDevice: () -> Unit = {
    error = null
    com.example.security.DeviceSecurityHelper.authenticateWithPlatformPrompt(
      context = context,
      title = "উত্তরগ্রাম স্কুল — স্টাফ আনলক",
      subtitle = "আপনার ফিঙ্গারপ্রিন্ট বা ডিভাইস লক দিয়ে যাচাই করুন",
      onSuccess = onBiometricUnlocked,
      onFallbackDeviceCredential = {
        val intent =
          com.example.security.DeviceSecurityHelper.buildConfirmDeviceCredentialIntent(
            context = context,
            title = "উত্তরগ্রাম স্কুল — স্টাফ আনলক",
            description = "ডিভাইস পিন বা প্যাটার্ন দিয়ে আনলক করুন",
          )
        if (intent != null) {
          deviceCredentialLauncher.launch(intent)
        } else {
          error = "ডিভাইস স্ক্রিন-লক সেট করা নেই। আপনার স্টাফ পিন ব্যবহার করুন।"
        }
      },
      onError = { msg -> error = msg },
    )
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
          )
        }
        Text(
          text = "নিরাপদ স্টাফ প্রবেশ যাচাই",
          style = MaterialTheme.typography.titleLarge,
        )
        Text(
          text =
            if (!pinSettings.isCustomPinSet)
              "প্রবেশ করতে স্টাফ পিন লিখুন (ডিফল্ট: 1234 — লগইন করে সেটিংস থেকে পরিবর্তন করুন)"
            else
              "আপনার গোপন পিন অথবা ডিভাইস লক দিয়ে প্রবেশ করুন",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        if (!pinSettings.isCustomPinSet) {
          Surface(
            color = schoolColors.lateContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "সতর্কতা: ডিফল্ট পিন চালু আছে। প্রবেশের পর শক্তিশালী পিন সেট করুন।",
              style = MaterialTheme.typography.labelSmall,
              color = schoolColors.onLateContainer,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }

        if (lockoutSecondsRemaining > 0L) {
          Surface(
            color = schoolColors.absentContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("staff_pin_lockout_banner"),
          ) {
            Text(
              text = "অতিরিক্ত ভুল চেষ্টার কারণে পিন সাময়িকভাবে লক করা হয়েছে। $lockoutSecondsRemaining সেকেন্ড পর চেষ্টা করুন।",
              style = MaterialTheme.typography.bodySmall,
              color = schoolColors.onAbsentContainer,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        OutlinedTextField(
          value = pin,
          onValueChange = {
            pin = it
            error = null
          },
          enabled = lockoutSecondsRemaining <= 0L && !isVerifying,
          label = { Text("গোপন পিন / পাসওয়ার্ড") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          modifier = Modifier.fillMaxWidth().testTag("staff_pin_input"),
        )
        if (error != null) {
          Text(
            text = error ?: "",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
          )
        }
        Button(
          onClick = {
            if (isVerifying || lockoutSecondsRemaining > 0L) return@Button
            isVerifying = true
            error = null
            scope.launch {
              val res = onVerifyPin(pin)
              isVerifying = false
              when (res) {
                com.example.data.PinVerifyResult.Success -> onBiometricUnlocked()
                is com.example.data.PinVerifyResult.Invalid -> {
                  pin = ""
                  error = "ভুল পিন। আর ${res.remainingAttempts} বার চেষ্টা বাকি আছে।"
                }
                is com.example.data.PinVerifyResult.LockedOut -> {
                  pin = ""
                  lockoutSecondsRemaining = res.remainingSeconds
                  error = "সুরক্ষার জন্য ${res.remainingSeconds} সেকেন্ড অপেক্ষা করুন।"
                }
              }
            }
          },
          enabled = !isVerifying && lockoutSecondsRemaining <= 0L && pin.isNotEmpty(),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("staff_pin_unlock_button"),
        ) {
          if (isVerifying) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text("যাচাই হচ্ছে...")
          } else {
            Icon(Icons.Rounded.HowToReg, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("পিন দিয়ে প্রবেশ করুন")
          }
        }

        if (canUseDeviceUnlock) {
          androidx.compose.material3.OutlinedButton(
            onClick = triggerBiometricOrDevice,
            modifier =
              Modifier.fillMaxWidth()
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("staff_biometric_unlock_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("ফিঙ্গারপ্রিন্ট / ডিভাইস লক")
          }
        }

        androidx.compose.material3.TextButton(onClick = onSignOut) {
          Text("অন্য Google অ্যাকাউন্ট ব্যবহার করুন")
        }
      }
    }
  }
}

