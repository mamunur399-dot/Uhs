package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.HeadTeacherProfile
import com.example.export.FileSaveHelper
import com.example.security.PortalNavigationDecision
import com.example.security.SchoolOfficialInfo
import com.example.security.SchoolWebsiteSecurity
import com.example.ui.components.SchoolOfficialLogoImage
import com.example.ui.components.SchoolSocialContactsRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.launchGuardianDialer
import com.example.ui.theme.LocalSchoolColors
import com.example.util.MediaDocumentHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchoolPortalScreen(
  isAdmin: Boolean = false,
  headTeacherProfile: HeadTeacherProfile = HeadTeacherProfile(),
  initialPortalUrl: String = SchoolOfficialInfo.WEBSITE_BASE_URL,
  portalUrlNonce: Int = 0,
  onNavigateToClassRoutine: () -> Unit,
  onNavigateToAdmission: () -> Unit,
  onNavigateToNotices: () -> Unit = {},
  onNavigateToResults: () -> Unit,
  onNavigateToStaffDirectory: () -> Unit = {},
  onNavigateToGallery: () -> Unit = {},
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current

  val resolvedInitialUrl =
    remember(initialPortalUrl) {
      if (SchoolWebsiteSecurity.isAllowedInAppPortalUrl(initialPortalUrl)) initialPortalUrl
      else SchoolOfficialInfo.WEBSITE_BASE_URL
    }
  val resolvedInitialLinkId =
    remember(resolvedInitialUrl) {
      SchoolOfficialInfo.PORTAL_QUICK_LINKS.firstOrNull {
        resolvedInitialUrl.startsWith(it.url.substringBefore('#')) &&
          (it.id == "rajshahi_board" || !resolvedInitialUrl.contains(SchoolOfficialInfo.RAJSHAHI_BOARD_HOST))
      }?.id ?: SchoolOfficialInfo.PORTAL_QUICK_LINKS.first().id
    }

  var portalTab by rememberSaveable { mutableIntStateOf(0) }
  var selectedSectionId by rememberSaveable { mutableStateOf(resolvedInitialLinkId) }
  var currentUrl by rememberSaveable { mutableStateOf(resolvedInitialUrl) }
  var isLoading by remember { mutableStateOf(true) }
  var canGoBack by remember { mutableStateOf(false) }
  var canGoForward by remember { mutableStateOf(false) }
  var loadErrorMessage by remember { mutableStateOf<String?>(null) }
  var isSslWarning by remember { mutableStateOf(false) }
  var pendingExternalUrl by remember { mutableStateOf<Pair<String, String>?>(null) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  LaunchedEffect(portalUrlNonce, resolvedInitialUrl) {
    if (portalUrlNonce > 0) {
      portalTab = 0
      loadErrorMessage = null
      isSslWarning = false
      selectedSectionId = resolvedInitialLinkId
      currentUrl = resolvedInitialUrl
      webViewRef?.loadUrl(resolvedInitialUrl)
    }
  }

  BackHandler(enabled = portalTab == 0 && canGoBack) {
    webViewRef?.goBack()
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Compact Verified School Header + Mode Switcher
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(
                Brush.linearGradient(
                  listOf(schoolColors.navyBannerStart, schoolColors.navyBannerEnd)
                )
              )
              .padding(14.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              SchoolOfficialLogoImage(modifier = Modifier.size(44.dp))
              Spacer(Modifier.width(10.dp))
              Column {
                Text(
                  text = SchoolOfficialInfo.NAME_BN,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "EIIN: ${SchoolOfficialInfo.EIIN} • স্থাপিত: ১৯৪২ • ${SchoolOfficialInfo.BOARD_BN}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.88f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(
              text = "HTTPS লক",
              containerColor = schoolColors.presentContainer,
              contentColor = schoolColors.onPresentContainer,
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = portalTab == 0,
            onClick = { portalTab = 0 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("portal_tab_live_web"),
          ) {
            Text("লাইভ ওয়েবসাইট", maxLines = 1, softWrap = false)
          }
          SegmentedButton(
            selected = portalTab == 1,
            onClick = { portalTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("portal_tab_offline_profile"),
          ) {
            Text("বিদ্যালয় তথ্য ও হেল্পলাইন", maxLines = 1, softWrap = false)
          }
        }
      }
    }

    if (portalTab == 0) {
      // Quick section shortcuts + hardened WebView toolbar
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SchoolOfficialInfo.PORTAL_QUICK_LINKS.forEach { link ->
            FilterChip(
              selected = selectedSectionId == link.id,
              onClick = {
                selectedSectionId = link.id
                loadErrorMessage = null
                isSslWarning = false
                if (SchoolWebsiteSecurity.isAllowedInAppPortalUrl(link.url)) {
                  currentUrl = link.url
                  webViewRef?.loadUrl(link.url)
                }
              },
              label = { Text(link.labelBn, maxLines = 1, softWrap = false) },
              modifier = Modifier.testTag("portal_chip_${link.id}"),
            )
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = schoolColors.present,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = currentUrl.removePrefix("https://"),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { webViewRef?.goBack() },
              enabled = canGoBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_web_back"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে যান")
            }
            IconButton(
              onClick = { webViewRef?.goForward() },
              enabled = canGoForward,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_web_forward"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "সামনে যান")
            }
            IconButton(
              onClick = {
                loadErrorMessage = null
                isSslWarning = false
                webViewRef?.reload()
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_web_reload"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = "রিফ্রেশ করুন")
            }
            IconButton(
              onClick = {
                webViewRef?.apply {
                  clearCache(true)
                  clearHistory()
                }
                CookieManager.getInstance().removeAllCookies(null)
                onFeedback("ওয়েবসাইট ক্যাশ ও কুকি নিরাপদভাবে মুছে ফেলা হয়েছে।")
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_web_clear_cache"),
            ) {
              Icon(Icons.Rounded.DeleteSweep, contentDescription = "ক্যাশ ও কুকি মুছুন")
            }
            IconButton(
              onClick = { openExternalUrlSafely(context, currentUrl, onFeedback) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("portal_web_external"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "ব্রাউজারে খুলুন")
            }
          }
        }
      }

      if (isLoading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        HardenedSchoolWebView(
          initialUrl = currentUrl.ifBlank { resolvedInitialUrl },
          onWebViewCreated = { webViewRef = it },
          onLoadingChanged = { loading -> isLoading = loading },
          onNavigationChanged = { url, back, forward ->
            currentUrl = url
            canGoBack = back
            canGoForward = forward
          },
          onSslBlocked = { failedUrl ->
            isSslWarning = true
            isLoading = false
            loadErrorMessage =
              "নিরাপত্তা সতর্কতা: $failedUrl এর HTTPS সার্টিফিকেট ইন-অ্যাপ ব্রাউজারে যাচাই করা যায়নি। আপনার তথ্যের সুরক্ষায় অনিরাপদ সংযোগ ব্লক করা হয়েছে।"
          },
          onNetworkError = { description ->
            isSslWarning = false
            isLoading = false
            loadErrorMessage =
              "ওয়েবসাইট লোড করা যায়নি ($description)। অনুগ্রহ করে ইন্টারনেট সংযোগ যাচাই করুন অথবা অফলাইন তথ্য দেখুন।"
          },
          onRequestExternalNavigation = { url, host ->
            pendingExternalUrl = url to host
          },
          onDialPhone = { telUri ->
            launchActionIntent(context, Intent.ACTION_DIAL, telUri, onFeedback)
          },
          onComposeEmail = { mailtoUri ->
            launchActionIntent(context, Intent.ACTION_SENDTO, mailtoUri, onFeedback)
          },
          onBlockedScheme = { reason ->
            onFeedback(reason)
          },
          onDownloadRequested = { dlUrl, mimetype, suggestedName ->
            val enqueued =
              FileSaveHelper.enqueueHttpsFileDownload(
                context = context,
                url = dlUrl,
                suggestedFileName = suggestedName,
                mimeType = mimetype,
                onFeedback = onFeedback,
              )
            if (!enqueued) {
              openExternalUrlSafely(context, dlUrl, onFeedback)
            }
          },
          modifier = Modifier.fillMaxSize().testTag("school_portal_webview"),
        )

        if (loadErrorMessage != null) {
          PortalFallbackErrorOverlay(
            message = loadErrorMessage.orEmpty(),
            isSslWarning = isSslWarning,
            onRetry = {
              loadErrorMessage = null
              isSslWarning = false
              val safeTarget =
                if (SchoolWebsiteSecurity.isAllowedInAppPortalUrl(currentUrl)) currentUrl
                else SchoolOfficialInfo.WEBSITE_BASE_URL
              webViewRef?.loadUrl(safeTarget)
            },
            onOpenExternalBrowser = {
              openExternalUrlSafely(context, currentUrl, onFeedback)
            },
            onSwitchToOfflineInfo = {
              portalTab = 1
            },
          )
        }
      }
    } else {
      // Offline-First Official School Profile, Helpline, & In-App Quick Links
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().testTag("portal_campus_photo_card"),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Image(
                painter = painterResource(id = R.drawable.school_campus_photo),
                contentDescription = stringResource(R.string.cd_school_campus),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(190.dp),
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                SchoolOfficialLogoImage(modifier = Modifier.size(46.dp))
                Column {
                  Text(
                    text = SchoolOfficialInfo.NAME_BN,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${SchoolOfficialInfo.ADDRESS_BN} • EIIN: ${SchoolOfficialInfo.EIIN_BN}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth().testTag("school_profile_info_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.AccountBalance,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "বিদ্যালয়ের দাপ্তরিক পরিচিতি (অফলাইন)",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusBadge(
                  text = "EIIN: ${SchoolOfficialInfo.EIIN} (${SchoolOfficialInfo.EIIN_BN})",
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                StatusBadge(
                  text = "MPO: ${SchoolOfficialInfo.MPO_CODE}",
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                StatusBadge(
                  text = "স্থাপিত: ${SchoolOfficialInfo.FOUNDED_BN}",
                  containerColor = schoolColors.presentContainer,
                  contentColor = schoolColors.onPresentContainer,
                )
              }

              HorizontalDivider()

              ProfileInfoRow(
                icon = Icons.Rounded.HistoryEdu,
                label = "প্রতিষ্ঠাতা",
                value = SchoolOfficialInfo.FOUNDER_BN,
              )
              ProfileInfoRow(
                icon = Icons.Rounded.School,
                label = "শিক্ষা বোর্ড ও বিভাগ",
                value = "${SchoolOfficialInfo.BOARD_BN} • ${SchoolOfficialInfo.STREAMS_BN}",
              )
              ProfileInfoRow(
                icon = Icons.Rounded.LocationOn,
                label = "অবস্থান",
                value = SchoolOfficialInfo.ADDRESS_BN,
              )
              ProfileInfoRow(
                icon = Icons.Rounded.Language,
                label = "দাপ্তরিক ওয়েবসাইট",
                value = SchoolOfficialInfo.WEBSITE_HOST,
              )
            }
          }
        }

        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth().testTag("school_helpline_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Call,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "জরুরি যোগাযোগ ও হেল্পলাইন",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }

              Text(
                text = "ভর্তি, প্রত্যয়নপত্র, ফলাফল বা শ্রেণি সংক্রান্ত প্রয়োজনে সরাসরি বিদ্যালয়ে যোগাযোগ করুন:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = {
                    launchActionIntent(
                      context,
                      Intent.ACTION_DIAL,
                      "tel:${SchoolOfficialInfo.HELPLINE_PHONE}",
                      onFeedback,
                    )
                  },
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .testTag("portal_call_helpline_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("কল করুন", maxLines = 1)
                }

                FilledTonalButton(
                  onClick = {
                    launchActionIntent(
                      context,
                      Intent.ACTION_SENDTO,
                      "mailto:${SchoolOfficialInfo.OFFICIAL_EMAIL}",
                      onFeedback,
                    )
                  },
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .testTag("portal_email_school_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("ইমেইল পাঠান", maxLines = 1)
                }
              }

              Text(
                text = "প্রধান শিক্ষক: ${headTeacherProfile.name}\nপ্রধান শিক্ষক মোবাইল: ${headTeacherProfile.phone}\nহেল্পলাইন: ${SchoolOfficialInfo.HELPLINE_PHONE_DISPLAY}\nইমেইল: ${SchoolOfficialInfo.OFFICIAL_EMAIL}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              val htBitmap = remember(headTeacherProfile.photoBase64) {
                MediaDocumentHelper.decodeBase64ToBitmap(headTeacherProfile.photoBase64)
              }
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  ProfileAvatar(bitmap = htBitmap, sizeDp = 46)
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = headTeacherProfile.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${headTeacherProfile.designation} • ${headTeacherProfile.phone}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  FilledTonalButton(
                    onClick = { launchGuardianDialer(context, headTeacherProfile.phone) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Text("কল")
                  }
                }
              }

              SchoolSocialContactsRow(onFeedback = onFeedback)

              OutlinedButton(
                onClick = onNavigateToStaffDirectory,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("portal_staff_directory_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("সকল শিক্ষক ও কর্মচারী তালিকা দেখুন")
              }

              OutlinedButton(
                onClick = {
                  openExternalUrlSafely(context, SchoolOfficialInfo.WEBSITE_BASE_URL, onFeedback)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("ব্রাউজারে ${SchoolOfficialInfo.WEBSITE_HOST} খুলুন")
              }
            }
          }
        }

        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Info,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "অ্যাপের লাইভ একাডেমিক সেবাসমূহ",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FilledTonalButton(
                  onClick = onNavigateToClassRoutine,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("ক্লাস রুটিন", maxLines = 1)
                }
                FilledTonalButton(
                  onClick = onNavigateToAdmission,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("portal_admission_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("ভর্তি ফরম", maxLines = 1)
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FilledTonalButton(
                  onClick = onNavigateToNotices,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("নোটিশ বোর্ড", maxLines = 1)
                }
                OutlinedButton(
                  onClick = onNavigateToResults,
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("ফলাফল ও উপস্থিতি", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }

              OutlinedButton(
                onClick = onNavigateToGallery,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("portal_gallery_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("বিদ্যালয় ফটো গ্যালারী দেখুন", maxLines = 1)
              }
            }
          }
        }

        item {
          Surface(
            color = schoolColors.presentContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, schoolColors.present.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = schoolColors.present,
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = "নিরাপদ পোর্টাল: এই ভিউয়ারটি শুধুমাত্র ${SchoolOfficialInfo.WEBSITE_HOST}-এর এনক্রিপ্টেড HTTPS সংযোগ অনুমোদন করে এবং ফাইল অ্যাক্সেস ও অনিরাপদ স্ক্রিপ্ট সম্পূর্ণ বন্ধ রাখে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }

  pendingExternalUrl?.let { (url, host) ->
    AlertDialog(
      onDismissRequest = { pendingExternalUrl = null },
      icon = {
        Icon(
          imageVector = Icons.Rounded.VerifiedUser,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      title = { Text("বাইরের ওয়েবসাইটে যাচ্ছেন") },
      text = {
        Text(
          text = "নিরাপত্তার স্বার্থে ইন-অ্যাপ পোর্টাল শুধু ${SchoolOfficialInfo.WEBSITE_HOST}-এ সীমাবদ্ধ। আপনি কি '$host' লিংকটি আপনার ডিভাইসের ব্রাউজারে খুলতে চান?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            pendingExternalUrl = null
            openExternalUrlSafely(context, url, onFeedback)
          }
        ) {
          Text("ব্রাউজারে খুলুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingExternalUrl = null }) {
          Text("বাতিল")
        }
      },
    )
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun HardenedSchoolWebView(
  initialUrl: String,
  onWebViewCreated: (WebView) -> Unit,
  onLoadingChanged: (Boolean) -> Unit,
  onNavigationChanged: (url: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
  onSslBlocked: (failedUrl: String) -> Unit,
  onNetworkError: (description: String) -> Unit,
  onRequestExternalNavigation: (url: String, host: String) -> Unit,
  onDialPhone: (telUri: String) -> Unit,
  onComposeEmail: (mailtoUri: String) -> Unit,
  onBlockedScheme: (reason: String) -> Unit,
  onDownloadRequested: (url: String, mimeType: String?, fileName: String?) -> Unit = { _, _, _ -> },
  modifier: Modifier = Modifier,
) {
  var managedWebView by remember { mutableStateOf<WebView?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      managedWebView?.apply {
        stopLoading()
        loadUrl("about:blank")
        clearHistory()
        clearCache(true)
        destroy()
      }
    }
  }

  AndroidView(
    modifier = modifier,
    factory = { ctx ->
      WebView(ctx).apply {
        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          allowFileAccess = false
          allowContentAccess = false
          @Suppress("DEPRECATION")
          allowFileAccessFromFileURLs = false
          @Suppress("DEPRECATION")
          allowUniversalAccessFromFileURLs = false
          @Suppress("DEPRECATION")
          saveFormData = false
          javaScriptCanOpenWindowsAutomatically = false
          setSupportMultipleWindows(false)
          mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
          loadWithOverviewMode = true
          useWideViewPort = true
          builtInZoomControls = true
          displayZoomControls = false
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = true
          }
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)

        setDownloadListener { dlUrl, _, contentDisposition, mimetype, _ ->
          if (!dlUrl.isNullOrBlank()) {
            val guessedName =
              android.webkit.URLUtil.guessFileName(dlUrl, contentDisposition, mimetype)
            onDownloadRequested(dlUrl, mimetype, guessedName)
          }
        }

        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val rawUrl = request?.url?.toString().orEmpty()
              return when (val decision = SchoolWebsiteSecurity.classifyNavigationTarget(rawUrl)) {
                is PortalNavigationDecision.AllowInApp -> {
                  if (decision.url != rawUrl) {
                    view?.loadUrl(decision.url)
                    true
                  } else {
                    false
                  }
                }
                is PortalNavigationDecision.OpenExternalBrowser -> {
                  onRequestExternalNavigation(decision.url, decision.host)
                  true
                }
                is PortalNavigationDecision.DialPhone -> {
                  onDialPhone(decision.telUri)
                  true
                }
                is PortalNavigationDecision.ComposeEmail -> {
                  onComposeEmail(decision.mailtoUri)
                  true
                }
                is PortalNavigationDecision.BlockUnsafe -> {
                  onBlockedScheme(decision.reason)
                  true
                }
              }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
              onLoadingChanged(true)
              if (url != null) {
                onNavigationChanged(url, view?.canGoBack() == true, view?.canGoForward() == true)
              }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              onLoadingChanged(false)
              if (url != null) {
                onNavigationChanged(url, view?.canGoBack() == true, view?.canGoForward() == true)
              }
            }

            override fun onReceivedSslError(
              view: WebView?,
              handler: SslErrorHandler?,
              error: SslError?,
            ) {
              // Never ignore SSL errors; fail closed and guide user safely
              handler?.cancel()
              onSslBlocked(error?.url ?: currentSafeUrl(view))
            }

            override fun onReceivedError(
              view: WebView?,
              request: WebResourceRequest?,
              error: WebResourceError?,
            ) {
              if (request?.isForMainFrame == true) {
                onNetworkError(error?.description?.toString() ?: "সংযোগ ত্রুটি")
              }
            }
          }

        managedWebView = this
        onWebViewCreated(this)
        if (SchoolWebsiteSecurity.isAllowedInAppPortalUrl(initialUrl)) {
          loadUrl(initialUrl)
        }
      }
    },
  )
}

private fun currentSafeUrl(view: WebView?): String {
  val raw = view?.url.orEmpty()
  return if (SchoolWebsiteSecurity.isAllowedInAppPortalUrl(raw)) raw
  else SchoolOfficialInfo.WEBSITE_BASE_URL
}

@Composable
private fun PortalFallbackErrorOverlay(
  message: String,
  isSslWarning: Boolean,
  onRetry: () -> Unit,
  onOpenExternalBrowser: () -> Unit,
  onSwitchToOfflineInfo: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border =
        BorderStroke(
          1.dp,
          if (isSslWarning) schoolColors.absent.copy(alpha = 0.5f)
          else MaterialTheme.colorScheme.outlineVariant,
        ),
      elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = if (isSslWarning) Icons.Rounded.WarningAmber else Icons.Rounded.Language,
          contentDescription = null,
          tint = if (isSslWarning) schoolColors.absent else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(40.dp),
        )
        Text(
          text = if (isSslWarning) "নিরাপদ HTTPS সংযোগ নিশ্চিত করা যায়নি" else "ওয়েবসাইট লোড হয়নি",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onRetry,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text("আবার চেষ্টা")
          }
          FilledTonalButton(
            onClick = onOpenExternalBrowser,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text("ব্রাউজারে খুলুন", maxLines = 1)
          }
        }
        OutlinedButton(
          onClick = onSwitchToOfflineInfo,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text("অফলাইন বিদ্যালয় তথ্য ও হেল্পলাইন দেখুন")
        }
      }
    }
  }
}

@Composable
private fun ProfileInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.width(10.dp))
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

internal fun openExternalUrlSafely(
  context: Context,
  rawUrl: String,
  onFeedback: (String) -> Unit,
) {
  val targetUrl =
    when (val decision = SchoolWebsiteSecurity.classifyNavigationTarget(rawUrl)) {
      is PortalNavigationDecision.AllowInApp -> decision.url
      is PortalNavigationDecision.OpenExternalBrowser -> decision.url
      is PortalNavigationDecision.BlockUnsafe -> {
        onFeedback(decision.reason)
        return
      }
      else -> {
        onFeedback("অসমর্থিত লিংক খোলা যায়নি।")
        return
      }
    }
  try {
    val intent =
      Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
      }
    context.startActivity(intent)
  } catch (_: Exception) {
    onFeedback("ডিভাইসে ব্রাউজার অ্যাপ খুঁজে পাওয়া যায়নি।")
  }
}

private fun launchActionIntent(
  context: Context,
  action: String,
  uriString: String,
  onFeedback: (String) -> Unit,
) {
  try {
    val intent = Intent(action, Uri.parse(uriString))
    context.startActivity(intent)
  } catch (_: Exception) {
    onFeedback("সংশ্লিষ্ট অ্যাপ খোলা যায়নি।")
  }
}
