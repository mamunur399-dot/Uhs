package com.example.model

import com.example.security.SchoolOfficialInfo
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class QuestionType(val raw: String, val labelBn: String) {
  CQ("cq", "সৃজনশীল (CQ)"),
  MCQ("mcq", "বহুনির্বাচনী (MCQ)");

  companion object {
    fun fromRaw(raw: String): QuestionType =
      if (raw.equals("mcq", ignoreCase = true)) MCQ else CQ
  }
}

enum class ExamDifficulty(val labelBn: String, val apiLabel: String) {
  EASY("সহজ", "সহজ (Easy - সরাসরি জ্ঞান ও অনুধাবনমূলক)"),
  MEDIUM("মধ্যম", "মধ্যম (Medium - প্রয়োগ ও বিশ্লেষণমূলক)"),
  HARD("কঠিন", "কঠিন (Hard - বোর্ড স্ট্যান্ডার্ড বহুমুখী বিশ্লেষণ)");
}

enum class PaperOrientation(val raw: String, val labelBn: String) {
  PORTRAIT("portrait", "পোর্ট্রেট (খাড়া)"),
  LANDSCAPE("landscape", "ল্যান্ডস্কেপ (আড়াআড়ি)");

  companion object {
    fun fromRaw(raw: String): PaperOrientation =
      if (raw.equals("landscape", ignoreCase = true)) LANDSCAPE else PORTRAIT
  }
}

data class QuestionTableData(
  val headers: List<String> = listOf("ক্রমিক", "বিষয় / উপাত্ত", "মান"),
  val rows: List<List<String>> = listOf(listOf("১", "", ""), listOf("২", "", "")),
) {
  fun isMeaningful(): Boolean =
    headers.any { it.isNotBlank() } || rows.any { row -> row.any { it.isNotBlank() } }
}

data class PaperLayoutSpec(
  val orientation: PaperOrientation = PaperOrientation.PORTRAIT,
  val paperColumns: Int = 1,
)

data class CqParts(
  val k: String = "",
  val kh: String = "",
  val g: String = "",
  val gh: String = "",
)

data class BuiltQuestion(
  val id: String = UUID.randomUUID().toString(),
  val type: QuestionType = QuestionType.CQ,
  val difficulty: String = ExamDifficulty.MEDIUM.labelBn,
  // CQ fields
  val stimulus: String = "",
  val parts: CqParts = CqParts(),
  // MCQ fields
  val question: String = "",
  val optK: String = "",
  val optKh: String = "",
  val optG: String = "",
  val optGh: String = "",
  val correctKey: String = "ক",
  // Optional structured table attached to the question/stimulus
  val table: QuestionTableData? = null,
) {
  fun optionValue(key: String): String =
    when (key) {
      "ক" -> optK
      "খ" -> optKh
      "গ" -> optG
      "ঘ" -> optGh
      else -> ""
    }
}

data class QuestionPaperMeta(
  val institution: String = SchoolOfficialInfo.NAME_BN,
  val className: String = "৯ম শ্রেণি",
  val subject: String = "গণিত",
  val examName: String = "বার্ষিক পরীক্ষা - ২০২৬",
  val fullMarks: String = "১০০",
  val time: String = "৩ ঘণ্টা",
  val orientation: PaperOrientation = PaperOrientation.PORTRAIT,
  val paperColumns: Int = 1,
)

data class StudentQuizAnswerBreakdown(
  val questionIndex: Int,
  val questionText: String,
  val selectedKey: String?,
  val selectedOptionText: String,
  val correctKey: String,
  val correctOptionText: String,
  val isCorrect: Boolean,
)

object QuestionBuilderDefaults {
  val MATH_CHEM_SYMBOLS = listOf(
    "x²", "x³", "√", "π", "θ", "Δ", "±", "≠", "≤", "≥", "°", "∫", "∑",
    "H₂O", "H₂SO₄", "CO₂", "NaOH", "→", "⇌", "↑", "↓",
  )

