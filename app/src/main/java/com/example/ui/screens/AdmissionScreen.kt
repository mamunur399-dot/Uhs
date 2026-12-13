package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdmissionApplication
import com.example.data.ApplicationStatus
import com.example.data.GENDER_OPTIONS
import com.example.data.GUARDIAN_RELATIONS
import com.example.data.SchoolFormatters
import com.example.data.Student
import com.example.reports.PdfReportGenerator
import com.example.ui.UiState
import com.example.ui.components.CallGuardianIconButton
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.theme.LocalSchoolColors
import com.example.util.AdmissionDocKeys
import com.example.util.MediaDocumentHelper
import com.example.util.PendingAdmissionAttachment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdmissionScreen(
  applicationsState: UiState<List<AdmissionApplication>>,
  studentsState: UiState<List<Student>>,
  isBusy: Boolean,
  canReview: Boolean = true,
  isStaff: Boolean = true,
  onSubmitAdmission: (
    name: String,
    englishName: String,
    dob: String,
    gender: String,
    father: String,
    mother: String,
    guardian: String,
    phone: String,
    relation: String,
    previousSchool: String,
    birthRegNo: String,
    applicationDate: String,
    address: String,
    fatherNid: String,
    motherNid: String,
    studentPhotoBase64: String,
    pendingAttachments: Map<String, PendingAdmissionAttachment>,
    onSubmitted: (AdmissionApplication) -> Unit,
  ) -> Unit,
  onApproveApplication: (AdmissionApplication, List<Student>) -> Unit,
  onRejectApplication: (String) -> Unit,
  onFeedback: (String) -> Unit = {},
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  val applications = (applicationsState as? UiState.Success)?.data ?: emptyList()
  val students = (studentsState as? UiState.Success)?.data ?: emptyList()

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "ষষ্ঠ শ্রেণিতে ভর্তি ব্যবস্থাপনা",
          style = MaterialTheme.typography.titleLarge,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("admission_tab_form"),
          ) {
            Text("নতুন আবেদন")
          }
          SegmentedButton(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("admission_tab_list"),
          ) {
            Text(
              if (canReview) "জমা আবেদন (${applications.size})"
              else "আমার আবেদন (${applications.size})"
            )
          }
        }
      }
    }

    if (selectedTab == 0) {
      AdmissionFormView(
        applications = applications,
        isBusy = isBusy,
        onSubmitAdmission = onSubmitAdmission,
        onFeedback = onFeedback,
      )
    } else {
      ApplicationsListView(
        applicationsState = applicationsState,
        students = students,
        isBusy = isBusy,
        canReview = canReview,
        onApproveApplication = onApproveApplication,
        onRejectApplication = onRejectApplication,
        onFeedback = onFeedback,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdmissionFormView(
  applications: List<AdmissionApplication>,
  isBusy: Boolean,
  onSubmitAdmission: (
    name: String,
    englishName: String,
    dob: String,
    gender: String,
    father: String,
    mother: String,
    guardian: String,
    phone: String,
    relation: String,
    previousSchool: String,
    birthRegNo: String,
    applicationDate: String,
    address: String,
    fatherNid: String,
    motherNid: String,
    studentPhotoBase64: String,
    pendingAttachments: Map<String, PendingAdmissionAttachment>,
    onSubmitted: (AdmissionApplication) -> Unit,
  ) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current

  var name by rememberSaveable { mutableStateOf("") }
  var englishName by rememberSaveable { mutableStateOf("") }
  var dob by rememberSaveable { mutableStateOf("") }
  var gender by rememberSaveable { mutableStateOf(GENDER_OPTIONS.first()) }
  var father by rememberSaveable { mutableStateOf("") }
  var fatherNid by rememberSaveable { mutableStateOf("") }
  var mother by rememberSaveable { mutableStateOf("") }
  var motherNid by rememberSaveable { mutableStateOf("") }
  var guardian by rememberSaveable { mutableStateOf("") }
  var phone by rememberSaveable { mutableStateOf("") }
  var relation by rememberSaveable { mutableStateOf("পিতা") }
  var previousSchool by rememberSaveable { mutableStateOf("") }
  var birthRegNo by rememberSaveable { mutableStateOf("") }
  var applicationDate by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  var address by rememberSaveable { mutableStateOf("") }
  var studentPhotoBase64 by rememberSaveable { mutableStateOf("") }

  val pendingAttachments = remember { mutableStateMapOf<String, PendingAdmissionAttachment>() }
  var activeDocKey by remember { mutableStateOf<String?>(null) }

  var lastSubmittedId by rememberSaveable { mutableStateOf<String?>(null) }
  var lastSubmittedApp by remember { mutableStateOf<AdmissionApplication?>(null) }

  var genderExpanded by remember { mutableStateOf(false) }
  var relationExpanded by remember { mutableStateOf(false) }

  val photoBitmap = remember(studentPhotoBase64) {
    MediaDocumentHelper.decodeBase64ToBitmap(studentPhotoBase64)
  }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val encoded = MediaDocumentHelper.decodeUriToCompactBase64(context, uri)
        if (encoded != null) {
          studentPhotoBase64 = encoded
        } else {
          onFeedback("ছবিটি প্রসেস করা যায়নি। অন্য ছবি নির্বাচন করুন।")
        }
      }
    }

  val docPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      val key = activeDocKey
      if (uri != null && key != null) {
        val labelBn =
          AdmissionDocKeys.ALL_KEYS.firstOrNull { it.first == key }?.second ?: key
        val saved = MediaDocumentHelper.saveTempAttachment(context, uri, key, labelBn)
        if (saved != null) {
          pendingAttachments[key] = saved
        } else {
          onFeedback("নির্বাচিত ডকুমেন্ট ফাইলটি পড়া যায়নি।")
        }
      }
    }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    val exportedApp = lastSubmittedApp ?: applications.firstOrNull { it.id == lastSubmittedId }
    if (lastSubmittedId != null) {
      Surface(
        color = schoolColors.presentContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, schoolColors.present.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("adm_success_banner"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "আবেদন সফলভাবে জমা হয়েছে। আবেদন ID: $lastSubmittedId",
            color = schoolColors.onPresentContainer,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          if (exportedApp != null) {
            Button(
              onClick = {
                val files = MediaDocumentHelper.loadAdmissionAttachmentFiles(context, exportedApp.id)
                PdfReportGenerator.exportAdmissionApplicationPdf(
                  context = context,
                  application = exportedApp,
                  attachments = files,
                  onFeedback = onFeedback,
                )
              },
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("download_submitted_admission_pdf_btn"),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = schoolColors.present,
                  contentColor = Color.White,
                ),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("ভর্তি ফরম ও সংযুক্তি PDF ডাউনলোড করুন")
            }
          }
        }
      }
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "ফরমটি পূরণ করে প্রয়োজনীয় ডকুমেন্টসহ আবেদন জমা দিন",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Student passport photo picker card
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            ProfileAvatar(bitmap = photoBitmap, sizeDp = 68)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "শিক্ষার্থীর ছবি*",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (studentPhotoBase64.isNotBlank()) "ছবি সংযুক্ত করা হয়েছে"
                  else "পাসপোর্ট সাইজের ছবি নির্বাচন করুন",
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (studentPhotoBase64.isNotBlank()) schoolColors.present
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FilledTonalButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("adm_pick_photo_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (studentPhotoBase64.isNotBlank()) "পরিবর্তন" else "ছবি বাছাই")
            }
            if (studentPhotoBase64.isNotBlank()) {
              IconButton(
                onClick = { studentPhotoBase64 = "" },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "ছবি সরান",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("শিক্ষার্থীর নাম (বাংলা)*") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("adm_name_bn"),
        )

        OutlinedTextField(
          value = englishName,
          onValueChange = { englishName = it },
          label = { Text("শিক্ষার্থীর নাম (English)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("adm_name_en"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DateSelectorField(
            label = "জন্ম তারিখ",
            dateIso = dob,
            onDateSelected = { dob = it },
            modifier = Modifier.weight(1f),
            testTag = "adm_dob",
          )

          ExposedDropdownMenuBox(
            expanded = genderExpanded,
            onExpandedChange = { genderExpanded = it },
            modifier = Modifier.weight(1f),
          ) {
            OutlinedTextField(
              value = gender,
              onValueChange = {},
              readOnly = true,
              label = { Text("লিঙ্গ") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(
              expanded = genderExpanded,
              onDismissRequest = { genderExpanded = false },
            ) {
              GENDER_OPTIONS.forEach { option ->
                DropdownMenuItem(
                  text = { Text(option) },
                  onClick = {
                    gender = option
                    genderExpanded = false
                  },
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = father,
          onValueChange = { father = it },
          label = { Text("পিতার নাম*") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("adm_father"),
        )

        OutlinedTextField(
          value = fatherNid,
          onValueChange = { fatherNid = it },
          label = { Text("পিতার ভোটার আইডি (NID) নম্বর") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("adm_father_nid"),
        )

        OutlinedTextField(
          value = mother,
          onValueChange = { mother = it },
          label = { Text("মাতার নাম") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("adm_mother"),
        )

        OutlinedTextField(
          value = motherNid,
          onValueChange = { motherNid = it },
          label = { Text("মাতার ভোটার আইডি (NID) নম্বর") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("adm_mother_nid"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = guardian,
            onValueChange = { guardian = it },
            label = { Text("অভিভাবকের নাম") },
            singleLine = true,
            modifier = Modifier.weight(1.2f),
          )
          ExposedDropdownMenuBox(
            expanded = relationExpanded,
            onExpandedChange = { relationExpanded = it },
            modifier = Modifier.weight(1f),
          ) {
            OutlinedTextField(
              value = relation,
              onValueChange = {},
              readOnly = true,
              label = { Text("সম্পর্ক") },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = relationExpanded)
              },
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(
              expanded = relationExpanded,
              onDismissRequest = { relationExpanded = false },
            ) {
              GUARDIAN_RELATIONS.forEach { rel ->
                DropdownMenuItem(
                  text = { Text(rel) },
                  onClick = {
                    relation = rel
                    relationExpanded = false
                  },
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("অভিভাবকের মোবাইল*") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.fillMaxWidth().testTag("adm_phone"),
        )

        OutlinedTextField(
          value = previousSchool,
          onValueChange = { previousSchool = it },
          label = { Text("পূর্ববর্তী বিদ্যালয়") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = birthRegNo,
            onValueChange = { birthRegNo = it },
            label = { Text("জন্ম নিবন্ধন নম্বর") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("adm_birth_reg"),
          )
          DateSelectorField(
            label = "আবেদনের তারিখ",
            dateIso = applicationDate,
            onDateSelected = { applicationDate = it },
            modifier = Modifier.weight(1f),
            testTag = "adm_app_date",
          )
        }

        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text("ঠিকানা") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )

        // Required PDF / Image Document Attachments
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "প্রয়োজনীয় কাগজপত্র (PDF বা ছবি সংযুক্ত করুন)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "ডাউনলোডযোগ্য আবেদন ফরম PDF-এ এই কাগজপত্রগুলো সংযুক্ত হয়ে যাবে।",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AdmissionDocKeys.ALL_KEYS.forEach { (key, labelBn) ->
              val attached = pendingAttachments[key]
              Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border =
                  BorderStroke(
                    width = 0.8.dp,
                    color =
                      if (attached != null) schoolColors.present.copy(alpha = 0.6f)
                      else MaterialTheme.colorScheme.outlineVariant,
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector =
                      if (attached != null) Icons.Rounded.PictureAsPdf else Icons.Rounded.AttachFile,
                    contentDescription = null,
                    tint =
                      if (attached != null) schoolColors.present
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = labelBn,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = attached?.fileName ?: "PDF বা ছবি নির্বাচন করুন",
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (attached != null) schoolColors.present
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  OutlinedButton(
                    onClick = {
                      activeDocKey = key
                      docPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("adm_attach_$key"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  ) {
                    Text(if (attached != null) "পরিবর্তন" else "জমা দিন")
                  }
                  if (attached != null) {
                    IconButton(
                      onClick = { pendingAttachments.remove(key) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "$labelBn সরান",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(4.dp))

        Button(
          onClick = {
            onSubmitAdmission(
              name,
              englishName,
              dob,
              gender,
              father,
              mother,
              guardian,
              phone,
              relation,
              previousSchool,
              birthRegNo,
              applicationDate,
              address,
              fatherNid,
              motherNid,
              studentPhotoBase64,
              pendingAttachments.toMap(),
            ) { submittedApp ->
              lastSubmittedApp = submittedApp
              lastSubmittedId = submittedApp.id
              name = ""
              englishName = ""
              dob = ""
              gender = GENDER_OPTIONS.first()
              father = ""
              fatherNid = ""
              mother = ""
              motherNid = ""
              guardian = ""
              phone = ""
              relation = "পিতা"
              previousSchool = ""
              birthRegNo = ""
              applicationDate = SchoolFormatters.todayIsoDate()
              address = ""
              studentPhotoBase64 = ""
              pendingAttachments.clear()
            }
          },
          enabled = !isBusy,
          modifier =
            Modifier.fillMaxWidth().height(50.dp).minimumInteractiveComponentSize().testTag("adm_submit_btn"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = schoolColors.present,
              contentColor = Color.White,
            ),
        ) {
          Icon(Icons.Rounded.HowToReg, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("ভর্তি আবেদন জমা দিন")
        }
      }
    }
    Spacer(Modifier.height(16.dp))
  }
}

@Composable
private fun ApplicationsListView(
  applicationsState: UiState<List<AdmissionApplication>>,
  students: List<Student>,
  isBusy: Boolean,
  canReview: Boolean,
  onApproveApplication: (AdmissionApplication, List<Student>) -> Unit,
  onRejectApplication: (String) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current

  UiStateSection(
    state = applicationsState,
    modifier = Modifier.fillMaxSize().padding(16.dp),
  ) { applications ->
    if (applications.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Rounded.Description,
        title = "এখনও আবেদন জমা হয়নি",
        subtitle =
          if (canReview) "নতুন ভর্তি ফরম পূরণ করে আবেদন জমা দিলে এখানে দেখা যাবে।"
          else "নতুন ভর্তি ফরম পূরণ করে জমা দিলে আপনার আবেদনের অবস্থা ও PDF এখানে দেখতে পাবেন।",
      )
    } else {
      val sorted =
        remember(applications) {
          applications.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(sorted, key = { it.id }) { app ->
          val statusEnum = ApplicationStatus.fromRaw(app.status)
          val (badgeBg, badgeFg) =
            when (statusEnum) {
              ApplicationStatus.PENDING -> schoolColors.lateContainer to schoolColors.onLateContainer
              ApplicationStatus.APPROVED ->
                schoolColors.presentContainer to schoolColors.onPresentContainer
              ApplicationStatus.REJECTED ->
                schoolColors.absentContainer to schoolColors.onAbsentContainer
            }
          val appPhotoBitmap = remember(app.studentPhotoBase64) {
            MediaDocumentHelper.decodeBase64ToBitmap(app.studentPhotoBase64)
          }
          val attachedDocCount =
            listOf(
              app.photoPdfName,
              app.parentsNidPdfName,
              app.birthRegPdfName,
              app.class5CertPdfName,
              app.testimonialPdfName,
            ).count { it.isNotBlank() }

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  if (appPhotoBitmap != null) {
                    ProfileAvatar(bitmap = appPhotoBitmap, sizeDp = 50)
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = app.name,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = app.id,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  StatusBadge(
                    text = "${statusEnum.raw} (${statusEnum.labelBn})",
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                  )
                  if (canReview) {
                    CallGuardianIconButton(
                      phone = app.phone,
                      modifier = Modifier.testTag("call_app_${app.id}"),
                    )
                  }
                }
              }

              Text(
                text = "পিতা/অভিভাবক: ${app.father.ifBlank { app.guardian }}  •  মোবাইল: ${app.phone}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (app.fatherNid.isNotBlank() || app.motherNid.isNotBlank()) {
                val nidSummary = buildString {
                  if (app.fatherNid.isNotBlank()) append("পিতার NID: ${app.fatherNid}")
                  if (app.fatherNid.isNotBlank() && app.motherNid.isNotBlank()) append("  •  ")
                  if (app.motherNid.isNotBlank()) append("মাতার NID: ${app.motherNid}")
                }
                Text(
                  text = nidSummary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (app.previousSchool.isNotBlank()) {
                Text(
                  text = "পূর্ববর্তী বিদ্যালয়: ${app.previousSchool}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "সংযুক্ত ডকুমেন্ট (PDF/ছবি): $attachedDocCount / 5 টি",
                style = MaterialTheme.typography.labelMedium,
                color = if (attachedDocCount > 0) schoolColors.present else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
              )

              FilledTonalButton(
                onClick = {
                  val files = MediaDocumentHelper.loadAdmissionAttachmentFiles(context, app.id)
                  PdfReportGenerator.exportAdmissionApplicationPdf(
                    context = context,
                    application = app,
                    attachments = files,
                    onFeedback = onFeedback,
                  )
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("download_app_pdf_${app.id}"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("আবেদন ফরম PDF ডাউনলোড")
              }

              if (canReview && statusEnum == ApplicationStatus.PENDING) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = { onApproveApplication(app, students) },
                    enabled = !isBusy,
                    modifier =
                      Modifier.weight(1f).minimumInteractiveComponentSize().testTag("approve_app_${app.id}"),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = schoolColors.present,
                        contentColor = Color.White,
                      ),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("ভর্তি অনুমোদন")
                  }
                  OutlinedButton(
                    onClick = { onRejectApplication(app.id) },
                    enabled = !isBusy,
                    modifier =
                      Modifier.weight(0.7f).minimumInteractiveComponentSize().testTag("reject_app_${app.id}"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(
                      Icons.Rounded.Close,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("বাতিল", color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

