package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LetterheadDocument
import com.example.data.LetterheadTableData
import com.example.data.LetterheadTemplateType
import com.example.data.SchoolFormatters
import com.example.data.UserRole
import com.example.export.DocxExporter
import com.example.export.ExportedFileResult
import com.example.export.FileSaveHelper
import com.example.export.PadPrintHelper
import com.example.export.PdfExporter
import com.example.export.SealAndImageHelper
import com.example.model.PadState
import com.example.model.PadTableData
import com.example.model.PadTemplateKey
import com.example.model.PadTemplates
import com.example.model.SealColorOption
import com.example.model.SealMode
import com.example.model.SignatureMode
import com.example.model.formatBnDate
import com.example.model.toBengaliDigits
import com.example.model.todayIsoDate
import com.example.security.CryptoVault
import com.example.security.SchoolWebsiteSecurity
import com.example.ui.UiState
import com.example.ui.components.DocumentDetailsCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportSuccessDialog
import com.example.ui.components.PadDatePickerDialog
import com.example.ui.components.PadPreviewSheet
import com.example.ui.components.QuickServicesCard
import com.example.ui.components.SchoolHeaderEditorCard
import com.example.ui.components.SignatureAndSealCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentQuickFillCard
import com.example.ui.components.TableBuilderCard
import com.example.ui.components.TemplatePickerCard
import com.example.ui.components.UiStateSection
import com.example.ui.theme.EmeraldAction
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TealAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PAD_PREFS_NAME = "uttargram_pad_prefs"

