package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.CachedClassRoutineSlot
import com.example.data.LiveRoutineSnapshot
import com.example.data.SchoolFormatters
import com.example.notifications.DuePeriodSummary
import com.example.ui.theme.LocalSchoolColors
import kotlin.math.roundToInt

@Composable
fun FloatingPeriodAlertOverlay(
  alert: DuePeriodSummary?,
  todayIso: String,
  isStaff: Boolean = true,
  isPositionedTop: Boolean = true,
  onTogglePosition: () -> Unit = {},
  onTakeAttendance: (targetClass: String) -> Unit,
  onViewRoutine: () -> Unit,
  onDismiss: (token: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val schoolColors = LocalSchoolColors.current

  AnimatedVisibility(
    visible = alert != null,
    enter =
      slideInVertically(
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        initialOffsetY = { if (isPositionedTop) -it else it },
      ) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { if (isPositionedTop) -it else it }) + fadeOut(),
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    if (alert != null) {
      val token = alert.tokenForDate(todayIso)
      val myPrimary = alert.mySlots.firstOrNull()
      val timingText =
        when {
          alert.minutesUntilStart > 0 -> "${alert.minutesUntilStart} মিনিট পর শুরু"
          alert.minutesUntilStart == 0 -> "এখন ক্লাস শুরু"
          else -> "চলমান ক্লাস পিরিয়ড"
        }

      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = Modifier.fillMaxWidth().testTag("floating_period_alert_card"),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 480.dp)
              .verticalScroll(rememberScrollState())
              .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.padding(8.dp),
                )
              }
              Spacer(Modifier.width(10.dp))
              Column {
                Text(
                  text = "পিরিয়ড ${alert.periodNumber} • $timingText",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "ক্লাস শুরুর সময়: ${alert.timeRange}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onTogglePosition,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("move_floating_alert_pos_btn"),
              ) {
                Icon(
                  imageVector =
                    if (isPositionedTop) Icons.Rounded.ArrowDownward
                    else Icons.Rounded.ArrowUpward,
                  contentDescription =
                    if (isPositionedTop) "নোটিফিকেশন নিচে নিন"
                    else "নোটিফিকেশন উপরে নিন",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              IconButton(
                onClick = { onDismiss(token) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("dismiss_floating_alert_btn"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "বিজ্ঞপ্তি বন্ধ করুন",
                )
              }
            }
          }

          if (myPrimary != null) {
            Surface(
              color = schoolColors.presentContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "আপনার নির্ধারিত ক্লাস এখন শুরু হচ্ছে:",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = schoolColors.onPresentContainer,
                )
                Text(
                  text =
                    buildString {
                      append("${SchoolFormatters.formatClassLabel(myPrimary.schoolClass)} • ${myPrimary.subject}")
                      if (myPrimary.room.isNotBlank()) append(" • কক্ষ ${myPrimary.room}")
                    },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = schoolColors.onPresentContainer,
                )
              }
            }
          }

          // Section 1: Current Period — কার ক্লাস কখন শুরু
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "কার ক্লাস কখন শুরু (পিরিয়ড ${alert.periodNumber} • ${alert.timeRange}):",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            alert.allSlots.forEach { slot ->
              FloatingSlotRow(
                slot = slot,
                highlight = slot in alert.mySlots,
                highlightLabel = "আপনার ক্লাস",
              )
            }
          }

          // Section 2: Next Period — পরবর্তীতে কার ক্লাস আছে
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth().testTag("floating_next_period_section"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (alert.nextPeriodSlots.isNotEmpty()) {
                val nextTime =
                  alert.nextPeriodSlots.firstOrNull { it.timeRange.isNotBlank() }?.timeRange.orEmpty()
                val nextPeriodNo = alert.nextPeriodSlots.first().periodNumber
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Column {
                    Text(
                      text = "পরবর্তীতে কার ক্লাস আছে (পিরিয়ড $nextPeriodNo)",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.secondary,
                    )
                    if (nextTime.isNotBlank()) {
                      Text(
                        text = "শুরুর সময়: $nextTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
                alert.nextPeriodSlots.forEach { nextSlot ->
                  FloatingSlotRow(
                    slot = nextSlot,
                    highlight = false,
                    highlightLabel = null,
                  )
                }
              } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = "পরবর্তীতে আজ আর কোনো পিরিয়ড নির্ধারিত নেই।",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (isStaff) {
              Button(
                onClick = {
                  val targetCls =
                    myPrimary?.schoolClass ?: alert.allSlots.firstOrNull()?.schoolClass ?: "৬"
                  onDismiss(token)
                  onTakeAttendance(targetCls)
                },
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("floating_take_attendance_btn"),
                shape = RoundedCornerShape(10.dp),
              ) {
                Icon(
                  Icons.Rounded.AssignmentTurnedIn,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("হাজিরা নিন", maxLines = 1)
              }
            }
            OutlinedButton(
              onClick = {
                onDismiss(token)
                onViewRoutine()
              },
              modifier =
                Modifier.weight(if (isStaff) 0.9f else 1f)
                  .minimumInteractiveComponentSize()
                  .testTag("floating_view_routine_btn"),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text("পুরো রুটিন", maxLines = 1)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FloatingSlotRow(
  slot: CachedClassRoutineSlot,
  highlight: Boolean,
  highlightLabel: String? = null,
) {
  Surface(
    color =
      if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
      else MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(10.dp),
    border =
      BorderStroke(
        width = if (highlight) 1.dp else 0.75.dp,
        color =
          if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = slot.teacherName.ifBlank { "শিক্ষক নির্ধারিত নয়" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (highlight && !highlightLabel.isNullOrBlank()) {
            StatusBadge(
              text = highlightLabel,
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            )
          }
        }
        Text(
          text =
            buildString {
              append(slot.subject)
              if (slot.timeRange.isNotBlank()) append(" • ${slot.timeRange}")
              if (slot.room.isNotBlank()) append(" • কক্ষ ${slot.room}")
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(8.dp))
      StatusBadge(
        text = SchoolFormatters.formatClassLabel(slot.schoolClass),
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
  }
}

@Composable
fun LiveFloatingRoutineBanner(
  snapshot: LiveRoutineSnapshot,
  onOpenFullRoutine: () -> Unit,
  isPositionedTop: Boolean = false,
  onTogglePosition: () -> Unit = {},
  offsetX: Float = 0f,
  offsetY: Float = 0f,
  onDragBy: (Float, Float) -> Unit = { _, _ -> },
  onDragFinished: () -> Unit = {},
  onResetPosition: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  if (snapshot.todayAllCount == 0 && snapshot.activeNow.isEmpty() && snapshot.upcomingNext.isEmpty()) {
    return
  }
  val schoolColors = LocalSchoolColors.current
  var expanded by rememberSaveable { mutableStateOf(false) }
  val isLive = snapshot.activeNow.isNotEmpty()
  val displayList = if (isLive) snapshot.activeNow else snapshot.upcomingNext
  val headSlot = displayList.firstOrNull()?.slot
  val hasCustomOffset = offsetX != 0f || offsetY != 0f

  Card(
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
      ),
    border =
      BorderStroke(
        width = 1.2.dp,
        color = if (isLive) schoolColors.present else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    modifier =
      modifier
        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
        .fillMaxWidth()
        .pointerInput(Unit) {
          detectDragGestures(
            onDrag = { change, dragAmount ->
              change.consume()
              onDragBy(dragAmount.x, dragAmount.y)
            },
            onDragEnd = { onDragFinished() },
            onDragCancel = { onDragFinished() },
          )
        }
        .testTag("live_floating_routine_banner"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.DragIndicator,
            contentDescription = "সরাতে টানুন",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Surface(
            color = if (isLive) schoolColors.present else MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            modifier = Modifier.size(10.dp),
          ) {}
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                when {
                  isLive ->
                    "লাইভ ক্লাস (${snapshot.dayOfWeekBn} • পিরিয়ড ${headSlot?.periodNumber ?: ""})"
                  displayList.isNotEmpty() ->
                    "পরবর্তী ক্লাস (${snapshot.dayOfWeekBn} • পিরিয়ড ${headSlot?.periodNumber ?: ""})"
                  else -> "আজকের রুটিন (${snapshot.dayOfWeekBn} • ${snapshot.todayAllCount}টি ক্লাস)"
                },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (isLive) schoolColors.present else MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                when {
                  isLive ->
                    snapshot.activeNow.joinToString(" | ") { info ->
                      "${SchoolFormatters.formatClassLabel(info.slot.schoolClass)}: ${info.slot.subject} (${info.slot.teacherName.ifBlank { "শিক্ষক" }})"
                    }
                  displayList.isNotEmpty() ->
                    displayList.joinToString(" | ") { info ->
                      "${SchoolFormatters.formatClassLabel(info.slot.schoolClass)}: ${info.slot.subject} (${info.slot.teacherName.ifBlank { "শিক্ষক" }}) • ${info.slot.timeRange}"
                    }
                  else -> "আজকের নির্ধারিত পিরিয়ডসমূহ সম্পন্ন হয়েছে"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(onClick = onOpenFullRoutine) {
            Text("রুটিন", maxLines = 1)
          }
          if (hasCustomOffset) {
            IconButton(
              onClick = onResetPosition,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_live_routine_banner_pos_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = "মূল অবস্থানে নিন",
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          }
          IconButton(
            onClick = onTogglePosition,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("move_live_routine_banner_pos_btn"),
          ) {
            Icon(
              imageVector =
                if (isPositionedTop) Icons.Rounded.ArrowDownward
                else Icons.Rounded.ArrowUpward,
              contentDescription =
                if (isPositionedTop) "রুটিন ব্যানার নিচে নিন"
                else "রুটিন ব্যানার উপরে নিন",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_live_routine_banner_btn"),
          ) {
            Icon(
              imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
              contentDescription = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
            )
          }
        }
      }

      AnimatedVisibility(visible = expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (snapshot.activeNow.isNotEmpty()) {
            Text(
              text = "এখন চলমান ক্লাস (${snapshot.activeNow.first().slot.timeRange}):",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = schoolColors.present,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              snapshot.activeNow.forEach { info ->
                LivePeriodChip(info.slot, isNow = true)
              }
            }
          }
          if (snapshot.upcomingNext.isNotEmpty()) {
            Text(
              text = "পরবর্তীতে কার ক্লাস (${snapshot.upcomingNext.first().slot.timeRange}):",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.secondary,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              snapshot.upcomingNext.forEach { info ->
                LivePeriodChip(info.slot, isNow = false)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LivePeriodChip(
  slot: com.example.data.ClassRoutineSlot,
  isNow: Boolean,
) {
  val schoolColors = LocalSchoolColors.current
  Surface(
    color =
      if (isNow) schoolColors.presentContainer.copy(alpha = 0.65f)
      else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    shape = RoundedCornerShape(10.dp),
    border =
      BorderStroke(
        0.75.dp,
        if (isNow) schoolColors.present.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
      ),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
      Text(
        text = "${SchoolFormatters.formatClassLabel(slot.schoolClass)} • ${slot.subject}",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
      Text(
        text = "${slot.teacherName.ifBlank { "শিক্ষক" }} • ${slot.timeRange}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

