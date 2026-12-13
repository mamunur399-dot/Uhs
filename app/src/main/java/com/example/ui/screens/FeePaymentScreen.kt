package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.EXAM_TYPES
import com.example.data.ExamInstructionsConfig
import com.example.data.ExamRoutineEntry
import com.example.data.FEE_TYPES
import com.example.data.FeePaymentRecord
import com.example.data.PAYMENT_METHODS
import com.example.data.PaymentAccountsConfig
import com.example.data.SCHOOL_CLASSES
import com.example.data.SchoolFormatters
import com.example.data.Student
import com.example.data.UserRole
import com.example.reports.PdfReportGenerator
import com.example.security.DeviceSecurityHelper
import com.example.ui.GuardianSearchState
import com.example.ui.UiState
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.components.WebsitePhotoPickerDialog
import com.example.ui.theme.LocalSchoolColors
import com.example.util.MediaDocumentHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeePaymentScreen(
  userRole: UserRole,
  paymentAccountsConfig: PaymentAccountsConfig,
  feePaymentsState: UiState<List<FeePaymentRecord>>,
  students: List<Student>,
  examRoutines: List<ExamRoutineEntry>,
  guardianSearchState: GuardianSearchState,
  isBusy: Boolean,
  examInstructionsConfig: ExamInstructionsConfig = ExamInstructionsConfig(),
  onSavePaymentAccountsConfig: (PaymentAccountsConfig, onSuccess: () -> Unit) -> Unit,
  onSaveAdmitInstructions: (String, onSuccess: () -> Unit) -> Unit = { _, onSuccess -> onSuccess() },
  onResetAdmitInstructions: (onSuccess: () -> Unit) -> Unit = { onSuccess -> onSuccess() },
  onSubmitFeePayment: (
    studentName: String,
    schoolClass: String,
    roll: String,
    feeType: String,
    paymentMethod: String,
    amountBdt: Long,
    transactionId: String,
    payerAccountRaw: String,
    paymentDate: String,
    note: String,
    onSuccess: (FeePaymentRecord) -> Unit,
  ) -> Unit,
  onVerifyOrRejectFeePayment: (FeePaymentRecord, String) -> Unit,
  onDeleteFeePayment: (String) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val schoolColors = LocalSchoolColors.current

  val isAdmin = userRole == UserRole.ADMIN
  val admitInstructions = remember(examInstructionsConfig) {
    examInstructionsConfig.resolvedAdmitInstructions()
  }
  var showEditAdmitInstrDialog by rememberSaveable { mutableStateOf(false) }
  var admitInstrDraft by rememberSaveable(examInstructionsConfig.admitInstructions) {
    mutableStateOf(admitInstructions.joinToString("\n"))
  }

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  androidx.compose.runtime.LaunchedEffect(isAdmin) {
    if (!isAdmin && selectedTab == 2) {
      selectedTab = 0
    }
  }
  var showConfigSheet by rememberSaveable { mutableStateOf(false) }
  var lastSubmittedReceipt by remember { mutableStateOf<FeePaymentRecord?>(null) }

  // Fee Submission State
  var studentName by rememberSaveable { mutableStateOf("") }
  var selectedClass by rememberSaveable { mutableStateOf("৬") }
  var roll by rememberSaveable { mutableStateOf("") }
  var feeType by rememberSaveable { mutableStateOf(FEE_TYPES.first()) }
  var paymentMethod by rememberSaveable { mutableStateOf(PAYMENT_METHODS.first()) }
  var amountInput by rememberSaveable {
    mutableStateOf(
      SchoolFormatters.defaultFeeAmount(paymentAccountsConfig, FEE_TYPES.first()).toString()
    )
  }
  var transactionId by rememberSaveable { mutableStateOf("") }
  var payerAccountRaw by rememberSaveable { mutableStateOf("") }
  var paymentDate by rememberSaveable { mutableStateOf(SchoolFormatters.todayIsoDate()) }
  var note by rememberSaveable { mutableStateOf("") }

  // Receipt List Filter State
  var receiptStatusFilter by rememberSaveable { mutableStateOf("all") }

  // Admit Card State
  var admitName by rememberSaveable { mutableStateOf("") }
  var admitClass by rememberSaveable { mutableStateOf("৬") }
  var admitRoll by rememberSaveable { mutableStateOf("") }
  var admitFather by rememberSaveable { mutableStateOf("") }
  var admitExam by rememberSaveable { mutableStateOf(EXAM_TYPES.first()) }
  var admitPhotoBase64 by rememberSaveable { mutableStateOf("") }
  var admitPhotoUrl by rememberSaveable { mutableStateOf("") }
  var showAdmitWebsitePhotoDialog by remember { mutableStateOf(false) }
  var admitExamExpanded by remember { mutableStateOf(false) }

  val admitGalleryPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val compact = MediaDocumentHelper.decodeUriToCompactBase64(context, uri)
        if (compact != null) {
          admitPhotoBase64 = compact
          admitPhotoUrl = ""
          onFeedback("প্রবেশপত্রের জন্য শিক্ষার্থীর ছবি যুক্ত হয়েছে।")
        } else {
          onFeedback("ছবি পড়া যায়নি।")
        }
      }
    }

  val matchedGuardianStudent =
    remember(guardianSearchState) {
      (guardianSearchState as? GuardianSearchState.Results)?.items?.firstOrNull()?.student
    }

  val copyText: (String, String) -> Unit = { label, value ->
    clipboardManager.setText(AnnotatedString(value))
    onFeedback("$label কপি হয়েছে: $value")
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
          text = if (isAdmin) "ফি পরিশোধ, রশিদ ও প্রবেশপত্র" else "ফি পরিশোধ ও রশিদ",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        val tabCount = if (isAdmin) 3 else 2
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = tabCount),
            modifier = Modifier.testTag("fee_tab_pay"),
          ) {
            Text("ফি পরিশোধ", maxLines = 1, softWrap = false)
          }
          SegmentedButton(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = tabCount),
            modifier = Modifier.testTag("fee_tab_receipts"),
          ) {
            Text("রশিদ তালিকা", maxLines = 1, softWrap = false)
          }
          if (isAdmin) {
            SegmentedButton(
              selected = selectedTab == 2,
              onClick = { selectedTab = 2 },
              shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
              modifier = Modifier.testTag("fee_tab_admit"),
            ) {
              Text("প্রবেশপত্র", maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }

    when (selectedTab) {
      0 ->
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            Surface(
              color = schoolColors.presentContainer.copy(alpha = 0.65f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, schoolColors.present.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth().testTag("fee_security_notice"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = schoolColors.onPresentContainer,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                  text =
                    "নিরাপত্তা নির্দেশনা: কখনো বিকাশ/নগদ/রকেট পিন বা ব্যাংকের পাসওয়ার্ড অ্যাপে দেবেন না। নিচের অফিশিয়াল নম্বরে টাকা পাঠিয়ে শুধু TrxID বা ব্যাংক স্লিপ নম্বর জমা দিন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = schoolColors.onPresentContainer,
                )
              }
            }
          }

          if (userRole == UserRole.ADMIN) {
            item {
              FilledTonalButton(
                onClick = { showConfigSheet = true },
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("admin_edit_payment_accounts_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("এডমিন: বিকাশ/নগদ/রকেট/কৃষি ব্যাংক ও ফি-র হার সেটআপ")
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
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "বিদ্যালয়ের অফিশিয়াল পেমেন্ট একাউন্টসমূহ",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )

                PaymentChannelCard(
                  channelName = "বিকাশ (bKash)",
                  subtitle = paymentAccountsConfig.bkashType,
                  accountNumber = paymentAccountsConfig.bkashNumber,
                  accentColor = Color(0xFFE2136E),
                  selected = paymentMethod == "বিকাশ",
                  onSelect = { paymentMethod = "বিকাশ" },
                  onCopy = { copyText("বিকাশ নম্বর", paymentAccountsConfig.bkashNumber) },
                  testTag = "channel_bkash_card",
                )

                PaymentChannelCard(
                  channelName = "নগদ (Nagad)",
                  subtitle = paymentAccountsConfig.nagadType,
                  accountNumber = paymentAccountsConfig.nagadNumber,
                  accentColor = Color(0xFFF26522),
                  selected = paymentMethod == "নগদ",
                  onSelect = { paymentMethod = "নগদ" },
                  onCopy = { copyText("নগদ নম্বর", paymentAccountsConfig.nagadNumber) },
                  testTag = "channel_nagad_card",
                )

                PaymentChannelCard(
                  channelName = "রকেট (Rocket)",
                  subtitle = paymentAccountsConfig.rocketType,
                  accountNumber = paymentAccountsConfig.rocketNumber,
                  accentColor = Color(0xFF8C3494),
                  selected = paymentMethod == "রকেট",
                  onSelect = { paymentMethod = "রকেট" },
                  onCopy = { copyText("রকেট নম্বর", paymentAccountsConfig.rocketNumber) },
                  testTag = "channel_rocket_card",
                )

                PaymentChannelCard(
                  channelName = "বাংলাদেশ কৃষি ব্যাংক",
                  subtitle =
                    "${paymentAccountsConfig.krishiBankAccountName} • ${paymentAccountsConfig.krishiBankBranch} (Routing: ${paymentAccountsConfig.krishiBankRouting})",
                  accountNumber = paymentAccountsConfig.krishiBankAccountNumber,
                  accentColor = Color(0xFF15803D),
                  selected = paymentMethod == "কৃষি ব্যাংক",
                  onSelect = { paymentMethod = "কৃষি ব্যাংক" },
                  onCopy = {
                    copyText("কৃষি ব্যাংক হিসাব", paymentAccountsConfig.krishiBankAccountNumber)
                  },
                  testTag = "channel_krishi_card",
                )
              }
            }
          }

          lastSubmittedReceipt?.let { recent ->
            item {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors =
                  CardDefaults.cardColors(containerColor = schoolColors.presentContainer),
                modifier = Modifier.fillMaxWidth().testTag("fee_last_receipt_card"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "আবেদন জমা সম্পন্ন হয়েছে • রশিদ: ${recent.receiptNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = schoolColors.onPresentContainer,
                  )
                  Text(
                    text =
                      "${recent.studentName} (শ্রেণি ${recent.schoolClass}, রোল ${recent.roll}) • ${recent.feeType} • ৳${recent.amountBdt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = schoolColors.onPresentContainer,
                  )
                  Button(
                    onClick = {
                      PdfReportGenerator.exportFeeReceiptPdf(
                        context = context,
                        payment = recent,
                        onFeedback = onFeedback,
                      )
                    },
                    modifier =
                      Modifier.fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("download_latest_receipt_pdf_btn"),
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ফি প্রদানের রশিদ (PDF) ডাউনলোড করুন")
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
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = "ফি পরিশোধের তথ্য ও রশিদ ফরম",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )

                if (matchedGuardianStudent != null) {
                  FilledTonalButton(
                    onClick = {
                      studentName = matchedGuardianStudent.name
                      selectedClass = matchedGuardianStudent.schoolClass
                      roll = matchedGuardianStudent.roll
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text(
                      "সন্তানের তথ্য বসান: ${matchedGuardianStudent.name} (শ্রেণি ${matchedGuardianStudent.schoolClass}, রোল ${matchedGuardianStudent.roll})"
                    )
                  }
                } else if (userRole.isStaff && students.isNotEmpty()) {
                  StaffStudentQuickSelector(
                    students = students,
                    selectedClass = selectedClass,
                    onPicked = { picked ->
                      studentName = picked.name
                      selectedClass = picked.schoolClass
                      roll = picked.roll
                    },
                  )
                }

                Text("শিক্ষার্থীর শ্রেণি নির্বাচন করুন:", style = MaterialTheme.typography.labelLarge)
                ClassFilterRow(
                  selectedClass = selectedClass,
                  onSelectClass = { selectedClass = it },
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("শিক্ষার্থীর নাম*") },
                    singleLine = true,
                    modifier = Modifier.weight(2f).testTag("fee_student_name_input"),
                  )
                  OutlinedTextField(
                    value = roll,
                    onValueChange = { roll = SchoolFormatters.normalizeDigits(it).take(8) },
                    label = { Text("রোল*") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("fee_student_roll_input"),
                  )
                }

                Text("ফি-র ধরন নির্বাচন করুন:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  FEE_TYPES.forEach { ft ->
                    FilterChip(
                      selected = feeType == ft,
                      onClick = {
                        feeType = ft
                        amountInput =
                          SchoolFormatters.defaultFeeAmount(paymentAccountsConfig, ft).toString()
                      },
                      label = { Text(ft) },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("fee_type_chip_$ft"),
                    )
                  }
                }

                Text("পেমেন্ট মাধ্যম নির্বাচন করুন:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  PAYMENT_METHODS.forEach { method ->
                    FilterChip(
                      selected = paymentMethod == method,
                      onClick = { paymentMethod = method },
                      label = { Text(method) },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("fee_method_chip_$method"),
                    )
                  }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                      amountInput = SchoolFormatters.normalizeDigits(raw).filter { it.isDigit() }.take(6)
                    },
                    label = { Text("টাকার পরিমাণ (৳)*") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("fee_amount_input"),
                  )
                  OutlinedTextField(
                    value = transactionId,
                    onValueChange = { transactionId = it },
                    label = { Text("TrxID / ব্যাংক স্লিপ নং*") },
                    placeholder = { Text("যেমন: BKA8X92LP") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f).testTag("fee_trxid_input"),
                  )
                }

                OutlinedTextField(
                  value = payerAccountRaw,
                  onValueChange = { payerAccountRaw = it },
                  label = { Text("প্রেরকের মোবাইল / ব্যাংক হিসাবের শেষ ৪–১১ অঙ্ক") },
                  placeholder = { Text("নিরাপত্তার জন্য শেষ ৪ অঙ্ক সংরক্ষিত থাকবে") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.fillMaxWidth().testTag("fee_payer_account_input"),
                )

                DateSelectorField(
                  label = "ফি পরিশোধের তারিখ",
                  dateIso = paymentDate,
                  onDateSelected = { paymentDate = it },
                  testTag = "fee_date_picker",
                )

                OutlinedTextField(
                  value = note,
                  onValueChange = { note = it },
                  label = { Text("মন্তব্য / শাখার নাম (ঐচ্ছিক)") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )

                val amountVal = amountInput.toLongOrNull() ?: 0L
                val isValidTrx = DeviceSecurityHelper.isValidTransactionId(transactionId)

                Button(
                  onClick = {
                    onSubmitFeePayment(
                      studentName,
                      selectedClass,
                      roll,
                      feeType,
                      paymentMethod,
                      amountVal,
                      transactionId,
                      payerAccountRaw,
                      paymentDate,
                      note,
                    ) { created ->
                      lastSubmittedReceipt = created
                      transactionId = ""
                      note = ""
                    }
                  },
                  enabled =
                    !isBusy &&
                      studentName.isNotBlank() &&
                      roll.isNotBlank() &&
                      amountVal > 0L &&
                      isValidTrx,
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(50.dp)
                      .minimumInteractiveComponentSize()
                      .testTag("submit_fee_payment_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("ফি তথ্য জমা দিন ও রশিদ তৈরি করুন")
                }

                if (transactionId.isNotBlank() && !isValidTrx) {
                  Text(
                    text = "সঠিক TrxID / ব্যাংক স্লিপ নম্বর দিন (কমপক্ষে ৫ অক্ষরের ইংরেজি বর্ণ বা সংখ্যা)।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }

      1 ->
        Column(modifier = Modifier.fillMaxSize()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              "all" to "সব",
              "verified" to "যাচাইকৃত",
              "pending" to "অপেক্ষমাণ",
              "rejected" to "বাতিল",
            ).forEach { (key, label) ->
              FilterChip(
                selected = receiptStatusFilter == key,
                onClick = { receiptStatusFilter = key },
                label = { Text(label) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              )
            }
          }

          UiStateSection(state = feePaymentsState, modifier = Modifier.weight(1f)) { records ->
            val filtered =
              remember(records, receiptStatusFilter) {
                records
                  .filter { receiptStatusFilter == "all" || it.status == receiptStatusFilter }
                  .sortedWith(
                    compareByDescending<FeePaymentRecord> { it.paymentDate }
                      .thenByDescending { it.createdAt?.seconds ?: 0L }
                  )
              }
            if (filtered.isEmpty()) {
              Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Rounded.ReceiptLong,
                  title = "কোনো ফি রশিদ পাওয়া যায়নি",
                  subtitle =
                    "ফি পরিশোধ ট্যাব থেকে বিকাশ/নগদ/রকেট বা কৃষি ব্যাংকের TrxID জমা দিলে এখানে রশিদ ও PDF ডাউনলোড পাওয়া যাবে।",
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(filtered, key = { it.id }) { payment ->
                  FeeReceiptCard(
                    payment = payment,
                    isAdmin = userRole == UserRole.ADMIN,
                    isBusy = isBusy,
                    onDownloadPdf = {
                      PdfReportGenerator.exportFeeReceiptPdf(
                        context = context,
                        payment = payment,
                        onFeedback = onFeedback,
                      )
                    },
                    onVerify = { onVerifyOrRejectFeePayment(payment, "verified") },
                    onReject = { onVerifyOrRejectFeePayment(payment, "rejected") },
                    onDelete = { onDeleteFeePayment(payment.id) },
                  )
                }
              }
            }
          }
        }

      else -> {
        if (isAdmin) {
          val matchingRoutines =
            remember(examRoutines, admitClass, admitExam) {
              examRoutines.filter { it.schoolClass == admitClass && it.examType == admitExam }
                .sortedBy { it.examDate }
            }

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "পরীক্ষার প্রবেশপত্র (Admit Card) PDF ডাউনলোড",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text =
                    "পরীক্ষার্থীর নাম, শ্রেণি, রোল ও পরীক্ষার নাম নির্বাচন করে সরাসরি প্রবেশপত্র ও পরীক্ষার সময়সূচি সম্বলিত PDF ডাউনলোড করুন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (matchedGuardianStudent != null) {
                  FilledTonalButton(
                    onClick = {
                      admitName = matchedGuardianStudent.name
                      admitClass = matchedGuardianStudent.schoolClass
                      admitRoll = matchedGuardianStudent.roll
                      admitFather =
                        matchedGuardianStudent.father.ifBlank { matchedGuardianStudent.guardian }
                      if (matchedGuardianStudent.photoBase64.isNotBlank()) {
                        admitPhotoBase64 = matchedGuardianStudent.photoBase64
                      }
                      if (matchedGuardianStudent.photoUrl.isNotBlank()) {
                        admitPhotoUrl = matchedGuardianStudent.photoUrl
                      }
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("সন্তানের তথ্য বসান: ${matchedGuardianStudent.name} (শ্রেণি ${matchedGuardianStudent.schoolClass})")
                  }
                } else if (userRole.isStaff && students.isNotEmpty()) {
                  StaffStudentQuickSelector(
                    students = students,
                    selectedClass = admitClass,
                    onPicked = { picked ->
                      admitName = picked.name
                      admitClass = picked.schoolClass
                      admitRoll = picked.roll
                      admitFather = picked.father.ifBlank { picked.guardian }
                      admitPhotoBase64 = picked.photoBase64
                      admitPhotoUrl = picked.photoUrl
                    },
                  )
                }

                Text("শ্রেণি নির্বাচন:", style = MaterialTheme.typography.labelLarge)
                ClassFilterRow(
                  selectedClass = admitClass,
                  onSelectClass = { admitClass = it },
                )

                ExposedDropdownMenuBox(
                  expanded = admitExamExpanded,
                  onExpandedChange = { admitExamExpanded = it },
                ) {
                  OutlinedTextField(
                    value = admitExam,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("পরীক্ষার নাম") },
                    trailingIcon = {
                      ExposedDropdownMenuDefaults.TrailingIcon(expanded = admitExamExpanded)
                    },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                  )
                  ExposedDropdownMenu(
                    expanded = admitExamExpanded,
                    onDismissRequest = { admitExamExpanded = false },
                  ) {
                    EXAM_TYPES.forEach { exam ->
                      DropdownMenuItem(
                        text = { Text(exam) },
                        onClick = {
                          admitExam = exam
                          admitExamExpanded = false
                        },
                      )
                    }
                  }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = admitName,
                    onValueChange = { admitName = it },
                    label = { Text("পরীক্ষার্থীর নাম*") },
                    singleLine = true,
                    modifier = Modifier.weight(2f).testTag("admit_name_input"),
                  )
                  OutlinedTextField(
                    value = admitRoll,
                    onValueChange = { admitRoll = SchoolFormatters.normalizeDigits(it).take(8) },
                    label = { Text("রোল নং*") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admit_roll_input"),
                  )
                }

                OutlinedTextField(
                  value = admitFather,
                  onValueChange = { admitFather = it },
                  label = { Text("পিতা / অভিভাবকের নাম") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("admit_father_input"),
                )

                val admitPhotoBitmap =
                  remember(admitPhotoBase64) { MediaDocumentHelper.decodeBase64ToBitmap(admitPhotoBase64) }
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                  modifier = Modifier.fillMaxWidth().testTag("admit_photo_picker_box"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(width = 54.dp, height = 62.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .background(MaterialTheme.colorScheme.surface),
                      contentAlignment = Alignment.Center,
                    ) {
                      when {
                        admitPhotoBitmap != null ->
                          Image(
                            bitmap = admitPhotoBitmap.asImageBitmap(),
                            contentDescription = "পরীক্ষার্থীর ছবি",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                          )
                        admitPhotoUrl.isNotBlank() ->
                          AsyncImage(
                            model = admitPhotoUrl,
                            contentDescription = "পরীক্ষার্থীর ছবি",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                          )
                        else ->
                          Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                      }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(
                        text = "প্রবেশপত্রে পরীক্ষার্থীর ছবি (পাসপোর্ট সাইজ)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                          onClick = {
                            admitGalleryPicker.launch(
                              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                          },
                          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("admit_photo_gallery_btn"),
                          shape = RoundedCornerShape(8.dp),
                        ) {
                          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("ফোন", maxLines = 1)
                        }
                        OutlinedButton(
                          onClick = { showAdmitWebsitePhotoDialog = true },
                          modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize().testTag("admit_photo_website_btn"),
                          shape = RoundedCornerShape(8.dp),
                        ) {
                          Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("ওয়েবসাইট", maxLines = 1)
                        }
                        if (admitPhotoBase64.isNotBlank() || admitPhotoUrl.isNotBlank()) {
                          IconButton(
                            onClick = {
                              admitPhotoBase64 = ""
                              admitPhotoUrl = ""
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(Icons.Rounded.Close, contentDescription = "ছবি সরান")
                          }
                        }
                      }
                    }
                  }
                }

                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text =
                        if (matchingRoutines.isEmpty())
                          "শ্রেণি $admitClass ($admitExam)-এর নির্দিষ্ট পরীক্ষার রুটিন এখনো যুক্ত নেই (প্রবেশপত্রে সাধারণ নির্দেশনা যুক্ত হবে)।"
                        else
                          "প্রবেশপত্রে শ্রেণি $admitClass ($admitExam)-এর ${matchingRoutines.size}টি বিষয়ের পরীক্ষার সময়সূচি স্বয়ংক্রিয়ভাবে যুক্ত হবে।",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    matchingRoutines.take(4).forEach { r ->
                      Text(
                        text = "• ${r.examDate} (${r.timeRange}) — ${r.subject}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }

                Surface(
                  color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "প্রবেশপত্রের নিচের নির্দেশিকা",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                      )
                      if (isAdmin) {
                        OutlinedButton(
                          onClick = {
                            admitInstrDraft = admitInstructions.joinToString("\n")
                            showEditAdmitInstrDialog = true
                          },
                          modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_admit_instructions_btn"),
                          shape = RoundedCornerShape(8.dp),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                          Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("এডিট নির্দেশিকা", style = MaterialTheme.typography.labelMedium)
                        }
                      }
                    }
                    admitInstructions.forEach { rule ->
                      Text(
                        text = rule,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                      )
                    }
                  }
                }

                Button(
                  onClick = {
                    PdfReportGenerator.exportAdmitCardPdf(
                      context = context,
                      studentName = admitName.trim(),
                      schoolClass = admitClass,
                      roll = admitRoll.trim(),
                      fatherOrGuardian = admitFather.trim(),
                      examType = admitExam,
                      examRoutinesForClass = matchingRoutines,
                      studentPhotoBase64 = admitPhotoBase64,
                      isAdmin = true,
                      customInstructions = admitInstructions,
                      onFeedback = onFeedback,
                    )
                  },
                  enabled = admitName.isNotBlank() && admitRoll.isNotBlank(),
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(50.dp)
                      .minimumInteractiveComponentSize()
                      .testTag("download_admit_card_pdf_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("প্রবেশপত্র (Admit Card) PDF ডাউনলোড করুন")
                }
              }
            }
          }
        }
        }
      }
    }
  }

  if (isAdmin && showEditAdmitInstrDialog) {
    AlertDialog(
      onDismissRequest = { if (!isBusy) showEditAdmitInstrDialog = false },
      title = { Text("প্রবেশপত্রের নির্দেশিকা সম্পাদনা") },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "প্রতিটি লাইনে ১টি করে প্রবেশপত্রের সাধারণ নির্দেশিকা লিখুন (যা PDF প্রবেশপত্রের নিচে প্রদর্শিত হবে):",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = admitInstrDraft,
            onValueChange = { admitInstrDraft = it },
            label = { Text("প্রবেশপত্রের নির্দেশিকা") },
            minLines = 5,
            maxLines = 10,
            modifier = Modifier.fillMaxWidth().testTag("admit_instructions_input"),
          )
          OutlinedButton(
            onClick = {
              onResetAdmitInstructions {
                showEditAdmitInstrDialog = false
              }
            },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("reset_admit_instructions_btn"),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("ডিফল্ট নির্দেশিকা ফিরিয়ে আনুন")
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveAdmitInstructions(admitInstrDraft) {
              showEditAdmitInstrDialog = false
            }
          },
          enabled = !isBusy && admitInstrDraft.isNotBlank(),
          modifier = Modifier.testTag("save_admit_instructions_btn"),
        ) {
          Text("সংরক্ষণ করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditAdmitInstrDialog = false }, enabled = !isBusy) {
          Text("বাতিল")
        }
      },
    )
  }

  if (isAdmin && showAdmitWebsitePhotoDialog) {
    WebsitePhotoPickerDialog(
      onPhotoPicked = { b64, url ->
        admitPhotoBase64 = b64
        admitPhotoUrl = url
        showAdmitWebsitePhotoDialog = false
      },
      onDismiss = { showAdmitWebsitePhotoDialog = false },
      onFeedback = onFeedback,
    )
  }

  if (showConfigSheet && userRole == UserRole.ADMIN) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { showConfigSheet = false }, sheetState = sheetState) {
      PaymentAccountsAdminSheet(
        initial = paymentAccountsConfig,
        isBusy = isBusy,
        onSave = { updated ->
          onSavePaymentAccountsConfig(updated) { showConfigSheet = false }
        },
        onCancel = { showConfigSheet = false },
      )
    }
  }
}

