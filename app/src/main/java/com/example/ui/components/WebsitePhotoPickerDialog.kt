package com.example.ui.components

import android.content.Intent
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.security.SchoolOfficialInfo
import com.example.security.SchoolWebsiteSecurity
import com.example.ui.screens.HardenedSchoolWebView
import com.example.ui.screens.openExternalUrlSafely
import com.example.util.MediaDocumentHelper
import kotlinx.coroutines.launch
import org.json.JSONArray

@Composable
fun WebsitePhotoPickerDialog(
  onPhotoPicked: (photoBase64: String, photoUrl: String) -> Unit,
  onDismiss: () -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val schoolLinks =
    remember {
      SchoolOfficialInfo.PORTAL_QUICK_LINKS.filter { it.id != "rajshahi_board" }
    }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var currentUrl by remember { mutableStateOf(SchoolOfficialInfo.WEBSITE_BASE_URL) }
  var isLoading by remember { mutableStateOf(true) }
  var scannedUrls by remember { mutableStateOf<List<String>>(emptyList()) }
  var manualImageUrl by remember { mutableStateOf("") }
  var isDownloading by remember { mutableStateOf(false) }
  var statusNote by remember {
    mutableStateOf(
      "স্কুলের ওয়েবসাইটে শিক্ষার্থীর ছবির পাতায় গিয়ে 'এই পাতার ছবি স্ক্যান করুন' চাপুন অথবা ছবির HTTPS লিংক দিন।"
    )
  }

  val downloadAndUseUrl: (String) -> Unit = { url ->
    val cleanUrl = url.trim()
    if (!MediaDocumentHelper.isSafePublicHttpsImageUrl(cleanUrl)) {
      statusNote = "শুধুমাত্র নিরাপদ https:// ছবির লিংক ব্যবহার করা যাবে।"
    } else {
      scope.launch {
        isDownloading = true
        statusNote = "ওয়েবসাইট থেকে ছবি নামানো হচ্ছে..."
        val res = MediaDocumentHelper.downloadHttpsImageAsCompactBase64(cleanUrl)
        isDownloading = false
        res
          .onSuccess { base64 ->
            onPhotoPicked(base64, cleanUrl)
            onFeedback("ওয়েবসাইট থেকে শিক্ষার্থীর ছবি প্রবেশপত্রে যুক্ত হয়েছে।")
          }
          .onFailure { err ->
            statusNote = err.localizedMessage ?: "ছবিটি ডাউনলোড করা যায়নি। অন্য ছবি বা গ্যালারী চেষ্টা করুন।"
          }
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(0.95f).padding(vertical = 16.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Column {
              Text(
                text = "ওয়েবসাইট থেকে শিক্ষার্থীর ছবি",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = SchoolOfficialInfo.WEBSITE_HOST,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          schoolLinks.forEach { link ->
            FilterChip(
              selected = currentUrl.startsWith(link.url.substringBefore('#')),
              onClick = {
                if (SchoolWebsiteSecurity.isAllowedInAppPortalUrl(link.url)) {
                  currentUrl = link.url
                  webViewRef?.loadUrl(link.url)
                }
              },
              label = { Text(link.labelBn, maxLines = 1, softWrap = false) },
            )
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = currentUrl.removePrefix("https://"),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }
            if (isLoading) {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.fillMaxWidth().height(235.dp)) {
              HardenedSchoolWebView(
                initialUrl = SchoolOfficialInfo.WEBSITE_BASE_URL,
                onWebViewCreated = { webViewRef = it },
                onLoadingChanged = { isLoading = it },
                onNavigationChanged = { url, _, _ -> currentUrl = url },
                onSslBlocked = { statusNote = "SSL নিরাপত্তা ত্রুটি: নিরাপদ HTTPS সংযোগ পাওয়া যায়নি।" },
                onNetworkError = { desc -> statusNote = "পাতা লোড হয়নি: $desc" },
                onRequestExternalNavigation = { url, _ -> openExternalUrlSafely(context, url, onFeedback) },
                onDialPhone = { _ -> },
                onComposeEmail = { _ -> },
                onBlockedScheme = { reason -> statusNote = reason },
                modifier = Modifier.fillMaxSize().testTag("website_photo_webview"),
              )
            }
          }
        }

        FilledTonalButton(
          onClick = {
            val wv = webViewRef
            if (wv == null) {
              statusNote = "ওয়েবসাইট লোড হওয়ার পর আবার চেষ্টা করুন।"
              return@FilledTonalButton
            }
            wv.evaluateJavascript(
              """
              (function() {
                try {
                  var out = [];
                  var seen = {};
                  var imgs = document.querySelectorAll('img');
                  for (var i = 0; i < imgs.length; i++) {
                    var el = imgs[i];
                    var src = el.currentSrc || el.src || el.getAttribute('data-src') || el.getAttribute('data-lazy-src') || '';
                    if (!src || src.indexOf('http') !== 0) continue;
                    var lower = src.toLowerCase();
                    if (lower.indexOf('pixel') !== -1 || lower.indexOf('spacer') !== -1) continue;
                    if (src.indexOf('http://') === 0) src = 'https://' + src.substring(7);
                    if (!seen[src]) {
                      seen[src] = true;
                      out.push(src);
                    }
                    if (out.length >= 40) break;
                  }
                  return JSON.stringify(out);
                } catch (e) {
                  return '[]';
                }
              })();
              """.trimIndent()
            ) { jsonRaw ->
              val parsed = parseScannedImageUrls(jsonRaw)
              scannedUrls = parsed
              statusNote =
                if (parsed.isEmpty())
                  "এই পাতায় কোনো ছবি পাওয়া যায়নি। শিক্ষার্থীর প্রোফাইল/তালিকা পাতায় গিয়ে আবার স্ক্যান করুন।"
                else
                  "মোট ${parsed.size}টি ছবি পাওয়া গেছে। নিচ থেকে শিক্ষার্থীর ছবিতে ট্যাপ করুন।"
            }
          },
          enabled = !isDownloading,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("website_photo_scan_btn"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("এই পাতার ছবি স্ক্যান করুন")
        }

        if (isDownloading) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(text = statusNote, style = MaterialTheme.typography.bodySmall)
          }
        } else {
          Text(
            text = statusNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (scannedUrls.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            scannedUrls.forEachIndexed { idx, imgUrl ->
              Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier =
                  Modifier.size(width = 92.dp, height = 112.dp)
                    .clickable(enabled = !isDownloading) {
                      manualImageUrl = imgUrl
                      downloadAndUseUrl(imgUrl)
                    }
                    .testTag("website_scanned_photo_$idx"),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize().padding(4.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  AsyncImage(
                    model = imgUrl,
                    contentDescription = "ওয়েবসাইট ছবি ${idx + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(8.dp)),
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(12.dp),
                    )
                    Text(
                      text = "নির্বাচন",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = manualImageUrl,
          onValueChange = { manualImageUrl = it },
          label = { Text("অথবা ওয়েবসাইটের ছবির HTTPS লিংক দিন") },
          placeholder = { Text("https://uttargramblhighschool.edu.bd/uploads/student.jpg") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("website_photo_manual_url_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Text("বাতিল")
          }
          Button(
            onClick = { downloadAndUseUrl(manualImageUrl) },
            enabled = !isDownloading && manualImageUrl.isNotBlank(),
            modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("website_photo_use_url_btn"),
          ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("ছবি ব্যবহার করুন")
          }
        }
      }
    }
  }
}

private fun parseScannedImageUrls(rawEvalResult: String?): List<String> {
  if (rawEvalResult.isNullOrBlank() || rawEvalResult == "null") return emptyList()
  return runCatching {
    val unquoted =
      if (rawEvalResult.startsWith("\"") && rawEvalResult.endsWith("\"")) {
        org.json.JSONTokener(rawEvalResult).nextValue()?.toString().orEmpty()
      } else {
        rawEvalResult
      }
    val arr = JSONArray(unquoted)
    buildList {
      for (i in 0 until arr.length()) {
        val candidate = arr.optString(i).trim()
        if (MediaDocumentHelper.isSafePublicHttpsImageUrl(candidate)) {
          add(candidate)
        }
      }
    }.distinct()
  }.getOrDefault(emptyList())
}
