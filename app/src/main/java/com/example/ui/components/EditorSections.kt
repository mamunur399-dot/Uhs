package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PadState
import com.example.model.PadTemplateKey
import com.example.model.PadTemplates
import com.example.model.formatBnDate
import com.example.model.toBengaliDigits
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TealAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickServicesCard(
    onApplyQuickTemplate: (PadTemplateKey) -> Unit,
    onOpenPortalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.25f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFF0F7FF), Color.White)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.quick_services_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.quick_services_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onApplyQuickTemplate(PadTemplateKey.REGISTRATION) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("quick_btn_registration"),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_btn_registration),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { onApplyQuickTemplate(PadTemplateKey.FORM_FILLUP) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("quick_btn_form_fillup"),
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_btn_form_fillup),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { onApplyQuickTemplate(PadTemplateKey.UPOBRITTI) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("quick_btn_upobritti"),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_btn_upobritti),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PadTemplates.quickServiceLinks.forEachIndexed { idx, portal ->
                    OutlinedButton(
                        onClick = { onOpenPortalUrl(portal.url) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("portal_link_$idx"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = portal.title.removeSuffix(" ↗"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(portal.accentHex),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.cd_external_link),
                            tint = Color(portal.accentHex),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplatePickerCard(
    state: PadState,
    onSelectTemplate: (PadTemplateKey) -> Unit,
    onResetBlank: () -> Unit,
    onPadTypeChange: (String) -> Unit,
    onShowPadTypeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.template_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.template_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onResetBlank,
                    modifier = Modifier.testTag("reset_blank_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_new_blank),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PadTemplates.chipTemplates.forEach { tpl ->
                    val selected = state.activeTemplate == tpl.key
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTemplate(tpl.key) },
                        label = { Text(tpl.key.chipLabel, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("template_chip_${tpl.key.key}")
                    )
                }
            }

            OutlinedTextField(
                value = state.padType,
                onValueChange = onPadTypeChange,
                label = { Text(stringResource(R.string.label_pad_type_input)) },
                placeholder = { Text(stringResource(R.string.hint_pad_type_input)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pad_type_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onShowPadTypeChange(!state.showPadType) }
                    .minimumInteractiveComponentSize()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = state.showPadType,
                    onCheckedChange = onShowPadTypeChange,
                    modifier = Modifier.testTag("show_pad_type_checkbox")
                )
                Text(
                    text = stringResource(R.string.label_show_pad_type),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun SchoolHeaderEditorCard(
    state: PadState,
    onUpdate: ((PadState) -> PadState) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .minimumInteractiveComponentSize()
                    .testTag("header_accordion_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.header_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.label_edit),
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyPrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = stringResource(R.string.cd_expand_collapse),
                        tint = NavyPrimary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    OutlinedTextField(
                        value = state.bismillah,
                        onValueChange = { v -> onUpdate { it.copy(bismillah = v) } },
                        label = { Text(stringResource(R.string.label_bismillah)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.officeTitle,
                        onValueChange = { v -> onUpdate { it.copy(officeTitle = v) } },
                        label = { Text(stringResource(R.string.label_office_title)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.schoolName,
                        onValueChange = { v -> onUpdate { it.copy(schoolName = v) } },
                        label = { Text(stringResource(R.string.label_school_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.schoolAddr,
                        onValueChange = { v -> onUpdate { it.copy(schoolAddr = v) } },
                        label = { Text(stringResource(R.string.label_school_addr)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.schoolMeta,
                        onValueChange = { v -> onUpdate { it.copy(schoolMeta = v) } },
                        label = { Text(stringResource(R.string.label_school_meta)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdate { it.copy(showWatermark = !it.showWatermark) } }
                            .minimumInteractiveComponentSize()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.showWatermark,
                            onCheckedChange = { checked -> onUpdate { it.copy(showWatermark = checked) } },
                            modifier = Modifier.testTag("show_watermark_checkbox")
                        )
                        Text(
                            text = "প্যাডের মাঝখানে জলছাপ (বিদ্যালয় লোগো) দেখান",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentQuickFillCard(
    activeTemplate: PadTemplateKey,
    onApplyStudentInfo: (
        studentName: String,
        guardianName: String,
        schoolClass: String,
        rollNo: String,
        academicYear: String,
        subjectOrReason: String,
        extraDetails: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var studentName by rememberSaveable { mutableStateOf("") }
    var guardianName by rememberSaveable { mutableStateOf("") }
    var schoolClass by rememberSaveable { mutableStateOf("১০ম") }
    var rollNo by rememberSaveable { mutableStateOf("") }
    var academicYear by rememberSaveable { mutableStateOf("২০২৬") }
    var subjectOrReason by rememberSaveable { mutableStateOf("") }
    var extraDetails by rememberSaveable { mutableStateOf("") }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .minimumInteractiveComponentSize()
                    .testTag("student_quick_fill_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = TealAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "শিক্ষার্থীর তথ্য দিয়ে দ্রুত খসড়া তৈরি",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                        Text(
                            text = "প্রত্যয়ন, প্রশংসা, চারিত্রিক সনদ, ছাড়পত্র ও আবেদনপত্র অটো-ফিল",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(R.string.cd_expand_collapse),
                    tint = TealAccent
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("শিক্ষার্থী / আবেদনকারীর পূর্ণ নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pad_quick_student_name")
                    )
                    OutlinedTextField(
                        value = guardianName,
                        onValueChange = { guardianName = it },
                        label = { Text("পিতা / মাতার নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pad_quick_guardian_name")
                    )
                    Text(
                        text = "শ্রেণি নির্বাচন:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("৬ষ্ঠ", "৭ম", "৮ম", "৯ম", "১০ম").forEach { cls ->
                            FilterChip(
                                selected = schoolClass == cls,
                                onClick = { schoolClass = cls },
                                label = { Text(cls) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = rollNo,
                            onValueChange = { rollNo = it },
                            label = { Text("রোল / আইডি") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("pad_quick_roll")
                        )
                        OutlinedTextField(
                            value = academicYear,
                            onValueChange = { academicYear = it },
                            label = { Text("শিক্ষাবর্ষ / পরীক্ষা") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("pad_quick_year")
                        )
                    }
                    OutlinedTextField(
                        value = subjectOrReason,
                        onValueChange = { subjectOrReason = it },
                        label = { Text("বিষয় / প্রাপক (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pad_quick_subject")
                    )
                    OutlinedTextField(
                        value = extraDetails,
                        onValueChange = { extraDetails = it },
                        label = { Text("অতিরিক্ত তথ্য / কারণ / ফলাফল") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("pad_quick_details")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                studentName = ""
                                guardianName = ""
                                rollNo = ""
                                subjectOrReason = ""
                                extraDetails = ""
                            },
                            modifier = Modifier.weight(0.4f).minimumInteractiveComponentSize().testTag("reset_student_fill_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("মুছুন")
                        }
                        Button(
                            onClick = {
                                onApplyStudentInfo(
                                    studentName,
                                    guardianName,
                                    schoolClass,
                                    rollNo,
                                    academicYear,
                                    subjectOrReason,
                                    extraDetails
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            modifier = Modifier.weight(0.6f).minimumInteractiveComponentSize().testTag("apply_student_fill_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("${activeTemplate.chipLabel}-এ বসান", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentDetailsCard(
    state: PadState,
    onUpdate: ((PadState) -> PadState) -> Unit,
    onOpenDatePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.doc_details_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = state.refNo,
                onValueChange = { v -> onUpdate { it.copy(refNo = v) } },
                label = { Text(stringResource(R.string.label_ref_no)) },
                placeholder = { Text(stringResource(R.string.hint_ref_no)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ref_no_input")
            )

            // Date Picker Trigger Field
            OutlinedTextField(
                value = formatBnDate(state.docDate),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.label_doc_date)) },
                placeholder = { Text(stringResource(R.string.label_select_date)) },
                trailingIcon = {
                    Row {
                        if (state.docDate.isNotBlank()) {
                            IconButton(
                                onClick = { onUpdate { it.copy(docDate = "") } },
                                modifier = Modifier.testTag("clear_date_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.label_clear_date)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenDatePicker,
                            modifier = Modifier.testTag("pick_date_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = stringResource(R.string.cd_calendar_picker)
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDatePicker() }
            )

            OutlinedTextField(
                value = state.title,
                onValueChange = { v -> onUpdate { it.copy(title = v) } },
                label = { Text(stringResource(R.string.label_doc_title)) },
                placeholder = { Text(stringResource(R.string.hint_doc_title)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_title_input")
            )

            OutlinedTextField(
                value = state.subject,
                onValueChange = { v -> onUpdate { it.copy(subject = v) } },
                label = { Text(stringResource(R.string.label_doc_subject)) },
                placeholder = { Text(stringResource(R.string.hint_doc_subject)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_subject_input")
            )

            OutlinedTextField(
                value = state.recipient,
                onValueChange = { v -> onUpdate { it.copy(recipient = v) } },
                label = { Text(stringResource(R.string.label_recipient)) },
                placeholder = { Text(stringResource(R.string.hint_recipient)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_recipient_input")
            )

            OutlinedTextField(
                value = state.body,
                onValueChange = { v -> onUpdate { it.copy(body = v) } },
                label = { Text(stringResource(R.string.label_body)) },
                placeholder = { Text(stringResource(R.string.hint_body)) },
                minLines = 5,
                maxLines = 12,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_body_input")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TableBuilderCard(
    state: PadState,
    onToggleTable: (Boolean) -> Unit,
    onSetPreset: (List<String>, List<List<String>>) -> Unit,
    onAddColumn: () -> Unit,
    onRemoveColumn: () -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: () -> Unit,
    onUpdateHeader: (Int, String) -> Unit,
    onUpdateCell: (Int, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.table_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.includeTable) {
                            "${toBengaliDigits(state.table.columns.size.toString())}টি কলাম • ${toBengaliDigits(state.table.rows.size.toString())}টি রো"
                        } else {
                            stringResource(R.string.table_off)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.includeTable,
                    onCheckedChange = onToggleTable,
                    modifier = Modifier.testTag("table_include_switch")
                )
            }

            AnimatedVisibility(visible = state.includeTable) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSetPreset(
                                    listOf("ক্রমিক", "বিবরণ", "মন্তব্য"),
                                    listOf(listOf("০১", "", ""), listOf("০২", "", ""))
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(stringResource(R.string.table_preset_3), style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                onSetPreset(
                                    listOf("রোল", "শিক্ষার্থীর নাম", "পিতার নাম", "মন্তব্য"),
                                    listOf(listOf("০১", "", "", ""), listOf("০২", "", "", ""))
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(stringResource(R.string.table_preset_4), style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                onSetPreset(
                                    listOf("ক্রমিক", "খাতের বিবরণ", "পরিমাণ", "টাকা", "মন্তব্য"),
                                    listOf(listOf("০১", "", "", "", ""), listOf("মোট", "", "", "", ""))
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(stringResource(R.string.table_preset_5), style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onAddColumn,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("table_add_col_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("কলাম", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onRemoveColumn,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("table_rem_col_button")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("কলাম", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onAddRow,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("table_add_row_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("রো", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onRemoveRow,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("table_rem_row_button")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("রো", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Horizontally scrollable grid editor
                    val hScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .horizontalScroll(hScroll)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Header inputs
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.table.columns.forEachIndexed { ci, col ->
                                TableGridCellInput(
                                    value = col,
                                    onValueChange = { onUpdateHeader(ci, it) },
                                    isHeader = true
                                )
                            }
                        }

                        // Row inputs
                        state.table.rows.forEachIndexed { ri, row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.table.columns.indices.forEach { ci ->
                                    TableGridCellInput(
                                        value = row.getOrElse(ci) { "" },
                                        onValueChange = { onUpdateCell(ri, ci, it) },
                                        isHeader = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableGridCellInput(
    value: String,
    onValueChange: (String) -> Unit,
    isHeader: Boolean
) {
    Box(
        modifier = Modifier
            .width(116.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isHeader) Color(0xFFE0F2FE) else Color.White)
            .border(
                width = 1.dp,
                color = if (isHeader) NavyPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 12.5.sp,
                fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                color = if (isHeader) NavyPrimary else Color(0xFF0F172A),
                textAlign = TextAlign.Start
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
