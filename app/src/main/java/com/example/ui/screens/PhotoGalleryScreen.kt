package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.GALLERY_CATEGORIES
import com.example.data.GalleryPhoto
import com.example.data.SchoolFormatters
import com.example.data.UserRole
import com.example.security.SchoolOfficialInfo
import com.example.ui.UiState
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.util.MediaDocumentHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoGalleryScreen(
  userRole: UserRole,
  galleryPhotosState: UiState<List<GalleryPhoto>>,
  isBusy: Boolean,
  onSavePhoto: (
    photoId: String?,
    title: String,
    category: String,
    caption: String,
    photoDate: String,
    imageBase64: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeletePhoto: (String) -> Unit,
  onFeedback: (String) -> Unit = {},
) {
  val canEdit = userRole == UserRole.ADMIN
  var selectedCategory by rememberSaveable { mutableStateOf("সব") }
  var showFormSheet by rememberSaveable { mutableStateOf(false) }
  var editingPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }
  var zoomedPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }
  var zoomCampusHero by remember { mutableStateOf(false) }

  Scaffold(
    floatingActionButton = {
      if (canEdit) {
        ExtendedFloatingActionButton(
          onClick = {
            editingPhoto = null
            showFormSheet = true
          },
          icon = { Icon(Icons.Rounded.AddAPhoto, contentDescription = null) },
          text = { Text("ছবি যোগ করুন") },
          modifier = Modifier.testTag("add_gallery_photo_fab"),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        )
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())
    ) {
      Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "বিদ্যালয় ফটো গ্যালারী",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (canEdit) "বিদ্যালয়ের অনুষ্ঠান, শ্রেণিকক্ষ, ক্যাম্পাস ও অর্জনের স্মরণীয় ছবি যোগ ও পরিচালনা করুন।"
              else "বিদ্যালয়ের ক্যাম্পাস, অনুষ্ঠান ও শ্রেণিকক্ষের ছবিসমূহ এখানে দেখতে পারবেন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GALLERY_CATEGORIES.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat) },
                modifier = Modifier.testTag("gallery_category_${cat}"),
              )
            }
          }
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Pinned Campus Showcase Card
        if (selectedCategory == "সব" || selectedCategory == "বিদ্যালয় ক্যাম্পাস") {
          item(key = "pinned_campus_showcase") {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { zoomCampusHero = true }
                  .testTag("gallery_campus_hero_card"),
            ) {
              Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                  Image(
                    painter = painterResource(id = R.drawable.school_campus_photo),
                    contentDescription = SchoolOfficialInfo.NAME_BN,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .background(
                          Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                          )
                        )
                  )
                  Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                  ) {
                    Text(
                      text = "স্থায়ী প্রদর্শনী • বিদ্যালয় ক্যাম্পাস",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onPrimary,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                  Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ZoomIn,
                      contentDescription = "বড় করে দেখুন",
                      tint = Color.White,
                      modifier = Modifier.padding(6.dp).size(18.dp),
                    )
                  }
                  Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = "${SchoolOfficialInfo.NAME_BN} — প্রধান ফটক ও ক্যাম্পাস",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                    Text(
                      text = "স্থাপিত: ১৯৪২ • ${SchoolOfficialInfo.ADDRESS_BN}",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.9f),
                    )
                  }
                }
              }
            }
          }
        }

        item {
          UiStateSection(state = galleryPhotosState) { photos ->
            val filtered =
              remember(photos, selectedCategory) {
                photos.filter { selectedCategory == "সব" || it.category == selectedCategory }
              }

            if (filtered.isEmpty()) {
              EmptyStateCard(
                icon = Icons.Rounded.PhotoLibrary,
                title =
                  if (selectedCategory == "সব") "এখনো অতিরিক্ত গ্যালারী ছবি যোগ করা হয়নি"
                  else "$selectedCategory বিভাগে কোনো ছবি নেই",
                subtitle =
                  if (canEdit) "নিচের 'ছবি যোগ করুন' বাটনে ট্যাপ করে বিদ্যালয়ের অনুষ্ঠান, শ্রেণিকক্ষ ও ক্যাম্পাসের ছবি প্রকাশ করুন।"
                  else "প্রধান শিক্ষক (এডমিন) নতুন ছবি যোগ করলে এখানে দেখতে পাবেন।",
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                filtered.forEach { photo ->
                  GalleryPhotoCard(
                    photo = photo,
                    canEdit = canEdit,
                    onZoom = { zoomedPhoto = photo },
                    onEdit = {
                      editingPhoto = photo
                      showFormSheet = true
                    },
                    onDelete = { onDeletePhoto(photo.id) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showFormSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = {
        showFormSheet = false
        editingPhoto = null
      },
      sheetState = sheetState,
    ) {
      GalleryPhotoFormSheet(
        initial = editingPhoto,
        isBusy = isBusy,
        onFeedback = onFeedback,
        onSubmit = { title, category, caption, photoDate, imageBase64 ->
          onSavePhoto(editingPhoto?.id, title, category, caption, photoDate, imageBase64) {
            showFormSheet = false
            editingPhoto = null
          }
        },
        onCancel = {
          showFormSheet = false
          editingPhoto = null
        },
      )
    }
  }

  zoomedPhoto?.let { photo ->
    val bitmap = remember(photo.imageBase64) { MediaDocumentHelper.decodeBase64ToBitmap(photo.imageBase64) }
    Dialog(
      onDismissRequest = { zoomedPhoto = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        color = Color.Black.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          IconButton(
            onClick = { zoomedPhoto = null },
            modifier =
              Modifier.align(Alignment.TopEnd)
                .minimumInteractiveComponentSize()
                .testTag("close_gallery_zoom_btn"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
          }
          Column(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (bitmap != null) {
              Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = photo.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(14.dp)),
              )
            }
            Text(
              text = photo.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            if (photo.caption.isNotBlank()) {
              Text(
                text = photo.caption,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
            Text(
              text = "${photo.category} • ${photo.photoDate}" +
                if (photo.uploadedByName.isNotBlank()) " • প্রকাশক: ${photo.uploadedByName}" else "",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.72f),
            )
          }
        }
      }
    }
  }

  if (zoomCampusHero) {
    Dialog(
      onDismissRequest = { zoomCampusHero = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        color = Color.Black.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          IconButton(
            onClick = { zoomCampusHero = false },
            modifier = Modifier.align(Alignment.TopEnd).minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
          }
          Column(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.school_campus_photo),
              contentDescription = SchoolOfficialInfo.NAME_BN,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(14.dp)),
            )
            Text(
              text = "${SchoolOfficialInfo.NAME_BN} — প্রধান ফটক ও ক্যাম্পাস",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = "স্থাপিত: ১৯৪২ • ${SchoolOfficialInfo.ADDRESS_BN} • EIIN: ${SchoolOfficialInfo.EIIN_BN}",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.75f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GalleryPhotoCard(
  photo: GalleryPhoto,
  canEdit: Boolean,
  onZoom: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val bitmap = remember(photo.imageBase64) { MediaDocumentHelper.decodeBase64ToBitmap(photo.imageBase64) }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onZoom).testTag("gallery_photo_card_${photo.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier.fillMaxWidth().height(210.dp).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        if (bitmap != null) {
          Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = photo.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
          )
        }
        Surface(
          color = Color.Black.copy(alpha = 0.55f),
          shape = RoundedCornerShape(50),
          modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ZoomIn,
            contentDescription = "বড় করে দেখুন",
            tint = Color.White,
            modifier = Modifier.padding(6.dp).size(18.dp),
          )
        }
      }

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
            text = photo.category.ifBlank { "সাধারণ" },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          if (photo.photoDate.isNotBlank()) {
            Text(
              text = photo.photoDate,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Text(
          text = photo.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        if (photo.caption.isNotBlank()) {
          Text(
            text = photo.caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (photo.uploadedByName.isNotBlank()) "প্রকাশক: ${photo.uploadedByName}" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
          if (canEdit) {
            Row {
              IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছে ফেলুন", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GalleryPhotoFormSheet(
  initial: GalleryPhoto?,
  isBusy: Boolean,
  onFeedback: (String) -> Unit,
  onSubmit: (title: String, category: String, caption: String, photoDate: String, imageBase64: String) -> Unit,
  onCancel: () -> Unit,
) {
  val context = LocalContext.current
  val keyPrefix = initial?.id ?: "new_gallery_photo"
  var title by rememberSaveable(keyPrefix) { mutableStateOf(initial?.title ?: "") }
  var category by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.category?.takeIf { it.isNotBlank() && it != "সব" } ?: "বিদ্যালয় ক্যাম্পাস")
  }
  var caption by rememberSaveable(keyPrefix) { mutableStateOf(initial?.caption ?: "") }
  var photoDate by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.photoDate?.ifBlank { SchoolFormatters.todayIsoDate() } ?: SchoolFormatters.todayIsoDate())
  }
  var imageBase64 by rememberSaveable(keyPrefix) { mutableStateOf(initial?.imageBase64 ?: "") }

  val photoLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val encoded = MediaDocumentHelper.decodeUriToGalleryBase64(context, uri)
        if (!encoded.isNullOrBlank()) {
          imageBase64 = encoded
        } else {
          onFeedback("ছবিটি প্রক্রিয়াকরণ করা যায়নি। অন্য ছবি নির্বাচন করুন।")
        }
      }
    }
  val previewBitmap = remember(imageBase64) { MediaDocumentHelper.decodeBase64ToBitmap(imageBase64) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "গ্যালারীতে নতুন ছবি যোগ করুন" else "গ্যালারীর ছবি সম্পাদনা করুন",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )

    if (previewBitmap != null) {
      Image(
        bitmap = previewBitmap.asImageBitmap(),
        contentDescription = "নির্বাচিত ছবির প্রিভিউ",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp)),
      )
    }

    FilledTonalButton(
      onClick = {
        photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
      },
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("pick_gallery_photo_btn"),
      shape = RoundedCornerShape(12.dp),
    ) {
      Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(if (imageBase64.isBlank()) "গ্যালারী থেকে ছবি নির্বাচন করুন*" else "ছবি পরিবর্তন করুন")
    }

    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("ছবির শিরোনাম*") },
      placeholder = { Text("যেমন: বার্ষিক ক্রীড়া ও পুরস্কার বিতরণী ২০২৬") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("gallery_title_input"),
    )

    Text(
      text = "বিভাগ নির্বাচন করুন:",
      style = MaterialTheme.typography.labelLarge,
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      GALLERY_CATEGORIES.filter { it != "সব" }.forEach { cat ->
        FilterChip(
          selected = category == cat,
          onClick = { category = cat },
          label = { Text(cat) },
        )
      }
    }

    DateSelectorField(
      label = "ছবির তারিখ",
      dateIso = photoDate,
      onDateSelected = { photoDate = it },
      testTag = "gallery_date_selector",
    )

    OutlinedTextField(
      value = caption,
      onValueChange = { caption = it },
      label = { Text("বর্ণনা / ক্যাপশন (ঐচ্ছিক)") },
      minLines = 2,
      maxLines = 4,
      modifier = Modifier.fillMaxWidth().testTag("gallery_caption_input"),
    )

    HorizontalDivider()
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = { onSubmit(title, category, caption, photoDate, imageBase64) },
        enabled = !isBusy && title.isNotBlank() && imageBase64.isNotBlank(),
        modifier = Modifier.weight(1.5f).minimumInteractiveComponentSize().testTag("submit_gallery_photo_btn"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text("গ্যালারীতে সংরক্ষণ করুন")
      }
    }
  }
}
