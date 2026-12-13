package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.SchoolFormatters
import com.example.ui.components.DateSelectorField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSchoolColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgeCalculatorScreen() {
  val schoolColors = LocalSchoolColors.current
  val todayIso = remember { SchoolFormatters.todayIsoDate() }
  val currentYear = remember(todayIso) { todayIso.take(4).ifBlank { "2026" } }

  var birthDateIso by rememberSaveable { mutableStateOf("2014-01-15") }
  var targetDateIso by rememberSaveable { mutableStateOf(todayIso) }

  val calcResult =
    remember(birthDateIso, targetDateIso) {
      SchoolFormatters.calculateAge(birthDateIso = birthDateIso, targetDateIso = targetDateIso)
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
              Brush.linearGradient(
                listOf(schoolColors.navyBannerStart, schoolColors.navyBannerEnd)
              )
            )
            .padding(18.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Cake,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp),
              )
            }
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "এজ ক্যালকুলেটর (বয়স হিসাব)",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "ভর্তি, জন্ম নিবন্ধন ও এসএসসি রেজিস্ট্রেশনের জন্য নির্ভুল বছর-মাস-দিন হিসাব",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.88f),
            )
          }
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "জন্ম তারিখ ও লক্ষ্য তারিখ দিন",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )

          DateSelectorField(
            label = "ক্যালেন্ডার থেকে জন্ম তারিখ বাছাই করুন",
            dateIso = birthDateIso,
            onDateSelected = { birthDateIso = it },
            testTag = "age_dob_picker",
          )

          OutlinedTextField(
            value = birthDateIso,
            onValueChange = { raw ->
              val cleaned = SchoolFormatters.normalizeDigits(raw).filter { it.isDigit() || it == '-' }.take(10)
              birthDateIso = cleaned
            },
            label = { Text("অথবা জন্ম তারিখ লিখুন (YYYY-MM-DD)") },
            placeholder = { Text("যেমন: 2014-01-15") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier.fillMaxWidth().testTag("age_dob_input"),
          )

          DateSelectorField(
            label = "যে তারিখে বয়স হিসাব করবেন (লক্ষ্য তারিখ)",
            dateIso = targetDateIso,
            onDateSelected = { targetDateIso = it },
            testTag = "age_target_picker",
          )

          OutlinedTextField(
            value = targetDateIso,
            onValueChange = { raw ->
              val cleaned = SchoolFormatters.normalizeDigits(raw).filter { it.isDigit() || it == '-' }.take(10)
              targetDateIso = cleaned
            },
            label = { Text("লক্ষ্য তারিখ লিখুন (YYYY-MM-DD)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier.fillMaxWidth().testTag("age_target_input"),
          )

          Text(
            text = "দ্রুত লক্ষ্য তারিখ নির্বাচন:",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = targetDateIso == todayIso,
              onClick = { targetDateIso = todayIso },
              label = { Text("আজকের তারিখ ($todayIso)") },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("age_preset_today"),
            )
            FilterChip(
              selected = targetDateIso == "$currentYear-01-01",
              onClick = { targetDateIso = "$currentYear-01-01" },
              label = { Text("১ জানুয়ারি $currentYear") },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("age_preset_jan1"),
            )
            FilterChip(
              selected = targetDateIso == "$currentYear-12-31",
              onClick = { targetDateIso = "$currentYear-12-31" },
              label = { Text("৩১ ডিসেম্বর $currentYear") },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("age_preset_dec31"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { targetDateIso = todayIso },
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("age_calculate_today_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("আজকের বয়স", maxLines = 1)
            }
            OutlinedButton(
              onClick = {
                birthDateIso = "2014-01-15"
                targetDateIso = todayIso
              },
              modifier =
                Modifier.height(48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("age_reset_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("রিসেট", maxLines = 1)
            }
          }
        }
      }
    }

    item {
      calcResult.fold(
        onSuccess = { res ->
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().testTag("age_result_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "নির্ভুল বয়সের ফলাফল",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                StatusBadge(
                  text = "${res.birthDateIso} → ${res.targetDateIso}",
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }

              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 12.dp),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  AgeBigUnit(value = res.years.toString(), label = "বছর")
                  AgeBigUnit(value = res.months.toString(), label = "মাস")
                  AgeBigUnit(value = res.days.toString(), label = "দিন")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                AgeSummaryStatTile(
                  label = "সর্বমোট মাস",
                  value = "${res.totalMonths} মাস ${res.days} দিন",
                  modifier = Modifier.weight(1f),
                )
                AgeSummaryStatTile(
                  label = "সপ্তাহ ও দিন",
                  value = "${res.totalWeeks} সপ্তাহ ${res.remainingWeekDays} দিন",
                  modifier = Modifier.weight(1f),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                AgeSummaryStatTile(
                  label = "সর্বমোট দিন",
                  value = "${res.totalDays} দিন",
                  modifier = Modifier.weight(1f),
                )
                AgeSummaryStatTile(
                  label = "পরবর্তী জন্মদিন",
                  value =
                    if (res.daysUntilNextBirthday == 0) "আজই শুভ জন্মদিন!"
                    else "${res.daysUntilNextBirthday} দিন বাকি",
                  modifier = Modifier.weight(1f),
                )
              }

              HorizontalDivider()

              Surface(
                color = schoolColors.presentContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = schoolColors.onPresentContainer,
                  )
                  Spacer(Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "বিদ্যালয় ভর্তি ও শ্রেণি উপযোগিতা",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = schoolColors.onPresentContainer,
                    )
                    Text(
                      text = res.schoolClassGuidanceBn,
                      style = MaterialTheme.typography.bodySmall,
                      color = schoolColors.onPresentContainer,
                    )
                  }
                }
              }
            }
          }
        },
        onFailure = { err ->
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("age_error_card"),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.EventAvailable,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = err.message ?: "সঠিক জন্ম তারিখ ও লক্ষ্য তারিখ দিন (YYYY-MM-DD)।",
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        },
      )
    }
  }
}

@Composable
private fun AgeBigUnit(
  value: String,
  label: String,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.headlineLarge,
      fontWeight = FontWeight.ExtraBold,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onPrimaryContainer,
    )
  }
}

@Composable
private fun AgeSummaryStatTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    shape = RoundedCornerShape(12.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
    }
  }
}
