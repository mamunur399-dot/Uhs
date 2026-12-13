package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SCHOOL_CLASSES
import com.example.security.SchoolOfficialInfo
import com.example.ui.UiState
import com.example.ui.theme.LocalSchoolColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateSelectorField(
  label: String,
  dateIso: String,
  onDateSelected: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "date_selector",
) {
  var showDialog by remember { mutableStateOf(false) }

  OutlinedCard(
    onClick = { showDialog = true },
    modifier = modifier.minimumInteractiveComponentSize().testTag(testTag),
    shape = RoundedCornerShape(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = dateIso.ifBlank { "তারিখ নির্বাচন করুন" },
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Icon(
        imageVector = Icons.Rounded.CalendarMonth,
        contentDescription = stringResource(R.string.cd_pick_date),
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }

  if (showDialog) {
    val initialMillis = remember(dateIso) { parseIsoDateToUtcMillis(dateIso) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDialog = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              onDateSelected(formatUtcMillisToIsoDate(millis))
            }
            showDialog = false
          }
        ) {
          Text("নির্বাচন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDialog = false }) { Text("বাতিল") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

private fun parseIsoDateToUtcMillis(dateIso: String): Long? {
  if (dateIso.isBlank()) return null
  return try {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    sdf.parse(dateIso)?.time
  } catch (_: Exception) {
    null
  }
}

private fun formatUtcMillisToIsoDate(millis: Long): String {
  val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
  }
  return sdf.format(Date(millis))
}

@Composable
fun ClassFilterRow(
  selectedClass: String,
  onSelectClass: (String) -> Unit,
  includeAll: Boolean = false,
  classes: List<String> = SCHOOL_CLASSES,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (includeAll) {
      FilterChip(
        selected = selectedClass == "all",
        onClick = { onSelectClass("all") },
        label = { Text("সব শ্রেণি") },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("class_chip_all"),
      )
    }
    classes.forEach { cls ->
      FilterChip(
        selected = selectedClass == cls,
        onClick = { onSelectClass(cls) },
        label = { Text(com.example.data.SchoolFormatters.formatClassLabel(cls), maxLines = 1) },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("class_chip_$cls"),
      )
    }
  }
}

@Composable
fun StatusBadge(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(50),
    modifier = modifier,
  ) {
    Text(
      text = text,
      color = contentColor,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun <T> UiStateSection(
  state: UiState<T>,
  modifier: Modifier = Modifier,
  content: @Composable (T) -> Unit,
) {
  when (state) {
    UiState.Loading -> {
      Box(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
    }
    is UiState.Error -> {
      Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
          )
          Spacer(Modifier.width(12.dp))
          Text(
            text = state.message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }
    is UiState.Success -> content(state.data)
  }
}

fun normalizeDialablePhone(rawPhone: String): String? {
  if (rawPhone.isBlank() || rawPhone.contains('*')) return null
  val sb = StringBuilder()
  var digitCount = 0
  rawPhone.trim().forEachIndexed { idx, ch ->
    when (ch) {
      '+' -> if (idx == 0 && sb.isEmpty()) sb.append('+')
      in '0'..'9' -> {
        sb.append(ch)
        digitCount++
      }
      in '\u09E6'..'\u09EF' -> {
        sb.append(('0'.code + (ch.code - '\u09E6'.code)).toChar())
        digitCount++
      }
    }
  }
  return if (digitCount >= 6) sb.toString() else null
}

fun launchGuardianDialer(context: Context, rawPhone: String) {
  val normalized = normalizeDialablePhone(rawPhone)
  if (normalized == null) {
    Toast.makeText(context, "অভিভাবকের সঠিক মোবাইল নম্বর পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
    return
  }
  val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$normalized"))
  try {
    context.startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(context, "এই ডিভাইসে ফোন কল করার অ্যাপ পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
  } catch (_: SecurityException) {
    Toast.makeText(context, "ফোন কল চালু করা যায়নি।", Toast.LENGTH_SHORT).show()
  }
}

@Composable
fun CallGuardianIconButton(
  phone: String,
  modifier: Modifier = Modifier,
) {
  val normalized = remember(phone) { normalizeDialablePhone(phone) }
  if (normalized == null) return
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current

  FilledTonalIconButton(
    onClick = { launchGuardianDialer(context, normalized) },
    modifier = modifier.minimumInteractiveComponentSize(),
    colors =
      IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = schoolColors.presentContainer,
        contentColor = schoolColors.onPresentContainer,
      ),
  ) {
    Icon(
      imageVector = Icons.Rounded.Call,
      contentDescription = stringResource(R.string.cd_call_guardian),
    )
  }
}

fun openSchoolFacebook(
  context: Context,
  onFeedback: (String) -> Unit = {},
) {
  val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SchoolOfficialInfo.FACEBOOK_URL))
  runCatching {
    context.startActivity(intent)
  }.onFailure {
    val msg = "ফেসবুক পেজ খুলতে ব্রাউজার পাওয়া যায়নি।"
    onFeedback(msg)
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
  }
}

fun openSchoolGmail(
  context: Context,
  subject: String = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয় সংক্রান্ত যোগাযোগ",
  body: String = "",
  onFeedback: (String) -> Unit = {},
) {
  val mailUri =
    Uri.Builder()
      .scheme("mailto")
      .opaquePart(SchoolOfficialInfo.OFFICIAL_EMAIL)
      .build()
  val intent =
    Intent(Intent.ACTION_SENDTO, mailUri).apply {
      putExtra(Intent.EXTRA_EMAIL, arrayOf(SchoolOfficialInfo.OFFICIAL_EMAIL))
      putExtra(Intent.EXTRA_SUBJECT, subject)
      if (body.isNotBlank()) {
        putExtra(Intent.EXTRA_TEXT, body)
      }
    }
  runCatching {
    context.startActivity(Intent.createChooser(intent, "জিমেইল / ইমেইল পাঠান"))
  }.onFailure {
    val msg = "জিমেইল অ্যাপ পাওয়া যায়নি (${SchoolOfficialInfo.OFFICIAL_EMAIL})।"
    onFeedback(msg)
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
  }
}

fun dialSchoolHelpline(
  context: Context,
  onFeedback: (String) -> Unit = {},
) {
  val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${SchoolOfficialInfo.HELPLINE_PHONE}"))
  runCatching {
    context.startActivity(intent)
  }.onFailure {
    val msg = "হেল্পলাইন কল চালু করা যায়নি (${SchoolOfficialInfo.HELPLINE_PHONE_DISPLAY})।"
    onFeedback(msg)
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
  }
}

@Composable
fun SchoolOfficialLogoImage(
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White,
    shadowElevation = 2.dp,
  ) {
    Image(
      painter = painterResource(id = R.drawable.school_official_logo),
      contentDescription = stringResource(R.string.cd_school_crest),
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize().padding(3.dp),
    )
  }
}

@Composable
fun SchoolSocialContactsRow(
  onFeedback: (String) -> Unit,
  onOpenWebsite: (() -> Unit)? = null,
  onOpenBoardWebsite: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilledTonalButton(
        onClick = { openSchoolFacebook(context, onFeedback) },
        colors =
          ButtonDefaults.filledTonalButtonColors(
            containerColor = Color(0xFFE7F0FD),
            contentColor = Color(0xFF1877F2),
          ),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("social_facebook_btn"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Share,
          contentDescription = stringResource(R.string.cd_facebook),
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("ফেসবুক", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      FilledTonalButton(
        onClick = { openSchoolGmail(context, onFeedback = onFeedback) },
        colors =
          ButtonDefaults.filledTonalButtonColors(
            containerColor = Color(0xFFFDECEA),
            contentColor = Color(0xFFD93025),
          ),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("social_gmail_btn"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Email,
          contentDescription = stringResource(R.string.cd_gmail),
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("জিমেইল", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }

    if (onOpenWebsite != null || onOpenBoardWebsite != null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (onOpenWebsite != null) {
          OutlinedButton(
            onClick = onOpenWebsite,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("social_website_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = stringResource(R.string.cd_website),
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = "uttargramblhighschool.edu.bd",
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (onOpenBoardWebsite != null) {
          OutlinedButton(
            onClick = onOpenBoardWebsite,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("social_board_website_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = "রাজশাহী শিক্ষা বোর্ড ওয়েবসাইট",
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = "রাজশাহী শিক্ষা বোর্ড",
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