@Composable
fun LetterheadPadScreen(
  userRole: UserRole,
  letterheadDocsState: UiState<List<LetterheadDocument>>,
  isBusy: Boolean,
  onSaveDocument: (
    docId: String?,
    templateType: String,
    referenceNo: String,
    docDate: String,
    title: String,
    recipient: String,
    bodyText: String,
    tableEncoded: String,
    includeTable: Boolean,
    onSuccess: (String) -> Unit,
  ) -> Unit,
  onDeleteDocument: (String) -> Unit,
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isStaff = userRole.isStaff
  val isAdmin = userRole == UserRole.ADMIN
  val prefs = remember { context.getSharedPreferences(PAD_PREFS_NAME, Context.MODE_PRIVATE) }

  if (!isAdmin) {
    Column(
      modifier = Modifier.fillMaxSize().padding(16.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      EmptyStateCard(
        icon = Icons.Rounded.Lock,
        title = "অ্যাক্সেস সীমিত: স্কুল প্যাড ও সনদপত্র",
        subtitle = "স্কুল প্যাড ও সনদপত্র তৈরি, সম্পাদনা ও সংরক্ষণের সুবিধা শুধুমাত্র প্রধান শিক্ষক ও এডমিনের জন্য সংরক্ষিত।",
      )
    }
    return
  }

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var editingDocId by rememberSaveable { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }
  var exportedResult by remember { mutableStateOf<ExportedFileResult?>(null) }
  var isExporting by remember { mutableStateOf(false) }

  var padState by remember {
    mutableStateOf(loadInitialPadState(prefs))
  }

  // Persist school header, watermark, signature, and seal config locally across visits
  LaunchedEffect(
    padState.bismillah,
    padState.officeTitle,
    padState.schoolName,
    padState.schoolAddr,
    padState.schoolMeta,
    padState.showWatermark,
    padState.showSig,
    padState.sigName,
    padState.sigRole,
    padState.sigOrg,
    padState.sigMode,
    padState.sigImagePath,
    padState.showSeal,
    padState.sealMode,
    padState.sealTop,
    padState.sealMid,
    padState.sealBot,
    padState.sealColorHex,
    padState.sealImagePath,
  ) {
    saveHeaderAndSealDefaults(prefs, padState)
  }

  val sigImagePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val savedPath = withContext(Dispatchers.IO) {
            SealAndImageHelper.decodeImageFromUriAndSave(context, uri, prefix = "sig")
          }
          if (savedPath != null) {
            padState = padState.copy(sigMode = SignatureMode.UPLOAD, sigImagePath = savedPath)
            onFeedback("স্বাক্ষরের ছবি যুক্ত হয়েছে।")
          } else {
            onFeedback("স্বাক্ষরের ছবি পড়া যায়নি।")
          }
        }
      }
    }

  val sealImagePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val savedPath = withContext(Dispatchers.IO) {
            SealAndImageHelper.decodeImageFromUriAndSave(context, uri, prefix = "seal")
          }
          if (savedPath != null) {
            padState = padState.copy(showSeal = true, sealMode = SealMode.UPLOAD, sealImagePath = savedPath)
            onFeedback("অফিশিয়াল সিলের ছবি যুক্ত হয়েছে।")
          } else {
            onFeedback("সিলের ছবি পড়া যায়নি।")
          }
        }
      }
    }

  val saveAsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      val currentExport = exportedResult
      if (uri != null && currentExport != null) {
        scope.launch(Dispatchers.IO) {
          val ok = FileSaveHelper.writeBytesToUri(context, uri, currentExport.bytes)
          withContext(Dispatchers.Main) {
            onFeedback(if (ok) "নির্বাচিত স্থানে ফাইল সেভ হয়েছে।" else "ফাইল সেভ করা যায়নি।")
          }
        }
      }
    }

  fun applyTemplate(key: PadTemplateKey, isQuickService: Boolean = false) {
    val tpl = PadTemplates.byKey(key)
    editingDocId = null
    padState = padState.copy(
      activeTemplate = key,
      padType = tpl.padType,
      showPadType = tpl.showPadType,
      title = tpl.title,
      subject = tpl.subject,
      recipient = tpl.recipient,
      body = tpl.body,
      includeTable = tpl.includeTable,
      table = tpl.table,
    )
    val msg =
      if (isQuickService) "${key.chipLabel} প্যাড টেমপ্লেট লোড হয়েছে।"
      else if (key == PadTemplateKey.NONE) "নতুন খালি প্যাড প্রস্তুত করা হয়েছে।"
      else "${key.chipLabel} টেমপ্লেট লোড হয়েছে।"
    onFeedback(msg)
  }

  fun openPortalSafely(rawUrl: String) {
    if (!CryptoVault.isAllowedPortalUrl(rawUrl) || !SchoolWebsiteSecurity.isSafePublicHttpsUrl(rawUrl)) {
      onFeedback("অনিরাপদ লিংক ব্লক করা হয়েছে।")
      return
    }
    runCatching {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)))
    }.onFailure {
      onFeedback("ব্রাউজারে পোর্টাল খোলা যায়নি।")
    }
  }

  fun exportPdf(targetState: PadState) {
    if (isExporting) return
    isExporting = true
    scope.launch {
      runCatching {
        val bytes = withContext(Dispatchers.IO) { PdfExporter.buildPdfBytes(context, targetState) }
        val fileName = "${targetState.safeExportBaseName()}.pdf"
        FileSaveHelper.saveExportedFile(context, fileName, "application/pdf", bytes)
      }.onSuccess { result ->
        exportedResult = result
        onFeedback("PDF তৈরি হয়েছে: ${result.savedLocationLabel}")
      }.onFailure { err ->
        onFeedback(err.localizedMessage ?: "PDF তৈরি করা যায়নি।")
      }
      isExporting = false
    }
  }

  fun exportDocx(targetState: PadState) {
    if (isExporting) return
    isExporting = true
    scope.launch {
      runCatching {
        val bytes = withContext(Dispatchers.IO) { DocxExporter.buildDocxBytes(context, targetState) }
        val fileName = "${targetState.safeExportBaseName()}.docx"
        FileSaveHelper.saveExportedFile(
          context = context,
          fileName = fileName,
          mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
          bytes = bytes,
        )
      }.onSuccess { result ->
        exportedResult = result
        onFeedback("DOCX ফাইল তৈরি হয়েছে: ${result.savedLocationLabel}")
      }.onFailure { err ->
        onFeedback(err.localizedMessage ?: "DOCX তৈরি করা যায়নি।")
      }
      isExporting = false
    }
  }

  fun exportTxt(targetState: PadState) {
    if (isExporting) return
    isExporting = true
    scope.launch {
      runCatching {
        val text = PadTemplates.buildPlainTextExport(targetState)
        val fileName = "${targetState.safeExportBaseName()}.txt"
        FileSaveHelper.saveExportedFile(
          context = context,
          fileName = fileName,
          mimeType = "text/plain",
          bytes = text.toByteArray(Charsets.UTF_8),
        )
      }.onSuccess { result ->
        exportedResult = result
        onFeedback("TXT ফাইল তৈরি হয়েছে: ${result.savedLocationLabel}")
      }.onFailure { err ->
        onFeedback(err.localizedMessage ?: "TXT তৈরি করা যায়নি।")
      }
      isExporting = false
    }
  }

  fun saveToCloud() {
    if (!isStaff) {
      onFeedback("সংরক্ষণ শুধুমাত্র শিক্ষক ও এডমিনের জন্য। আপনি PDF/DOCX ডাউনলোড বা প্রিন্ট করতে পারেন।")
      return
    }
    val mappedTemplate = mapPadTemplateToFirestore(padState.activeTemplate)
    val safeTitle = padState.title.trim().ifBlank {
      padState.subject.trim().ifBlank {
        padState.padType.trim().ifBlank { "অফিশিয়াল পত্র" }
      }
    }
    val safeDate = padState.docDate.trim().ifBlank { todayIsoDate() }
    val tableModel = LetterheadTableData(columns = padState.table.columns, rows = padState.table.rows)
    val encodedTable = SchoolFormatters.encodeLetterheadTable(tableModel)
    val safeBody = padState.body.ifBlank { if (padState.includeTable) " " else safeTitle }

    onSaveDocument(
      editingDocId,
      mappedTemplate.raw,
      padState.refNo.trim(),
      safeDate,
      safeTitle,
      padState.recipient.trim(),
      safeBody,
      encodedTable,
      padState.includeTable,
    ) { savedId ->
      editingDocId = savedId
      saveDocExtras(prefs, savedId, padState)
    }
  }

  val savedDocsList = (letterheadDocsState as? UiState.Success)?.data.orEmpty()

  Column(modifier = Modifier.fillMaxSize().testTag("letterhead_pad_screen")) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Quick Action Bar (Save, PDF, DOCX, Print)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (isStaff) {
            FilledTonalButton(
              onClick = { saveToCloud() },
              enabled = !isBusy,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("pad_save_cloud_btn"),
            ) {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(stringResource(R.string.action_save), maxLines = 1)
            }
          }
          Button(
            onClick = { exportPdf(padState) },
            enabled = !isExporting,
            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pad_export_pdf_btn"),
          ) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.action_pdf_download), maxLines = 1)
          }
          Button(
            onClick = { exportDocx(padState) },
            enabled = !isExporting,
            colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pad_export_docx_btn"),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.action_docx_download), maxLines = 1)
          }
          FilledTonalButton(
            onClick = { exportTxt(padState) },
            enabled = !isExporting,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pad_export_txt_btn"),
          ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.action_txt_download), maxLines = 1)
          }
          OutlinedButton(
            onClick = { PadPrintHelper.printPad(context, padState) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pad_print_btn"),
          ) {
            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.action_print), maxLines = 1)
          }
        }

        // 3-Tab Segmented Navigation
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
            modifier = Modifier.testTag("pad_tab_editor"),
          ) {
            Text(stringResource(R.string.tab_editor), maxLines = 1, softWrap = false)
          }
          SegmentedButton(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
            modifier = Modifier.testTag("pad_tab_preview"),
          ) {
            Text(stringResource(R.string.tab_preview), maxLines = 1, softWrap = false)
          }
          SegmentedButton(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
            modifier = Modifier.testTag("pad_tab_saved"),
          ) {
            Text(
              text = stringResource(R.string.tab_saved, toBengaliDigits(savedDocsList.size.toString())),
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }

    when (selectedTab) {
      0 -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item(key = "quick_services") {
            QuickServicesCard(
              onApplyQuickTemplate = { key -> applyTemplate(key, isQuickService = true) },
              onOpenPortalUrl = ::openPortalSafely,
            )
          }

          item(key = "template_picker") {
            TemplatePickerCard(
              state = padState,
              onSelectTemplate = { key -> applyTemplate(key) },
              onResetBlank = { applyTemplate(PadTemplateKey.NONE) },
              onPadTypeChange = { v -> padState = padState.copy(padType = v) },
              onShowPadTypeChange = { checked -> padState = padState.copy(showPadType = checked) },
            )
          }

          item(key = "student_quick_fill") {
            StudentQuickFillCard(
              activeTemplate = padState.activeTemplate,
              onApplyStudentInfo = { studentName, guardianName, schoolClass, rollNo, academicYear, subjectOrReason, extraDetails ->
                val generatedBody = PadTemplates.formatStudentDocumentBody(
                  templateKey = padState.activeTemplate,
                  studentName = studentName,
                  guardianName = guardianName,
                  schoolClass = schoolClass,
                  rollNo = rollNo,
                  academicYear = academicYear,
                  subjectOrReason = subjectOrReason,
                  extraDetails = extraDetails,
                )
                padState = padState.copy(
                  subject = subjectOrReason.trim().ifBlank { padState.subject },
                  body = generatedBody,
                )
                onFeedback("শিক্ষার্থীর তথ্য দিয়ে প্যাড খসড়া প্রস্তুত করা হয়েছে।")
              },
            )
          }

          item(key = "school_header_editor") {
            SchoolHeaderEditorCard(
              state = padState,
              onUpdate = { transform -> padState = transform(padState) },
            )
          }

          item(key = "doc_details") {
            DocumentDetailsCard(
              state = padState,
              onUpdate = { transform -> padState = transform(padState) },
              onOpenDatePicker = { showDatePicker = true },
            )
          }

          item(key = "table_builder") {
            TableBuilderCard(
              state = padState,
              onToggleTable = { checked -> padState = padState.copy(includeTable = checked) },
              onSetPreset = { cols, rows ->
                padState = padState.copy(includeTable = true, table = PadTableData(cols, rows))
              },
              onAddColumn = {
                if (padState.table.columns.size < 8) {
                  val newCols = padState.table.columns + "কলাম ${toBengaliDigits((padState.table.columns.size + 1).toString())}"
                  val newRows = padState.table.rows.map { it + "" }
                  padState = padState.copy(table = PadTableData(newCols, newRows))
                }
              },
              onRemoveColumn = {
                if (padState.table.columns.size > 1) {
                  val newCols = padState.table.columns.dropLast(1)
                  val newRows = padState.table.rows.map { it.dropLast(1) }
                  padState = padState.copy(table = PadTableData(newCols, newRows))
                }
              },
              onAddRow = {
                if (padState.table.rows.size < 30) {
                  val emptyRow = List(padState.table.columns.size) { "" }
                  padState = padState.copy(table = padState.table.copy(rows = padState.table.rows + listOf(emptyRow)))
                }
              },
              onRemoveRow = {
                if (padState.table.rows.size > 1) {
                  padState = padState.copy(table = padState.table.copy(rows = padState.table.rows.dropLast(1)))
                }
              },
              onUpdateHeader = { colIdx, value ->
                val newCols = padState.table.columns.toMutableList()
                if (colIdx in newCols.indices) {
                  newCols[colIdx] = value.take(80)
                  padState = padState.copy(table = padState.table.copy(columns = newCols))
                }
              },
              onUpdateCell = { rowIdx, colIdx, value ->
                val newRows = padState.table.rows.map { it.toMutableList() }.toMutableList()
                if (rowIdx in newRows.indices) {
                  while (newRows[rowIdx].size <= colIdx) newRows[rowIdx].add("")
                  newRows[rowIdx][colIdx] = value.take(240)
                  padState = padState.copy(table = padState.table.copy(rows = newRows))
                }
              },
            )
          }

          item(key = "signature_seal") {
            SignatureAndSealCard(
              state = padState,
              onUpdate = { transform -> padState = transform(padState) },
              onSelectSigMode = { mode -> padState = padState.copy(sigMode = mode) },
              onSignatureDrawn = { strokes, w, h ->
                scope.launch {
                  val savedPath = withContext(Dispatchers.IO) {
                    val bmp = SealAndImageHelper.renderSignatureStrokesToBitmap(strokes, w, h)
                      ?: return@withContext null
                    SealAndImageHelper.saveBitmapToAppFiles(context, bmp, prefix = "sig_draw")
                  }
                  if (savedPath != null) {
                    padState = padState.copy(sigMode = SignatureMode.DRAW, sigImagePath = savedPath)
                  }
                }
              },
              onClearDrawnSignature = {
                padState = padState.copy(sigImagePath = null)
              },
              onPickSignatureImage = {
                sigImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              onSelectSealMode = { mode -> padState = padState.copy(sealMode = mode) },
              onPickSealImage = {
                sealImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
            )
          }

          item(key = "bottom_preview_cta") {
            Button(
              onClick = { selectedTab = 1 },
              colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Text("লাইভ A4 প্যাড প্রিভিউ ও ডাউনলোড দেখুন")
            }
          }
        }
      }

      1 -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.preview_header_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = NavyPrimary,
            )
            StatusBadge(
              text = "A4 • লোগো জলছাপ ${if (padState.showWatermark) "চালু" else "বন্ধ"}",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }

          PadPreviewSheet(
            state = padState,
            modifier = Modifier.fillMaxWidth().testTag("pad_live_preview_sheet"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { exportPdf(padState) },
              enabled = !isExporting,
              colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("PDF", maxLines = 1)
            }
            Button(
              onClick = { exportDocx(padState) },
              enabled = !isExporting,
              colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("DOCX", maxLines = 1)
            }
            FilledTonalButton(
              onClick = { exportTxt(padState) },
              enabled = !isExporting,
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pad_preview_export_txt_btn"),
            ) {
              Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("TXT", maxLines = 1)
            }
            OutlinedButton(
              onClick = { PadPrintHelper.printPad(context, padState) },
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("প্রিন্ট", maxLines = 1)
            }
          }
        }
      }

      else -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item(key = "saved_header_card") {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(
                    text = stringResource(R.string.saved_list_title, toBengaliDigits(savedDocsList.size.toString())),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = if (isStaff) "ক্লাউড আর্কাইভে সংরক্ষিত প্যাড" else "শুধুমাত্র শিক্ষক ও এডমিন ক্লাউডে সংরক্ষণ করতে পারেন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (isStaff) {
                  Button(
                    onClick = { saveToCloud() },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAction),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_save_current), maxLines = 1)
                  }
                }
              }
            }
          }

          if (!isStaff) {
            item(key = "guardian_pad_info") {
              EmptyStateCard(
                icon = Icons.Rounded.FolderOpen,
                title = "প্যাড তৈরি ও ডাউনলোড উন্মুক্ত",
                subtitle = "আপনি সম্পাদনা ও প্রিভিউ ট্যাব থেকে আবেদন/প্রত্যয়নপত্র লিখে PDF বা DOCX ডাউনলোড করতে পারেন।",
              )
            }
          } else {
            when (letterheadDocsState) {
              is UiState.Loading -> {
                item(key = "saved_loading") { UiStateSection(state = letterheadDocsState) {} }
              }
              is UiState.Error -> {
                item(key = "saved_error") {
                  EmptyStateCard(
                    icon = Icons.Rounded.Description,
                    title = "নথি লোড করা যায়নি",
                    subtitle = letterheadDocsState.message,
                  )
                }
              }
              is UiState.Success -> {
                val sorted = savedDocsList.sortedByDescending { it.docDate }
                if (sorted.isEmpty()) {
                  item(key = "saved_empty") {
                    EmptyStateCard(
                      icon = Icons.Rounded.Description,
                      title = stringResource(R.string.saved_empty),
                      subtitle = stringResource(R.string.saved_empty_hint),
                    )
                  }
                } else {
                  items(sorted, key = { it.id }) { saved ->
                    val tpl = LetterheadTemplateType.fromRaw(saved.templateType)
                    Card(
                      shape = RoundedCornerShape(14.dp),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                      Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          StatusBadge(
                            text = tpl.titleBn,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                          )
                          Text(
                            text = formatBnDate(saved.docDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        Text(
                          text = saved.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (saved.referenceNo.isNotBlank() || saved.creatorName.isNotBlank()) {
                          Text(
                            text = listOfNotNull(
                              saved.referenceNo.takeIf { it.isNotBlank() }?.let { "স্মারক: $it" },
                              saved.creatorName.takeIf { it.isNotBlank() }?.let { "লেখক: $it" },
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                          )
                        }
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          OutlinedButton(
                            onClick = {
                              editingDocId = saved.id
                              padState = mergeSavedDocIntoPadState(prefs, padState, saved)
                              selectedTab = 0
                              onFeedback("নথি সম্পাদনার জন্য লোড করা হয়েছে।")
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                          ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("সম্পাদনা", maxLines = 1)
                          }
                          FilledTonalButton(
                            onClick = { exportPdf(mergeSavedDocIntoPadState(prefs, padState, saved)) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                          ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", maxLines = 1)
                          }
                          FilledTonalButton(
                            onClick = { exportDocx(mergeSavedDocIntoPadState(prefs, padState, saved)) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                          ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("DOCX", maxLines = 1)
                          }
                          if (isAdmin) {
                            IconButton(
                              onClick = { onDeleteDocument(saved.id) },
                              modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                              Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = MaterialTheme.colorScheme.error,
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
          }
        }
      }
    }
  }

  if (showDatePicker) {
    PadDatePickerDialog(
      currentIsoDate = padState.docDate,
      onDateSelected = { picked -> padState = padState.copy(docDate = picked) },
      onDismiss = { showDatePicker = false },
    )
  }

  exportedResult?.let { result ->
    ExportSuccessDialog(
      exported = result,
      onOpenFile = { exported ->
        runCatching {
          context.startActivity(FileSaveHelper.openFileIntent(exported))
        }.onFailure {
          onFeedback("ফাইল খোলার উপযুক্ত অ্যাপ পাওয়া যায়নি; শেয়ার বা অন্যত্র সেভ ব্যবহার করুন।")
        }
      },
      onShareFile = { exported ->
        runCatching {
          context.startActivity(FileSaveHelper.shareFileIntent(exported))
        }.onFailure {
          onFeedback("ফাইল শেয়ার করা যায়নি।")
        }
      },
      onSaveAs = { exported ->
        saveAsLauncher.launch(exported.fileName)
      },
      onDismiss = { exportedResult = null },
    )
  }
}

private fun mapPadTemplateToFirestore(key: PadTemplateKey): LetterheadTemplateType =
  when (key) {
    PadTemplateKey.ATTESTATION,
    PadTemplateKey.CHARACTER,
    PadTemplateKey.BONAFIDE -> LetterheadTemplateType.ATTESTATION
    PadTemplateKey.TESTIMONIAL,
    PadTemplateKey.TRANSFER -> LetterheadTemplateType.TESTIMONIAL
    PadTemplateKey.APPLICATION,
    PadTemplateKey.REGISTRATION,
    PadTemplateKey.FORM_FILLUP,
    PadTemplateKey.UPOBRITTI -> LetterheadTemplateType.APPLICATION
    PadTemplateKey.NOTICE,
    PadTemplateKey.MEETING -> LetterheadTemplateType.OFFICIAL_NOTICE
    PadTemplateKey.CUSTOM_TABLE,
    PadTemplateKey.NONE -> LetterheadTemplateType.CUSTOM_TABLE
  }

private fun mapFirestoreToPadTemplate(raw: String): PadTemplateKey =
  when (LetterheadTemplateType.fromRaw(raw)) {
    LetterheadTemplateType.ATTESTATION -> PadTemplateKey.ATTESTATION
    LetterheadTemplateType.TESTIMONIAL -> PadTemplateKey.TESTIMONIAL
    LetterheadTemplateType.APPLICATION -> PadTemplateKey.APPLICATION
    LetterheadTemplateType.OFFICIAL_NOTICE -> PadTemplateKey.NOTICE
    LetterheadTemplateType.CUSTOM_TABLE -> PadTemplateKey.CUSTOM_TABLE
  }

private fun mergeSavedDocIntoPadState(
  prefs: android.content.SharedPreferences,
  base: PadState,
  saved: LetterheadDocument,
): PadState {
  val decodedTable = SchoolFormatters.decodeLetterheadTable(saved.tableEncoded)
  val fallbackKey = mapFirestoreToPadTemplate(saved.templateType)
  val savedKeyRaw = prefs.getString("doc_tpl_${saved.id}", null)
  val resolvedKey = if (savedKeyRaw != null) PadTemplateKey.fromKey(savedKeyRaw) else fallbackKey
  val savedSubject = prefs.getString("doc_subj_${saved.id}", null) ?: ""
  val savedPadType = prefs.getString("doc_ptype_${saved.id}", null) ?: resolvedKey.chipLabel
  val savedShowPadType =
    if (prefs.contains("doc_pshow_${saved.id}")) prefs.getBoolean("doc_pshow_${saved.id}", false)
    else resolvedKey == PadTemplateKey.NOTICE

  return base.copy(
    activeTemplate = resolvedKey,
    padType = savedPadType,
    showPadType = savedShowPadType,
    refNo = saved.referenceNo,
    docDate = saved.docDate,
    title = saved.title,
    subject = savedSubject,
    recipient = saved.recipient,
    body = saved.bodyText,
    includeTable = saved.includeTable,
    table = PadTableData(columns = decodedTable.columns, rows = decodedTable.rows),
  )
}

private fun saveDocExtras(
  prefs: android.content.SharedPreferences,
  docId: String,
  state: PadState,
) {
  prefs.edit()
    .putString("doc_tpl_$docId", state.activeTemplate.key)
    .putString("doc_subj_$docId", state.subject)
    .putString("doc_ptype_$docId", state.padType)
    .putBoolean("doc_pshow_$docId", state.showPadType)
    .apply()
}

private fun loadInitialPadState(prefs: android.content.SharedPreferences): PadState {
  val defaultState = PadState()
  return defaultState.copy(
    bismillah = prefs.getString("bismillah", defaultState.bismillah) ?: defaultState.bismillah,
    officeTitle = prefs.getString("officeTitle", defaultState.officeTitle) ?: defaultState.officeTitle,
    schoolName = prefs.getString("schoolName", defaultState.schoolName) ?: defaultState.schoolName,
    schoolAddr = prefs.getString("schoolAddr", defaultState.schoolAddr) ?: defaultState.schoolAddr,
    schoolMeta = prefs.getString("schoolMeta", defaultState.schoolMeta) ?: defaultState.schoolMeta,
    showWatermark = prefs.getBoolean("showWatermark", defaultState.showWatermark),
    showSig = prefs.getBoolean("showSig", defaultState.showSig),
    sigName = prefs.getString("sigName", defaultState.sigName) ?: defaultState.sigName,
    sigRole = prefs.getString("sigRole", defaultState.sigRole) ?: defaultState.sigRole,
    sigOrg = prefs.getString("sigOrg", defaultState.sigOrg) ?: defaultState.sigOrg,
    sigMode = SignatureMode.fromKey(prefs.getString("sigMode", defaultState.sigMode.key)),
    sigImagePath = prefs.getString("sigImagePath", null),
    showSeal = prefs.getBoolean("showSeal", defaultState.showSeal),
    sealMode = SealMode.fromKey(prefs.getString("sealMode", defaultState.sealMode.key)),
    sealTop = prefs.getString("sealTop", defaultState.sealTop) ?: defaultState.sealTop,
    sealMid = prefs.getString("sealMid", defaultState.sealMid) ?: defaultState.sealMid,
    sealBot = prefs.getString("sealBot", defaultState.sealBot) ?: defaultState.sealBot,
    sealColorHex = prefs.getString("sealColorHex", defaultState.sealColorHex) ?: SealColorOption.BLUE.hex,
    sealImagePath = prefs.getString("sealImagePath", null),
  )
}

private fun saveHeaderAndSealDefaults(
  prefs: android.content.SharedPreferences,
  state: PadState,
) {
  prefs.edit()
    .putString("bismillah", state.bismillah)
    .putString("officeTitle", state.officeTitle)
    .putString("schoolName", state.schoolName)
    .putString("schoolAddr", state.schoolAddr)
    .putString("schoolMeta", state.schoolMeta)
    .putBoolean("showWatermark", state.showWatermark)
    .putBoolean("showSig", state.showSig)
    .putString("sigName", state.sigName)
    .putString("sigRole", state.sigRole)
    .putString("sigOrg", state.sigOrg)
    .putString("sigMode", state.sigMode.key)
    .putString("sigImagePath", state.sigImagePath)
    .putBoolean("showSeal", state.showSeal)
    .putString("sealMode", state.sealMode.key)
    .putString("sealTop", state.sealTop)
    .putString("sealMid", state.sealMid)
    .putString("sealBot", state.sealBot)
    .putString("sealColorHex", state.sealColorHex)
    .putString("sealImagePath", state.sealImagePath)
    .apply()
}
