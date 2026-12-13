package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AttendanceRecord
import com.example.data.ClassroomCameraFeed
import com.example.data.ClassroomLiveStatus
import com.example.data.DailyLessonTopic
import com.example.data.LiveRoutineSnapshot
import com.example.data.OnlineClassSession
import com.example.data.RecordedClassVideo
import com.example.data.SCHOOL_CLASSES
import com.example.data.SchoolFormatters
import com.example.data.Student
import com.example.data.UserRole
import com.example.security.SchoolWebsiteSecurity
import com.example.ui.UiState
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiStateSection
import com.example.ui.theme.LocalSchoolColors
import com.example.util.MediaDocumentHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineClassesScreen(
  userRole: UserRole,
  currentUserId: String,
  defaultTeacherName: String,
  onlineClassesState: UiState<List<OnlineClassSession>>,
  recordedClassesState: UiState<List<RecordedClassVideo>>,
  camerasState: UiState<List<ClassroomCameraFeed>> = UiState.Loading,
  liveRoutineSnapshot: LiveRoutineSnapshot = LiveRoutineSnapshot(
    dayOfWeekBn = SchoolFormatters.todayDayOfWeekBn(),
    activeNow = emptyList(),
    upcomingNext = emptyList(),
    todayAllCount = 0,
  ),
  lessonTopicsState: UiState<List<DailyLessonTopic>> = UiState.Loading,
  studentsState: UiState<List<Student>> = UiState.Loading,
  attendanceState: UiState<List<AttendanceRecord>> = UiState.Loading,
  requestedTab: Int = 0,
  requestNonce: Int = 0,
  isBusy: Boolean,
  onSaveOnlineClass: (
    sessionId: String?,
    schoolClass: String,
    subject: String,
    title: String,
    teacherName: String,
    meetingUrl: String,
    scheduledDate: String,
    timeRange: String,
    liveNow: Boolean,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteOnlineClass: (String) -> Unit,
  onSaveRecordedClass: (
    videoId: String?,
    schoolClass: String,
    subject: String,
    title: String,
    description: String,
    teacherName: String,
    videoUrl: String,
    thumbnailBase64: String,
    videoBase64: String,
    localFileRef: String,
    durationLabel: String,
    recordedDate: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteRecordedClass: (String) -> Unit,
  onSaveCamera: (
    roomId: String?,
    roomNumber: String,
    roomName: String,
    schoolClass: String,
    cameraLabel: String,
    streamUrl: String,
    isOnline: Boolean,
    statusNote: String,
    onSuccess: () -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
  onDeleteCamera: (String) -> Unit = {},
  onSyncDefaultCameras: () -> Unit = {},
  onFeedback: (String) -> Unit,
) {
  val context = LocalContext.current
  val schoolColors = LocalSchoolColors.current
  val isStaff = userRole.isStaff
  val isAdmin = userRole == UserRole.ADMIN

  var selectedTab by rememberSaveable {
    mutableIntStateOf(if (isAdmin) requestedTab.coerceIn(0, 2) else requestedTab.coerceIn(0, 1))
  }
  LaunchedEffect(requestNonce, isAdmin) {
    if (requestNonce > 0) {
      selectedTab = if (isAdmin) requestedTab.coerceIn(0, 2) else requestedTab.coerceIn(0, 1)
    } else if (!isAdmin && selectedTab == 2) {
      selectedTab = 0
    }
  }

  var selectedClass by rememberSaveable { mutableStateOf("all") }

  var showOnlineForm by rememberSaveable { mutableStateOf(false) }
  var editingSession by remember { mutableStateOf<OnlineClassSession?>(null) }
  var sessionToDelete by remember { mutableStateOf<OnlineClassSession?>(null) }

  var showRecordedForm by rememberSaveable { mutableStateOf(false) }
  var editingVideo by remember { mutableStateOf<RecordedClassVideo?>(null) }
  var videoToDelete by remember { mutableStateOf<RecordedClassVideo?>(null) }

  var showCameraForm by rememberSaveable { mutableStateOf(false) }
  var editingCamera by remember { mutableStateOf<ClassroomCameraFeed?>(null) }
  var cameraToDelete by remember { mutableStateOf<ClassroomCameraFeed?>(null) }
  var watchingCameraStatus by remember { mutableStateOf<ClassroomLiveStatus?>(null) }
  var rosterDialogStatus by remember { mutableStateOf<ClassroomLiveStatus?>(null) }

  var playingVideoPair by remember { mutableStateOf<Pair<RecordedClassVideo, Uri>?>(null) }

  val showFab = if (selectedTab == 2) isAdmin else isStaff

  Scaffold(
    floatingActionButton = {
      if (showFab) {
        FloatingActionButton(
          onClick = {
            when (selectedTab) {
              0 -> {
                editingSession = null
                showOnlineForm = true
              }
              1 -> {
                editingVideo = null
                showRecordedForm = true
              }
              else -> {
                editingCamera = null
                showCameraForm = true
              }
            }
          },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("online_classes_fab"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription =
              when (selectedTab) {
                0 -> "নতুন অনলাইন ক্লাস যোগ করুন"
                1 -> "রেকর্ড ক্লাস ভিডিও আপলোড করুন"
                else -> "নতুন রুম সিসি ক্যামেরা যোগ করুন"
              },
          )
        }
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
      Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = if (isAdmin) "অনলাইন ভিডিও ও রুম সিসি ক্যামেরা" else "অনলাইন লাইভ ও রেকর্ড ক্লাস",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )

          val segmentCount = if (isAdmin) 3 else 2
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
              selected = selectedTab == 0,
              onClick = { selectedTab = 0 },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = segmentCount),
              modifier = Modifier.testTag("online_classes_tab_live"),
            ) {
              Text("লাইভ ক্লাস", maxLines = 1, softWrap = false)
            }
            SegmentedButton(
              selected = selectedTab == 1,
              onClick = { selectedTab = 1 },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = segmentCount),
              modifier = Modifier.testTag("online_classes_tab_recorded"),
            ) {
              Text("রেকর্ড ভিডিও", maxLines = 1, softWrap = false)
            }
            if (isAdmin) {
              SegmentedButton(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = segmentCount),
                modifier = Modifier.testTag("online_classes_tab_cctv"),
              ) {
                Text("সিসি ক্যামেরা", maxLines = 1, softWrap = false)
              }
            }
          }

          ClassFilterRow(
            selectedClass = selectedClass,
            onSelectClass = { selectedClass = it },
            includeAll = true,
          )
        }
      }

      if (selectedTab == 0) {
        UiStateSection(state = onlineClassesState, modifier = Modifier.weight(1f)) { sessions ->
          val filtered =
            remember(sessions, selectedClass) {
              sessions
                .filter { selectedClass == "all" || it.schoolClass == selectedClass }
                .sortedWith(
                  compareByDescending<OnlineClassSession> { it.liveNow }
                    .thenByDescending { it.scheduledDate }
                    .thenBy { SCHOOL_CLASSES.indexOf(it.schoolClass) }
                )
            }
          if (filtered.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
              EmptyStateCard(
                icon = Icons.Rounded.VideoCall,
                title = "কোনো অনলাইন ভিডিও ক্লাস নেই",
                subtitle =
                  if (isStaff) "নিচের + বাটনে ট্যাপ করে লাইভ ভিডিও ক্লাসের লিংক ও সময়সূচি যুক্ত করুন।"
                  else "শিক্ষকরা লাইভ অনলাইন ক্লাস যুক্ত করলে শিক্ষার্থীরা এখান থেকে সরাসরি যুক্ত হতে পারবেন।",
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(filtered, key = { it.id }) { session ->
                val canDelete = isAdmin || (isStaff && session.userId == currentUserId)
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border =
                    if (session.liveNow) BorderStroke(1.5.dp, schoolColors.present)
                    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                  modifier = Modifier.fillMaxWidth().testTag("online_class_card_${session.id}"),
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                      ) {
                        StatusBadge(
                          text = "শ্রেণি ${session.schoolClass}",
                          containerColor = MaterialTheme.colorScheme.primaryContainer,
                          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        StatusBadge(
                          text = session.subject,
                          containerColor = MaterialTheme.colorScheme.secondaryContainer,
                          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                      }
                      if (session.liveNow) {
                        StatusBadge(
                          text = "এখন লাইভ",
                          containerColor = schoolColors.present,
                          contentColor = Color.White,
                        )
                      }
                    }

                    Text(
                      text = session.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )

                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Rounded.Person,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                          text = session.teacherName,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Rounded.Schedule,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                          text = "${session.scheduledDate} • ${session.timeRange}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Button(
                        onClick = {
                          if (!SchoolWebsiteSecurity.isSafePublicHttpsUrl(session.meetingUrl)) {
                            onFeedback("শুধুমাত্র নিরাপদ ও বৈধ HTTPS ক্লাস লিংক খোলা যাবে।")
                          } else {
                            openExternalUrlSafely(context, session.meetingUrl, onFeedback)
                          }
                        },
                        modifier =
                          Modifier.weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("join_online_class_${session.id}"),
                        shape = RoundedCornerShape(12.dp),
                      ) {
                        Icon(
                          imageVector = if (session.liveNow) Icons.Rounded.LiveTv else Icons.Rounded.VideoCall,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                          text = if (session.liveNow) "লাইভ ক্লাসে যোগ দিন" else "অনলাইন ক্লাস খুলুন",
                          maxLines = 1,
                        )
                      }

                      if (isStaff) {
                        IconButton(
                          onClick = {
                            editingSession = session
                            showOnlineForm = true
                          },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা করুন")
                        }
                      }
                      if (canDelete) {
                        IconButton(
                          onClick = { sessionToDelete = session },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "মুছে ফেলুন",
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
      } else if (selectedTab == 1) {
        UiStateSection(state = recordedClassesState, modifier = Modifier.weight(1f)) { videos ->
          val filtered =
            remember(videos, selectedClass) {
              videos
                .filter { selectedClass == "all" || it.schoolClass == selectedClass }
                .sortedWith(
                  compareByDescending<RecordedClassVideo> { it.recordedDate }
                    .thenBy { SCHOOL_CLASSES.indexOf(it.schoolClass) }
                )
            }
          if (filtered.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
              EmptyStateCard(
                icon = Icons.Rounded.OndemandVideo,
                title = "কোনো রেকর্ড ক্লাস ভিডিও নেই",
                subtitle =
                  if (isStaff) "নিচের + বাটনে ট্যাপ করে ফোন থেকে রেকর্ড করা ক্লাস ভিডিও আপলোড করুন অথবা ভিডিও লিংক যুক্ত করুন।"
                  else "শিক্ষকরা রেকর্ড ক্লাস ভিডিও আপলোড করলে শিক্ষার্থীরা এখান থেকে যেকোনো সময় দেখতে পারবেন।",
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(filtered, key = { it.id }) { video ->
                val canDelete = isAdmin || (isStaff && video.userId == currentUserId)
                val thumbBmp =
                  remember(video.thumbnailBase64) {
                    MediaDocumentHelper.decodeBase64ToBitmap(video.thumbnailBase64)
                  }
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                  modifier = Modifier.fillMaxWidth().testTag("recorded_video_card_${video.id}"),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Box(
                        modifier =
                          Modifier.size(width = 110.dp, height = 74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                      ) {
                        if (thumbBmp != null) {
                          Image(
                            bitmap = thumbBmp.asImageBitmap(),
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                          )
                          Box(
                            modifier =
                              Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.PlayCircleFilled,
                              contentDescription = null,
                              tint = Color.White,
                              modifier = Modifier.size(34.dp),
                            )
                          }
                        } else {
                          Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                          )
                        }
                      }

                      Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                          StatusBadge(
                            text = "শ্রেণি ${video.schoolClass}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                          )
                          StatusBadge(
                            text = video.subject,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                          )
                        }
                        Text(
                          text = video.title,
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text =
                            buildString {
                              append(video.teacherName)
                              if (video.durationLabel.isNotBlank()) append(" • ${video.durationLabel}")
                              if (video.recordedDate.isNotBlank()) append(" • ${video.recordedDate}")
                            },
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }

                    if (video.description.isNotBlank()) {
                      Text(
                        text = video.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Button(
                        onClick = {
                          val playableUri =
                            MediaDocumentHelper.resolvePlayableVideoUri(
                              context = context,
                              localFileRef = video.localFileRef,
                              videoBase64 = video.videoBase64,
                              videoUrl = video.videoUrl,
                            )
                          if (playableUri != null) {
                            playingVideoPair = video to playableUri
                          } else if (SchoolWebsiteSecurity.isSafePublicHttpsUrl(video.videoUrl)) {
                            openExternalUrlSafely(context, video.videoUrl, onFeedback)
                          } else {
                            onFeedback(
                              "এই ভিডিও ফাইলটি শুধু আপলোডকারীর ডিভাইসে সংরক্ষিত। সকল ডিভাইস থেকে দেখতে ক্লাউড লিংক (Google Drive / YouTube HTTPS) যুক্ত করুন।"
                            )
                          }
                        },
                        modifier =
                          Modifier.weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("play_recorded_video_${video.id}"),
                        shape = RoundedCornerShape(12.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.PlayCircleFilled,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("ভিডিও ক্লাস দেখুন", maxLines = 1)
                      }

                      if (isStaff) {
                        IconButton(
                          onClick = {
                            editingVideo = video
                            showRecordedForm = true
                          },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা করুন")
                        }
                      }
                      if (canDelete) {
                        IconButton(
                          onClick = { videoToDelete = video },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "মুছে ফেলুন",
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
      } else if (isAdmin && selectedTab == 2) {
        // Tab 2 (Admin Only): Classroom CC Camera Live Monitoring ("রুম সিসি ক্যামেরা • কে ক্লাসে আছে ও লাইভ ক্লাস")
        val allTopics = (lessonTopicsState as? UiState.Success)?.data ?: emptyList()
        val allStudents = (studentsState as? UiState.Success)?.data ?: emptyList()
        val allAttendance = (attendanceState as? UiState.Success)?.data ?: emptyList()
        val todayIso = remember { SchoolFormatters.todayIsoDate() }

        UiStateSection(state = camerasState, modifier = Modifier.weight(1f)) { cameras ->
          val filteredCameras =
            remember(cameras, selectedClass) {
              cameras
                .filter {
                  selectedClass == "all" || it.schoolClass == selectedClass || it.schoolClass == "all"
                }
                .sortedWith(
                  compareBy<ClassroomCameraFeed> {
                    if (it.schoolClass == "all") Int.MAX_VALUE
                    else SCHOOL_CLASSES.indexOf(it.schoolClass).takeIf { i -> i >= 0 } ?: 99
                  }.thenBy { it.roomNumber }
                )
            }

          LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("cctv_rooms_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item(key = "cctv_header_banner") {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "রুম সিসি ক্যামেরা ও লাইভ শ্রেণিকক্ষ পর্যবেক্ষণ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text =
                      if (isStaff)
                        "প্রত্যেক রুমে এখন কোন পিরিয়ডের ক্লাস হচ্ছে, কে পড়াচ্ছেন এবং আজ কারা উপস্থিত আছে তা রিয়েল-টাইমে দেখুন।"
                      else
                        "প্রত্যেক রুমে এখন ক্লাস চলছে কিনা, কোন শিক্ষক পড়াচ্ছেন ও কক্ষ ক্যামেরার লাইভ অবস্থা দেখুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  if (isAdmin) {
                    FilledTonalButton(
                      onClick = onSyncDefaultCameras,
                      enabled = !isBusy,
                      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("sync_cctv_rooms_btn"),
                    ) {
                      Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("সকল রুমের সিসি ক্যামেরা সিঙ্ক করুন")
                    }
                  }
                }
              }
            }

            if (filteredCameras.isEmpty()) {
              item(key = "cctv_empty") {
                EmptyStateCard(
                  icon = Icons.Rounded.Videocam,
                  title = "কোনো কক্ষের ক্যামেরা পাওয়া যায়নি",
                  subtitle =
                    if (isAdmin) "নিচের + বাটনে ট্যাপ করে রুমের সিসি ক্যামেরা ও HTTPS স্ট্রিম যুক্ত করুন।"
                    else "প্রধান শিক্ষক কক্ষ সিসি ক্যামেরা যুক্ত করলে এখানে দেখা যাবে।",
                )
              }
            } else {
              items(filteredCameras, key = { it.id }) { camera ->
                val liveStatus =
                  remember(camera, liveRoutineSnapshot, allTopics, allStudents, allAttendance, todayIso) {
                    SchoolFormatters.computeClassroomLiveStatus(
                      camera = camera,
                      snapshot = liveRoutineSnapshot,
                      lessonTopics = allTopics,
                      students = allStudents,
                      attendanceRecords = allAttendance,
                      todayIso = todayIso,
                    )
                  }
                val isClassRunning = liveStatus.activePeriod != null
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border =
                    if (isClassRunning) BorderStroke(1.5.dp, schoolColors.present)
                    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                  modifier = Modifier.fillMaxWidth().testTag("cctv_room_card_${camera.id}"),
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
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                      ) {
                        StatusBadge(
                          text = camera.roomNumber,
                          containerColor = MaterialTheme.colorScheme.primaryContainer,
                          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (camera.schoolClass in SCHOOL_CLASSES) {
                          StatusBadge(
                            text = "শ্রেণি ${camera.schoolClass}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                          )
                        }
                      }
                      StatusBadge(
                        text =
                          if (!camera.isOnline) "ক্যামেরা অফলাইন"
                          else if (isClassRunning) "ক্লাস হচ্ছে (LIVE)"
                          else "বিরতি / ক্লাস নেই",
                        containerColor =
                          when {
                            !camera.isOnline -> schoolColors.absentContainer
                            isClassRunning -> schoolColors.present
                            else -> MaterialTheme.colorScheme.surfaceVariant
                          },
                        contentColor =
                          when {
                            !camera.isOnline -> schoolColors.onAbsentContainer
                            isClassRunning -> Color.White
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                          },
                      )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        imageVector = Icons.Rounded.MeetingRoom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(6.dp))
                      Text(
                        text = "${camera.roomName} — ${camera.cameraLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                      )
                    }

                    // Active period info or next period info
                    val active = liveStatus.activePeriod
                    if (active != null) {
                      Surface(
                        color = schoolColors.presentContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Column(
                          modifier = Modifier.fillMaxWidth().padding(10.dp),
                          verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                          Text(
                            text = "চলমান ক্লাস: ${active.slot.subject} (পিরিয়ড ${active.slot.periodNumber})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = schoolColors.onPresentContainer,
                          )
                          Text(
                            text = "শিক্ষক: ${active.slot.teacherName} • সময়: ${active.slot.timeRange} (বাকি ${active.remainingMinutes} মিঃ)",
                            style = MaterialTheme.typography.bodySmall,
                            color = schoolColors.onPresentContainer,
                          )
                        }
                      }
                    } else if (liveStatus.nextPeriod != null) {
                      val next = liveStatus.nextPeriod
                      Text(
                        text = "পরবর্তী ক্লাস: ${next.slot.subject} — ${next.slot.teacherName} (${next.slot.timeRange}, আর ${next.startsInMinutes} মিঃ)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    } else {
                      Text(
                        text = "এই মুহূর্তে নির্ধারিত পিরিয়ড চলমান নেই।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    liveStatus.todayTopic?.let { topic ->
                      Text(
                        text = "আজকের পাঠ: ${topic.subject} — ${topic.lessonTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    if (camera.schoolClass in SCHOOL_CLASSES && liveStatus.totalClassStudents > 0) {
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text =
                            if (liveStatus.attendanceMarkedToday)
                              "ক্লাসে উপস্থিত: ${liveStatus.presentCount} • দেরি: ${liveStatus.lateCount} • অনুপস্থিত: ${liveStatus.absentCount}"
                            else "মোট শিক্ষার্থী: ${liveStatus.totalClassStudents} জন (আজকের হাজিরা এখনো দেওয়া হয়নি)",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }

                    if (camera.statusNote.isNotBlank()) {
                      Text(
                        text = camera.statusNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Button(
                        onClick = { watchingCameraStatus = liveStatus },
                        enabled = camera.isOnline,
                        modifier =
                          Modifier.weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("watch_cctv_btn_${camera.id}"),
                        shape = RoundedCornerShape(12.dp),
                      ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                          text = if (camera.streamUrl.isNotBlank()) "লাইভ ক্যামেরা দেখুন" else "রুম লাইভ অবস্থা",
                          maxLines = 1,
                        )
                      }

                      FilledTonalButton(
                        onClick = { rosterDialogStatus = liveStatus },
                        modifier =
                          Modifier.weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("who_in_class_btn_${camera.id}"),
                        shape = RoundedCornerShape(12.dp),
                      ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("কে ক্লাসে আছে", maxLines = 1)
                      }

                      if (isAdmin) {
                        IconButton(
                          onClick = {
                            editingCamera = camera
                            showCameraForm = true
                          },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা করুন")
                        }
                        IconButton(
                          onClick = { cameraToDelete = camera },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "মুছে ফেলুন",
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

  if (isStaff && showOnlineForm) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { showOnlineForm = false }, sheetState = sheetState) {
      OnlineClassFormSheet(
        initial = editingSession,
        defaultTeacherName = defaultTeacherName,
        isBusy = isBusy,
        onSave = { cls, sub, title, teacher, url, date, time, liveNow ->
          onSaveOnlineClass(editingSession?.id, cls, sub, title, teacher, url, date, time, liveNow) {
            showOnlineForm = false
          }
        },
        onCancel = { showOnlineForm = false },
      )
    }
  }

  if (isStaff && showRecordedForm) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { showRecordedForm = false }, sheetState = sheetState) {
      RecordedVideoFormSheet(
        initial = editingVideo,
        defaultTeacherName = defaultTeacherName,
        isBusy = isBusy,
        onSave = { cls, sub, title, desc, teacher, videoUrl, thumbB64, videoB64, localRef, durLabel, recDate ->
          onSaveRecordedClass(
            editingVideo?.id,
            cls,
            sub,
            title,
            desc,
            teacher,
            videoUrl,
            thumbB64,
            videoB64,
            localRef,
            durLabel,
            recDate,
          ) {
            showRecordedForm = false
          }
        },
        onFeedback = onFeedback,
        onCancel = { showRecordedForm = false },
      )
    }
  }

  if (isAdmin && showCameraForm) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { showCameraForm = false }, sheetState = sheetState) {
      ClassroomCameraFormSheet(
        initial = editingCamera,
        isBusy = isBusy,
        onSave = { roomNo, roomName, cls, label, streamUrl, online, note ->
          onSaveCamera(editingCamera?.id, roomNo, roomName, cls, label, streamUrl, online, note) {
            showCameraForm = false
          }
        },
        onCancel = { showCameraForm = false },
      )
    }
  }

  sessionToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { sessionToDelete = null },
      title = { Text("অনলাইন ক্লাস মুছবেন?") },
      text = { Text("'${target.title}' (শ্রেণি ${target.schoolClass}) তালিকা থেকে মুছে ফেলতে চান?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteOnlineClass(target.id)
            sessionToDelete = null
          }
        ) {
          Text("মুছুন", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { sessionToDelete = null }) { Text("বাতিল") }
      },
    )
  }

  videoToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { videoToDelete = null },
      title = { Text("রেকর্ড ভিডিও মুছবেন?") },
      text = { Text("'${target.title}' (শ্রেণি ${target.schoolClass}) রেকর্ড ক্লাস থেকে মুছে ফেলতে চান?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteRecordedClass(target.id)
            videoToDelete = null
          }
        ) {
          Text("মুছুন", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { videoToDelete = null }) { Text("বাতিল") }
      },
    )
  }

  cameraToDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { cameraToDelete = null },
      title = { Text("রুম সিসি ক্যামেরা মুছবেন?") },
      text = { Text("'${target.roomNumber} (${target.roomName})' তালিকা থেকে মুছে ফেলতে চান?") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteCamera(target.id)
            cameraToDelete = null
          }
        ) {
          Text("মুছুন", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { cameraToDelete = null }) { Text("বাতিল") }
      },
    )
  }

  watchingCameraStatus?.let { status ->
    RoomCameraViewerDialog(
      status = status,
      onOpenExternal = { url -> openExternalUrlSafely(context, url, onFeedback) },
      onDismiss = { watchingCameraStatus = null },
    )
  }

  rosterDialogStatus?.let { status ->
    WhoIsInClassDialog(
      status = status,
      isStaff = isStaff,
      onDismiss = { rosterDialogStatus = null },
    )
  }

  playingVideoPair?.let { (video, uri) ->
    InAppVideoPlayerDialog(
      video = video,
      uri = uri,
      onDismiss = { playingVideoPair = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineClassFormSheet(
  initial: OnlineClassSession?,
  defaultTeacherName: String,
  isBusy: Boolean,
  onSave: (
    schoolClass: String,
    subject: String,
    title: String,
    teacherName: String,
    meetingUrl: String,
    scheduledDate: String,
    timeRange: String,
    liveNow: Boolean,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val keyPrefix = initial?.id ?: "new_online"
  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initial?.schoolClass ?: "৬") }
  var subject by rememberSaveable(keyPrefix) { mutableStateOf(initial?.subject ?: "") }
  var title by rememberSaveable(keyPrefix) { mutableStateOf(initial?.title ?: "") }
  var teacherName by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.teacherName?.ifBlank { defaultTeacherName } ?: defaultTeacherName)
  }
  var meetingUrl by rememberSaveable(keyPrefix) { mutableStateOf(initial?.meetingUrl ?: "") }
  var scheduledDate by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.scheduledDate?.ifBlank { SchoolFormatters.todayIsoDate() } ?: SchoolFormatters.todayIsoDate())
  }
  var timeRange by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.timeRange?.ifBlank { "সকাল ১০:০০ - ১০:৪৫" } ?: "সকাল ১০:০০ - ১০:৪৫")
  }
  var liveNow by rememberSaveable(keyPrefix) { mutableStateOf(initial?.liveNow ?: true) }
  var classExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "নতুন অনলাইন ভিডিও ক্লাস" else "অনলাইন ক্লাস সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    ExposedDropdownMenuBox(expanded = classExpanded, onExpandedChange = { classExpanded = it }) {
      OutlinedTextField(
        value = "শ্রেণি $schoolClass",
        onValueChange = {},
        readOnly = true,
        label = { Text("শ্রেণি*") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
      )
      ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
        SCHOOL_CLASSES.forEach { cls ->
          DropdownMenuItem(
            text = { Text("শ্রেণি $cls") },
            onClick = {
              schoolClass = cls
              classExpanded = false
            },
          )
        }
      }
    }

    OutlinedTextField(
      value = subject,
      onValueChange = { subject = it },
      label = { Text("বিষয়* (যেমন: গণিত, বিজ্ঞান)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("online_class_subject_input"),
    )

    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("ক্লাসের শিরোনাম*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("online_class_title_input"),
    )

    OutlinedTextField(
      value = teacherName,
      onValueChange = { teacherName = it },
      label = { Text("শিক্ষকের নাম*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = meetingUrl,
      onValueChange = { meetingUrl = it },
      label = { Text("ভিডিও ক্লাসের HTTPS লিংক* (Meet / Zoom)") },
      placeholder = { Text("https://meet.google.com/abc-defg-hij") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("online_class_url_input"),
    )

    DateSelectorField(
      label = "ক্লাসের তারিখ*",
      dateIso = scheduledDate,
      onDateSelected = { scheduledDate = it },
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = timeRange,
      onValueChange = { timeRange = it },
      label = { Text("ক্লাসের সময়") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("এখনই লাইভ চলছে হিসেবে দেখান", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = liveNow, onCheckedChange = { liveNow = it })
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = { onSave(schoolClass, subject, title, teacherName, meetingUrl, scheduledDate, timeRange, liveNow) },
        enabled = !isBusy,
        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("save_online_class_btn"),
      ) {
        Text("প্রকাশ করুন")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordedVideoFormSheet(
  initial: RecordedClassVideo?,
  defaultTeacherName: String,
  isBusy: Boolean,
  onSave: (
    schoolClass: String,
    subject: String,
    title: String,
    description: String,
    teacherName: String,
    videoUrl: String,
    thumbnailBase64: String,
    videoBase64: String,
    localFileRef: String,
    durationLabel: String,
    recordedDate: String,
  ) -> Unit,
  onFeedback: (String) -> Unit,
  onCancel: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val keyPrefix = initial?.id ?: "new_rec"

  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initial?.schoolClass ?: "৬") }
  var subject by rememberSaveable(keyPrefix) { mutableStateOf(initial?.subject ?: "") }
  var title by rememberSaveable(keyPrefix) { mutableStateOf(initial?.title ?: "") }
  var description by rememberSaveable(keyPrefix) { mutableStateOf(initial?.description ?: "") }
  var teacherName by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.teacherName?.ifBlank { defaultTeacherName } ?: defaultTeacherName)
  }
  var videoUrl by rememberSaveable(keyPrefix) { mutableStateOf(initial?.videoUrl ?: "") }
  var thumbnailBase64 by rememberSaveable(keyPrefix) { mutableStateOf(initial?.thumbnailBase64 ?: "") }
  var videoBase64 by rememberSaveable(keyPrefix) { mutableStateOf(initial?.videoBase64 ?: "") }
  var localFileRef by rememberSaveable(keyPrefix) { mutableStateOf(initial?.localFileRef ?: "") }
  var durationLabel by rememberSaveable(keyPrefix) { mutableStateOf(initial?.durationLabel ?: "") }
  var recordedDate by rememberSaveable(keyPrefix) {
    mutableStateOf(initial?.recordedDate?.ifBlank { SchoolFormatters.todayIsoDate() } ?: SchoolFormatters.todayIsoDate())
  }
  var pickStatusText by remember(keyPrefix) { mutableStateOf("") }
  var isProcessingVideo by remember { mutableStateOf(false) }
  var classExpanded by remember { mutableStateOf(false) }

  val videoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          isProcessingVideo = true
          pickStatusText = "ভিডিও প্রস্তুত ও থাম্বনেইল তৈরি হচ্ছে..."
          val picked = MediaDocumentHelper.savePickedVideoToAppStorage(context, uri)
          isProcessingVideo = false
          if (picked != null) {
            localFileRef = picked.localFileRef
            thumbnailBase64 = picked.thumbnailBase64
            videoBase64 = picked.videoBase64
            durationLabel = picked.durationLabel
            if (title.isBlank()) {
              title = picked.fileName.substringBeforeLast('.')
            }
            pickStatusText =
              if (picked.syncedDirectlyToCloud) {
                "নির্বাচিত: ${picked.fileName} (${picked.durationLabel}) — সরাসরি ক্লাউডে সিঙ্ক হবে।"
              } else {
                "নির্বাচিত: ${picked.fileName} (${picked.durationLabel}) — বড় ভিডিও হওয়ায় সকল শিক্ষার্থীর জন্য নিচে Google Drive / YouTube HTTPS লিংকও যোগ করুন।"
              }
          } else {
            pickStatusText = ""
            onFeedback("ভিডিও ফাইলটি পড়া যায়নি। অনুগ্রহ করে MP4 বা অন্য বৈধ ভিডিও বেছে নিন।")
          }
        }
      }
    }

  val previewThumb = remember(thumbnailBase64) { MediaDocumentHelper.decodeBase64ToBitmap(thumbnailBase64) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "রেকর্ড ক্লাস ভিডিও আপলোড" else "রেকর্ড ভিডিও সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    ExposedDropdownMenuBox(expanded = classExpanded, onExpandedChange = { classExpanded = it }) {
      OutlinedTextField(
        value = "শ্রেণি $schoolClass",
        onValueChange = {},
        readOnly = true,
        label = { Text("শ্রেণি*") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
      )
      ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
        SCHOOL_CLASSES.forEach { cls ->
          DropdownMenuItem(
            text = { Text("শ্রেণি $cls") },
            onClick = {
              schoolClass = cls
              classExpanded = false
            },
          )
        }
      }
    }

    OutlinedTextField(
      value = subject,
      onValueChange = { subject = it },
      label = { Text("বিষয়*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("recorded_subject_input"),
    )

    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("ক্লাসের শিরোনাম / অধ্যায়*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("recorded_title_input"),
    )

    OutlinedTextField(
      value = teacherName,
      onValueChange = { teacherName = it },
      label = { Text("শিক্ষকের নাম*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    FilledTonalButton(
      onClick = {
        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
      },
      enabled = !isProcessingVideo && !isBusy,
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("pick_recorded_video_btn"),
      shape = RoundedCornerShape(12.dp),
    ) {
      Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text("ফোন থেকে ক্লাস ভিডিও আপলোড করুন")
    }

    if (isProcessingVideo) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Text(pickStatusText, style = MaterialTheme.typography.bodySmall)
      }
    } else if (pickStatusText.isNotBlank()) {
      Text(
        text = pickStatusText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    if (previewThumb != null) {
      Image(
        bitmap = previewThumb.asImageBitmap(),
        contentDescription = "ভিডিও থাম্বনেইল",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)),
      )
    }

    OutlinedTextField(
      value = videoUrl,
      onValueChange = { videoUrl = it },
      label = { Text("ক্লাউড ভিডিও HTTPS লিংক (YouTube / Google Drive / MP4)") },
      placeholder = { Text("https://youtu.be/... বা https://drive.google.com/...") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("recorded_video_url_input"),
    )

    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("সংক্ষিপ্ত বিবরণ / বাড়ির কাজ") },
      minLines = 2,
      maxLines = 4,
      modifier = Modifier.fillMaxWidth(),
    )

    DateSelectorField(
      label = "রেকর্ডের তারিখ",
      dateIso = recordedDate,
      onDateSelected = { recordedDate = it },
      modifier = Modifier.fillMaxWidth(),
    )

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          onSave(
            schoolClass,
            subject,
            title,
            description,
            teacherName,
            videoUrl,
            thumbnailBase64,
            videoBase64,
            localFileRef,
            durationLabel,
            recordedDate,
          )
        },
        enabled = !isBusy && !isProcessingVideo,
        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("save_recorded_video_btn"),
      ) {
        Text("ভিডিও সংরক্ষণ করুন")
      }
    }
  }
}

