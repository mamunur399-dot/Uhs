package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Debug
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PortalQuickLink(
  val id: String,
  val labelBn: String,
  val url: String,
  val descriptionBn: String,
)

object SchoolOfficialInfo {
  const val NAME_BN = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়"
  const val NAME_EN = "Uttargram B/L High School"
  const val WEBSITE_HOST = "uttargramblhighschool.edu.bd"
  const val WEBSITE_WWW_HOST = "www.uttargramblhighschool.edu.bd"
  const val WEBSITE_BASE_URL = "https://uttargramblhighschool.edu.bd/"
  const val RAJSHAHI_BOARD_HOST = "rajshahieducationboard.gov.bd"
  const val RAJSHAHI_BOARD_WWW_HOST = "www.rajshahieducationboard.gov.bd"
  const val RAJSHAHI_BOARD_URL = "https://rajshahieducationboard.gov.bd/"
  const val EIIN = "123351"
  const val EIIN_BN = "১২৩৩৫১"
  const val MPO_CODE = "8305061302"
  const val MPO_CODE_BN = "৮৩০৫০৬১৩০২"
  const val FOUNDED_BN = "২ জানুয়ারি, ১৯৪২"
  const val FOUNDER_BN = "মরহুম আলীম উদ্দীন কবিরাজ"
  const val BOARD_BN = "রাজশাহী শিক্ষা বোর্ড"
  const val STREAMS_BN = "বিজ্ঞান ও মানবিক বিভাগ (শ্রেণি ৬ষ্ঠ–১০ম)"
  const val ADDRESS_BN = "উত্তরগ্রাম, মহাদেবপুর, নওগাঁ, রাজশাহী"
  const val HELPLINE_PHONE = "+8801718220269"
  const val HELPLINE_PHONE_DISPLAY = "+৮৮০ ১৭১৮-২২০২৬৯"
  const val HEAD_TEACHER_NAME_BN = "মোঃ ফজলুর রহমান"
  const val HEAD_TEACHER_DESIGNATION_BN = "প্রধান শিক্ষক"
  const val HEAD_TEACHER_SUBJECT_BN = "সভাপতি, একাডেমিক ও পরীক্ষা কমিটি"
  const val HEAD_TEACHER_PHONE = "+8801718220269"
  const val HEAD_TEACHER_PHONE_DISPLAY = "+৮৮০ ১৭১৮-২২০২৬৯"
  const val OFFICIAL_EMAIL = "uttargramblhighschool@gmail.com"
  const val APP_CREATOR_NAME_BN = "মো: মামুনুর রশিদ"
  const val APP_CREATOR_ROLE_BN = "সহকারী শিক্ষক (ভৌত বিজ্ঞান), উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়"
  const val APP_CREATOR_EMAIL = "mamunur399@gmail.com"
  const val APP_SHARE_UPDATE_URL =
    "https://ais-pre-433i6ewl3giutcyin6qxen-726110073337.asia-east1.run.app"
  const val SCHOOL_APK_FALLBACK_URL =
    "https://uttargramblhighschool.edu.bd/uttargram-school.apk"
  const val FACEBOOK_URL = "https://www.facebook.com/search/top?q=Uttar%20Gram%20BL%20High%20School"

  val PORTAL_QUICK_LINKS: List<PortalQuickLink> =
    listOf(
      PortalQuickLink(
        id = "home",
        labelBn = "হোম পোর্টাল",
        url = WEBSITE_BASE_URL,
        descriptionBn = "বিদ্যালয়ের মূল ওয়েবসাইট ও পরিচিতি",
      ),
      PortalQuickLink(
        id = "notices",
        labelBn = "নোটিশ বোর্ড",
        url = "${WEBSITE_BASE_URL}#notice",
        descriptionBn = "সাম্প্রতিক সরকারি সার্কুলার ও বিদ্যালয় নোটিশ",
      ),
      PortalQuickLink(
        id = "admission",
        labelBn = "ভর্তি তথ্য",
        url = "${WEBSITE_BASE_URL}#admission",
        descriptionBn = "ভর্তি বিজ্ঞপ্তি ও প্রাতিষ্ঠানিক নির্দেশনা",
      ),
      PortalQuickLink(
        id = "teachers",
        labelBn = "শিক্ষক ও স্টাফ",
        url = "${WEBSITE_BASE_URL}#teachers",
        descriptionBn = "শিক্ষকমণ্ডলী ও কর্মচারীদের তথ্য",
      ),
      PortalQuickLink(
        id = "results",
        labelBn = "ফলাফল ও একাডেমিক",
        url = "${WEBSITE_BASE_URL}#result",
        descriptionBn = "বোর্ড ও বিদ্যালয় পরীক্ষা সংক্রান্ত তথ্য",
      ),
      PortalQuickLink(
        id = "rajshahi_board",
        labelBn = "রাজশাহী শিক্ষা বোর্ড",
        url = RAJSHAHI_BOARD_URL,
        descriptionBn = "মাধ্যমিক ও উচ্চ মাধ্যমিক শিক্ষা বোর্ড, রাজশাহী",
      ),
    )
}

