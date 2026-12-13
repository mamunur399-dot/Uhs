package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ClassRoutineSlot
import com.example.data.DAYS_OF_WEEK
import com.example.data.DailyLessonTopic
import com.example.data.EXAM_TYPES
import com.example.data.ExamRoutineEntry
import com.example.data.ExamSyllabusEntry
import com.example.data.SCHOOL_CLASSES
import com.example.data.SCHOOL_SUBJECTS
import com.example.data.SSC_COACHING_BATCHES
import com.example.data.SchoolFormatters
import com.example.data.SscCoachingSlot
import com.example.ui.components.DateSelectorField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassRoutineFormSheet(
  initial: ClassRoutineSlot?,
  defaultClass: String,
  defaultDay: String,
  staffMembers: List<com.example.data.StaffMember> = emptyList(),
  isBusy: Boolean,
  onSubmit: (
    schoolClass: String,
    dayOfWeek: String,
    periodNumber: Long,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val keyPrefix = initial?.id ?: "new_cr"
  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initial?.schoolClass ?: defaultClass) }
  var dayOfWeek by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.dayOfWeek ?: if (defaultDay == "all") DAYS_OF_WEEK.first() else defaultDay)
  }
  var periodText by rememberSaveable(keyPrefix) { mutableStateOf((initial?.periodNumber ?: 1L).toString()) }
  var timeRange by rememberSaveable(keyPrefix) { mutableStateOf(initial?.timeRange ?: "১০:০০ - ১০:৪৫") }
  var subject by rememberSaveable(keyPrefix) { mutableStateOf(initial?.subject ?: SCHOOL_SUBJECTS.first().nameBn) }
  var teacherName by rememberSaveable(keyPrefix) { mutableStateOf(initial?.teacherName ?: "") }
  var teacherEmail by rememberSaveable(keyPrefix) { mutableStateOf(initial?.teacherEmail ?: "") }
  var room by rememberSaveable(keyPrefix) { mutableStateOf(initial?.room ?: "") }

  var classExpanded by remember { mutableStateOf(false) }
  var dayExpanded by remember { mutableStateOf(false) }
  var subjectExpanded by remember { mutableStateOf(false) }
  var staffPickerExpanded by remember { mutableStateOf(false) }

  val assignableTeachers =
    remember(staffMembers) {
      val list = mutableListOf<Pair<String, String>>()
      if (staffMembers.none { it.email.equals(com.example.data.PRIMARY_HEAD_TEACHER_EMAIL, ignoreCase = true) }) {
        list.add(com.example.data.PRIMARY_HEAD_TEACHER_EMAIL to "প্রধান শিক্ষক")
      }
      staffMembers.forEach { member ->
        val cleanEmail = member.email.trim().lowercase()
        if (cleanEmail.isNotBlank()) {
          list.add(cleanEmail to member.name.ifBlank { cleanEmail })
        }
      }
      list.distinctBy { it.first }
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "নতুন ক্লাস রুটিন যোগ করুন" else "ক্লাস রুটিন সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SimpleDropdownField(
        label = "শ্রেণি*",
        value = SchoolFormatters.formatClassLabel(schoolClass),
        options = SCHOOL_CLASSES.map { it to SchoolFormatters.formatClassLabel(it) },
        expanded = classExpanded,
        onExpandedChange = { classExpanded = it },
        onSelect = { schoolClass = it },
        modifier = Modifier.weight(1f),
      )
      SimpleDropdownField(
        label = "বার*",
        value = dayOfWeek,
        options = DAYS_OF_WEEK.map { it to it },
        expanded = dayExpanded,
        onExpandedChange = { dayExpanded = it },
        onSelect = { dayOfWeek = it },
        modifier = Modifier.weight(1.2f),
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = periodText,
        onValueChange = { raw -> periodText = raw.filter { it.isDigit() }.take(2) },
        label = { Text("পিরিয়ড (১–১২)*") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = timeRange,
        onValueChange = { timeRange = it },
        label = { Text("সময়*") },
        placeholder = { Text("১০:০০ - ১০:৪৫") },
        singleLine = true,
        modifier = Modifier.weight(1.3f),
      )
    }

    SimpleDropdownField(
      label = "বিষয় নির্বাচন / পরিবর্তন*",
      value = subject,
      options = SCHOOL_SUBJECTS.map { it.nameBn to it.nameBn },
      expanded = subjectExpanded,
      onExpandedChange = { subjectExpanded = it },
      onSelect = { subject = it },
      modifier = Modifier.fillMaxWidth(),
    )

    if (assignableTeachers.isNotEmpty()) {
      SimpleDropdownField(
        label = "নিবন্ধিত শিক্ষক নির্বাচন করুন (স্বয়ংক্রিয় Gmail)",
        value =
          assignableTeachers
            .firstOrNull { it.first.equals(teacherEmail.trim(), ignoreCase = true) }
            ?.let { (em, nm) -> "$nm ($em)" }
            ?: "তালিকা থেকে শিক্ষক বাছাই করুন",
        options = assignableTeachers.map { (em, nm) -> em to "$nm ($em)" },
        expanded = staffPickerExpanded,
        onExpandedChange = { staffPickerExpanded = it },
        onSelect = { pickedEmail ->
          val pickedName = assignableTeachers.firstOrNull { it.first == pickedEmail }?.second ?: ""
          teacherEmail = pickedEmail
          if (pickedName.isNotBlank()) {
            teacherName = pickedName
          }
        },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    OutlinedTextField(
      value = teacherName,
      onValueChange = { teacherName = it },
      label = { Text("শিক্ষকের নাম") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = teacherEmail,
      onValueChange = { teacherEmail = it },
      label = { Text("শিক্ষকের Gmail (পিরিয়ড নোটিফিকেশনের জন্য)") },
      placeholder = { Text("teacher@gmail.com") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = room,
      onValueChange = { room = it },
      label = { Text("কক্ষ নম্বর") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          val p = (periodText.toLongOrNull() ?: 1L).coerceIn(1L, 12L)
          onSubmit(
            schoolClass,
            dayOfWeek,
            p,
            timeRange,
            subject,
            teacherName,
            teacherEmail.trim().lowercase(),
            room,
          )
        },
        enabled = !isBusy && subject.isNotBlank() && timeRange.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamRoutineFormSheet(
  initial: ExamRoutineEntry?,
  defaultClass: String,
  defaultExam: String,
  isBusy: Boolean,
  onSubmit: (
    schoolClass: String,
    examType: String,
    examDate: String,
    timeRange: String,
    subject: String,
    room: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val keyPrefix = initial?.id ?: "new_er"
  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initial?.schoolClass ?: defaultClass) }
  var examType by rememberSaveable(keyPrefix) { mutableStateOf(initial?.examType ?: defaultExam) }
  var examDate by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.examDate ?: SchoolFormatters.todayIsoDate())
  }
  var timeRange by rememberSaveable(keyPrefix) { mutableStateOf(initial?.timeRange ?: "১০:০০ - ১:০০") }
  var subject by rememberSaveable(keyPrefix) { mutableStateOf(initial?.subject ?: SCHOOL_SUBJECTS.first().nameBn) }
  var room by rememberSaveable(keyPrefix) { mutableStateOf(initial?.room ?: "") }

  var classExpanded by remember { mutableStateOf(false) }
  var examExpanded by remember { mutableStateOf(false) }
  var subjectExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "নতুন পরীক্ষার রুটিন যোগ করুন" else "পরীক্ষার রুটিন সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SimpleDropdownField(
        label = "শ্রেণি*",
        value = SchoolFormatters.formatClassLabel(schoolClass),
        options = SCHOOL_CLASSES.map { it to SchoolFormatters.formatClassLabel(it) },
        expanded = classExpanded,
        onExpandedChange = { classExpanded = it },
        onSelect = { schoolClass = it },
        modifier = Modifier.weight(1f),
      )
      SimpleDropdownField(
        label = "পরীক্ষা*",
        value = examType,
        options = EXAM_TYPES.map { it to it },
        expanded = examExpanded,
        onExpandedChange = { examExpanded = it },
        onSelect = { examType = it },
        modifier = Modifier.weight(1.3f),
      )
    }

    DateSelectorField(
      label = "পরীক্ষার তারিখ*",
      dateIso = examDate,
      onDateSelected = { examDate = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "exam_routine_date_picker",
    )

    OutlinedTextField(
      value = timeRange,
      onValueChange = { timeRange = it },
      label = { Text("পরীক্ষার সময়*") },
      placeholder = { Text("১০:০০ - ১:০০") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    SimpleDropdownField(
      label = "বিষয়*",
      value = subject,
      options = SCHOOL_SUBJECTS.map { it.nameBn to it.nameBn },
      expanded = subjectExpanded,
      onExpandedChange = { subjectExpanded = it },
      onSelect = { subject = it },
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = room,
      onValueChange = { room = it },
      label = { Text("হল / কক্ষ নম্বর") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = { onSubmit(schoolClass, examType, examDate, timeRange, subject, room) },
        enabled = !isBusy && subject.isNotBlank() && timeRange.isNotBlank() && examDate.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamSyllabusFormSheet(
  initial: ExamSyllabusEntry?,
  defaultClass: String,
  defaultExam: String,
  isBusy: Boolean,
  onSubmit: (
    schoolClass: String,
    examType: String,
    subject: String,
    topics: String,
    marksDistribution: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val keyPrefix = initial?.id ?: "new_syl"
  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initial?.schoolClass ?: defaultClass) }
  var examType by rememberSaveable(keyPrefix) { mutableStateOf(initial?.examType ?: defaultExam) }
  var subject by rememberSaveable(keyPrefix) { mutableStateOf(initial?.subject ?: SCHOOL_SUBJECTS.first().nameBn) }
  var topics by rememberSaveable(keyPrefix) { mutableStateOf(initial?.topics ?: "") }
  var marksDistribution by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.marksDistribution ?: "সৃজনশীল (প্রশ্ন) ৭০ + এমসিকিউ ৩০ = ১০০")
  }

  var classExpanded by remember { mutableStateOf(false) }
  var examExpanded by remember { mutableStateOf(false) }
  var subjectExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "নতুন সিলেবাস যোগ করুন" else "সিলেবাস সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SimpleDropdownField(
        label = "শ্রেণি*",
        value = SchoolFormatters.formatClassLabel(schoolClass),
        options = SCHOOL_CLASSES.map { it to SchoolFormatters.formatClassLabel(it) },
        expanded = classExpanded,
        onExpandedChange = { classExpanded = it },
        onSelect = { schoolClass = it },
        modifier = Modifier.weight(1f),
      )
      SimpleDropdownField(
        label = "পরীক্ষা*",
        value = examType,
        options = EXAM_TYPES.map { it to it },
        expanded = examExpanded,
        onExpandedChange = { examExpanded = it },
        onSelect = { examType = it },
        modifier = Modifier.weight(1.3f),
      )
    }

    SimpleDropdownField(
      label = "বিষয়*",
      value = subject,
      options = SCHOOL_SUBJECTS.map { it.nameBn to it.nameBn },
      expanded = subjectExpanded,
      onExpandedChange = { subjectExpanded = it },
      onSelect = { subject = it },
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = marksDistribution,
      onValueChange = { marksDistribution = it },
      label = { Text("মানবণ্টন (প্রশ্ন + এমসিকিউ)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = topics,
      onValueChange = { topics = it },
      label = { Text("অধ্যায় ও পাঠ্যসূচি*") },
      placeholder = { Text("যেমন: অধ্যায় ১, ২, ৩ (সকল অনুশীলনী ও সৃজনশীল)") },
      minLines = 3,
      maxLines = 6,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = { onSubmit(schoolClass, examType, subject, topics, marksDistribution) },
        enabled = !isBusy && subject.isNotBlank() && topics.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDropdownField(
  label: String,
  value: String,
  options: List<Pair<String, String>>,
  expanded: Boolean,
  onExpandedChange: (Boolean) -> Unit,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = onExpandedChange,
    modifier = modifier,
  ) {
    OutlinedTextField(
      value = value,
      onValueChange = {},
      readOnly = true,
      label = { Text(label, maxLines = 1) },
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { onExpandedChange(false) },
    ) {
      options.forEach { (key, display) ->
        DropdownMenuItem(
          text = { Text(display) },
          onClick = {
            onSelect(key)
            onExpandedChange(false)
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLessonTopicFormSheet(
  initial: DailyLessonTopic?,
  defaultClass: String,
  defaultPeriod: Long = 1L,
  isBusy: Boolean,
  onSubmit: (
    schoolClass: String,
    lessonDate: String,
    periodNumber: Long,
    subject: String,
    lessonTitle: String,
    details: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val keyPrefix = initial?.id ?: "new_lesson"
  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initial?.schoolClass ?: defaultClass) }
  var lessonDate by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.lessonDate?.ifBlank { SchoolFormatters.todayIsoDate() } ?: SchoolFormatters.todayIsoDate())
  }
  var periodText by rememberSaveable(keyPrefix) {
    mutableStateOf((initial?.periodNumber ?: defaultPeriod).toString())
  }
  var subject by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.subject ?: SCHOOL_SUBJECTS.first().nameBn)
  }
  var lessonTitle by rememberSaveable(keyPrefix) { mutableStateOf(initial?.lessonTitle ?: "") }
  var details by rememberSaveable(keyPrefix) { mutableStateOf(initial?.details ?: "") }

  var classExpanded by remember { mutableStateOf(false) }
  var subjectExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "আজকের ক্লাসের পড়ানোর শিরোনাম যুক্ত করুন" else "পাঠের শিরোনাম সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SimpleDropdownField(
        label = "শ্রেণি*",
        value = SchoolFormatters.formatClassLabel(schoolClass),
        options = SCHOOL_CLASSES.map { it to SchoolFormatters.formatClassLabel(it) },
        expanded = classExpanded,
        onExpandedChange = { classExpanded = it },
        onSelect = { schoolClass = it },
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = periodText,
        onValueChange = { raw -> periodText = raw.filter { it.isDigit() }.take(2) },
        label = { Text("পিরিয়ড (১–১২)*") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(1f),
      )
    }

    DateSelectorField(
      label = "পাঠদানের তারিখ*",
      dateIso = lessonDate,
      onDateSelected = { lessonDate = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "lesson_topic_date_picker",
    )

    SimpleDropdownField(
      label = "বিষয়*",
      value = subject,
      options = SCHOOL_SUBJECTS.map { it.nameBn to it.nameBn },
      expanded = subjectExpanded,
      onExpandedChange = { subjectExpanded = it },
      onSelect = { subject = it },
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = lessonTitle,
      onValueChange = { lessonTitle = it },
      label = { Text("আজকের পড়ানোর শিরোনাম / অধ্যায়*") },
      placeholder = { Text("যেমন: অধ্যায় ৩ - বীজগাণিতিক রাশি ও উৎপাদকে বিশ্লেষণ") },
      singleLine = false,
      minLines = 2,
      maxLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = details,
      onValueChange = { details = it },
      label = { Text("বিস্তারিত আলোচনা ও বাড়ির কাজ (ঐচ্ছিক)") },
      placeholder = { Text("অনুশীলনী ৩.১ এর ১-৫ নম্বর অংক অনুশীলন") },
      minLines = 2,
      maxLines = 5,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          onSubmit(
            schoolClass,
            lessonDate,
            (periodText.toLongOrNull() ?: 1L).coerceIn(1L, 12L),
            subject,
            lessonTitle,
            details,
          )
        },
        enabled = !isBusy && subject.isNotBlank() && lessonTitle.isNotBlank() && lessonDate.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SscCoachingFormSheet(
  initial: SscCoachingSlot?,
  defaultBatch: String,
  defaultDay: String,
  staffMembers: List<com.example.data.StaffMember> = emptyList(),
  isBusy: Boolean,
  onSubmit: (
    dayOfWeek: String,
    batchName: String,
    timeRange: String,
    subject: String,
    teacherName: String,
    teacherEmail: String,
    room: String,
    topicNote: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val keyPrefix = initial?.id ?: "new_ssc_coach"
  var dayOfWeek by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.dayOfWeek ?: if (defaultDay == "all") DAYS_OF_WEEK.first() else defaultDay)
  }
  var batchName by rememberSaveable(keyPrefix) {
    mutableStateOf(
      initial?.batchName ?: if (defaultBatch == "all") SSC_COACHING_BATCHES.first() else defaultBatch
    )
  }
  var timeRange by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.timeRange ?: "১০.০০ – ১০.৪৫")
  }
  var subject by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.subject ?: SCHOOL_SUBJECTS.first().nameBn)
  }
  var teacherName by rememberSaveable(keyPrefix) { mutableStateOf(initial?.teacherName ?: "") }
  var teacherEmail by rememberSaveable(keyPrefix) { mutableStateOf(initial?.teacherEmail ?: "") }
  var room by rememberSaveable(keyPrefix) { mutableStateOf(initial?.room ?: "") }
  var topicNote by rememberSaveable(keyPrefix) { mutableStateOf(initial?.topicNote ?: "") }

  var dayExpanded by remember { mutableStateOf(false) }
  var batchExpanded by remember { mutableStateOf(false) }
  var subjectExpanded by remember { mutableStateOf(false) }
  var staffPickerExpanded by remember { mutableStateOf(false) }

  val assignableTeachers =
    remember(staffMembers) {
      val list = mutableListOf<Pair<String, String>>()
      if (staffMembers.none { it.email.equals(com.example.data.PRIMARY_HEAD_TEACHER_EMAIL, ignoreCase = true) }) {
        list.add(com.example.data.PRIMARY_HEAD_TEACHER_EMAIL to "প্রধান শিক্ষক")
      }
      staffMembers.forEach { member ->
        val cleanEmail = member.email.trim().lowercase()
        if (cleanEmail.isNotBlank()) {
          list.add(cleanEmail to member.name.ifBlank { cleanEmail })
        }
      }
      list.distinctBy { it.first }
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "এসএসসি কোচিং ক্লাস যোগ করুন" else "এসএসসি কোচিং ক্লাস সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SimpleDropdownField(
        label = "বার*",
        value = dayOfWeek,
        options = DAYS_OF_WEEK.map { it to it },
        expanded = dayExpanded,
        onExpandedChange = { dayExpanded = it },
        onSelect = { dayOfWeek = it },
        modifier = Modifier.weight(1f),
      )
      SimpleDropdownField(
        label = "ব্যাচ / বিভাগ*",
        value = batchName,
        options = SSC_COACHING_BATCHES.map { it to it },
        expanded = batchExpanded,
        onExpandedChange = { batchExpanded = it },
        onSelect = { batchName = it },
        modifier = Modifier.weight(1f),
      )
    }

    OutlinedTextField(
      value = timeRange,
      onValueChange = { timeRange = it },
      label = { Text("সময়সূচি*") },
      placeholder = { Text("০৮:৩০ - ০৯:১৫") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    SimpleDropdownField(
      label = "বিষয় নির্বাচন*",
      value = subject,
      options =
        (SCHOOL_SUBJECTS.map { it.nameBn } + listOf("ইংরেজি ১ম ও ২য় পত্র", "বাংলা ১ম ও ২য় পত্র", "সৃজনশীল ও MCQ অনুশীলন", "উচ্চতর গণিত"))
          .distinct()
          .map { it to it },
      expanded = subjectExpanded,
      onExpandedChange = { subjectExpanded = it },
      onSelect = { subject = it },
      modifier = Modifier.fillMaxWidth(),
    )

    if (assignableTeachers.isNotEmpty()) {
      SimpleDropdownField(
        label = "নিবন্ধিত শিক্ষক নির্বাচন করুন (ঐচ্ছিক)",
        value =
          assignableTeachers
            .firstOrNull { it.first.equals(teacherEmail.trim(), ignoreCase = true) }
            ?.let { (em, nm) -> "$nm ($em)" }
            ?: "তালিকা থেকে শিক্ষক বাছাই করুন",
        options = assignableTeachers.map { (em, nm) -> em to "$nm ($em)" },
        expanded = staffPickerExpanded,
        onExpandedChange = { staffPickerExpanded = it },
        onSelect = { pickedEmail ->
          val pickedName = assignableTeachers.firstOrNull { it.first == pickedEmail }?.second ?: ""
          teacherEmail = pickedEmail
          if (pickedName.isNotBlank()) {
            teacherName = pickedName
          }
        },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    OutlinedTextField(
      value = teacherName,
      onValueChange = { teacherName = it },
      label = { Text("শিক্ষকের নাম") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = teacherEmail,
      onValueChange = { teacherEmail = it },
      label = { Text("শিক্ষকের Gmail (ঐচ্ছিক)") },
      placeholder = { Text("teacher@gmail.com") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = room,
      onValueChange = { room = it },
      label = { Text("কক্ষ নম্বর") },
      placeholder = { Text("যেমন: কক্ষ ১০১ / বিজ্ঞানাগার") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = topicNote,
      onValueChange = { topicNote = it },
      label = { Text("আলোচ্য টপিক / বিশেষ নির্দেশনা (ঐচ্ছিক)") },
      placeholder = { Text("যেমন: অধ্যায় ভিত্তিক সৃজনশীল ও মডেল টেস্ট") },
      minLines = 2,
      maxLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          onSubmit(
            dayOfWeek,
            batchName,
            timeRange,
            subject,
            teacherName,
            teacherEmail.trim().lowercase(),
            room,
            topicNote,
          )
        },
        enabled = !isBusy && subject.isNotBlank() && timeRange.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}