  val CLASSES = listOf(
    "৬ষ্ঠ শ্রেণি",
    "৭ম শ্রেণি",
    "৮ম শ্রেণি",
    "৯ম শ্রেণি",
    "১০ম শ্রেণি (এসএসসি)",
  )

  val SUBJECTS = listOf(
    "গণিত",
    "উচ্চতর গণিত",
    "পদার্থবিজ্ঞান",
    "রসায়ন",
    "জীববিজ্ঞান",
    "ইংরেজি",
  )

  val MCQ_KEYS = listOf("ক", "খ", "গ", "ঘ")

  fun toBanglaDigits(input: String): String {
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    val out = StringBuilder(input.length)
    for (ch in input) {
      if (ch in '0'..'9') {
        out.append(bnDigits[ch - '0'])
      } else {
        out.append(ch)
      }
    }
    return out.toString()
  }

  fun toBanglaDigits(value: Int): String = toBanglaDigits(value.toString())

  fun calculateLiveQuizGrade(percentage: Int): String =
    when {
      percentage >= 80 -> "A+"
      percentage >= 70 -> "A"
      percentage >= 60 -> "A-"
      percentage >= 50 -> "B"
      percentage >= 40 -> "C"
      percentage >= 33 -> "D"
      else -> "F"
    }