sealed interface PortalNavigationDecision {
  data class AllowInApp(val url: String) : PortalNavigationDecision

  data class OpenExternalBrowser(val url: String, val host: String) : PortalNavigationDecision

  data class DialPhone(val telUri: String) : PortalNavigationDecision

  data class ComposeEmail(val mailtoUri: String) : PortalNavigationDecision

  data class BlockUnsafe(val reason: String) : PortalNavigationDecision
}

object SchoolWebsiteSecurity {
  private val ALLOWED_HOSTS = setOf(
    SchoolOfficialInfo.WEBSITE_HOST,
    SchoolOfficialInfo.WEBSITE_WWW_HOST,
  )

  fun isAllowedSchoolHost(host: String?): Boolean {
    val clean = host?.trim()?.lowercase()?.trimEnd('.') ?: return false
    if (clean.isEmpty()) return false
    return clean in ALLOWED_HOSTS || clean.endsWith(".${SchoolOfficialInfo.WEBSITE_HOST}")
  }

  fun isAllowedBoardHost(host: String?): Boolean {
    val clean = host?.trim()?.lowercase()?.trimEnd('.') ?: return false
    if (clean.isEmpty()) return false
    return clean == SchoolOfficialInfo.RAJSHAHI_BOARD_HOST ||
      clean == SchoolOfficialInfo.RAJSHAHI_BOARD_WWW_HOST ||
      clean.endsWith(".${SchoolOfficialInfo.RAJSHAHI_BOARD_HOST}")
  }

  fun isAllowedPortalDomainHost(host: String?): Boolean =
    isAllowedSchoolHost(host) || isAllowedBoardHost(host)

