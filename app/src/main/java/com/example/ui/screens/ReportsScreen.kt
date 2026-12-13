package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.AttendanceRecord
import com.example.data.AttendanceReportPeriod
import com.example.data.AttendanceStatus
import com.example.data.SCHOOL_CLASSES
import com.example.data.SchoolFormatters
import com.example.data.Student
import com.example.reports.PdfReportGenerator
import com.example.ui.UiState
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.theme.LocalSchoolColors
import java.io.File
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
  studentsState: UiState<List<Student>>,
  attendanceState: UiState<List<AttendanceRecord>>,
  buildCsv: (selectedClass: String, date: String, students: List<Student>, records: List<AttendanceRecord>) -> String,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current
  var selectedClass by rememberSaveable { mutableStateOf("all") }
  var selectedDate by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  var selectedPeriodName by rememberSaveable { mutableStateOf(AttendanceReportPeriod.DAILY.name) }
  val selectedPeriod = remember(selectedPeriodName) {
    runCatching { AttendanceReportPeriod.valueOf(selectedPeriodName) }.getOrDefault(AttendanceReportPeriod.DAILY)
  }

  val studentsList = (studentsState as? UiState.Success)?.data ?: emptyList()
  val recordsList = (attendanceState as? UiState.Success)?.data ?: emptyList()
  val periodReport =
    remember(selectedPeriod, selectedDate, selectedClass, studentsList, recordsList) {
      SchoolFormatters.computePeriodAttendanceReport(
        period = selectedPeriod,
        anchorDateIso = selectedDate,
        selectedClass = selectedClass,
        students = studentsList,
        records = recordsList,
      )
    }

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "উপস্থিতির হার ও হাজিরা রিপোর্ট",
          style = MaterialTheme.typography.titleLarge,
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          AttendanceReportPeriod.entries.forEachIndexed { idx, period ->
            SegmentedButton(
              selected = selectedPeriod == period,
              onClick = { selectedPeriodName = period.name },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = AttendanceReportPeriod.entries.size),
              modifier = Modifier.testTag("report_period_${period.name.lowercase()}"),
            ) {
              Text(period.labelBn, maxLines = 1, softWrap = false)
            }
          }
        }

        ClassFilterRow(
          selectedClass = selectedClass,
          onSelectClass = { selectedClass = it },
          includeAll = true,
        )

        DateSelectorField(
          label =
            when (selectedPeriod) {
              AttendanceReportPeriod.DAILY -> "রিপোর্টের তারিখ"
              AttendanceReportPeriod.WEEKLY -> "সপ্তাহের শেষ তারিখ (৭ দিন)"
              AttendanceReportPeriod.MONTHLY -> "মাসের তারিখ নির্বাচন করুন"
            },
          dateIso = selectedDate,
          onDateSelected = { selectedDate = it },
          modifier = Modifier.fillMaxWidth(),
          testTag = "report_date_selector",
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = {
              PdfReportGenerator.exportAttendanceRatePdf(
                context = context,
                report = periodReport,
                selectedClass = selectedClass,
                onFeedback = onFeedback,
              )
            },
            enabled = periodReport.studentSummaries.isNotEmpty(),
            modifier =
              Modifier.weight(1.2f)
                .minimumInteractiveComponentSize()
                .testTag("export_attendance_pdf_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PictureAsPdf,
              contentDescription = stringResource(R.string.cd_download_pdf),
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("${selectedPeriod.labelBn} PDF ডাউনলোড", maxLines = 1)
          }

          FilledTonalButton(
            onClick = {
              val csvContent = buildCsv(selectedClass, selectedDate, studentsList, recordsList)
              shareCsvReport(context, selectedDate, csvContent, onFeedback)
            },
            modifier = Modifier.weight(0.8f).minimumInteractiveComponentSize().testTag("export_csv_btn"),
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.filledTonalButtonColors(
                containerColor = schoolColors.presentContainer,
                contentColor = schoolColors.onPresentContainer,
              ),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("CSV", maxLines = 1)
          }
        }
      }
    }

    UiStateSection(
      state = studentsState,
      modifier = Modifier.weight(1f),
    ) { students ->
      val recordByClass =
        remember(recordsList, selectedDate) {
          recordsList.filter { it.date == selectedDate }.associateBy { it.schoolClass }
        }

      if (periodReport.studentSummaries.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Rounded.Assessment,
            title = "রিপোর্টের জন্য শিক্ষার্থী নেই",
            subtitle = "শিক্ষার্থী তালিকায় শিক্ষার্থী যোগ করলে এখানে উপস্থিতির হার দেখা যাবে।",
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
              modifier = Modifier.fillMaxWidth().testTag("report_summary_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${selectedPeriod.labelBn} উপস্থিতির সারসংক্ষেপ",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                      text = periodReport.periodLabelBn,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                  }
                  StatusBadge(
                    text = String.format(Locale.US, "%.1f%%", periodReport.overallRatePercent),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  )
                }

                Text(
                  text = "উপস্থিত/দেরি: ${periodReport.totalAttendedCount}  •  অনুপস্থিত: ${periodReport.totalAbsentCount}  •  মোট শিক্ষার্থী: ${periodReport.studentSummaries.size} জন",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                if (periodReport.classBreakdown.size > 1) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    periodReport.classBreakdown.forEach { (cls, rate) ->
                      StatusBadge(
                        text = "${SchoolFormatters.formatClassLabel(cls)}: ${String.format(Locale.US, "%.0f%%", rate)}",
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }
            }
          }

          items(periodReport.studentSummaries, key = { it.student.id }) { summary ->
            val st = summary.student
            val (badgeText, bg, fg) =
              if (selectedPeriod == AttendanceReportPeriod.DAILY) {
                val rawStatus = recordByClass[st.schoolClass]?.statuses?.get(st.id)
                when (AttendanceStatus.fromRaw(rawStatus)) {
                  AttendanceStatus.PRESENT ->
                    Triple(
                      AttendanceStatus.PRESENT.labelBn,
                      schoolColors.presentContainer,
                      schoolColors.onPresentContainer,
                    )
                  AttendanceStatus.ABSENT ->
                    Triple(
                      AttendanceStatus.ABSENT.labelBn,
                      schoolColors.absentContainer,
                      schoolColors.onAbsentContainer,
                    )
                  AttendanceStatus.LATE ->
                    Triple(
                      AttendanceStatus.LATE.labelBn,
                      schoolColors.lateContainer,
                      schoolColors.onLateContainer,
                    )
                  null ->
                    Triple(
                      "নেওয়া হয়নি",
                      MaterialTheme.colorScheme.surfaceVariant,
                      MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
              } else {
                val rate = summary.attendanceRatePercent
                val label =
                  if (summary.markedDays == 0) "তথ্য নেই"
                  else String.format(Locale.US, "%.0f%%", rate)
                when {
                  summary.markedDays == 0 ->
                    Triple(label, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                  rate >= 75.0 ->
                    Triple(label, schoolColors.presentContainer, schoolColors.onPresentContainer)
                  rate >= 50.0 ->
                    Triple(label, schoolColors.lateContainer, schoolColors.onLateContainer)
                  else ->
                    Triple(label, schoolColors.absentContainer, schoolColors.onAbsentContainer)
                }
              }

            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(st.name, style = MaterialTheme.typography.titleMedium)
                  Text(
                    text =
                      if (selectedPeriod == AttendanceReportPeriod.DAILY) {
                        "${SchoolFormatters.formatClassLabel(st.schoolClass)} • রোল ${st.roll}"
                      } else {
                        "${SchoolFormatters.formatClassLabel(st.schoolClass)} • রোল ${st.roll} • উপস্থিত: ${summary.presentDays}, দেরি: ${summary.lateDays}, অনুপস্থিত: ${summary.absentDays}"
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                StatusBadge(text = badgeText, containerColor = bg, contentColor = fg)
              }
            }
          }
        }
      }
    }
  }
}

private fun shareCsvReport(
  context: Context,
  date: String,
  csvContent: String,
  onFeedback: (String) -> Unit,
) {
  try {
    val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportsDir, "attendance_$date.csv")
    outFile.writeText(csvContent, Charsets.UTF_8)

    val uri =
      FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile,
      )
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Uttargram School Attendance $date")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, "CSV রিপোর্ট সংরক্ষণ / শেয়ার করুন"))
  } catch (e: Exception) {
    onFeedback("CSV তৈরি করা যায়নি: ${e.localizedMessage ?: "ত্রুটি"}")
  }
}