  val NCTB_SAMPLE_BANK: Map<String, List<BuiltQuestion>> = mapOf(
    "গণিত" to listOf(
      BuiltQuestion(
        id = "sample-math-cq-1",
        type = QuestionType.CQ,
        difficulty = "মধ্যম",
        stimulus = "x + 1/x = 4 এবং p = 3 + 2√2 দুইটি বীজগাণিতিক রাশি।",
        parts = CqParts(
          k = "x² + 1/x² এর মান নির্ণয় করো।",
          kh = "দেখাও যে, √p = √2 + 1।",
          g = "x³ + 1/x³ এর মান নির্ণয় করো।",
          gh = "প্রমাণ করো যে, x⁴ + 1/x⁴ = 194।",
        ),
      ),
      BuiltQuestion(
        id = "sample-math-mcq-1",
        type = QuestionType.MCQ,
        difficulty = "সহজ",
        question = "a + b = 5 এবং a - b = 3 হলে ab এর মান কত?",
        optK = "2",
        optKh = "4",
        optG = "8",
        optGh = "16",
        correctKey = "খ",
      ),
      BuiltQuestion(
        id = "sample-math-mcq-2",
        type = QuestionType.MCQ,
        difficulty = "মধ্যম",
        question = "একটি সমকোণী ত্রিভুজের অতিভুজ 13 সে.মি. এবং ভূমি 12 সে.মি. হলে লম্ব কত?",
        optK = "3 সে.মি.",
        optKh = "4 সে.মি.",
        optG = "5 সে.মি.",
        optGh = "6 সে.মি.",
        correctKey = "গ",
      ),
      BuiltQuestion(
        id = "sample-math-mcq-3",
        type = QuestionType.MCQ,
        difficulty = "কঠিন",
        question = "log₂(32) + log₃(9) এর মান নিচের কোনটি?",
        optK = "5",
        optKh = "6",
        optG = "7",
        optGh = "8",
        correctKey = "গ",
      ),
    ),
    "উচ্চতর গণিত" to listOf(
      BuiltQuestion(
        id = "sample-hmath-cq-1",
        type = QuestionType.CQ,
        difficulty = "কঠিন",
        stimulus = "f(x) = x³ - 6x² + 11x - 6 একটি বহুপদী এবং θ সূক্ষ্মকোণ যেখানে sinθ + cosθ = √2।",
        parts = CqParts(
          k = "বহুপদীটির মাত্রা ও মুখ্য সহগ লেখো।",
          kh = "দেখাও যে, (x - 2) বহুপদী f(x) এর একটি উৎপাদক।",
          g = "f(x) = 0 সমীকরণটি সমাধান করো।",
          gh = "উদ্দীপকের ত্রিকোণমিতিক সমীকরণ হতে প্রমাণ করো যে, θ = 45°।",
        ),
      ),
      BuiltQuestion(
        id = "sample-hmath-mcq-1",
        type = QuestionType.MCQ,
        difficulty = "মধ্যম",
        question = "tanθ = 1/√3 হলে sin2θ এর মান কত?",
        optK = "1/2",
        optKh = "√3/2",
        optG = "1",
        optGh = "0",
        correctKey = "খ",
      ),
      BuiltQuestion(
        id = "sample-hmath-mcq-2",
        type = QuestionType.MCQ,
        difficulty = "কঠিন",
        question = "A(2, 3) ও B(5, 7) বিন্দুদ্বয়ের মধ্যবর্তী দূরত্ব কত একক?",
        optK = "3",
        optKh = "4",
        optG = "5",
        optGh = "7",
        correctKey = "গ",
      ),
    ),
    "পদার্থবিজ্ঞান" to listOf(
      BuiltQuestion(
        id = "sample-phy-cq-1",
        type = QuestionType.CQ,
        difficulty = "মধ্যম",
        stimulus = "50 kg ভরের একটি বস্তু স্থির অবস্থান থেকে যাত্রা শুরু করে 5 m/s² সুষম ত্বরণে 8 সেকেন্ড চলল। এরপর বস্তুটি সমবেগে আরও 10 সেকেন্ড চলল।",
        parts = CqParts(
          k = "ত্বরণ কাকে বলে?",
          kh = "সুষম বেগে চলমান বস্তুর ত্বরণ শূন্য হয় কেন? ব্যাখ্যা করো।",
          g = "প্রথম 8 সেকেন্ডে বস্তুটির অতিক্রান্ত দূরত্ব নির্ণয় করো।",
          gh = "সম্পূর্ণ যাত্রাপথে বস্তুটির গড়বেগ নির্ণয়পূর্বক প্রযুক্ত বলের মান বিশ্লেষণ করো।",
        ),
      ),
      BuiltQuestion(
        id = "sample-phy-mcq-1",
        type = QuestionType.MCQ,
        difficulty = "সহজ",
        question = "বলের এসআই (SI) একক কোনটি?",
        optK = "জুল (J)",
        optKh = "নিউটন (N)",
        optG = "ওয়াট (W)",
        optGh = "প্যাসকেল (Pa)",
        correctKey = "খ",
      ),
      BuiltQuestion(
        id = "sample-phy-mcq-2",
        type = QuestionType.MCQ,
        difficulty = "কঠিন",
        question = "20 kg ভরের একটি বস্তুর গতিশক্তি 1000 J হলে এর বেগ কত m/s?",
        optK = "5 m/s",
        optKh = "10 m/s",
        optG = "20 m/s",
        optGh = "50 m/s",
        correctKey = "খ",
      ),
    ),
    "রসায়ন" to listOf(
      BuiltQuestion(
        id = "sample-chem-cq-1",
        type = QuestionType.CQ,
        difficulty = "মধ্যম",
        stimulus = "পরীক্ষাগারে 40g ক্যালসিয়াম কার্বনেট (CaCO₃) কে তীব্রভাবে উত্তপ্ত করায় 20g ক্যালসিয়াম অক্সাইড (CaO) এবং একটি বর্ণহীন গ্যাস উৎপন্ন হলো।",
        parts = CqParts(
          k = "মোলার আয়তন কাকে বলে?",
          kh = "উৎপন্ন গ্যাসটি চুনের পানিকে ঘোলা করে কেন? সমীকরণসহ লেখো।",
          g = "বিক্রিয়ায় উৎপন্ন গ্যাসটির প্রমাণ অবস্থায় (STP) আয়তন নির্ণয় করো।",
          gh = "উদ্দীপকের CaO এর উৎপাদের শতকরা পরিমাণ গাণিতিকভাবে বিশ্লেষণ করো।",
        ),
      ),
      BuiltQuestion(
        id = "sample-chem-mcq-1",
        type = QuestionType.MCQ,
        difficulty = "সহজ",
        question = "সালফিউরিক এসিডের আণবিক সংকেত কোনটি?",
        optK = "HCl",
        optKh = "HNO₃",
        optG = "H₂SO₄",
        optGh = "H₂CO₃",
        correctKey = "গ",
      ),
      BuiltQuestion(
        id = "sample-chem-mcq-2",
        type = QuestionType.MCQ,
        difficulty = "মধ্যম",
        question = "সোডিয়াম (Na) পরমাণুর সর্ববহিঃস্থ শক্তিস্তরে কয়টি ইলেকট্রন থাকে?",
        optK = "১টি",
        optKh = "২টি",
        optG = "৭টি",
        optGh = "৮টি",
        correctKey = "ক",
      ),
    ),
    "জীববিজ্ঞান" to listOf(
      BuiltQuestion(
        id = "sample-bio-cq-1",
        type = QuestionType.CQ,
        difficulty = "মধ্যম",
        stimulus = "মানবদেহের একটি গুরুত্বপূর্ণ অঙ্গ রক্ত থেকে নাইট্রোজেনঘটিত বর্জ্য পদার্থ ছেঁকে মূত্র তৈরি করে এবং দেহে পানির ভারসাম্য রক্ষা করে।",
        parts = CqParts(
          k = "নেফ্রন কী?",
          kh = "ডায়ালাইসিস কেন করা হয়? ব্যাখ্যা করো।",
          g = "উদ্দীপকে উল্লিখিত অঙ্গটির গঠনগত ও কার্যগত এককের চিহ্নিত চিত্র অঙ্কন করো।",
          gh = "অঙ্গটি বিকল হলে মানবদেহে কী ধরনের জটিলতা সৃষ্টি হয়? বিশ্লেষণ করো।",
        ),
      ),
      BuiltQuestion(
        id = "sample-bio-mcq-1",
        type = QuestionType.MCQ,
        difficulty = "সহজ",
        question = "কোষের পাওয়ার হাউস (শক্তিঘর) বলা হয় কোন অঙ্গাণুকে?",
        optK = "রাইবোজোম",
        optKh = "মাইটোকন্ড্রিয়া",
        optG = "গলগি বডি",
        optGh = "লাইসোজোম",
        correctKey = "খ",
      ),
      BuiltQuestion(
        id = "sample-bio-mcq-2",
        type = QuestionType.MCQ,
        difficulty = "মধ্যম",
        question = "সালোকসংশ্লেষণ প্রক্রিয়ায় কোন গ্যাস নির্গত হয়?",
        optK = "কার্বন ডাই-অক্সাইড",
        optKh = "নাইট্রোজেন",
        optG = "অক্সিজেন",
        optGh = "হাইড্রোজেন",
        correctKey = "গ",
      ),
    ),
    "ইংরেজি" to listOf(
      BuiltQuestion(
        id = "sample-eng-cq-1",
        type = QuestionType.CQ,
        difficulty = "মধ্যম",
        stimulus = "Read the passage carefully: Education is the backbone of a nation. No nation can prosper without education. It removes the darkness of ignorance and enlightens our minds.",
        parts = CqParts(
          k = "What is the backbone of a nation?",
          kh = "Why can no nation prosper without education?",
          g = "How does education help in developing human values? Explain in 3 sentences.",
          gh = "Summarize the main theme of the passage in your own words.",
        ),
      ),
      BuiltQuestion(
        id = "sample-eng-mcq-1",
        type = QuestionType.MCQ,
        difficulty = "সহজ",
        question = "Choose the correct form of verb: He ____ to school every day.",
        optK = "go",
        optKh = "goes",
        optG = "going",
        optGh = "gone",
        correctKey = "খ",
      ),
      BuiltQuestion(
        id = "sample-eng-mcq-2",
        type = QuestionType.MCQ,
        difficulty = "কঠিন",
        question = "Identify the passive form of \"She writes a letter.\"",
        optK = "A letter is written by her.",
        optKh = "A letter was written by her.",
        optG = "A letter has written by her.",
        optGh = "A letter is being written by her.",
        correctKey = "ক",
      ),
    ),
  )

