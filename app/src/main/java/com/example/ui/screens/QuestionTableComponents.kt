package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.PaperOrientation
import com.example.model.QuestionBuilderDefaults
import com.example.model.QuestionTableData

@Composable
fun PaperLayoutControls(
  orientation: PaperOrientation,
  paperColumns: Int,
  onOrientationChange: (PaperOrientation) -> Unit,
  onColumnsChange: (Int) -> Unit,
  tagPrefix: String = "qb",
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "পৃষ্ঠার মাপ ও কলাম বিন্যাস (Orientation ও Column):",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = orientation == PaperOrientation.PORTRAIT,
          onClick = { onOrientationChange(PaperOrientation.PORTRAIT) },
          leadingIcon = {
            Icon(Icons.Rounded.CropPortrait, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("পোর্ট্রেট (CQ ≤২ পৃষ্ঠা)") },
          modifier = Modifier.testTag("${tagPrefix}_orient_portrait"),
        )
        FilterChip(
          selected = orientation == PaperOrientation.LANDSCAPE,
          onClick = { onOrientationChange(PaperOrientation.LANDSCAPE) },
          leadingIcon = {
            Icon(Icons.Rounded.CropLandscape, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("ল্যান্ডস্কেপ (CQ ≤৪ পৃষ্ঠা)") },
          modifier = Modifier.testTag("${tagPrefix}_orient_landscape"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = paperColumns == 1,
          onClick = { onColumnsChange(1) },
          leadingIcon = {
            Icon(Icons.Rounded.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("১ কলাম") },
          modifier = Modifier.testTag("${tagPrefix}_cols_1"),
        )
        FilterChip(
          selected = paperColumns == 2,
          onClick = { onColumnsChange(2) },
          leadingIcon = {
            Icon(Icons.Rounded.ViewColumn, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("২ কলাম (MCQ ১ পৃষ্ঠা)") },
          modifier = Modifier.testTag("${tagPrefix}_cols_2"),
        )
        FilterChip(
          selected = paperColumns == 3,
          onClick = { onColumnsChange(3) },
          leadingIcon = {
            Icon(Icons.Rounded.ViewColumn, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text("৩ কলাম (২৫/৩০ MCQ)") },
          modifier = Modifier.testTag("${tagPrefix}_cols_3"),
        )
      }
      Text(
        text = "টিপস: ২৫/৩০টি MCQ দিলে ১ম পৃষ্ঠায় ২ বা ৩ কলামে সাজানো হবে এবং উত্তরপত্র দিলে তা ২য় পৃষ্ঠায় প্রিন্ট হবে।",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun QuestionTableEditorSection(
  enabled: Boolean,
  onToggleEnabled: (Boolean) -> Unit,
  headers: List<String>,
  rows: List<List<String>>,
  onHeadersChange: (List<String>) -> Unit,
  onRowsChange: (List<List<String>>) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color =
      if (enabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    border =
      BorderStroke(
        1.dp,
        if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.TableChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Column {
            Text(
              text = "প্রশ্নে ছক / টেবিল যুক্ত করুন",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "কলাম ও সারি যোগ করে তথ্য সারণি লিখুন",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Switch(
          checked = enabled,
          onCheckedChange = onToggleEnabled,
          modifier = Modifier.testTag("qb_toggle_table"),
        )
      }

      if (enabled) {
        val colCount = headers.size.coerceAtLeast(1)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = {
              if (headers.size < 6) {
                val nextIdx = headers.size + 1
                onHeadersChange(headers + "কলাম ${QuestionBuilderDefaults.toBanglaDigits(nextIdx)}")
                onRowsChange(rows.map { it + "" })
              }
            },
            enabled = headers.size < 6,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("qb_table_add_col"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("কলাম")
          }
          OutlinedButton(
            onClick = {
              if (headers.size > 2) {
                onHeadersChange(headers.dropLast(1))
                onRowsChange(rows.map { r -> if (r.size > 1) r.dropLast(1) else r })
              }
            },
            enabled = headers.size > 2,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("qb_table_remove_col"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("কলাম")
          }
          OutlinedButton(
            onClick = {
              if (rows.size < 12) {
                val nextRowNo = QuestionBuilderDefaults.toBanglaDigits(rows.size + 1)
                val blankRow = List(colCount) { idx -> if (idx == 0) nextRowNo else "" }
                onRowsChange(rows + listOf(blankRow))
              }
            },
            enabled = rows.size < 12,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("qb_table_add_row"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("সারি")
          }
          OutlinedButton(
            onClick = {
              if (rows.size > 1) {
                onRowsChange(rows.dropLast(1))
              }
            },
            enabled = rows.size > 1,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("qb_table_remove_row"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("সারি")
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          // Header inputs
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            headers.forEachIndexed { cIdx, hVal ->
              OutlinedTextField(
                value = hVal,
                onValueChange = { next ->
                  val updated = headers.toMutableList()
                  updated[cIdx] = next
                  onHeadersChange(updated)
                },
                label = { Text("শিরোনাম ${QuestionBuilderDefaults.toBanglaDigits(cIdx + 1)}") },
                singleLine = true,
                modifier = Modifier.width(126.dp),
              )
            }
          }

          // Data cell inputs
          rows.forEachIndexed { rIdx, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              for (cIdx in 0 until colCount) {
                val cellVal = row.getOrNull(cIdx).orEmpty()
                OutlinedTextField(
                  value = cellVal,
                  onValueChange = { next ->
                    val updatedRows = rows.mapIndexed { idx, oldRow ->
                      if (idx == rIdx) {
                        val padded = oldRow.toMutableList()
                        while (padded.size < colCount) padded.add("")
                        padded[cIdx] = next
                        padded
                      } else {
                        oldRow
                      }
                    }
                    onRowsChange(updatedRows)
                  },
                  placeholder = { Text("সারি ${QuestionBuilderDefaults.toBanglaDigits(rIdx + 1)}") },
                  maxLines = 2,
                  modifier = Modifier.width(126.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun QuestionPreviewTable(
  table: QuestionTableData,
  compact: Boolean = false,
) {
  val colCount = table.headers.size.coerceAtLeast(1)
  val borderColor = MaterialTheme.colorScheme.outline
  val headerBg = MaterialTheme.colorScheme.surfaceVariant
  val zebraBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
  val cellStyle =
    if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .padding(vertical = 4.dp)
        .border(1.dp, borderColor, RoundedCornerShape(4.dp)),
  ) {
    // Header Row
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(IntrinsicSize.Min)
          .background(headerBg)
          .border(0.5.dp, borderColor),
    ) {
      table.headers.forEachIndexed { idx, h ->
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .then(if (idx > 0) Modifier.border(0.5.dp, borderColor) else Modifier)
              .padding(horizontal = 6.dp, vertical = 5.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = h.ifBlank { "-" },
            style = cellStyle,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    // Data Rows
    table.rows.forEachIndexed { rIdx, row ->
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(IntrinsicSize.Min)
            .then(if (rIdx % 2 == 1) Modifier.background(zebraBg) else Modifier)
            .border(0.5.dp, borderColor),
      ) {
        for (cIdx in 0 until colCount) {
          val valText = row.getOrNull(cIdx).orEmpty()
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxHeight()
                .then(if (cIdx > 0) Modifier.border(0.5.dp, borderColor) else Modifier)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            Text(
              text = valText.ifBlank { " " },
              style = cellStyle,
            )
          }
        }
      }
    }
  }
}