@Composable
private fun PaymentChannelCard(
  channelName: String,
  subtitle: String,
  accountNumber: String,
  accentColor: Color,
  selected: Boolean,
  onSelect: () -> Unit,
  onCopy: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onSelect,
    shape = RoundedCornerShape(14.dp),
    color =
      if (selected) accentColor.copy(alpha = 0.08f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = accentColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(40.dp),
      ) {
        Icon(
          imageVector =
            if (channelName.contains("ব্যাংক")) Icons.Rounded.AccountBalance else Icons.Rounded.Payments,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.padding(8.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = channelName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = accentColor,
        )
        Text(
          text = accountNumber,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(
        onClick = onCopy,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Rounded.ContentCopy,
          contentDescription = "$channelName নম্বর কপি করুন",
          tint = accentColor,
        )
      }
    }
  }
}

@Composable
private fun FeeReceiptCard(
  payment: FeePaymentRecord,
  isAdmin: Boolean,
  isBusy: Boolean,
  onDownloadPdf: () -> Unit,
  onVerify: () -> Unit,
  onReject: () -> Unit,
  onDelete: () -> Unit,
) {
  val schoolColors = LocalSchoolColors.current
  val (badgeBg, badgeFg) =
    when (payment.status) {
      "verified" -> schoolColors.presentContainer to schoolColors.onPresentContainer
      "rejected" -> schoolColors.absentContainer to schoolColors.onAbsentContainer
      else -> schoolColors.lateContainer to schoolColors.onLateContainer
    }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("fee_receipt_card_${payment.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "${payment.feeType} • ৳${payment.amountBdt}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${payment.studentName} (শ্রেণি ${payment.schoolClass}, রোল ${payment.roll})",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        StatusBadge(
          text = SchoolFormatters.paymentStatusLabelBn(payment.status),
          containerColor = badgeBg,
          contentColor = badgeFg,
        )
      }

      Text(
        text =
          buildString {
            append("মাধ্যম: ${payment.paymentMethod} • TrxID: ${payment.transactionId}")
            if (payment.payerAccountMasked.isNotBlank()) append(" • প্রেরক: ${payment.payerAccountMasked}")
          },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "রশিদ নং: ${payment.receiptNumber} • তারিখ: ${payment.paymentDate}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
      if (payment.note.isNotBlank()) {
        Text(
          text = "মন্তব্য: ${payment.note}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = onDownloadPdf,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("fee_receipt_pdf_${payment.id}"),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.PictureAsPdf,
            contentDescription = stringResource(R.string.cd_download_pdf),
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("রশিদ PDF", maxLines = 1)
        }

        if (isAdmin) {
          if (payment.status != "verified") {
            Button(
              onClick = onVerify,
              enabled = !isBusy,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = schoolColors.present,
                  contentColor = Color.White,
                ),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("verify_fee_${payment.id}"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("যাচাই", maxLines = 1)
            }
          }
          if (payment.status != "rejected") {
            OutlinedButton(
              onClick = onReject,
              enabled = !isBusy,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("reject_fee_${payment.id}"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("বাতিল", maxLines = 1)
            }
          }
          IconButton(
            onClick = onDelete,
            enabled = !isBusy,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.cd_delete_item),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StaffStudentQuickSelector(
  students: List<Student>,
  selectedClass: String,
  onPicked: (Student) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val classStudents =
    remember(students, selectedClass) {
      students
        .filter { it.schoolClass == selectedClass }
        .sortedWith(compareBy({ it.roll.toIntOrNull() ?: Int.MAX_VALUE }, { it.roll }))
    }
  if (classStudents.isEmpty()) return

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = it },
  ) {
    OutlinedTextField(
      value = "তালিকা থেকে শ্রেণি $selectedClass-এর শিক্ষার্থী বাছাই করুন",
      onValueChange = {},
      readOnly = true,
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      classStudents.take(40).forEach { st ->
        DropdownMenuItem(
          text = { Text("রোল ${st.roll} — ${st.name}") },
          onClick = {
            onPicked(st)
            expanded = false
          },
        )
      }
    }
  }
}

@Composable
private fun PaymentAccountsAdminSheet(
  initial: PaymentAccountsConfig,
  isBusy: Boolean,
  onSave: (PaymentAccountsConfig) -> Unit,
  onCancel: () -> Unit,
) {
  var bkashNumber by remember { mutableStateOf(initial.bkashNumber) }
  var bkashType by remember { mutableStateOf(initial.bkashType) }
  var nagadNumber by remember { mutableStateOf(initial.nagadNumber) }
  var nagadType by remember { mutableStateOf(initial.nagadType) }
  var rocketNumber by remember { mutableStateOf(initial.rocketNumber) }
  var rocketType by remember { mutableStateOf(initial.rocketType) }
  var krishiAccName by remember { mutableStateOf(initial.krishiBankAccountName) }
  var krishiAccNo by remember { mutableStateOf(initial.krishiBankAccountNumber) }
  var krishiBranch by remember { mutableStateOf(initial.krishiBankBranch) }
  var krishiRouting by remember { mutableStateOf(initial.krishiBankRouting) }

  var examFee by remember { mutableStateOf(initial.examFeeDefault.toString()) }
  var sessionFee by remember { mutableStateOf(initial.sessionFeeDefault.toString()) }
  var admissionFee by remember { mutableStateOf(initial.admissionFeeDefault.toString()) }
  var formFillupFee by remember { mutableStateOf(initial.formFillupFeeDefault.toString()) }
  var regFee by remember { mutableStateOf(initial.registrationFeeDefault.toString()) }
  var utilityFee by remember { mutableStateOf(initial.utilityFeeDefault.toString()) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp)
        .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "অফিশিয়াল পেমেন্ট একাউন্ট ও ফি-র হার সেটআপ",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )

    OutlinedTextField(value = bkashNumber, onValueChange = { bkashNumber = it }, label = { Text("বিকাশ নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = bkashType, onValueChange = { bkashType = it }, label = { Text("বিকাশ ধরন (মার্চেন্ট/এজেন্ট)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = nagadNumber, onValueChange = { nagadNumber = it }, label = { Text("নগদ নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = nagadType, onValueChange = { nagadType = it }, label = { Text("নগদ ধরন") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = rocketNumber, onValueChange = { rocketNumber = it }, label = { Text("রকেট নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = rocketType, onValueChange = { rocketType = it }, label = { Text("রকেট ধরন") }, singleLine = true, modifier = Modifier.fillMaxWidth())

    HorizontalDivider()
    Text("বাংলাদেশ কৃষি ব্যাংক হিসাব", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    OutlinedTextField(value = krishiAccName, onValueChange = { krishiAccName = it }, label = { Text("হিসাবের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = krishiAccNo, onValueChange = { krishiAccNo = it }, label = { Text("ব্যাংক একাউন্ট নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = krishiBranch, onValueChange = { krishiBranch = it }, label = { Text("শাখা") }, singleLine = true, modifier = Modifier.weight(1f))
      OutlinedTextField(value = krishiRouting, onValueChange = { krishiRouting = it }, label = { Text("রাউটিং নং") }, singleLine = true, modifier = Modifier.weight(1f))
    }

    HorizontalDivider()
    Text("ডিফল্ট ফি-র হার (টাকা)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = examFee, onValueChange = { examFee = it.filter(Char::isDigit) }, label = { Text("পরীক্ষার ফি") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
      OutlinedTextField(value = sessionFee, onValueChange = { sessionFee = it.filter(Char::isDigit) }, label = { Text("সেশন ফি") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = admissionFee, onValueChange = { admissionFee = it.filter(Char::isDigit) }, label = { Text("ভর্তি ফি") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
      OutlinedTextField(value = formFillupFee, onValueChange = { formFillupFee = it.filter(Char::isDigit) }, label = { Text("ফরম ফিলাপ ফি") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = regFee, onValueChange = { regFee = it.filter(Char::isDigit) }, label = { Text("রেজিস্ট্রেশন ফি") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
      OutlinedTextField(value = utilityFee, onValueChange = { utilityFee = it.filter(Char::isDigit) }, label = { Text("বিদ্যুৎ ও বিদ্যালয় ফি") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          onSave(
            initial.copy(
              bkashNumber = bkashNumber.trim(),
              bkashType = bkashType.trim(),
              nagadNumber = nagadNumber.trim(),
              nagadType = nagadType.trim(),
              rocketNumber = rocketNumber.trim(),
              rocketType = rocketType.trim(),
              krishiBankAccountName = krishiAccName.trim(),
              krishiBankAccountNumber = krishiAccNo.trim(),
              krishiBankBranch = krishiBranch.trim(),
              krishiBankRouting = krishiRouting.trim(),
              examFeeDefault = examFee.toLongOrNull() ?: initial.examFeeDefault,
              sessionFeeDefault = sessionFee.toLongOrNull() ?: initial.sessionFeeDefault,
              admissionFeeDefault = admissionFee.toLongOrNull() ?: initial.admissionFeeDefault,
              formFillupFeeDefault = formFillupFee.toLongOrNull() ?: initial.formFillupFeeDefault,
              registrationFeeDefault = regFee.toLongOrNull() ?: initial.registrationFeeDefault,
              utilityFeeDefault = utilityFee.toLongOrNull() ?: initial.utilityFeeDefault,
            )
          )
        },
        enabled = !isBusy && bkashNumber.isNotBlank() && nagadNumber.isNotBlank() && rocketNumber.isNotBlank(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_payment_config_btn"),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}