  fun sampleForSubject(subject: String): List<BuiltQuestion> {
    val raw = NCTB_SAMPLE_BANK[subject] ?: NCTB_SAMPLE_BANK["গণিত"].orEmpty()
    return raw.map { it.copy(id = UUID.randomUUID().toString()) }
  }

  fun defaultLiveQuizQuestions(): List<BuiltQuestion> =
    listOfNotNull(
      NCTB_SAMPLE_BANK["গণিত"]?.getOrNull(1),
      NCTB_SAMPLE_BANK["রসায়ন"]?.getOrNull(1),
      NCTB_SAMPLE_BANK["পদার্থবিজ্ঞান"]?.getOrNull(1),
    ).mapIndexed { idx, q -> q.copy(id = "live-default-${idx + 1}") }
}

object QuestionJsonCodec {

  private fun buildQuestionsJsonArray(questions: List<BuiltQuestion>): JSONArray {
    val arr = JSONArray()
    questions.forEach { q ->
      val obj = JSONObject().apply {
        put("id", q.id)
        put("type", q.type.raw)
        put("difficulty", q.difficulty)
        put("stimulus", q.stimulus)
        put("partK", q.parts.k)
        put("partKh", q.parts.kh)
        put("partG", q.parts.g)
        put("partGh", q.parts.gh)
        put("question", q.question)
        put("optK", q.optK)
        put("optKh", q.optKh)
        put("optG", q.optG)
        put("optGh", q.optGh)
        put("correctKey", q.correctKey)
        val tbl = q.table
        if (tbl != null && tbl.isMeaningful()) {
          val tblObj = JSONObject().apply {
            val hArr = JSONArray()
            tbl.headers.forEach { hArr.put(it) }
            put("headers", hArr)
            val rArr = JSONArray()
            tbl.rows.forEach { row ->
              val rowArr = JSONArray()
              row.forEach { cell -> rowArr.put(cell) }
              rArr.put(rowArr)
            }
            put("rows", rArr)
          }
          put("table", tblObj)
        }
      }
      arr.put(obj)
    }
    return arr
  }