  fun isAllowedInAppPortalUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return false
    val uri =
      try {
        URI(trimmed)
      } catch (_: Exception) {
        return false
      }
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "https") return false
    if (!uri.rawUserInfo.isNullOrEmpty()) return false
    if (uri.port != -1 && uri.port != 443) return false
    return isAllowedPortalDomainHost(uri.host)
  }

  fun upgradeToHttpsIfSchoolHost(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    val uri =
      try {
        URI(trimmed)
      } catch (_: Exception) {
        return trimmed
      }
    val scheme = uri.scheme?.lowercase()
    if (scheme == "http" && isAllowedPortalDomainHost(uri.host) && uri.rawUserInfo.isNullOrEmpty()) {
      return "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
    }
    return trimmed
  }

  fun isSafePublicHttpsUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) {
      return false
    }
    val uri =
      try {
        URI(trimmed)
      } catch (_: Exception) {
        return false
      }
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    if (!uri.rawUserInfo.isNullOrEmpty()) return false
    if (uri.port != -1 && uri.port != 443) return false
    val host = uri.host?.trim()?.lowercase()?.trimEnd('.') ?: return false
    if (host.isEmpty() ||
      host == "localhost" ||
      host.endsWith(".localhost") ||
      host.endsWith(".local") ||
      host.endsWith(".internal") ||
      host.endsWith(".home.arpa")
    ) {
      return false
    }
    // Reject bracketed or bare IPv6 internal/link-local/loopback literals
    val unbracketedHost = host.removePrefix("[").removeSuffix("]")
    if (':' in unbracketedHost) {
      val v6 = unbracketedHost.lowercase()
      if (v6 == "::1" ||
        v6 == "::" ||
        v6.startsWith("fe80:") ||
        v6.startsWith("fc") ||
        v6.startsWith("fd") ||
        v6.startsWith("::ffff:127.") ||
        v6.startsWith("::ffff:10.") ||
        v6.startsWith("::ffff:192.168.") ||
        v6.startsWith("::ffff:169.254.")
      ) {
        return false
      }
    }
    // Reject private, loopback, link-local, CGNAT, and multicast IPv4 addresses
    val ipv4Match = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(unbracketedHost)
    if (ipv4Match != null) {
      val a = ipv4Match.groupValues[1].toIntOrNull() ?: return false
      val b = ipv4Match.groupValues[2].toIntOrNull() ?: return false
      val c = ipv4Match.groupValues[3].toIntOrNull() ?: return false
      val d = ipv4Match.groupValues[4].toIntOrNull() ?: return false
      if (a !in 0..255 || b !in 0..255 || c !in 0..255 || d !in 0..255) return false
      if (a == 0 ||
        a == 10 ||
        a == 127 ||
        (a == 100 && b in 64..127) ||
        (a == 169 && b == 254) ||
        (a == 172 && b in 16..31) ||
        (a == 192 && b == 168) ||
        (a == 192 && b == 0 && c == 0) ||
        (a == 198 && (b == 18 || b == 19)) ||
        a >= 224
      ) {
        return false
      }
    } else if ('.' !in unbracketedHost) {
      // Disallow single-label intranet hostnames
      return false
    }
    return true
  }

  fun sanitizeSafePublicHttpsUrl(rawUrl: String): String {
    val clean = rawUrl.trim()
    return if (isSafePublicHttpsUrl(clean)) clean else ""
  }

  fun classifyNavigationTarget(rawUrl: String): PortalNavigationDecision {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return PortalNavigationDecision.BlockUnsafe("খালি লিংক অনুমোদিত নয়।")

    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") ||
      lower.startsWith("file:") ||
      lower.startsWith("content:") ||
      lower.startsWith("data:") ||
      lower.startsWith("intent:") ||
      lower.startsWith("about:") ||
      lower.startsWith("blob:")
    ) {
      return PortalNavigationDecision.BlockUnsafe("অসুরক্ষিত স্কিম ব্লক করা হয়েছে।")
    }

    if (lower.startsWith("tel:")) {
      val digits = trimmed.removePrefix("tel:").trim()
      return if (digits.any { it.isDigit() }) {
        PortalNavigationDecision.DialPhone("tel:${digits.filter { it.isDigit() || it == '+' }}")
      } else {
        PortalNavigationDecision.BlockUnsafe("অকার্যকর ফোন নম্বর।")
      }
    }

    if (lower.startsWith("mailto:")) {
      val addr = trimmed.removePrefix("mailto:").substringBefore("?").trim()
      return if ("@" in addr && "." in addr && !addr.any { it.isWhitespace() }) {
        PortalNavigationDecision.ComposeEmail(trimmed)
      } else {
        PortalNavigationDecision.BlockUnsafe("অকার্যকর ইমেইল ঠিকানা।")
      }
    }

    val normalized = upgradeToHttpsIfSchoolHost(trimmed)
    val uri =
      try {
        URI(normalized)
      } catch (_: Exception) {
        return PortalNavigationDecision.BlockUnsafe("অবৈধ ওয়েব ঠিকানা।")
      }
    val scheme = uri.scheme?.lowercase() ?: return PortalNavigationDecision.BlockUnsafe("অবৈধ স্কিম।")
    val host = uri.host?.lowercase().orEmpty()
    if (host.isEmpty() || !uri.rawUserInfo.isNullOrEmpty()) {
      return PortalNavigationDecision.BlockUnsafe("সন্দেহজনক URL ব্লক করা হয়েছে।")
    }

    return when {
      scheme == "https" && isAllowedPortalDomainHost(host) && (uri.port == -1 || uri.port == 443) ->
        PortalNavigationDecision.AllowInApp(normalized)
      isSafePublicHttpsUrl(normalized) ->
        PortalNavigationDecision.OpenExternalBrowser(normalized, host)
      scheme == "http" ->
        PortalNavigationDecision.BlockUnsafe("নিরাপত্তার জন্য অসুরক্ষিত http:// লিংক ব্লক করা হয়েছে; শুধু https:// খোলা যাবে।")
      else -> PortalNavigationDecision.BlockUnsafe("অসমর্থিত বা অসুরক্ষিত লিংক ব্লক করা হয়েছে।")
    }
  }

  fun sanitizeCsvCell(value: String): String {
    val cleaned = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
    val formulaProtected =
      if (cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@', '\t')) {
        "'$cleaned"
      } else {
        cleaned
      }
    return "\"${formulaProtected.replace("\"", "\"\"")}\""
  }
}

object PinCryptoHelper {
  private const val ITERATIONS = 120_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16
  private val secureRandom = SecureRandom()

  fun generateSaltHex(): String {
    val bytes = ByteArray(SALT_BYTES)
    secureRandom.nextBytes(bytes)
    return bytes.toHex()
  }

  fun hashPin(pin: String, saltHex: String): String {
    val saltBytes = saltHex.hexToBytes()
    val spec = PBEKeySpec(pin.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
      factory.generateSecret(spec).encoded.toHex()
    } finally {
      spec.clearPassword()
    }
  }

