package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.BuiltQuestion
import com.example.model.ExamDifficulty
import com.example.model.QuestionJsonCodec
import com.example.model.QuestionType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class AiQuestionRepository {

  companion object {
    private const val TAG = "AiQuestionRepository"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
    private const val MAX_IMAGE_DIM_PX = 1280
    private const val MAX_BATCH_SIZE = 15

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
      "unavailable",
      "overloaded",
      "high demand",
      "resource exhausted",
      "resource_exhausted",
      "quota",
      "rate limit",
      "too many requests",
      "deadline exceeded",
    )
  }

  private val mcqItemSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "question" to Schema.string(description = "Concise MCQ question text"),
        "optK" to Schema.string(description = "Option ক text"),
        "optKh" to Schema.string(description = "Option খ text"),
        "optG" to Schema.string(description = "Option গ text"),
        "optGh" to Schema.string(description = "Option ঘ text"),
        "correctKey" to Schema.enumeration(listOf("ক", "খ", "গ", "ঘ"), description = "Correct MCQ key"),
      ),
    )
  }

  private val cqItemSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "stimulus" to Schema.string(description = "Creative question stimulus/stem paragraph"),
        "partK" to Schema.string(description = "CQ sub-question ক (knowledge, 1 mark)"),
        "partKh" to Schema.string(description = "CQ sub-question খ (comprehension, 2 marks)"),
        "partG" to Schema.string(description = "CQ sub-question গ (application, 3 marks)"),
        "partGh" to Schema.string(description = "CQ sub-question ঘ (higher order, 4 marks)"),
      ),
    )
  }

  private val mixedItemSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "type" to Schema.enumeration(listOf("cq", "mcq"), description = "Question type: cq or mcq"),
        "difficulty" to Schema.string(description = "Difficulty in Bangla: সহজ, মধ্যম, or কঠিন"),
        "stimulus" to Schema.string(description = "Creative question stimulus/stem paragraph for cq", nullable = true),
        "partK" to Schema.string(description = "CQ sub-question ক (knowledge, 1 mark)", nullable = true),
        "partKh" to Schema.string(description = "CQ sub-question খ (comprehension, 2 marks)", nullable = true),
        "partG" to Schema.string(description = "CQ sub-question গ (application, 3 marks)", nullable = true),
        "partGh" to Schema.string(description = "CQ sub-question ঘ (higher order, 4 marks)", nullable = true),
        "question" to Schema.string(description = "MCQ stem question text", nullable = true),
        "optK" to Schema.string(description = "MCQ option ক", nullable = true),
        "optKh" to Schema.string(description = "MCQ option খ", nullable = true),
        "optG" to Schema.string(description = "MCQ option গ", nullable = true),
        "optGh" to Schema.string(description = "MCQ option ঘ", nullable = true),
        "correctKey" to Schema.enumeration(listOf("ক", "খ", "গ", "ঘ"), description = "Correct MCQ option key"),
      ),
      optionalProperties = listOf(
        "stimulus", "partK", "partKh", "partG", "partGh",
        "question", "optK", "optKh", "optG", "optGh", "correctKey"
      ),
    )
  }

  private val mcqBatchSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "questions" to Schema.array(
          items = mcqItemSchema,
          description = "List of concise NCTB MCQ questions",
        )
      )
    )
  }

  private val cqBatchSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "questions" to Schema.array(
          items = cqItemSchema,
          description = "List of NCTB Creative Questions (CQ)",
        )
      )
    )
  }

  private val mixedBatchSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "questions" to Schema.array(
          items = mixedItemSchema,
          description = "List of generated or extracted NCTB exam questions",
        )
      )
    )
  }

  private fun structuredJsonConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = schema
    temperature = 0.4f
    maxOutputTokens = 8192
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private fun plainTextConfig(level: ThinkingLevel) = generationConfig {
    temperature = 0.35f
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryMcqModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig = structuredJsonConfig(mcqBatchSchema, ThinkingLevel.LOW),
    )
  }

  private val fallbackMcqModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig = structuredJsonConfig(mcqBatchSchema, ThinkingLevel.MINIMAL),
    )
  }

  private val primaryCqModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig = structuredJsonConfig(cqBatchSchema, ThinkingLevel.LOW),
    )
  }

  private val fallbackCqModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig = structuredJsonConfig(cqBatchSchema, ThinkingLevel.MINIMAL),
    )
  }

  private val primaryMixedModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig = structuredJsonConfig(mixedBatchSchema, ThinkingLevel.LOW),
    )
  }

  private val fallbackMixedModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig = structuredJsonConfig(mixedBatchSchema, ThinkingLevel.MINIMAL),
    )
  }

  private val primaryTopicModel by lazy {
    Firebase.ai.generativeModel(
      modelName = PRIMARY_MODEL,
      generationConfig = plainTextConfig(ThinkingLevel.LOW),
    )
  }

  private val fallbackTopicModel by lazy {
    Firebase.ai.generativeModel(
      modelName = FALLBACK_MODEL,
      generationConfig = plainTextConfig(ThinkingLevel.MINIMAL),
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    skipPrimary: Boolean = false,
    onFallbackTriggered: () -> Unit = {},
    block: suspend (GenerativeModel) -> T,
  ): T {
    if (skipPrimary) {
      return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
      onFallbackTriggered()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; falling back to $FALLBACK_MODEL", e)
      onFallbackTriggered()
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  private fun modelPairForTarget(targetType: String): Pair<GenerativeModel, GenerativeModel> =
    when (targetType) {
      "mcq" -> primaryMcqModel to fallbackMcqModel
      "cq" -> primaryCqModel to fallbackCqModel
      else -> primaryMixedModel to fallbackMixedModel
    }

  suspend fun generateQuestions(
    subject: String,
    className: String,
    difficulty: ExamDifficulty,
    targetType: String,
    topic: String,
    count: Int,
  ): Result<List<BuiltQuestion>> {
    val safeTotal = count.coerceIn(1, 30)
    val languageRule =
      if (subject.contains("ইংরেজি", ignoreCase = true) || subject.contains("English", ignoreCase = true)) {
        "English"
      } else {
        "Bangla (Unicode বাংলা, with accurate Unicode math/chemistry symbols like x², √, H₂O, H₂SO₄, →, ⇌)"
      }

    val typeGuidance =
      when (targetType) {
        "cq" -> "Only Creative Questions (stimulus + all 4 parts: partK, partKh, partG, partGh)."
        "mcq" -> "Only concise Multiple Choice Questions (question <= 18 words, optK..optGh <= 6 words each, correctKey strictly ক/খ/গ/ঘ)."
        else -> "Mix of Creative Questions (type='cq') and Multiple Choice Questions (type='mcq')."
      }

    val topicText = topic.trim().ifBlank { "Important NCTB Board Syllabus chapters for $subject" }
    val (primaryModel, fallbackModel) = modelPairForTarget(targetType)
    val maxBatch = if (targetType == "cq") 5 else MAX_BATCH_SIZE

    val chunks = buildList {
      var remaining = safeTotal
      var part = 1
      while (remaining > 0) {
        val batchCount = remaining.coerceAtMost(maxBatch)
        add(part to batchCount)
        remaining -= batchCount
        part++
      }
    }

    var useFallbackDirectly = false
    val accumulated = mutableListOf<BuiltQuestion>()
    for ((batchIndex, batchCount) in chunks) {
      val batchHint =
        if (chunks.size > 1) {
          val previousQuestions = accumulated.mapNotNull { it.question.ifBlank { it.stimulus }.takeIf { s -> s.isNotBlank() } }
          val avoidSummary =
            if (previousQuestions.isNotEmpty()) {
              "Do NOT repeat these topics: ${previousQuestions.take(15).joinToString(" | ") { it.take(45) }}"
            } else ""
          "\nBatch $batchIndex of ${chunks.size}: Generate $batchCount fresh unique questions. $avoidSummary"
        } else {
          ""
        }

      val prompt = when (targetType) {
        "mcq" -> """
You are a senior NCTB exam setter at Uttargram Dimukhi High School.
Create exactly $batchCount board-standard MCQs for Class: $className, Subject: $subject.
Topic: $topicText
Difficulty: ${difficulty.apiLabel}
Language: $languageRule.$batchHint
Keep each question crisp and each option (optK, optKh, optG, optGh) concise so all questions print cleanly on 1 A4 page. Set correctKey strictly to ক, খ, গ, or ঘ.
Return raw JSON matching the schema.
""".trimIndent()

        "cq" -> """
You are a senior NCTB exam setter at Uttargram Dimukhi High School.
Create exactly $batchCount Creative Questions (CQ) for Class: $className, Subject: $subject.
Topic: $topicText
Difficulty: ${difficulty.apiLabel}
Language: $languageRule.$batchHint
Each CQ must have a clear realistic stimulus and all 4 sub-questions: partK (ক-জ্ঞান ১), partKh (খ-অনুধাবন ২), partG (গ-প্রয়োগ ৩), partGh (ঘ-উচ্চতর দক্ষতা ৪).
Return raw JSON matching the schema.
""".trimIndent()

        else -> """
You are a senior NCTB exam setter at Uttargram Dimukhi High School.
Generate exactly $batchCount exam questions for Class: $className, Subject: $subject.
Topic / Chapter: $topicText
Difficulty Level: ${difficulty.apiLabel}
Question Type Requirement: $typeGuidance
Language: $languageRule.$batchHint
For 'cq' items fill stimulus, partK, partKh, partG, partGh. For 'mcq' items fill question, optK, optKh, optG, optGh, correctKey (ক/খ/গ/ঘ).
Set difficulty='${difficulty.labelBn}'. Return raw JSON matching the schema.
""".trimIndent()
      }

      val batchRes = executeStructuredModelRequest(
        primary = primaryModel,
        fallback = fallbackModel,
        expectedType = targetType,
        defaultDifficulty = difficulty.labelBn,
        skipPrimary = useFallbackDirectly,
        onFallbackTriggered = { useFallbackDirectly = true },
      ) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }

      if (batchRes.isFailure) {
        return if (accumulated.isNotEmpty()) {
          Result.success(accumulated)
        } else {
          batchRes
        }
      }
      accumulated += batchRes.getOrThrow()
    }

    return if (accumulated.isEmpty()) {
      Result.failure(IllegalStateException("তৈরিকৃত প্রশ্ন সঠিক ফরম্যাটে আসেনি। অনুগ্রহ করে আবার চেষ্টা করুন।"))
    } else {
      Result.success(accumulated)
    }
  }

  suspend fun extractQuestionsFromUri(
    context: Context,
    imageUri: Uri,
    subject: String,
    className: String,
    difficulty: ExamDifficulty,
    targetType: String,
  ): Result<List<BuiltQuestion>> {
    val bitmap = loadScaledBitmap(context, imageUri)
      ?: return Result.failure(IllegalStateException("ছবিটি পড়া যায়নি। অনুগ্রহ করে অন্য একটি স্পষ্ট ছবি নির্বাচন করুন।"))

    val typeGuidance =
      when (targetType) {
        "cq" -> "Create 1 or 2 Creative Questions (stimulus, partK, partKh, partG, partGh)."
        "mcq" -> "Create 3 Multiple Choice Questions (question, optK, optKh, optG, optGh, correctKey ক/খ/গ/ঘ)."
        else -> "Create 1 Creative Question (type='cq') and 2 Multiple Choice Questions (type='mcq')."
      }

    val languageRule =
      if (subject.contains("ইংরেজি", ignoreCase = true) || subject.contains("English", ignoreCase = true)) {
        "English"
      } else {
        "Bangla (বাংলা)"
      }

    val prompt = """
You are an expert Bangladeshi secondary school teacher for $subject ($className).
Analyze the attached image of a textbook page, handwritten note, or math/science problem.
Extract the problem content and create NCTB curriculum-aligned exam questions at ${difficulty.apiLabel} level.
Target output: $typeGuidance
Language: $languageRule with clear scientific/math notation (x², √, CO₂, H₂SO₄, →).
Return raw JSON matching the schema.
""".trimIndent()

    val requestContent = content {
      image(bitmap)
      text(prompt)
    }
    val (primaryModel, fallbackModel) = modelPairForTarget(targetType)

    return executeStructuredModelRequest(
      primary = primaryModel,
      fallback = fallbackModel,
      expectedType = targetType,
      defaultDifficulty = difficulty.labelBn,
    ) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(requestContent).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
        }
      }
      buffer.toString()
    }
  }

  suspend fun answerAcademicTopic(
    className: String,
    subject: String,
    topicTitle: String,
    details: String,
  ): Result<String> {
    val languageRule =
      if (subject.contains("ইংরেজি", ignoreCase = true) || subject.contains("English", ignoreCase = true)) {
        "Write explanations in clear English (with Bangla meaning of difficult terms where helpful for Bangladeshi students)."
      } else {
        "সহজ, স্পষ্ট ও প্রামাণ্য বাংলায় উত্তর লিখুন (প্রয়োজনে গাণিতিক চিহ্ন ও সূত্র যেমন x², √, H₂O, CO₂ ব্যবহার করুন)।"
      }

    val prompt = """
তুমি উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের একজন অভিজ্ঞ শিক্ষক (NCTB পাঠ্যক্রম)।
নিচের শ্রেণি, বিষয় ও পাঠ/সিলেবাসের বিষয়ে শিক্ষার্থীর জন্য সহজবোধ্য ও পূর্ণাঙ্গ সমাধান ও মূল সারসংক্ষেপ তৈরি করো:

শ্রেণি: ${SchoolFormatters.formatClassLabel(className)}
বিষয়: $subject
পাঠ / সিলেবাস টপিক: $topicTitle
${if (details.isNotBlank()) "অতিরিক্ত বিবরণ: $details" else ""}

নির্দেশনা:
$languageRule
উত্তরটি নিচের ধাপে সাজাও:
১. মূল ধারণা / সংজ্ঞা
২. ধাপে ধাপে ব্যাখ্যা বা গাণিতিক সমাধান / মূল পয়েন্ট
৩. পরীক্ষার জন্য গুরুত্বপূর্ণ ২টি সম্ভাব্য প্রশ্ন ও সংক্ষিপ্ত উত্তর
""".trimIndent()

    return try {
      val answerText = runWithFallback(primaryTopicModel, fallbackTopicModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }.trim()

      if (answerText.isBlank()) {
        Result.failure(IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।"))
      } else {
        Result.success(answerText)
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Topic answer timed out", e)
      Result.failure(IllegalStateException("AI উত্তর তৈরিতে সময় বেশি লেগেছে। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।"))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Topic answer failed", e)
      Result.failure(IllegalStateException(formatUserFriendlyAiError(e)))
    }
  }

  private fun formatUserFriendlyAiError(e: Exception): String {
    val msg = e.localizedMessage.orEmpty()
    val lower = msg.lowercase()
    return when {
      "app check" in lower || "403" in lower ->
        "Firebase App Check যাচাইকরণ বা অনুমতিতে সমস্যা হয়েছে (403)। অনুগ্রহ করে ইন্টারনেট সংযোগ ও সর্বশেষ অ্যাপ ভার্সন নিশ্চিত করুন।"
      "quota" in lower || "429" in lower || "resource" in lower ->
        "AI অনুরোধের সীমা সাময়িকভাবে পূর্ণ হয়েছে। কয়েক সেকেন্ড পর আবার চেষ্টা করুন।"
      "network" in lower || "unable to resolve host" in lower || "connect" in lower ->
        "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। নেটওয়ার্ক চালু করে আবার চেষ্টা করুন।"
      msg.isNotBlank() -> msg
      else -> "AI প্রশ্ন তৈরিতে সমস্যা হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
    }
  }

  private suspend fun executeStructuredModelRequest(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    expectedType: String,
    defaultDifficulty: String,
    skipPrimary: Boolean = false,
    onFallbackTriggered: () -> Unit = {},
    block: suspend (GenerativeModel) -> String,
  ): Result<List<BuiltQuestion>> {
    return try {
      val jsonText = runWithFallback(
        primary = primary,
        fallback = fallback,
        skipPrimary = skipPrimary,
        onFallbackTriggered = onFallbackTriggered,
      ) { model ->
        block(model)
      }.trim()

      if (jsonText.isBlank()) {
        return Result.failure(IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।"))
      }

      val parsed = QuestionJsonCodec.decodeQuestions(jsonText)
        .map { q ->
          val coercedType =
            when (expectedType) {
              "mcq" -> QuestionType.MCQ
              "cq" -> QuestionType.CQ
              else -> q.type
            }
          q.copy(
            type = coercedType,
            difficulty = q.difficulty.ifBlank { defaultDifficulty },
          )
        }
        .filter { q ->
          if (q.type == QuestionType.CQ) {
            q.stimulus.isNotBlank() && q.parts.k.isNotBlank()
          } else {
            q.question.isNotBlank() && q.optK.isNotBlank() && q.optKh.isNotBlank()
          }
        }
      if (parsed.isEmpty()) {
        Result.failure(IllegalStateException("তৈরিকৃত প্রশ্ন সঠিক ফরম্যাটে আসেনি। অনুগ্রহ করে আবার চেষ্টা করুন।"))
      } else {
        Result.success(parsed)
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Firebase AI question generation timed out", e)
      Result.failure(IllegalStateException("AI অনুরোধে সময় বেশি লেগেছে। প্রশ্ন সংখ্যা কমিয়ে বা ইন্টারনেট পরীক্ষা করে আবার চেষ্টা করুন।"))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Firebase AI question generation failed", e)
      Result.failure(IllegalStateException(formatUserFriendlyAiError(e)))
    }
  }

  private suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? =
    withContext(Dispatchers.IO) {
      runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return@runCatching null

        var sampleSize = 1
        while (origW / sampleSize > MAX_IMAGE_DIM_PX * 2 || origH / sampleSize > MAX_IMAGE_DIM_PX * 2) {
          sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val maxSide = maxOf(decoded.width, decoded.height)
        if (maxSide <= MAX_IMAGE_DIM_PX) {
          decoded
        } else {
          val scale = MAX_IMAGE_DIM_PX.toFloat() / maxSide.toFloat()
          val w = (decoded.width * scale).toInt().coerceAtLeast(1)
          val h = (decoded.height * scale).toInt().coerceAtLeast(1)
          val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
          if (scaled != decoded) decoded.recycle()
          scaled
        }
      }.getOrNull()
    }
}