  fun encodeQuestions(questions: List<BuiltQuestion>): String =
    buildQuestionsJsonArray(questions).toString()

  fun encodePaperPayload(meta: QuestionPaperMeta, questions: List<BuiltQuestion>): String {
    val root = JSONObject().apply {
      put("orientation", meta.orientation.raw)
      put("paperColumns", meta.paperColumns.coerceIn(1, 3))
      put("questions", buildQuestionsJsonArray(questions))
    }
    return root.toString()
  }

  fun decodePaperPayload(json: String): Pair<PaperLayoutSpec?, List<BuiltQuestion>> {
    if (json.isBlank()) return null to emptyList()
    val cleaned = sanitizeJsonEnvelope(json)
    val parsed = runCatching {
      val layout: PaperLayoutSpec?
      val arr: JSONArray
      if (cleaned.startsWith("{")) {
        val obj = JSONObject(cleaned)
        layout =
          if (obj.has("orientation") || obj.has("paperColumns")) {
            PaperLayoutSpec(
              orientation = PaperOrientation.fromRaw(obj.optString("orientation", "portrait")),
              paperColumns = obj.optInt("paperColumns", 1).coerceIn(1, 3),
            )
          } else {
            null
          }
        arr = obj.optJSONArray("questions") ?: JSONArray()
      } else {
        layout = null
        arr = JSONArray(cleaned)
      }
      layout to decodeQuestionsFromArray(arr)
    }.getOrNull()
    if (parsed != null && parsed.second.isNotEmpty()) {
      return parsed
    }
    // Salvage complete JSON objects inside a truncated or noisy AI response
    val salvaged = salvageQuestionObjects(cleaned)
    return if (salvaged.isNotEmpty()) null to salvaged else (parsed ?: (null to emptyList()))
  }