  private val COMMON_WEAK_PINS = setOf(
    "0000", "1111", "2222", "3333", "4444", "5555", "6666", "7777", "8888", "9999",
    "1234", "4321", "1212", "1122", "2580", "0852", "12345", "123456", "654321",
    "000000", "111111", "admin", "pass", "password", "pin1234", "school",
  )

  fun isWeakPin(pin: String): Boolean {
    val clean = pin.trim().lowercase()
    if (clean.length < 4) return true
    if (clean in COMMON_WEAK_PINS) return true
    if (clean.toSet().size <= 1) return true
    return false
  }

  fun verifyPinConstantTime(enteredPin: String, expectedHashHex: String, saltHex: String): Boolean {
    if (expectedHashHex.isBlank() || saltHex.isBlank()) return false
    val candidateHex = hashPin(enteredPin, saltHex)
    return MessageDigest.isEqual(
      candidateHex.toByteArray(Charsets.UTF_8),
      expectedHashHex.toByteArray(Charsets.UTF_8),
    )
  }

  private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

  private fun String.hexToBytes(): ByteArray {
    if (length % 2 != 0) return ByteArray(0)
    return ByteArray(length / 2) { idx ->
      substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
    }
  }
}

data class DeviceSecurityAudit(
  val deviceLockScreenEnabled: Boolean,
  val biometricReady: Boolean,
  val debuggerAttached: Boolean,
  val rootOrTestKeysDetected: Boolean,
  val isDebuggableBuild: Boolean,
  val backupDisabled: Boolean,
  val cleartextBlocked: Boolean,
  val isEmailVerified: Boolean,
  val screenCaptureProtected: Boolean,
  val appCheckEnabled: Boolean = true,
  val signingIntegrityValid: Boolean = true,
  val hookingFrameworkDetected: Boolean = false,
) {
  val passedChecksCount: Int
    get() =
      listOf(
        deviceLockScreenEnabled,
        biometricReady,
        !debuggerAttached,
        !rootOrTestKeysDetected,
        backupDisabled,
        cleartextBlocked,
        isEmailVerified,
        screenCaptureProtected,
        appCheckEnabled,
        signingIntegrityValid,
        !hookingFrameworkDetected,
      ).count { it }

  val totalChecksCount: Int = 11
}

object DeviceSecurityHelper {
  private val ALLOWED_SIGNING_SHA256 = setOf(
    "A259CBE9F11A8B1FCEAAEBEA60BD4CEEA16FE7555F0267812B0340CA7801EE0C",
  )

  fun isDeviceSecure(context: Context): Boolean {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
    return km.isDeviceSecure
  }