@Composable
private fun InAppVideoPlayerDialog(
  video: RecordedClassVideo,
  uri: Uri,
  onDismiss: () -> Unit,
) {
  var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

  DisposableEffect(uri) {
    onDispose {
      runCatching { videoViewRef?.stopPlayback() }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(0.95f),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = video.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "শ্রেণি ${video.schoolClass} • ${video.subject} • ${video.teacherName}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
          }
        }

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(240.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color.Black),
        ) {
          AndroidView(
            modifier = Modifier.fillMaxSize().testTag("recorded_video_player_view"),
            factory = { ctx ->
              VideoView(ctx).apply {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(uri)
                setOnPreparedListener { mp ->
                  mp.isLooping = false
                  start()
                }
                videoViewRef = this
              }
            },
          )
        }

        if (video.description.isNotBlank()) {
          Text(
            text = video.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        ) {
          Text("বন্ধ করুন")
        }
      }
    }
  }
}

@Composable
private fun WhoIsInClassDialog(
  status: ClassroomLiveStatus,
  isStaff: Boolean,
  onDismiss: () -> Unit,
) {
  val cam = status.camera
  val active = status.activePeriod
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${cam.roomNumber} (${cam.roomName}) — কে ক্লাসে আছে") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (active != null) {
          Text(
            text = "চলমান ক্লাস: ${active.slot.subject} • শিক্ষক: ${active.slot.teacherName} (পিরিয়ড ${active.slot.periodNumber}, ${active.slot.timeRange})",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        } else {
          Text(
            text = "এই মুহূর্তে নির্ধারিত পিরিয়ডের ক্লাস চলছে না।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        status.todayTopic?.let { topic ->
          Text(
            text = "আজকের পাঠ শিরোনাম: ${topic.lessonTitle}",
            style = MaterialTheme.typography.bodySmall,
          )
        }

        HorizontalDivider()

        if (!isStaff) {
          Text(
            text =
              if (status.attendanceMarkedToday)
                "আজকের সারসংক্ষেপ: উপস্থিত ${status.presentCount} জন • দেরি ${status.lateCount} জন • অনুপস্থিত ${status.absentCount} জন।"
              else "এই কক্ষের মোট শিক্ষার্থী সংখ্যা: ${status.totalClassStudents} জন।",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "শিক্ষার্থীদের ব্যক্তিগত গোপনীয়তার জন্য অন্য শিক্ষার্থীদের নামের পূর্ণ তালিকা শুধুমাত্র অনুমোদিত শিক্ষক ও এডমিনের জন্য দৃশ্যমান।",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else if (cam.schoolClass !in SCHOOL_CLASSES) {
          Text(
            text = "এটি সাধারণ/ল্যাব কক্ষ — নির্দিষ্ট কোনো একক শ্রেণির তালিকা যুক্ত নয়।",
            style = MaterialTheme.typography.bodySmall,
          )
        } else if (!status.attendanceMarkedToday) {
          Text(
            text = "শ্রেণি ${cam.schoolClass}-এর মোট শিক্ষার্থী: ${status.totalClassStudents} জন। আজকের হাজিরা এখনো সংরক্ষিত হয়নি।",
            style = MaterialTheme.typography.bodySmall,
          )
        } else {
          Text(
            text = "ক্লাসে উপস্থিত (${status.presentStudents.size} জন):",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          if (status.presentStudents.isEmpty()) {
            Text("কেউ উপস্থিত নেই", style = MaterialTheme.typography.bodySmall)
          } else {
            status.presentStudents.forEach { st ->
              Text("• রোল ${st.roll} — ${st.name}", style = MaterialTheme.typography.bodySmall)
            }
          }

          if (status.lateStudents.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "দেরিতে উপস্থিত (${status.lateStudents.size} জন):",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            status.lateStudents.forEach { st ->
              Text("• রোল ${st.roll} — ${st.name}", style = MaterialTheme.typography.bodySmall)
            }
          }

          if (status.absentStudents.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "অনুপস্থিত (${status.absentStudents.size} জন):",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.error,
            )
            status.absentStudents.forEach { st ->
              Text("• রোল ${st.roll} — ${st.name}", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("ঠিক আছে") }
    },
  )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RoomCameraViewerDialog(
  status: ClassroomLiveStatus,
  onOpenExternal: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val cam = status.camera
  val active = status.activePeriod
  val url = cam.streamUrl.trim()
  val isSafeUrl = url.isNotEmpty() && SchoolWebsiteSecurity.isSafePublicHttpsUrl(url)
  val isDirectVideo =
    isSafeUrl &&
      (url.endsWith(".m3u8", ignoreCase = true) ||
        url.endsWith(".mp4", ignoreCase = true) ||
        url.endsWith(".webm", ignoreCase = true))

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(0.95f),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${cam.roomNumber} — ${cam.roomName}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (active != null) "চলমান ক্লাস: ${active.slot.subject} (${active.slot.teacherName})"
                else "এই মুহূর্তে নির্ধারিত ক্লাস চলছে না",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
          }
        }

        if (!isSafeUrl) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text = "এই কক্ষে এখনো নিরাপদ HTTPS ক্যামেরা লিংক যুক্ত করা হয়নি",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "এডমিন সম্পাদনা বাটনে গিয়ে কক্ষের IP ক্যামেরার নিরাপদ https:// লাইভ স্ট্রিম বা পোর্টাল লিংক যুক্ত করলে সরাসরি এখান থেকেই দেখা যাবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else if (isDirectVideo) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black),
          ) {
            AndroidView(
              modifier = Modifier.fillMaxSize(),
              factory = { ctx ->
                VideoView(ctx).apply {
                  val controller = MediaController(ctx)
                  controller.setAnchorView(this)
                  setMediaController(controller)
                  setVideoURI(Uri.parse(url))
                  setOnPreparedListener { it.start() }
                }
              },
            )
          }
        } else {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black),
          ) {
            AndroidView(
              modifier = Modifier.fillMaxSize(),
              factory = { ctx ->
                WebView(ctx).apply {
                  settings.javaScriptEnabled = true
                  settings.domStorageEnabled = true
                  settings.allowFileAccess = false
                  settings.allowContentAccess = false
                  settings.javaScriptCanOpenWindowsAutomatically = false
                  webViewClient =
                    object : WebViewClient() {
                      override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                      ): Boolean {
                        val target = request?.url?.toString().orEmpty()
                        return !SchoolWebsiteSecurity.isSafePublicHttpsUrl(target)
                      }
                    }
                  loadUrl(url)
                }
              },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (isSafeUrl) {
            FilledTonalButton(
              onClick = { onOpenExternal(url) },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Text("ব্রাউজারে খুলুন")
            }
          }
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Text("বন্ধ করুন")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassroomCameraFormSheet(
  initial: ClassroomCameraFeed?,
  isBusy: Boolean,
  onSave: (
    roomNumber: String,
    roomName: String,
    schoolClass: String,
    cameraLabel: String,
    streamUrl: String,
    isOnline: Boolean,
    statusNote: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val keyPrefix = initial?.id ?: "new_cam"
  var roomNumber by rememberSaveable(keyPrefix) { mutableStateOf(initial?.roomNumber ?: "") }
  var roomName by rememberSaveable(keyPrefix) { mutableStateOf(initial?.roomName ?: "") }
  var schoolClass by rememberSaveable(keyPrefix) { mutableStateOf(initial?.schoolClass ?: "৬") }
  var cameraLabel by rememberSaveable(keyPrefix) { mutableStateOf(initial?.cameraLabel ?: "Room HD IP Camera") }
  var streamUrl by rememberSaveable(keyPrefix) { mutableStateOf(initial?.streamUrl ?: "") }
  var isOnline by rememberSaveable(keyPrefix) { mutableStateOf(initial?.isOnline ?: true) }
  var statusNote by rememberSaveable(keyPrefix) { mutableStateOf(initial?.statusNote ?: "") }
  var classExpanded by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = if (initial == null) "নতুন রুম সিসি ক্যামেরা" else "রুম সিসি ক্যামেরা সম্পাদনা",
      style = MaterialTheme.typography.titleLarge,
    )

    OutlinedTextField(
      value = roomNumber,
      onValueChange = { roomNumber = it },
      label = { Text("কক্ষ নম্বর*") },
      placeholder = { Text("যেমন কক্ষ ৬") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("camera_room_number_input"),
    )

    OutlinedTextField(
      value = roomName,
      onValueChange = { roomName = it },
      label = { Text("কক্ষের নাম*") },
      placeholder = { Text("যেমন ষষ্ঠ শ্রেণি কক্ষ") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("camera_room_name_input"),
    )

    ExposedDropdownMenuBox(expanded = classExpanded, onExpandedChange = { classExpanded = it }) {
      OutlinedTextField(
        value = if (schoolClass == "all") "সকল / ল্যাব কক্ষ" else "শ্রেণি $schoolClass",
        onValueChange = {},
        readOnly = true,
        label = { Text("সংশ্লিষ্ট শ্রেণি*") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
      )
      ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
        SCHOOL_CLASSES.forEach { cls ->
          DropdownMenuItem(
            text = { Text("শ্রেণি $cls") },
            onClick = {
              schoolClass = cls
              classExpanded = false
            },
          )
        }
        DropdownMenuItem(
          text = { Text("সকল / ল্যাব কক্ষ") },
          onClick = {
            schoolClass = "all"
            classExpanded = false
          },
        )
      }
    }

    OutlinedTextField(
      value = cameraLabel,
      onValueChange = { cameraLabel = it },
      label = { Text("ক্যামেরার বিবরণ*") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
      value = streamUrl,
      onValueChange = { streamUrl = it },
      label = { Text("নিরাপদ HTTPS লাইভ স্ট্রিম / ক্যামেরা পোর্টাল লিংক") },
      placeholder = { Text("https://... (.m3u8 / .mp4 / HTTPS viewer)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("camera_stream_url_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(6.dp))
        Text("ক্যামেরা সক্রিয় / অনলাইন", style = MaterialTheme.typography.bodyMedium)
      }
      Switch(checked = isOnline, onCheckedChange = { isOnline = it })
    }

    OutlinedTextField(
      value = statusNote,
      onValueChange = { statusNote = it },
      label = { Text("অতিরিক্ত মন্তব্য (ঐচ্ছিক)") },
      minLines = 2,
      maxLines = 3,
      modifier = Modifier.fillMaxWidth(),
    )

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TextButton(onClick = onCancel, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          onSave(roomNumber, roomName, schoolClass, cameraLabel, streamUrl, isOnline, statusNote)
        },
        enabled = !isBusy,
        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("save_camera_btn"),
      ) {
        Text("সংরক্ষণ করুন")
      }
    }
  }
}