  fun decodeQuestions(json: String): List<BuiltQuestion> = decodePaperPayload(json).second

  private fun sanitizeJsonEnvelope(raw: String): String {
    var trimmed = raw.trim()
    if (trimmed.startsWith("```")) {
      val firstNewline = trimmed.indexOf('\n')
      if (firstNewline >= 0) {
        trimmed = trimmed.substring(firstNewline + 1)
      }
      val lastFence = trimmed.lastIndexOf("```")
      if (lastFence >= 0) {
        trimmed = trimmed.substring(0, lastFence)
      }
      trimmed = trimmed.trim()
    }
    val objStart = trimmed.indexOf('{')
    val arrStart = trimmed.indexOf('[')
    val startIdx =
      when {
        objStart >= 0 && arrStart >= 0 -> minOf(objStart, arrStart)
        objStart >= 0 -> objStart
        arrStart >= 0 -> arrStart
        else -> 0
      }
    if (startIdx > 0) {
      trimmed = trimmed.substring(startIdx).trim()
    }
    return trimmed
  }

  private fun salvageQuestionObjects(text: String): List<BuiltQuestion> {
    val startSearch = text.indexOf('[')
    val scanFrom = if (startSearch >= 0) startSearch else 0
    val extracted = JSONArray()
    var depth = 0
    var inString = false
    var escaping = false
    var objStart = -1

    for (i in scanFrom until text.length) {
      val ch = text[i]
      if (escaping) {
        escaping = false
        continue
      }
      if (ch == '\\' && inString) {
        escaping = true
        continue
      }
      if (ch == '"') {
        inString = !inString
        continue
      }
      if (inString) continue
      if (ch == '{') {
        if (depth == 0) objStart = i
        depth++
      } else if (ch == '}') {
        if (depth > 0) {
          depth--
          if (depth == 0 && objStart >= 0) {
            val candidate = text.substring(objStart, i + 1)
            runCatching { JSONObject(candidate) }.getOrNull()?.let { obj ->
              if (obj.has("question") || obj.has("stimulus") || obj.has("optK") || obj.has("partK")) {
                extracted.put(obj)
              }
            }
            objStart = -1
          }
        }
      }
    }
    return if (extracted.length() > 0) decodeQuestionsFromArray(extracted) else emptyList()
  }

  private fun normalizeCorrectKey(raw: String): String {
    val cleaned = raw.trim().trimEnd('.', ')', ':', ' ')
    return when (cleaned.lowercase()) {
      "ক", "a", "1", "১" -> "ক"
      "খ", "b", "2", "২" -> "খ"
      "গ", "c", "3", "৩" -> "গ"
      "ঘ", "d", "4", "৪" -> "ঘ"
      else -> {
        val first = cleaned.firstOrNull()?.toString().orEmpty()
        when (first.lowercase()) {
          "ক", "a", "1", "১" -> "ক"
          "খ", "b", "2", "২" -> "খ"
          "গ", "c", "3", "৩" -> "গ"
          "ঘ", "d", "4", "৪" -> "ঘ"
          else -> "ক"
        }
      }
    }
  }