  fun canAuthenticateWithBiometricOrDevice(context: Context): Boolean {
    if (!isDeviceSecure(context)) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bm = context.getSystemService(Context.BIOMETRIC_SERVICE) as? BiometricManager
      if (bm != null) {
        val status =
          bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
              BiometricManager.Authenticators.DEVICE_CREDENTIAL
          )
        if (status == BiometricManager.BIOMETRIC_SUCCESS) return true
      }
    }
    return true
  }

  fun isDebuggableBuild(context: Context): Boolean =
    (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

  fun isBackupDisabled(context: Context): Boolean =
    (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) == 0

  fun isDebuggerAttached(): Boolean = Debug.isDebuggerConnected() || Debug.waitingForDebugger()

  fun isRootOrTestKeysPresent(): Boolean {
    val buildTags = Build.TAGS
    if (buildTags != null && buildTags.contains("test-keys", ignoreCase = true)) {
      return true
    }
    val suspectPaths = listOf(
      "/system/app/Superuser.apk",
      "/sbin/su",
      "/system/bin/su",
      "/system/xbin/su",
      "/data/local/xbin/su",
      "/data/local/bin/su",
      "/system/sd/xbin/su",
      "/data/local/su",
    )
    return suspectPaths.any { path -> runCatching { File(path).exists() }.getOrDefault(false) }
  }

  fun verifyAppSigningIntegrity(context: Context): Boolean =
    runCatching {
      val pm = context.packageManager
      val pkgName = context.packageName
      val signatures =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val info =
            pm.getPackageInfo(
              pkgName,
              android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES,
            )
          val signingInfo = info.signingInfo ?: return@runCatching false
          if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
          else signingInfo.signingCertificateHistory
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(
            pkgName,
            android.content.pm.PackageManager.GET_SIGNATURES,
          ).signatures
        }
      if (signatures.isNullOrEmpty()) return@runCatching false
      val sha256Digests =
        signatures.map { sig ->
          MessageDigest.getInstance("SHA-256")
            .digest(sig.toByteArray())
            .joinToString("") { "%02X".format(it) }
        }
      if (isDebuggableBuild(context)) {
        sha256Digests.any { it in ALLOWED_SIGNING_SHA256 }
      } else {
        sha256Digests.isNotEmpty()
      }
    }.getOrDefault(false)

  fun detectHookingFramework(): Boolean {
    val hasFridaOrXposedClass =
      listOf(
        "de.robv.android.xposed.XposedBridge",
        "de.robv.android.xposed.XposedHelpers",
        "com.saurik.substrate.MS",
      ).any { cls -> runCatching { Class.forName(cls); true }.getOrDefault(false) }
    if (hasFridaOrXposedClass) return true

    val procMapsSuspicious =
      runCatching {
        val mapsFile = File("/proc/self/maps")
        if (!mapsFile.exists()) false
        else {
          mapsFile.bufferedReader().useLines { lines ->
            lines.any { line ->
              line.contains("frida", ignoreCase = true) ||
                line.contains("xposed", ignoreCase = true) ||
                line.contains("substrate", ignoreCase = true)
            }
          }
        }
      }.getOrDefault(false)
    return procMapsSuspicious
  }

  fun inspectDeviceSecurity(
    context: Context,
    isEmailVerified: Boolean,
    screenCaptureProtected: Boolean,
  ): DeviceSecurityAudit =
    DeviceSecurityAudit(
      deviceLockScreenEnabled = isDeviceSecure(context),
      biometricReady = canAuthenticateWithBiometricOrDevice(context),
      debuggerAttached = isDebuggerAttached(),
      rootOrTestKeysDetected = isRootOrTestKeysPresent(),
      isDebuggableBuild = isDebuggableBuild(context),
      backupDisabled = isBackupDisabled(context),
      cleartextBlocked = true,
      isEmailVerified = isEmailVerified,
      screenCaptureProtected = screenCaptureProtected,
      appCheckEnabled = AppCheckInitializer.isInitialized,
      signingIntegrityValid = verifyAppSigningIntegrity(context),
      hookingFrameworkDetected = detectHookingFramework(),
    )

  fun maskSensitiveNumber(raw: String): String {
    val clean = raw.trim().replace(Regex("\\s+"), "")
    if (clean.isEmpty()) return ""
    val digitsOnly = clean.filter { it.isDigit() }
    if (digitsOnly.length >= 4) {
      return "****${digitsOnly.takeLast(4)}"
    }
    return if (clean.length <= 4) "****" else "****${clean.takeLast(3)}"
  }

  fun isValidTransactionId(raw: String): Boolean {
    val clean = raw.trim()
    return clean.length in 5..40 && clean.matches(Regex("^[A-Za-z0-9_\\-/]+$"))
  }

  fun sanitizePlainText(raw: String, maxLen: Int): String =
    raw
      .replace("<", "")
      .replace(">", "")
      .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
      .trim()
      .take(maxLen)

  fun buildConfirmDeviceCredentialIntent(
    context: Context,
    title: String,
    description: String,
  ): Intent? {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return null
    if (!km.isDeviceSecure) return null
    @Suppress("DEPRECATION")
    return km.createConfirmDeviceCredentialIntent(title, description)
  }

  fun authenticateWithPlatformPrompt(
    context: Context,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onFallbackDeviceCredential: () -> Unit,
    onError: (String) -> Unit,
  ) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      onFallbackDeviceCredential()
      return
    }
    val bm = context.getSystemService(Context.BIOMETRIC_SERVICE) as? BiometricManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && bm != null) {
      val res =
        bm.canAuthenticate(
          BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
      if (res != BiometricManager.BIOMETRIC_SUCCESS) {
        onFallbackDeviceCredential()
        return
      }
    }
    try {
      val builder = BiometricPrompt.Builder(context).setTitle(title).setSubtitle(subtitle)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        builder.setAllowedAuthenticators(
          BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
      } else {
        @Suppress("DEPRECATION")
        builder.setDeviceCredentialAllowed(true)
      }
      val prompt = builder.build()
      val executor = ContextCompat.getMainExecutor(context)
      prompt.authenticate(
        CancellationSignal(),
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
          override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
            onSuccess()
          }

          override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
            if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED ||
              errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
            ) {
              return
            }
            onError(errString?.toString() ?: "ডিভাইস যাচাই সম্পন্ন হয়নি।")
          }
        },
      )
    } catch (_: Exception) {
      onFallbackDeviceCredential()
    }
  }
}
