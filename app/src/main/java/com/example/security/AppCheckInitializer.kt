package com.example.security

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

object AppCheckInitializer {
  private const val TAG = "AppCheckInit"
  private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
  private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
  private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
  private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

  @Volatile
  var isInitialized: Boolean = false
    private set

  @Volatile
  var activeProviderLabelBn: String = "প্রস্তুত হচ্ছে..."
    private set

  fun configureAppCheck(context: Context, intent: Intent? = null) {
    try {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      val app = FirebaseApp.getInstance()
      val persistenceKey = app.persistenceKey
      if (BuildConfig.DEBUG) {
        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
        if (!debugToken.isNullOrBlank()) {
          context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE,
          ).edit()
            .putString(DEBUG_SECRET_KEY, debugToken)
            .commit()
          Log.d(TAG, "Persisted App Check debug secret from launch intent.")
        } else {
          Log.w(TAG, "No FIREBASE_APPCHECK_DEBUG_TOKEN provided in intent; using default debug token store.")
        }
        Firebase.appCheck.installAppCheckProviderFactory(
          DebugAppCheckProviderFactory.getInstance()
        )
        activeProviderLabelBn = "Firebase App Check সক্রিয় (ডিবাগ ও রিলিজ reCAPTCHA)"
      } else {
        val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
        val siteKey = if (resId != 0) context.getString(resId).trim() else ""
        if (siteKey.isNotEmpty()) {
          Firebase.appCheck.installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
          )
          activeProviderLabelBn = "Firebase App Check (reCAPTCHA) সক্রিয়"
        } else {
          Firebase.appCheck.installAppCheckProviderFactory(
            PlayIntegrityAppCheckProviderFactory.getInstance()
          )
          activeProviderLabelBn = "Firebase App Check (Play Integrity) সক্রিয়"
        }
      }
      isInitialized = true
    } catch (e: Exception) {
      Log.e(TAG, "Failed to initialize Firebase App Check", e)
      isInitialized = false
      activeProviderLabelBn = "App Check যাচাইকরণ সতর্কতা"
    }
  }
}
