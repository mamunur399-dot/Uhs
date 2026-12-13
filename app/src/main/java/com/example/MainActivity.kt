package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.notifications.SchoolNotificationHelper
import com.example.security.AppCheckInitializer
import com.example.ui.AppContent
import com.example.ui.theme.SchoolTheme

class MainActivity : ComponentActivity() {
  private var deepLinkRoute by mutableStateOf<String?>(null)
  private var deepLinkAcademicsTab by mutableIntStateOf(0)
  private var deepLinkAttendanceClass by mutableStateOf<String?>(null)
  private var deepLinkNonce by mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AppCheckInitializer.configureAppCheck(this, intent)
    extractDeepLink(intent)
    enableEdgeToEdge()
    setContent {
      SchoolTheme {
        AppContent(
          deepLinkRoute = deepLinkRoute,
          deepLinkAcademicsTab = deepLinkAcademicsTab,
          deepLinkAttendanceClass = deepLinkAttendanceClass,
          deepLinkNonce = deepLinkNonce,
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractDeepLink(intent)
  }

  private fun extractDeepLink(intent: Intent?) {
    val route = intent?.getStringExtra(SchoolNotificationHelper.EXTRA_OPEN_ROUTE)
    if (!route.isNullOrBlank()) {
      deepLinkRoute = route
      deepLinkAcademicsTab = intent.getIntExtra(SchoolNotificationHelper.EXTRA_ACADEMICS_TAB, 0)
      deepLinkAttendanceClass = intent.getStringExtra(SchoolNotificationHelper.EXTRA_ATTENDANCE_CLASS)
      deepLinkNonce++
    }
  }
}