  private fun decodeQuestionsFromArray(arr: JSONArray): List<BuiltQuestion> {
    return buildList {
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val partsObj = obj.optJSONObject("parts")
        val optObj = obj.optJSONObject("options")
        val optArr = obj.optJSONArray("options")

        val k = obj.optString("partK")
          .ifBlank { obj.optString("k") }
          .ifBlank { partsObj?.optString("k").orEmpty() }
          .trim()
        val kh = obj.optString("partKh")
          .ifBlank { obj.optString("kh") }
          .ifBlank { partsObj?.optString("kh").orEmpty() }
          .trim()
        val g = obj.optString("partG")
          .ifBlank { obj.optString("g") }
          .ifBlank { partsObj?.optString("g").orEmpty() }
          .trim()
        val gh = obj.optString("partGh")
          .ifBlank { obj.optString("gh") }
          .ifBlank { partsObj?.optString("gh").orEmpty() }
          .trim()

        val optK = obj.optString("optK")
          .ifBlank { obj.optString("optA") }
          .ifBlank { optObj?.optString("ক").orEmpty() }
          .ifBlank { optObj?.optString("a").orEmpty() }
          .ifBlank { optArr?.optString(0).orEmpty() }
          .trim()
        val optKh = obj.optString("optKh")
          .ifBlank { obj.optString("optB") }
          .ifBlank { optObj?.optString("খ").orEmpty() }
          .ifBlank { optObj?.optString("b").orEmpty() }
          .ifBlank { optArr?.optString(1).orEmpty() }
          .trim()
        val optG = obj.optString("optG")
          .ifBlank { obj.optString("optC") }
          .ifBlank { optObj?.optString("গ").orEmpty() }
          .ifBlank { optObj?.optString("c").orEmpty() }
          .ifBlank { optArr?.optString(2).orEmpty() }
          .trim()
        val optGh = obj.optString("optGh")
          .ifBlank { obj.optString("optD") }
          .ifBlank { optObj?.optString("ঘ").orEmpty() }
          .ifBlank { optObj?.optString("d").orEmpty() }
          .ifBlank { optArr?.optString(3).orEmpty() }
          .trim()

        val rawType = obj.optString("type").trim()
        val inferredType =
          when {
            rawType.equals("mcq", ignoreCase = true) -> QuestionType.MCQ
            rawType.equals("cq", ignoreCase = true) -> QuestionType.CQ
            obj.optString("question").isNotBlank() && optK.isNotBlank() -> QuestionType.MCQ
            else -> QuestionType.CQ
          }

        val rawCorrect = obj.optString("correctKey")
          .ifBlank { obj.optString("correct") }
          .ifBlank { obj.optString("answer") }
        val correct = normalizeCorrectKey(rawCorrect)

        val tableObj = obj.optJSONObject("table")
        val decodedTable =
          if (tableObj != null) {
            val hArr = tableObj.optJSONArray("headers") ?: JSONArray()
            val headers = buildList {
              for (h in 0 until hArr.length()) add(hArr.optString(h))
            }
            val rArr = tableObj.optJSONArray("rows") ?: JSONArray()
            val rows = buildList {
              for (r in 0 until rArr.length()) {
                val cellArr = rArr.optJSONArray(r) ?: continue
                add(
                  buildList {
                    for (c in 0 until cellArr.length()) add(cellArr.optString(c))
                  }
                )
              }
            }
            if (headers.isNotEmpty() || rows.isNotEmpty()) {
              QuestionTableData(headers = headers, rows = rows).takeIf { it.isMeaningful() }
            } else {
              null
            }
          } else {
            null
          }

        val q = BuiltQuestion(
          id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
          type = inferredType,
          difficulty = obj.optString("difficulty").ifBlank { ExamDifficulty.MEDIUM.labelBn },
          stimulus = obj.optString("stimulus").trim(),
          parts = CqParts(k = k, kh = kh, g = g, gh = gh),
          question = obj.optString("question").trim(),
          optK = optK,
          optKh = optKh,
          optG = optG,
          optGh = optGh,
          correctKey = correct,
          table = decodedTable,
        )
        if (q.type == QuestionType.CQ && q.stimulus.isNotBlank()) {
          add(q)
        } else if (q.type == QuestionType.MCQ && q.question.isNotBlank()) {
          add(q)
        }
      }
    }
  }

  fun encodeAnswersMap(answers: Map<String, String>): String {
    val obj = JSONObject()
    answers.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  fun decodeAnswersMap(json: String): Map<String, String> {
    if (json.isBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(json)
      buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          put(k, obj.optString(k))
        }
      }
    }.getOrElse { emptyMap() }
  }
}
