package com.example.data

import com.example.security.SchoolOfficialInfo

object SchoolDefaultSeeds {

  val DEFAULT_HEAD_TEACHER_PROFILE =
    HeadTeacherProfile(
      id = "head_teacher",
      name = SchoolOfficialInfo.HEAD_TEACHER_NAME_BN,
      designation = SchoolOfficialInfo.HEAD_TEACHER_DESIGNATION_BN,
      subject = SchoolOfficialInfo.HEAD_TEACHER_SUBJECT_BN,
      phone = SchoolOfficialInfo.HEAD_TEACHER_PHONE,
      email = SchoolOfficialInfo.OFFICIAL_EMAIL,
      photoBase64 = "",
      messageBn = "শিক্ষাই জাতির মেরুদণ্ড — নিয়মিত উপস্থিতি ও নৈতিক শিক্ষায় আমাদের অঙ্গীকার।",
    )

  /**
   * Complete list of Teachers & Support Staff from uttargramblhighschool.edu.bd
   * and uploaded official directory document.
   */
  val DEFAULT_PUBLIC_STAFF_PROFILES: List<PublicStaffProfile> =
    listOf(
      PublicStaffProfile(
        id = "staff_01",
        name = "মোঃ ফজলুর রহমান",
        designation = "প্রধান শিক্ষক",
        subject = "সভাপতি, একাডেমিক ও পরীক্ষা কমিটি",
        phone = "+8801718220269",
        email = SchoolOfficialInfo.OFFICIAL_EMAIL,
        displayOrder = 1L,
        isHeadTeacher = true,
      ),
      PublicStaffProfile(
        id = "staff_02",
        name = "মোছাঃ সেলিনা বেগম",
        designation = "সহকারী প্রধান শিক্ষক",
        subject = "বিজ্ঞান, ইংরেজি ১ম পত্র (আহ্বায়ক, পরীক্ষা ও সিলেবাস কমিটি)",
        displayOrder = 2L,
      ),
      PublicStaffProfile(
        id = "staff_03",
        name = "ছবি রাণী মন্ডল",
        designation = "সহকারী শিক্ষক (বাংলা)",
        subject = "বাংলা ১ম পত্র, বাঃ বিঃ পঃ ও পৌরনীতি",
        displayOrder = 3L,
      ),
      PublicStaffProfile(
        id = "staff_04",
        name = "মোঃ রাশেদুল ইসলাম",
        designation = "সহকারী শিক্ষক (ইংরেজি)",
        subject = "ইংরেজি ১ম ও ২য় পত্র",
        displayOrder = 4L,
      ),
      PublicStaffProfile(
        id = "staff_05",
        name = "মাহবুবা খানম (আলম)",
        designation = "সহকারী শিক্ষক (সামাজিক বিজ্ঞান)",
        subject = "বাংলাদেশ ও বিশ্বপরিচয়, ইতিহাস, পৌরনীতি, ইংরেজি ২য়",
        displayOrder = 5L,
      ),
      PublicStaffProfile(
        id = "staff_06",
        name = "নয়ন কুমার মন্ডল",
        designation = "সহকারী শিক্ষক (তথ্য ও যোগাযোগ প্রযুক্তি)",
        subject = "তথ্য ও যোগাযোগ প্রযুক্তি (ICT), গণিত ও ভূগোল",
        displayOrder = 6L,
      ),
      PublicStaffProfile(
        id = "staff_07",
        name = "নূর জামাল হোসেন (নুরুজ্জামান)",
        designation = "সহকারী শিক্ষক (গণিত)",
        subject = "সাধারণ গণিত, উচ্চতর গণিত ও পদার্থবিজ্ঞান",
        displayOrder = 7L,
      ),
      PublicStaffProfile(
        id = "staff_08",
        name = "মোঃ মামুনুর রশিদ",
        designation = "সহকারী শিক্ষক (ভৌত বিজ্ঞান)",
        subject = "বিজ্ঞান, পদার্থবিজ্ঞান, রসায়ন ও গণিত",
        email = SchoolOfficialInfo.APP_CREATOR_EMAIL,
        displayOrder = 8L,
      ),
      PublicStaffProfile(
        id = "staff_09",
        name = "আফরোজা সুলতানা",
        designation = "সহকারী শিক্ষক (ইসলাম ধর্ম)",
        subject = "ইসলাম ও নৈতিক শিক্ষা",
        displayOrder = 9L,
      ),
      PublicStaffProfile(
        id = "staff_10",
        name = "সুমন কুমার মন্ডল",
        designation = "সহকারী শিক্ষক (হিন্দু ধর্ম ও নৈতিক শিক্ষা)",
        subject = "হিন্দু ধর্ম ও নৈতিক শিক্ষা, বাংলা ও তথ্যপ্রযুক্তি",
        displayOrder = 10L,
      ),
      PublicStaffProfile(
        id = "staff_11",
        name = "রিপন কুমার মাহাতা",
        designation = "সহকারী শিক্ষক (জীববিজ্ঞান)",
        subject = "বিজ্ঞান ও জীববিজ্ঞান",
        displayOrder = 11L,
      ),
      PublicStaffProfile(
        id = "staff_12",
        name = "মোঃ মাহফুজার (মাহবুবুর) রহমান",
        designation = "সহকারী শিক্ষক (কৃষি)",
        subject = "কৃষি শিক্ষা",
        displayOrder = 12L,
      ),
      PublicStaffProfile(
        id = "staff_13",
        name = "মোঃ কায়েম উদ্দীন শাহ",
        designation = "সহকারী শিক্ষক (শরীরচর্চা)",
        subject = "ইতিহাস, শারীরিক শিক্ষা, বাংলা ১ম ও ইংরেজি ১ম",
        displayOrder = 13L,
      ),
      PublicStaffProfile(
        id = "staff_14",
        name = "অসিত চন্দ্র মন্ডল",
        designation = "সহকারী শিক্ষক (গ্রন্থাগারিক ও লাইব্রেরীয়ান)",
        subject = "বাংলা ২য় পত্র, চারুকারু ও হিন্দু ধর্ম",
        displayOrder = 14L,
      ),
      PublicStaffProfile(
        id = "staff_15",
        name = "মোঃ রেজাউল করিম",
        designation = "নিম্নমান সহকারী কাম কম্পিউটার অপারেটর",
        subject = "অফিস ব্যবস্থাপনা, ইংরেজি ও ক্যারিয়ার শিক্ষা",
        displayOrder = 15L,
      ),
      PublicStaffProfile(
        id = "staff_16",
        name = "মোঃ মোতালেব হোসেন",
        designation = "অফিস সহায়ক",
        subject = "দাপ্তরিক ও শ্রেণি সহায়তা",
        displayOrder = 16L,
      ),
      PublicStaffProfile(
        id = "staff_17",
        name = "মোঃ আরিফুল ইসলাম",
        designation = "নিরাপত্তা কর্মী",
        subject = "বিদ্যালয় নিরাপত্তা",
        displayOrder = 17L,
      ),
      PublicStaffProfile(
        id = "staff_18",
        name = "মোছাঃ খাদিজা বেগম",
        designation = "আয়া",
        subject = "ছাত্রী সহায়তা ও পরিচর্যা",
        displayOrder = 18L,
      ),
      PublicStaffProfile(
        id = "staff_19",
        name = "তারিকুল ইসলাম",
        designation = "নৈশ প্রহরী",
        subject = "নৈশ নিরাপত্তা",
        displayOrder = 19L,
      ),
      PublicStaffProfile(
        id = "staff_20",
        name = "মোছাঃ রোকসানা বেগম",
        designation = "পরিচ্ছন্নতাকর্মী",
        subject = "বিদ্যালয় পরিচ্ছন্নতা",
        displayOrder = 20L,
      ),
    )

  private fun dayToKey(dayOfWeek: String): String =
    when (dayOfWeek) {
      "রবিবার" -> "sun"
      "সোমবার" -> "mon"
      "মঙ্গলবার" -> "tue"
      "বুধবার" -> "wed"
      "বৃহস্পতিবার" -> "thu"
      else -> "sat"
    }

  private fun periodTimeRange(periodNumber: Long): String =
    when (periodNumber) {
      1L -> "10.15-11.15"
      2L -> "11.15-12.00"
      3L -> "12.00-12.40"
      4L -> "12.40-1.20"
      5L -> "2.00-2.40"
      6L -> "2.40-3.20"
      7L -> "3.20-4.00"
      else -> "10.15-11.15"
    }

  private fun roomForClass(schoolClass: String): String =
    when (schoolClass) {
      "৬" -> "কক্ষ ৬"
      "৭" -> "কক্ষ ৭"
      "৮" -> "কক্ষ ৮"
      "৯" -> "কক্ষ ৯"
      "১০" -> "কক্ষ ১০"
      SSC_CANDIDATE_2027_CLASS -> "কক্ষ ১০ (এসএসসি '২৭)"
      else -> ""
    }

  private fun emailForTeacher(teacherName: String): String =
    if (teacherName.contains("মামুনুর রশিদ")) SchoolOfficialInfo.APP_CREATOR_EMAIL else ""

  private fun buildDaySlots(
    days: List<String>,
    entries: List<Triple<Long, String, Pair<String, String>>>,
  ): List<ClassRoutineSlot> {
    val result = mutableListOf<ClassRoutineSlot>()
    days.forEach { day ->
      val dayKey = dayToKey(day)
      val counters = mutableMapOf<String, Int>()
      entries.forEach { (period, teacher, classSubject) ->
        val (cls, subj) = classSubject
        val classKey = SchoolFormatters.classToDocKey(cls)
        val groupKey = "${period}_${classKey}"
        val idx = (counters[groupKey] ?: 0) + 1
        counters[groupKey] = idx
        result.add(
          ClassRoutineSlot(
            id = "rt_${dayKey}_p${period}_c${classKey}_$idx",
            schoolClass = cls,
            dayOfWeek = day,
            periodNumber = period,
            timeRange = periodTimeRange(period),
            subject = subj,
            teacherName = teacher,
            teacherEmail = emailForTeacher(teacher),
            room = roomForClass(cls),
          )
        )
      }
    }
    return result
  }

  const val CLASS_ROUTINE_TITLE_BN = "ক্লাস রুটিন – ২০২৭"
  const val ASSEMBLY_INFO_2027_BN =
    "প্রাতঃহিক সমাবেশ: সকাল (১০.০০-১০.১৫) পর্যন্ত (পরিচালনায়: কায়েম উদ্দীন)"

  private val sunMonEntries: List<Triple<Long, String, Pair<String, String>>> =
    listOf(
      // Period 1 (10.15-11.15)
      Triple(1L, "নয়ন কুমার মন্ডল", "৬" to "গণিত"),
      Triple(1L, "অসিত চন্দ্র মন্ডল", "৮" to "বাংলা ২য়"),
      Triple(1L, "রিপন কুমার মাহাতা", "৭" to "বিজ্ঞান"),
      Triple(1L, "মোঃ রাশেদুল ইসলাম", "১০" to "ইংরেজি ১ম"),
      Triple(1L, "নূরুজামান হোসেন", "৯" to "গণিত"),
      // Period 2 (11.15-12.00)
      Triple(2L, "ছবি রাণী মন্ডল", "৬" to "বাংলা ১ম"),
      Triple(2L, "মাহবুবা খানম", "৮" to "বাঃ বিঃ পঃ"),
      Triple(2L, "সুমন কুমার মন্ডল", "৯" to "বাংলা ১ম"),
      Triple(2L, "মোঃ মামুনুর রশিদ", "৭" to "গণিত"),
      Triple(2L, "নূরুজামান হোসেন", "১০" to "গণিত"),
      // Period 3 (12.00-12.40)
      Triple(3L, "মোঃ ফজলুর রহমান", "১০" to "বিজ্ঞান"),
      Triple(3L, "মাহবুবা খানম", "১০" to "বাঃ বিঃ পঃ"),
      Triple(3L, "সুমন কুমার মন্ডল", "৭" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      Triple(3L, "মোঃ রাশেদুল ইসলাম", "৯" to "ইংরেজি ২য়"),
      Triple(3L, "মোঃ মামুনুর রশিদ", "৮" to "বিজ্ঞান"),
      Triple(3L, "মোঃ রেজাউল ইসলাম", "৬" to "ইংরেজি ২য়"),
      // Period 4 (12.40-1.20)
      Triple(4L, "মোছাঃ সেলিনা বেগম", "৮" to "ইংরেজি ১ম"),
      Triple(4L, "মোঃ কায়েম উদ্দীন", "৭" to "বাংলা ১ম"),
      Triple(4L, "মোঃ মাহফুজার রহমান", "১০" to "কৃষি"),
      Triple(4L, "নয়ন কুমার মন্ডল", "৬" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      Triple(4L, "অসিত চন্দ্র মন্ডল", "৯" to "বাংলা ২য়"),
      Triple(4L, "নূরুজামান হোসেন", "১০" to "উচ্চতর গণিত"),
      // Period 5 (2.00-2.40)
      Triple(5L, "ছবি রাণী মন্ডল", "১০" to "পৌরনীতি"),
      Triple(5L, "মোঃ মাহফুজার রহমান", "৬" to "কৃষি"),
      Triple(5L, "নয়ন কুমার মন্ডল", "৯" to "ভূগোল"),
      Triple(5L, "মাহবুবা খানম", "৭" to "বাঃ বিঃ পঃ"),
      Triple(5L, "রিপন কুমার মাহাতা", "১০" to "জীববিজ্ঞান"),
      Triple(5L, "মোঃ মামুনুর রশিদ", "৯" to "রসায়ন"),
      Triple(5L, "নূরুজামান হোসেন", "৮" to "গণিত"),
      // Period 6 (2.40-3.20)
      Triple(6L, "মোঃ ফজলুর রহমান", "৯" to "বিজ্ঞান"),
      Triple(6L, "মোঃ কায়েম উদ্দীন", "১০" to "ইতিহাস"),
      Triple(6L, "মাহবুবা খানম", "৯" to "বাঃ বিঃ পঃ"),
      Triple(6L, "অসিত চন্দ্র মন্ডল", "৭" to "হিন্দু ধর্ম"),
      Triple(6L, "রিপন কুমার মাহাতা", "৬" to "বিজ্ঞান"),
      Triple(6L, "মোঃ রাশেদুল ইসলাম", "৭" to "ইংরেজি ১ম"),
      Triple(6L, "আফরোজা সুলতানা", "৭" to "ইসলাম ধর্ম"),
      Triple(6L, "নূরুজামান হোসেন", "১০" to "পদার্থবিজ্ঞান"),
      // Period 7 (3.20-4.00)
      Triple(7L, "ছবি রাণী মন্ডল", "৮" to "বাংলা ১ম"),
      Triple(7L, "মোঃ মাহফুজার রহমান", "৮" to "কৃষি"),
      Triple(7L, "নয়ন কুমার মন্ডল", "৯" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      Triple(7L, "অসিত চন্দ্র মন্ডল", "৬" to "বাংলা ২য়"),
      Triple(7L, "সুমন কুমার মন্ডল", "১০" to "বাংলা ১ম"),
    )

  private val tueEntries: List<Triple<Long, String, Pair<String, String>>> =
    listOf(
      // Period 1
      Triple(1L, "মোছাঃ সেলিনা বেগম", "৯" to "ইংরেজি ১ম"),
      Triple(1L, "ছবি রাণী মন্ডল", "৬" to "বাংলা ১ম"),
      Triple(1L, "মাহবুবা খানম", "৮" to "বাঃ বিঃ পঃ"),
      Triple(1L, "মোঃ মামুনুর রশিদ", "৭" to "গণিত"),
      Triple(1L, "নূরুজামান হোসেন", "১০" to "গণিত"),
      // Period 2
      Triple(2L, "মোছাঃ সেলিনা বেগম", "৮" to "ইংরেজি ১ম"),
      Triple(2L, "মোঃ মাহফুজার রহমান", "৯" to "কৃষি"),
      Triple(2L, "নয়ন কুমার মন্ডল", "১০" to "ভূগোল"),
      Triple(2L, "সুমন কুমার মন্ডল", "৬" to "হিন্দু ধর্ম"),
      Triple(2L, "রিপন কুমার মাহাতা", "৭" to "বিজ্ঞান"),
      Triple(2L, "মোঃ মামুনুর রশিদ", "১০" to "রসায়ন"),
      Triple(2L, "আফরোজা সুলতানা", "৬" to "ইসলাম ধর্ম"),
      Triple(2L, "নূরুজামান হোসেন", "৯" to "উচ্চতর গণিত"),
      // Period 3
      Triple(3L, "ছবি রাণী মন্ডল", "১০" to "পৌরনীতি"),
      Triple(3L, "মাহবুবা খানম", "৭" to "ইংরেজি ২য়"),
      Triple(3L, "অসিত চন্দ্র মন্ডল", "৮" to "বাংলা ২য়"),
      Triple(3L, "সুমন কুমার মন্ডল", "৯" to "হিন্দু ধর্ম"),
      Triple(3L, "রিপন কুমার মাহাতা", "১০" to "জীববিজ্ঞান"),
      Triple(3L, "মোঃ রাশেদুল ইসলাম", "৬" to "ইংরেজি ১ম"),
      Triple(3L, "আফরোজা সুলতানা", "৯" to "ইসলাম ধর্ম"),
      // Period 4
      Triple(4L, "মোঃ কায়েম উদ্দীন", "৭" to "বাংলা ১ম"),
      Triple(4L, "ছবি রাণী মন্ডল", "৬" to "বাঃ বিঃ পঃ"),
      Triple(4L, "নয়ন কুমার মন্ডল", "৯" to "ভূগোল"),
      Triple(4L, "রিপন কুমার মাহাতা", "৯" to "জীববিজ্ঞান"),
      Triple(4L, "মোঃ রাশেদুল ইসলাম", "১০" to "ইংরেজি ১ম"),
      Triple(4L, "নূরুজামান হোসেন", "৮" to "গণিত"),
      // Period 5
      Triple(5L, "মোঃ কায়েম উদ্দীন", "৯" to "ইতিহাস"),
      Triple(5L, "মোঃ মাহফুজার রহমান", "৮" to "কৃষি"),
      Triple(5L, "নয়ন কুমার মন্ডল", "৬" to "গণিত"),
      Triple(5L, "মাহবুবা খানম", "৭" to "বাঃ বিঃ পঃ"),
      Triple(5L, "অসিত চন্দ্র মন্ডল", "১০" to "বাংলা ২য়"),
      Triple(5L, "নূরুজামান হোসেন", "৯" to "পদার্থবিজ্ঞান"),
      // Period 6
      Triple(6L, "ছবি রাণী মন্ডল", "৯" to "পৌরনীতি"),
      Triple(6L, "অসিত চন্দ্র মন্ডল", "৭" to "হিন্দু ধর্ম"),
      Triple(6L, "সুমন কুমার মন্ডল", "১০" to "বাংলা ১ম"),
      Triple(6L, "মোঃ রাশেদুল ইসলাম", "৮" to "ইংরেজি ২য়"),
      Triple(6L, "মোঃ মামুনুর রশিদ", "৯" to "রসায়ন"),
      Triple(6L, "আফরোজা সুলতানা", "৭" to "ইসলাম ধর্ম"),
      Triple(6L, "মোঃ রেজাউল ইসলাম", "৬" to "ইংরেজি ২য়"),
      // Period 7
      Triple(7L, "মোঃ কায়েম উদ্দীন", "১০" to "ইতিহাস"),
      Triple(7L, "মোঃ মাহফুজার রহমান", "৭" to "কৃষি"),
      Triple(7L, "নয়ন কুমার মন্ডল", "৬" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      Triple(7L, "সুমন কুমার মন্ডল", "৮" to "হিন্দু ধর্ম"),
      Triple(7L, "আফরোজা সুলতানা", "৮" to "ইসলাম ধর্ম"),
      Triple(7L, "নূরুজামান হোসেন", "১০" to "পদার্থবিজ্ঞান"),
      Triple(7L, "মোঃ রেজাউল ইসলাম", "৯" to "ক্যারিয়ার শিক্ষা"),
    )

  private val wedEntries: List<Triple<Long, String, Pair<String, String>>> =
    listOf(
      // Period 1
      Triple(1L, "ছবি রাণী মন্ডল", "৮" to "বাংলা ১ম"),
      Triple(1L, "নয়ন কুমার মন্ডল", "৬" to "গণিত"),
      Triple(1L, "অসিত চন্দ্র মন্ডল", "১০" to "বাংলা ২য়"),
      Triple(1L, "সুমন কুমার মন্ডল", "৯" to "বাংলা ১ম"),
      Triple(1L, "মোঃ মামুনুর রশিদ", "৭" to "গণিত"),
      // Period 2
      Triple(2L, "ছবি রাণী মন্ডল", "৯" to "হিন্দু ধর্ম"),
      Triple(2L, "অসিত চন্দ্র মন্ডল", "৬" to "বাংলা ২য়"),
      Triple(2L, "রিপন কুমার মাহাতা", "৭" to "বিজ্ঞান"),
      Triple(2L, "মোঃ রাশেদুল ইসলাম", "৮" to "ইংরেজি ২য়"),
      Triple(2L, "আফরোজা সুলতানা", "৯" to "ইসলাম ধর্ম"),
      Triple(2L, "নূরুজামান হোসেন", "১০" to "গণিত"),
      // Period 3
      Triple(3L, "মাহবুবা খানম", "৭" to "ইংরেজি ২য়"),
      Triple(3L, "সুমন কুমার মন্ডল", "১০" to "হিন্দু ধর্ম"),
      Triple(3L, "মোঃ রাশেদুল ইসলাম", "৬" to "ইংরেজি ১ম"),
      Triple(3L, "মোঃ মামুনুর রশিদ", "৮" to "বিজ্ঞান"),
      Triple(3L, "আফরোজা সুলতানা", "১০" to "ইসলাম ধর্ম"),
      Triple(3L, "নূরুজামান হোসেন", "৯" to "গণিত"),
      // Period 4
      Triple(4L, "মোছাঃ সেলিনা বেগম", "৯" to "ইংরেজি ১ম"),
      Triple(4L, "মোঃ কায়েম উদ্দীন", "৬" to "বাঃ বিঃ পঃ"),
      Triple(4L, "নয়ন কুমার মন্ডল", "১০" to "ভূগোল"),
      Triple(4L, "মোঃ মামুনুর রশিদ", "১০" to "রসায়ন"),
      Triple(4L, "আফরোজা সুলতানা", "৭" to "ইসলাম ধর্ম"),
      Triple(4L, "নূরুজামান হোসেন", "৮" to "গণিত"),
      // Period 5
      Triple(5L, "মোঃ কায়েম উদ্দীন", "১০" to "শারীরিক শিক্ষা"),
      Triple(5L, "মাহবুবা খানম", "৭" to "বাঃ বিঃ পঃ"),
      Triple(5L, "সুমন কুমার মন্ডল", "৮" to "হিন্দু ধর্ম"),
      Triple(5L, "রিপন কুমার মাহাতা", "৬" to "বিজ্ঞান"),
      Triple(5L, "মোঃ রাশেদুল ইসলাম", "৯" to "ইংরেজি ২য়"),
      Triple(5L, "আফরোজা সুলতানা", "৮" to "ইসলাম ধর্ম"),
      // Period 6
      Triple(6L, "মোছাঃ সেলিনা বেগম", "৮" to "ইংরেজি ১ম"),
      Triple(6L, "ছবি রাণী মন্ডল", "৯" to "পৌরনীতি"),
      Triple(6L, "মোঃ মাহফুজার রহমান", "৭" to "কৃষি"),
      Triple(6L, "সুমন কুমার মন্ডল", "৬" to "হিন্দু ধর্ম"),
      Triple(6L, "রিপন কুমার মাহাতা", "৯" to "জীববিজ্ঞান"),
      Triple(6L, "মোঃ রাশেদুল ইসলাম", "১০" to "ইংরেজি ২য়"),
      Triple(6L, "আফরোজা সুলতানা", "৬" to "ইসলাম ধর্ম"),
      // Period 7
      Triple(7L, "মোঃ ফজলুর রহমান", "১০" to "বিজ্ঞান"),
      Triple(7L, "ছবি রাণী মন্ডল", "৬" to "বাংলা ১ম"),
      Triple(7L, "মোঃ মাহফুজার রহমান", "৯" to "কৃষি"),
      Triple(7L, "মাহবুবা খানম", "১০" to "বাঃ বিঃ পঃ"),
      Triple(7L, "অসিত চন্দ্র মন্ডল", "৭" to "বাংলা ২য়"),
      Triple(7L, "সুমন কুমার মন্ডল", "৮" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      Triple(7L, "নূরুজামান হোসেন", "৯" to "উচ্চতর গণিত"),
    )

  private val thuEntries: List<Triple<Long, String, Pair<String, String>>> =
    listOf(
      // Period 1
      Triple(1L, "নয়ন কুমার মন্ডল", "১০" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      Triple(1L, "মাহবুবা খানম", "৭" to "ইংরেজি ২য়"),
      Triple(1L, "সুমন কুমার মন্ডল", "৮" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      Triple(1L, "মোঃ রাশেদুল ইসলাম", "৬" to "ইংরেজি ১ম"),
      Triple(1L, "নূরুজামান হোসেন", "৯" to "গণিত"),
      // Period 2
      Triple(2L, "মোঃ ফজলুর রহমান", "৯" to "বিজ্ঞান"),
      Triple(2L, "মোঃ কায়েম উদ্দীন", "৮" to "বাংলা ১ম"),
      Triple(2L, "নয়ন কুমার মন্ডল", "৬" to "গণিত"),
      Triple(2L, "মাহবুবা খানম", "৯" to "বাঃ বিঃ পঃ"),
      Triple(2L, "অসিত চন্দ্র মন্ডল", "১০" to "বাংলা ২য়"),
      Triple(2L, "মোঃ মামুনুর রশিদ", "৭" to "গণিত"),
      // Period 3
      Triple(3L, "মোঃ কায়েম উদ্দীন", "৯" to "ইতিহাস"),
      Triple(3L, "মোঃ মাহফুজার রহমান", "৬" to "কৃষি"),
      Triple(3L, "সুমন কুমার মন্ডল", "১০" to "হিন্দু ধর্ম"),
      Triple(3L, "মোঃ রাশেদুল ইসলাম", "৭" to "ইংরেজি ১ম"),
      Triple(3L, "মোঃ মামুনুর রশিদ", "৮" to "বিজ্ঞান"),
      Triple(3L, "আফরোজা সুলতানা", "১০" to "ইসলাম ধর্ম"),
      Triple(3L, "নূরুজামান হোসেন", "৯" to "পদার্থবিজ্ঞান"),
      // Period 4
      Triple(4L, "মোছাঃ সেলিনা বেগম", "৯" to "ইংরেজি ১ম"),
      Triple(4L, "মোঃ কায়েম উদ্দীন", "৭" to "বাংলা ১ম"),
      Triple(4L, "ছবি রাণী মন্ডল", "৬" to "বাঃ বিঃ পঃ"),
      Triple(4L, "সুমন কুমার মন্ডল", "৮" to "হিন্দু ধর্ম"),
      Triple(4L, "আফরোজা সুলতানা", "৮" to "ইসলাম ধর্ম"),
      Triple(4L, "নূরুজামান হোসেন", "১০" to "গণিত"),
      // Period 5
      Triple(5L, "মোঃ মাহফুজার রহমান", "৯" to "কৃষি"),
      Triple(5L, "নয়ন কুমার মন্ডল", "১০" to "ভূগোল"),
      Triple(5L, "অসিত চন্দ্র মন্ডল", "৭" to "বাংলা ২য়"),
      Triple(5L, "রিপন কুমার মাহাতা", "৬" to "বিজ্ঞান"),
      Triple(5L, "মোঃ রাশেদুল ইসলাম", "৮" to "ইংরেজি ২য়"),
      Triple(5L, "মোঃ মামুনুর রশিদ", "১০" to "রসায়ন"),
      Triple(5L, "নূরুজামান হোসেন", "৯" to "উচ্চতর গণিত"),
      // Period 6
      Triple(6L, "নয়ন কুমার মন্ডল", "১০" to "ভূগোল"),
      Triple(6L, "মাহবুবা খানম", "৭" to "বাঃ বিঃ পঃ"),
      Triple(6L, "সুমন কুমার মন্ডল", "৬" to "হিন্দু ধর্ম"),
      Triple(6L, "রিপন কুমার মাহাতা", "৯" to "জীববিজ্ঞান"),
      Triple(6L, "মোঃ রাশেদুল ইসলাম", "১০" to "ইংরেজি ২য়"),
      Triple(6L, "আফরোজা সুলতানা", "৬" to "ইসলাম ধর্ম"),
      Triple(6L, "নূরুজামান হোসেন", "৮" to "গণিত"),
      // Period 7
      Triple(7L, "মোঃ কায়েম উদ্দীন", "৯" to "শারীরিক শিক্ষা"),
      Triple(7L, "মোঃ রেজাউল ইসলাম", "১০" to "ক্যারিয়ার শিক্ষা"),
    )

  /**
   * Full weekly routine from uploaded Uttorgram High School Class Routine 2027 PDF (Sun–Thu, Periods 1–7).
   */
  val DEFAULT_CLASS_ROUTINE_SLOTS: List<ClassRoutineSlot> by lazy {
    buildDaySlots(listOf("রবিবার", "সোমবার"), sunMonEntries) +
      buildDaySlots(listOf("মঙ্গলবার"), tueEntries) +
      buildDaySlots(listOf("বুধবার"), wedEntries) +
      buildDaySlots(listOf("বৃহস্পতিবার"), thuEntries)
  }

  data class AnnualExamDateRow(
    val isoDate: String,
    val displayDateBn: String,
    val dayNameBn: String,
    val classSubjects: Map<String, String>,
  )

  const val ANNUAL_2026_EXAM_TIME_BN = "সকাল : ১০:০০ - ১:০০ পর্যন্ত"
  const val ANNUAL_2026_EXAM_TIME_RANGE = "10:00 AM - 01:00 PM"

  val ANNUAL_2026_EXAM_INSTRUCTIONS_BN: List<String> =
    listOf(
      "১. ডিসেম্বর-২০২৬ পর্যন্ত বেতন ও যাবতীয় ফিস পরিশোধ করতে হবে।",
      "২. পরীক্ষা হলে বিদ্যালয়ের ইউনিফর্ম পরে আসতে হবে।",
      "৩. পরীক্ষা হলে কোন রকম বই/খাতা/মোবাইল ফোন সঙ্গে আনা যাবে না।",
      "৪. পরীক্ষা হলে অসাধুপায় অবলম্বনের দায়ে বহিষ্কার হলে পরবর্তী আর কোন বিষয় পরীক্ষা দিতে পারবে না।",
    )

  val DEFAULT_ANNUAL_2026_EXAM_MATRIX: List<AnnualExamDateRow> =
    listOf(
      AnnualExamDateRow(
        isoDate = "2026-11-19",
        displayDateBn = "১৯/১১/২৬",
        dayNameBn = "বৃহস্পতিবার",
        classSubjects = mapOf(
          "৬" to "ইংরেজি ১ম পত্র",
          "৭" to "বাংলা ১ম পত্র",
          "৮" to "বাংলা ১ম পত্র",
          "৯" to "ইংরেজি ১ম পত্র",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-22",
        displayDateBn = "২২/১১/২৬",
        dayNameBn = "রবিবার",
        classSubjects = mapOf(
          "৬" to "ইংরেজি ২য় পত্র",
          "৭" to "বাংলা ২য় পত্র",
          "৮" to "বাংলা ২য় পত্র",
          "৯" to "ইংরেজি ২য় পত্র",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-23",
        displayDateBn = "২৩/১১/২৬",
        dayNameBn = "সোমবার",
        classSubjects = mapOf(
          "৬" to "বাংলা ১ম পত্র",
          "৭" to "ইংরেজি ১ম পত্র",
          "৮" to "ইংরেজি ১ম পত্র",
          "৯" to "বাংলা ১ম পত্র",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-24",
        displayDateBn = "২৪/১১/২৬",
        dayNameBn = "মঙ্গলবার",
        classSubjects = mapOf(
          "৬" to "বাংলা ২য় পত্র",
          "৭" to "ইংরেজি ২য় পত্র",
          "৮" to "ইংরেজি ২য় পত্র",
          "৯" to "বাংলা ২য় পত্র",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-25",
        displayDateBn = "২৫/১১/২৬",
        dayNameBn = "বুধবার",
        classSubjects = mapOf(
          "৬" to "কৃষি শিক্ষা",
          "৭" to "ধর্ম ও নৈতিক শিক্ষা",
          "৮" to "ধর্ম ও নৈতিক শিক্ষা",
          "৯" to "তথ্য ও যোগাযোগ প্রযুক্তি",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-26",
        displayDateBn = "২৬/১১/২৬",
        dayNameBn = "বৃহস্পতিবার",
        classSubjects = mapOf(
          "৬" to "বাংলাদেশ ও বিশ্ব পরিচয়",
          "৭" to "কৃষি শিক্ষা",
          "৮" to "বিজ্ঞান",
          "৯" to "বাংলাদেশ ও বিশ্ব পরিচয় / বিজ্ঞান",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-29",
        displayDateBn = "২৯/১১/২৬",
        dayNameBn = "রবিবার",
        classSubjects = mapOf(
          "৬" to "গণিত",
          "৭" to "গণিত",
          "৮" to "গণিত",
          "৯" to "গণিত",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-30",
        displayDateBn = "৩০/১১/২৬",
        dayNameBn = "সোমবার",
        classSubjects = mapOf(
          "৬" to "ধর্ম ও নৈতিক শিক্ষা",
          "৭" to "বিজ্ঞান",
          "৮" to "কৃষি শিক্ষা",
          "৯" to "ধর্ম ও নৈতিক শিক্ষা",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-12-01",
        displayDateBn = "০১/১২/২৬",
        dayNameBn = "মঙ্গলবার",
        classSubjects = mapOf(
          "৬" to "তথ্য ও যোগাযোগ প্রযুক্তি",
          "৭" to "তথ্য ও যোগাযোগ প্রযুক্তি",
          "৮" to "বাংলাদেশ ও বিশ্ব পরিচয়",
          "৯" to "রসায়ন / ইতিহাস",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-12-02",
        displayDateBn = "০২/১২/২৬",
        dayNameBn = "বুধবার",
        classSubjects = mapOf(
          "৬" to "বিজ্ঞান",
          "৭" to "বাংলাদেশ ও বিশ্ব পরিচয়",
          "৮" to "তথ্য ও যোগাযোগ প্রযুক্তি",
          "৯" to "জীব বিজ্ঞান / পৌরনীতি",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-12-03",
        displayDateBn = "০৩/১২/২৬",
        dayNameBn = "বৃহস্পতিবার",
        classSubjects = mapOf(
          "৯" to "উচ্চতর গণিত / কৃষি শিক্ষা",
        ),
      ),
      AnnualExamDateRow(
        isoDate = "2026-12-06",
        displayDateBn = "০৬/১২/২৬",
        dayNameBn = "রবিবার",
        classSubjects = mapOf(
          "৯" to "পদার্থ বিজ্ঞান / ভূগোল",
        ),
      ),
    )

  /**
   * Flattened per-class ExamRoutineEntry seeds for Barshik Porikkha (Annual Exam 2026).
   */
  val DEFAULT_ANNUAL_2026_EXAM_ROUTINES: List<ExamRoutineEntry> by lazy {
    val entries = mutableListOf<ExamRoutineEntry>()
    DEFAULT_ANNUAL_2026_EXAM_MATRIX.forEach { dateRow ->
      dateRow.classSubjects.forEach { (cls, subj) ->
        val classKey = SchoolFormatters.classToDocKey(cls)
        val dateCompact = dateRow.isoDate.replace("-", "")
        entries.add(
          ExamRoutineEntry(
            id = "exam_annual_2026_${dateCompact}_c$classKey",
            schoolClass = cls,
            examType = "বার্ষিক",
            examDate = dateRow.isoDate,
            timeRange = ANNUAL_2026_EXAM_TIME_RANGE,
            subject = subj,
            room = roomForClass(cls),
          )
        )
      }
    }
    entries
  }

  const val NIRBACHONI_EXAM_TITLE_BN = "নির্বাচনী পরীক্ষা — ২০২৬ (১০ম শ্রেণি)"
  const val NIRBACHONI_EXAM_TIME_BN = "সকাল : ১০:০০ - ১:০০ পর্যন্ত"

  val NIRBACHONI_EXAM_INSTRUCTIONS_BN: List<String> =
    listOf(
      "১. পরীক্ষা শুরুর কমপক্ষে ৩০ মিনিট পূর্বে (সকাল ৯:৩০টার মধ্যে) পরীক্ষার্থীদের কেন্দ্রে উপস্থিত থাকতে হবে।",
      "২. এসএসসি নির্বাচনী পরীক্ষার প্রবেশপত্র, নির্ধারিত বিদ্যালয় পোশাক ও প্রয়োজনীয় শিক্ষা উপকরণ সঙ্গে আনতে হবে।",
      "৩. পরীক্ষা কক্ষে মোবাইল ফোন, স্মার্টওয়াচ বা যেকোনো অসাধু উপকরণ সম্পূর্ণরূপে নিষিদ্ধ।",
      "৪. সকল বকেয়া বেতন ও নির্বাচনী পরীক্ষার ফি নির্ধারিত সময়ের মধ্যে পরিশোধ করতে হবে।",
    )

  val DEFAULT_NIRBACHONI_EXAM_MATRIX: List<AnnualExamDateRow> =
    listOf(
      AnnualExamDateRow(
        isoDate = "2026-10-15",
        displayDateBn = "১৫/১০/২৬",
        dayNameBn = "বৃহস্পতিবার",
        classSubjects = mapOf("১০" to "বাংলা ১ম পত্র"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-18",
        displayDateBn = "১৮/১০/২৬",
        dayNameBn = "রবিবার",
        classSubjects = mapOf("১০" to "বাংলা ২য় পত্র"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-19",
        displayDateBn = "১৯/১০/২৬",
        dayNameBn = "সোমবার",
        classSubjects = mapOf("১০" to "ইংরেজি ১ম পত্র"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-20",
        displayDateBn = "২০/১০/২৬",
        dayNameBn = "মঙ্গলবার",
        classSubjects = mapOf("১০" to "ইংরেজি ২য় পত্র"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-22",
        displayDateBn = "২২/১০/২৬",
        dayNameBn = "বৃহস্পতিবার",
        classSubjects = mapOf("১০" to "সাধারণ গণিত"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-25",
        displayDateBn = "২৫/১০/২৬",
        dayNameBn = "রবিবার",
        classSubjects = mapOf("১০" to "ধর্ম ও নৈতিক শিক্ষা"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-26",
        displayDateBn = "২৬/১০/২৬",
        dayNameBn = "সোমবার",
        classSubjects = mapOf("১০" to "তথ্য ও যোগাযোগ প্রযুক্তি"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-27",
        displayDateBn = "২৭/১০/২৬",
        dayNameBn = "মঙ্গলবার",
        classSubjects = mapOf("১০" to "পদার্থবিজ্ঞান (বিজ্ঞান) / ইতিহাস ও বিশ্বসভ্যতা (মানবিক)"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-28",
        displayDateBn = "২৮/১০/২৬",
        dayNameBn = "বুধবার",
        classSubjects = mapOf("১০" to "রসায়ন (বিজ্ঞান) / ভূগোল ও পরিবেশ (মানবিক)"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-10-29",
        displayDateBn = "২৯/১০/২৬",
        dayNameBn = "বৃহস্পতিবার",
        classSubjects = mapOf("১০" to "জীববিজ্ঞান (বিজ্ঞান) / পৌরনীতি ও নাগরিকতা (মানবিক)"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-01",
        displayDateBn = "০১/১১/২৬",
        dayNameBn = "রবিবার",
        classSubjects = mapOf("১০" to "বা. ও বিশ্বপরিচয় (বিজ্ঞান) / সাধারণ বিজ্ঞান (মানবিক)"),
      ),
      AnnualExamDateRow(
        isoDate = "2026-11-02",
        displayDateBn = "০২/১১/২৬",
        dayNameBn = "সোমবার",
        classSubjects = mapOf("১০" to "উচ্চতর গণিত (বিজ্ঞান) / অর্থনীতি ও কৃষি (মানবিক)"),
      ),
    )

  /**
   * Flattened ExamRoutineEntry seeds for Class 10 Nirbachoni Porikkha (SSC Test Exam 2026).
   */
  val DEFAULT_NIRBACHONI_EXAM_ROUTINES: List<ExamRoutineEntry> by lazy {
    val entries = mutableListOf<ExamRoutineEntry>()
    DEFAULT_NIRBACHONI_EXAM_MATRIX.forEach { dateRow ->
      dateRow.classSubjects.forEach { (cls, subj) ->
        val classKey = SchoolFormatters.classToDocKey(cls)
        val dateCompact = dateRow.isoDate.replace("-", "")
        entries.add(
          ExamRoutineEntry(
            id = "exam_nirbachoni_2026_${dateCompact}_c$classKey",
            schoolClass = cls,
            examType = "নির্বাচনী",
            examDate = dateRow.isoDate,
            timeRange = ANNUAL_2026_EXAM_TIME_RANGE,
            subject = subj,
            room = roomForClass(cls),
          )
        )
      }
    }
    entries
  }

  val DEFAULT_MODEL_TEST_2027_ROUTINES: List<ExamRoutineEntry> by lazy {
    val entries = mutableListOf<ExamRoutineEntry>()
    MODEL_TEST_2027_MATRIX.forEach { dateRow ->
      dateRow.classSubjects.forEach { (cls, subj) ->
        val classKey = SchoolFormatters.classToDocKey(cls)
        val dateCompact = dateRow.isoDate.replace("-", "")
        entries.add(
          ExamRoutineEntry(
            id = "exam_model_test_2027_${dateCompact}_c$classKey",
            schoolClass = cls,
            examType = "মডেল টেস্ট",
            examDate = dateRow.isoDate,
            timeRange = "সকাল ১০:০০ – দুপুর ০১:০০",
            subject = subj,
            room = roomForClass(cls),
          )
        )
      }
    }
    entries
  }

  val DEFAULT_JUNIOR_SCHOLARSHIP_2026_ROUTINES: List<ExamRoutineEntry> by lazy {
    val entries = mutableListOf<ExamRoutineEntry>()
    JUNIOR_SCHOLARSHIP_2026_MATRIX.forEach { dateRow ->
      dateRow.classSubjects.forEach { (cls, subj) ->
        val classKey = SchoolFormatters.classToDocKey(cls)
        val dateCompact = dateRow.isoDate.replace("-", "")
        entries.add(
          ExamRoutineEntry(
            id = "exam_junior_scholarship_2026_${dateCompact}_c$classKey",
            schoolClass = cls,
            examType = "জুনিয়র বৃত্তি",
            examDate = dateRow.isoDate,
            timeRange = "সকাল ১০:০০ – দুপুর ০১:০০",
            subject = subj,
            room = roomForClass(cls),
          )
        )
      }
    }
    entries
  }

  val ALL_EXAM_DATE_MATRIX: Map<String, AnnualExamDateRow> by lazy {
    (DEFAULT_ANNUAL_2026_EXAM_MATRIX + DEFAULT_NIRBACHONI_EXAM_MATRIX + MODEL_TEST_2027_MATRIX + JUNIOR_SCHOLARSHIP_2026_MATRIX).associateBy { it.isoDate }
  }

  const val SYLLABUS_SPECIAL_NOTE_BN =
    "বিশেষ দ্রষ্টব্য: জাতীয় শিক্ষাক্রম ও পাঠ্যপুস্তক বোর্ড (NCTB), রাজশাহী শিক্ষা বোর্ড এবং মহাদেবপুর উপজেলা মাধ্যমিক শিক্ষক সমিতির সর্বশেষ নির্দেশনা অনুযায়ী ২০২৬ ও ২০২৭ শিক্ষাবর্ষের সিলেবাস ও মানবণ্টনে সামান্য পরিবর্তন হলে তা যথাসময়ে নোটিশের মাধ্যমে জানানো হবে।"

  val DEFAULT_MARKS_DISTRIBUTION_6_TO_8: List<MarksDistributionRow> =
    listOf(
      MarksDistributionRow(
        subject = "বাংলা ১ম পত্র",
        fullMarks = "১০০",
        creativeOrWritten = "৭০ (১১টি থেকে ৭টি প্রশ্ন)",
        mcq = "৩০ (৩০টি প্রশ্ন)",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "বাংলা ২য় পত্র",
        fullMarks = "৫০",
        creativeOrWritten = "৩০ (নির্মিতি অংশ)",
        mcq = "২০ (ব্যাকরণ অংশ)",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "ইংরেজি ১ম পত্র",
        fullMarks = "১০০",
        creativeOrWritten = "১০০ (Reading & Writing)",
        mcq = "—",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "ইংরেজি ২য় পত্র",
        fullMarks = "৫০",
        creativeOrWritten = "২০ (Composition & Letter)",
        mcq = "৩০ (Grammar অংশ)",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "গণিত",
        fullMarks = "১০০",
        creativeOrWritten = "৭০ (১১টি থেকে ৭টি প্রশ্ন)",
        mcq = "৩০ (৩০টি প্রশ্ন)",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "বিজ্ঞান",
        fullMarks = "১০০",
        creativeOrWritten = "৭০ (১১টি থেকে ৭টি প্রশ্ন)",
        mcq = "৩০ (৩০টি প্রশ্ন)",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "বাংলাদেশ ও বিশ্বপরিচয়",
        fullMarks = "১০০",
        creativeOrWritten = "৭০ (১১টি থেকে ৭টি প্রশ্ন)",
        mcq = "৩০ (৩০টি প্রশ্ন)",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "ধর্ম ও নৈতিক শিক্ষা",
        fullMarks = "১০০",
        creativeOrWritten = "৭০ (১১টি থেকে ৭টি প্রশ্ন)",
        mcq = "৩০ (৩০টি প্রশ্ন)",
        practical = "—",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "তথ্য ও যোগাযোগ প্রযুক্তি (ICT)",
        fullMarks = "৫০",
        creativeOrWritten = "—",
        mcq = "২৫ (২৫টি প্রশ্ন)",
        practical = "২৫ (ব্যবহারিক)",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "কৃষিশিক্ষা / গার্হস্থ্য বিজ্ঞান",
        fullMarks = "১০০",
        creativeOrWritten = "৫০ (৮টি থেকে ৫টি প্রশ্ন)",
        mcq = "২৫ (২৫টি প্রশ্ন)",
        practical = "২৫ (ব্যবহারিক)",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "শারীরিক শিক্ষা ও স্বাস্থ্য",
        fullMarks = "৫০",
        creativeOrWritten = "—",
        mcq = "২০ (২০টি প্রশ্ন)",
        practical = "৩০ (ব্যবহারিক ও মৌখিক)",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
      MarksDistributionRow(
        subject = "চারু ও কারুকলা",
        fullMarks = "৫০",
        creativeOrWritten = "—",
        mcq = "২০ (২০টি প্রশ্ন)",
        practical = "৩০ (অঙ্কন ও ব্যবহারিক)",
        groupLabel = "৬ষ্ঠ – ৮ম শ্রেণি",
      ),
    )

  val DEFAULT_MARKS_DISTRIBUTION_9_TO_10: List<MarksDistributionRow> =
    listOf(
      // ক) আবশ্যিক বিষয়সমূহ
      MarksDistributionRow("বাংলা ১ম পত্র", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "আবশ্যিক"),
      MarksDistributionRow("বাংলা ২য় পত্র", "১০০", "৭০ (নির্মিতি অংশ)", "৩০ (ব্যাকরণ অংশ)", "—", "আবশ্যিক"),
      MarksDistributionRow("ইংরেজি ১ম পত্র", "১০০", "১০০ (Reading 50 + Writing 50)", "—", "—", "আবশ্যিক"),
      MarksDistributionRow("ইংরেজি ২য় পত্র", "১০০", "৪০ (Writing অংশ)", "৬০ (Grammar অংশ)", "—", "আবশ্যিক"),
      MarksDistributionRow("সাধারণ গণিত", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "আবশ্যিক"),
      MarksDistributionRow("তথ্য ও যোগাযোগ প্রযুক্তি (ICT)", "৫০", "—", "২৫ (২৫টি প্রশ্ন)", "২৫", "আবশ্যিক"),
      MarksDistributionRow("ধর্ম ও নৈতিক শিক্ষা", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "আবশ্যিক"),
      // খ) বিজ্ঞান শাখা
      MarksDistributionRow("পদার্থবিজ্ঞান", "১০০", "৫০ (৮টি থেকে ৫টি প্রশ্ন)", "২৫ (২৫টি প্রশ্ন)", "২৫", "বিজ্ঞান শাখা"),
      MarksDistributionRow("রসায়ন", "১০০", "৫০ (৮টি থেকে ৫টি প্রশ্ন)", "২৫ (২৫টি প্রশ্ন)", "২৫", "বিজ্ঞান শাখা"),
      MarksDistributionRow("জীববিজ্ঞান", "১০০", "৫০ (৮টি থেকে ৫টি প্রশ্ন)", "২৫ (২৫টি প্রশ্ন)", "২৫", "বিজ্ঞান শাখা"),
      MarksDistributionRow("উচ্চতর গণিত", "১০০", "৫০ (৮টি থেকে ৫টি প্রশ্ন)", "২৫ (২৫টি প্রশ্ন)", "২৫", "বিজ্ঞান শাখা"),
      MarksDistributionRow("বাংলাদেশ ও বিশ্বপরিচয়", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "বিজ্ঞান শাখা"),
      // গ) মানবিক শাখা ও ঐচ্ছিক
      MarksDistributionRow("বাংলাদেশের ইতিহাস ও বিশ্বসভ্যতা", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "মানবিক ও ঐচ্ছিক"),
      MarksDistributionRow("ভূগোল ও পরিবেশ", "১০০", "৫০ (৮টি থেকে ৫টি প্রশ্ন)", "২৫ (২৫টি প্রশ্ন)", "২৫", "মানবিক ও ঐচ্ছিক"),
      MarksDistributionRow("পৌরনীতি ও নাগরিকতা", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "মানবিক ও ঐচ্ছিক"),
      MarksDistributionRow("অর্থনীতি", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "মানবিক ও ঐচ্ছিক"),
      MarksDistributionRow("সাধারণ বিজ্ঞান", "১০০", "৭০ (১১টি থেকে ৭টি প্রশ্ন)", "৩০ (৩০টি প্রশ্ন)", "—", "মানবিক ও ঐচ্ছিক"),
      MarksDistributionRow("কৃষিশিক্ষা / গার্হস্থ্য বিজ্ঞান (ঐচ্ছিক)", "১০০", "৫০ (৮টি থেকে ৫টি প্রশ্ন)", "২৫ (২৫টি প্রশ্ন)", "২৫", "মানবিক ও ঐচ্ছিক"),
    )

  private data class SylSpec(
    val cls: String,
    val code: String,
    val subject: String,
    val marks: String,
    val firstExamType: String,
    val firstTopics: String,
    val secondExamType: String,
    val secondTopics: String,
  )

  val DEFAULT_2026_2027_SYLLABI: List<ExamSyllabusEntry> by lazy {
    val specs =
      listOf(
        // ১. ৬ষ্ঠ শ্রেণি (অর্ধবার্ষিক ও বার্ষিক)
        SylSpec(
          "৬", "ban1", "বাংলা ১ম পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "প্রথম ৫টি গদ্য ও ৫টি কবিতা",
          "বার্ষিক", "পরবর্তী ৫টি গদ্য ও ৫টি কবিতা (বইয়ের অবশিষ্ট অংশ)",
        ),
        SylSpec(
          "৬", "ban2", "বাংলা ২য় পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ৫০ (নির্মিতি ৩০ + ব্যাকরণ ২০)",
          "অর্ধবার্ষিক", "ভাষা ও বাংলা ভাষা, ধ্বনি ও বর্ণ, শব্দ ও পদ; সারাংশ, পত্রলিখন ও প্রথম অর্ধেক রচনা",
          "বার্ষিক", "বিরামচিহ্ন, সমার্থক ও বিপরীত শব্দ; ভাবসম্প্রসারণ, অনুচ্ছেদ ও বাকি রচনা",
        ),
        SylSpec(
          "৬", "eng1", "ইংরেজি ১ম পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ১০০ (Reading ও Writing)",
          "অর্ধবার্ষিক", "English for Today: Lessons 1 – 16",
          "বার্ষিক", "English for Today: Lessons 17 – শেষ পর্যন্ত",
        ),
        SylSpec(
          "৬", "eng2", "ইংরেজি ২য় পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ৫০ (Composition ও Letter ২০ + Grammar ৩০)",
          "অর্ধবার্ষিক", "Parts of Speech, Articles, Number, Gender, Tense (Present); প্রথম অর্ধেক Paragraph ও Letter",
          "বার্ষিক", "Tense (Past & Future), Punctuation, Capitalization; বাকি Paragraph ও Composition",
        ),
        SylSpec(
          "৬", "math", "গণিত (মোহাঃ আসগার আলী)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম অধ্যায় (স্বাভাবিক সংখ্যা ও ভগ্নাংশ), ২য় অধ্যায় (অনুপাত ও শতকরা), ৪র্থ অধ্যায় (বীজগণিতীয় রাশি) ও ৬ষ্ঠ অধ্যায় (জ্যামিতির মৌলিক ধারণা)",
          "বার্ষিক", "৩য় অধ্যায় (পূর্ণসংখ্যা), ৫ম অধ্যায় (সরল সমীকরণ), ৭ম অধ্যায় (ব্যবহারিক জ্যামিতি) ও ৮ম অধ্যায় (তথ্য ও উপাত্ত)",
        ),
        SylSpec(
          "৬", "sci", "বিজ্ঞান (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম থেকে ৭ম অধ্যায় পর্যন্ত",
          "বার্ষিক", "৮ম থেকে ১৪শ অধ্যায় পর্যন্ত",
        ),
        SylSpec(
          "৬", "bgs", "বাংলাদেশ ও বিশ্বপরিচয় (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম থেকে ৬ষ্ঠ অধ্যায় পর্যন্ত",
          "বার্ষিক", "৭ম থেকে ১৩শ অধ্যায় পর্যন্ত",
        ),
        SylSpec(
          "৬", "ict", "আইসিটি (ICT) (নয়ন কুমার মন্ডল)",
          "পূর্ণমান ৫০ (MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য়, ৪র্থ ও ৫ম অধ্যায়",
        ),
        SylSpec(
          "৬", "rel", "ধর্ম ও নৈতিক শিক্ষা (আব্দুল লতিফ / সুমন মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য়, ৪র্থ ও ৫ম অধ্যায়",
        ),
        SylSpec(
          "৬", "agri", "কৃষিশিক্ষা / গার্হস্থ্য বিজ্ঞান",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম থেকে ৩য় অধ্যায় পর্যন্ত",
          "বার্ষিক", "৪র্থ থেকে ৬ষ্ঠ অধ্যায় পর্যন্ত",
        ),

        // ২. ৭ম শ্রেণি (অর্ধবার্ষিক ও বার্ষিক)
        SylSpec(
          "৭", "ban1", "বাংলা ১ম পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "প্রথম ৫–৬টি গদ্য ও ৫–৬টি কবিতা",
          "বার্ষিক", "পরবর্তী ৫–৬টি গদ্য ও কবিতা (বইয়ের অবশিষ্ট অংশ)",
        ),
        SylSpec(
          "৭", "ban2", "বাংলা ২য় পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ৫০ (নির্মিতি ৩০ + ব্যাকরণ ২০)",
          "অর্ধবার্ষিক", "ধ্বনিতত্ত্ব, সন্ধি, শব্দ ও পদ প্রকরণ; সারাংশ, পত্র ও প্রথম অর্ধেক রচনা",
          "বার্ষিক", "কারক ও বিভক্তি, বানান ও বিরামচিহ্ন; ভাবসম্প্রসারণ, অনুচ্ছেদ ও বাকি রচনা",
        ),
        SylSpec(
          "৭", "eng1", "ইংরেজি ১ম পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ১০০ (Reading ও Writing)",
          "অর্ধবার্ষিক", "English for Today: Units 1 – 5",
          "বার্ষিক", "English for Today: Units 6 – 10 (শেষ পর্যন্ত)",
        ),
        SylSpec(
          "৭", "eng2", "ইংরেজি ২য় পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ৫০ (Composition ও Letter ২০ + Grammar ৩০)",
          "অর্ধবার্ষিক", "Parts of Speech, Articles, Tense, Preposition; প্রথম অর্ধেক Paragraph ও Application",
          "বার্ষিক", "Changing Sentences, Right Form of Verbs, Punctuation; বাকি Paragraph ও Composition",
        ),
        SylSpec(
          "৭", "math", "গণিত (মোহাঃ আসগার আলী)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম অধ্যায় (মূলদ ও অমূলদ সংখ্যা), ২য় অধ্যায় (সমানুপাত ও লাভ-ক্ষতি), ৪র্থ অধ্যায় (বীজগণিতীয় রাশির গুণ-ভাগ), ৫ম অধ্যায় (সূত্রাবলি) ও ৮ম অধ্যায় (সমান্তরাল সরলরেখা)",
          "বার্ষিক", "৩য় অধ্যায় (পরিমাপ), ৬ষ্ঠ অধ্যায় (বীজগণিতীয় ভগ্নাংশ), ৭ম অধ্যায় (সরল সমীকরণ), ৯ম–১০ম অধ্যায় (ত্রিভুজ ও সর্বসমতা) ও ১১শ অধ্যায় (তথ্য ও উপাত্ত)",
        ),
        SylSpec(
          "৭", "sci", "বিজ্ঞান (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম থেকে ৭ম অধ্যায় পর্যন্ত",
          "বার্ষিক", "৮ম থেকে ১৪শ অধ্যায় পর্যন্ত",
        ),
        SylSpec(
          "৭", "bgs", "বাংলাদেশ ও বিশ্বপরিচয় (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম থেকে ৬ষ্ঠ অধ্যায় পর্যন্ত",
          "বার্ষিক", "৭ম থেকে ১৩শ অধ্যায় পর্যন্ত",
        ),
        SylSpec(
          "৭", "ict", "আইসিটি (ICT) (নয়ন কুমার মন্ডল)",
          "পূর্ণমান ৫০ (MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য়, ৪র্থ ও ৫ম অধ্যায়",
        ),
        SylSpec(
          "৭", "rel", "ধর্ম ও নৈতিক শিক্ষা (আব্দুল লতিফ / সুমন মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য়, ৪র্থ ও ৫ম অধ্যায়",
        ),
        SylSpec(
          "৭", "agri", "কৃষিশিক্ষা / গার্হস্থ্য বিজ্ঞান",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম থেকে ৩য় অধ্যায় পর্যন্ত",
          "বার্ষিক", "৪র্থ থেকে ৬ষ্ঠ অধ্যায় পর্যন্ত",
        ),

        // ৩. ৮ম শ্রেণি (অর্ধবার্ষিক ও বার্ষিক)
        SylSpec(
          "৮", "ban1", "বাংলা ১ম পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "প্রথম ৬টি গদ্য ও ৬টি কবিতা",
          "বার্ষিক", "পরবর্তী ৬টি গদ্য ও কবিতা (বইয়ের অবশিষ্ট অংশ)",
        ),
        SylSpec(
          "৮", "ban2", "বাংলা ২য় পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ৫০ (নির্মিতি ৩০ + ব্যাকরণ ২০)",
          "অর্ধবার্ষিক", "ভাষা, ধ্বনি ও বর্ণ, সন্ধি, শব্দ ও পদ, ধাতু ও ক্রিয়া; সারাংশ/সারমর্ম, পত্রলিখন ও প্রথম অর্ধেক রচনা",
          "বার্ষিক", "বাক্য প্রকরণ, বিরামচিহ্ন, বাগধারা, সমার্থক শব্দ; ভাবসম্প্রসারণ, অনুচ্ছেদ ও বাকি রচনা",
        ),
        SylSpec(
          "৮", "eng1", "ইংরেজি ১ম পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ১০০ (Reading ও Writing)",
          "অর্ধবার্ষিক", "English for Today: Units 1 – 5",
          "বার্ষিক", "English for Today: Units 6 – 10 (শেষ পর্যন্ত)",
        ),
        SylSpec(
          "৮", "eng2", "ইংরেজি ২য় পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ৫০ (Composition ও Letter ২০ + Grammar ৩০)",
          "অর্ধবার্ষিক", "Articles, Preposition, Suffix-Prefix, Changing Sentences, Punctuation; প্রথম অর্ধেক Paragraph ও Letter",
          "বার্ষিক", "Right Form of Verbs, Narration (Speech), Gap Filling; বাকি Paragraph ও Composition",
        ),
        SylSpec(
          "৮", "math", "গণিত (মোহাঃ আসগার আলী)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম অধ্যায় (প্যাটার্ন), ২য় অধ্যায় (মুনাফা), ৪র্থ অধ্যায় (বীজগণিতীয় সূত্রাবলি ও প্রয়োগ), ৫ম অধ্যায় (ভগ্নাংশ) ও ৮ম অধ্যায় (চতুর্ভুজ)",
          "বার্ষিক", "৩য় অধ্যায় (পরিমাপ), ৬ষ্ঠ অধ্যায় (সরল সহসমীকরণ), ৭ম অধ্যায় (সেট), ৯ম–১০ম অধ্যায় (পিথাগোরাসের উপপাদ্য ও বৃত্ত) ও ১১শ অধ্যায় (তথ্য ও উপাত্ত)",
        ),
        SylSpec(
          "৮", "sci", "বিজ্ঞান (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম থেকে ৭ম অধ্যায় পর্যন্ত",
          "বার্ষিক", "৮ম থেকে ১৪শ অধ্যায় পর্যন্ত",
        ),
        SylSpec(
          "৮", "bgs", "বাংলাদেশ ও বিশ্বপরিচয় (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম থেকে ৭ম অধ্যায় পর্যন্ত",
          "বার্ষিক", "৮ম থেকে ১৪শ অধ্যায় পর্যন্ত",
        ),
        SylSpec(
          "৮", "ict", "আইসিটি (ICT) (নয়ন কুমার মন্ডল)",
          "পূর্ণমান ৫০ (MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য়, ৪র্থ ও ৫ম অধ্যায়",
        ),
        SylSpec(
          "৮", "rel", "ধর্ম ও নৈতিক শিক্ষা (আব্দুল লতিফ / সুমন মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য়, ৪র্থ ও ৫ম অধ্যায়",
        ),
        SylSpec(
          "৮", "agri", "কৃষিশিক্ষা / গার্হস্থ্য বিজ্ঞান",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম থেকে ৩য় অধ্যায় পর্যন্ত",
          "বার্ষিক", "৪র্থ থেকে ৬ষ্ঠ অধ্যায় পর্যন্ত",
        ),

        // ৪. ৯ম শ্রেণি (অর্ধবার্ষিক ও বার্ষিক) — আবশ্যিক, বিজ্ঞান ও মানবিক
        SylSpec(
          "৯", "ban1", "[আবশ্যিক] বাংলা ১ম পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "গদ্য ১–৫, কবিতা ১–৫",
          "বার্ষিক", "গদ্য ৬–১০, কবিতা ৬–১০, উপন্যাস (প্রথম অর্ধেক)",
        ),
        SylSpec(
          "৯", "ban2", "[আবশ্যিক] বাংলা ২য় পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ১০০ (নির্মিতি ৭০ + ব্যাকরণ ৩০)",
          "অর্ধবার্ষিক", "ধ্বনিতত্ত্ব, শব্দতত্ত্ব ও নির্মিতির ১ম অংশ",
          "বার্ষিক", "সমাস, উপসর্গ, প্রত্যয় ও নির্মিতির ২য় অংশ",
        ),
        SylSpec(
          "৯", "eng1", "[আবশ্যিক] ইংরেজি ১ম পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ১০০ (Reading ৫০ + Writing ৫০)",
          "অর্ধবার্ষিক", "Units 1 – 4",
          "বার্ষিক", "Units 5 – 9",
        ),
        SylSpec(
          "৯", "eng2", "[আবশ্যিক] ইংরেজি ২য় পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ১০০ (Writing ৪০ + Grammar ৬০)",
          "অর্ধবার্ষিক", "Grammar (১–৫নং আইটেম) ও Writing (১ম অংশ)",
          "বার্ষিক", "Grammar (৬–১০নং আইটেম) ও Writing (২য় অংশ)",
        ),
        SylSpec(
          "৯", "math", "[আবশ্যিক] সাধারণ গণিত (মোহাঃ আসগার আলী)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "অধ্যায় ১, ২, ৩ (বীজগণিত) ও অধ্যায় ৬ (জ্যামিতি)",
          "বার্ষিক", "অধ্যায় ৪, ৫ (বীজগণিত), অধ্যায় ৭, ৮ (বৃত্ত) ও অধ্যায় ১৭ (পরিসংখ্যান)",
        ),
        SylSpec(
          "৯", "ict", "[আবশ্যিক] আইসিটি (নয়ন কুমার মন্ডল)",
          "পূর্ণমান ৫০ (MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য় ও ৪র্থ অধ্যায়",
        ),
        SylSpec(
          "৯", "rel", "[আবশ্যিক] ধর্ম (আব্দুল লতিফ / সুমন মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য় অধ্যায়",
        ),
        SylSpec(
          "৯", "phy", "[বিজ্ঞান] পদার্থবিজ্ঞান (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "অধ্যায় ১, ২, ৩",
          "বার্ষিক", "অধ্যায় ৪, ৫, ৬, ৭",
        ),
        SylSpec(
          "৯", "che", "[বিজ্ঞান] রসায়ন (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "অধ্যায় ১, ২, ৩, ৪",
          "বার্ষিক", "অধ্যায় ৫, ৬, ৭, ৮",
        ),
        SylSpec(
          "৯", "bio", "[বিজ্ঞান] জীববিজ্ঞান (নির্ধারিত শিক্ষক)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "অধ্যায় ১, ২, ৩, ৪",
          "বার্ষিক", "অধ্যায় ৫, ৬, ৭, ৮, ৯",
        ),
        SylSpec(
          "৯", "hmath", "[বিজ্ঞান] উচ্চতর গণিত (মোহাঃ আসগার আলী)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "অধ্যায় ১, ২, ৩, ৭",
          "বার্ষিক", "অধ্যায় ৪, ৫, ৮, ১১",
        ),
        SylSpec(
          "৯", "bgs", "[বিজ্ঞান] বা. ও বিশ্বপরিচয় (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "অধ্যায় ১ – ৫",
          "বার্ষিক", "অধ্যায় ৬ – ১০",
        ),
        SylSpec(
          "৯", "his", "[মানবিক] ইতিহাস ও বিশ্বসভ্যতা (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "অধ্যায় ১ – ৪",
          "বার্ষিক", "অধ্যায় ৫ – ৯",
        ),
        SylSpec(
          "৯", "geo", "[মানবিক] ভূগোল ও পরিবেশ (নির্ধারিত শিক্ষক)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "অধ্যায় ১ – ৪",
          "বার্ষিক", "অধ্যায় ৫ – ৯",
        ),
        SylSpec(
          "৯", "civ", "[মানবিক] পৌরনীতি ও নাগরিকতা (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "অধ্যায় ১ – ৩",
          "বার্ষিক", "অধ্যায় ৪ – ৭",
        ),
        SylSpec(
          "৯", "eco", "[মানবিক] অর্থনীতি (নির্ধারিত শিক্ষক)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "অধ্যায় ১ – ৩",
          "বার্ষিক", "অধ্যায় ৪ – ৬",
        ),
        SylSpec(
          "৯", "gsci", "[মানবিক] সাধারণ বিজ্ঞান (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "অর্ধবার্ষিক", "অধ্যায় ১ – ৪",
          "বার্ষিক", "অধ্যায় ৫ – ৯",
        ),
        SylSpec(
          "৯", "agri", "[মানবিক/ঐচ্ছিক] কৃষি / গার্হস্থ্য বিজ্ঞান",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "অর্ধবার্ষিক", "১ম ও ২য় অধ্যায়",
          "বার্ষিক", "৩য় ও ৪র্থ অধ্যায়",
        ),

        // ৫. ১০ম শ্রেণি (প্রাক-নির্বাচনী ও নির্বাচনী) — আবশ্যিক, বিজ্ঞান ও মানবিক
        SylSpec(
          "১০", "ban1", "[আবশ্যিক] বাংলা ১ম পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "গদ্য ১১–১৫, কবিতা ১১–১৫, উপন্যাস (বাকি অংশ) ও নাটক",
          "নির্বাচনী", "সম্পূর্ণ বই (বোর্ড সিলেবাস অনুযায়ী)",
        ),
        SylSpec(
          "১০", "ban2", "[আবশ্যিক] বাংলা ২য় পত্র (ছবি রাণী মন্ডল)",
          "পূর্ণমান ১০০ (নির্মিতি ৭০ + ব্যাকরণ ৩০)",
          "প্রাক-নির্বাচনী", "বাক্যতত্ত্ব, বাচ্য, উক্তি ও নির্মিতির শেষ অংশ",
          "নির্বাচনী", "সম্পূর্ণ বই (বোর্ড সিলেবাস অনুযায়ী)",
        ),
        SylSpec(
          "১০", "eng1", "[আবশ্যিক] ইংরেজি ১ম পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ১০০ (Reading ৫০ + Writing ৫০)",
          "প্রাক-নির্বাচনী", "Units 10 – 14",
          "নির্বাচনী", "সম্পূর্ণ বই (Units 1 – 14)",
        ),
        SylSpec(
          "১০", "eng2", "[আবশ্যিক] ইংরেজি ২য় পত্র (মোঃ রাশেদুল ইসলাম)",
          "পূর্ণমান ১০০ (Writing ৪০ + Grammar ৬০)",
          "প্রাক-নির্বাচনী", "সম্পূর্ণ Grammar ও Writing রিভিশন",
          "নির্বাচনী", "সম্পূর্ণ বই ও বোর্ড মডেল প্রশ্ন",
        ),
        SylSpec(
          "১০", "math", "[আবশ্যিক] সাধারণ গণিত (মোহাঃ আসগার আলী)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "অধ্যায় ৯, ১০ (ত্রিকোণমিতি), অধ্যায় ১১, ১২, ১৩ ও অধ্যায় ১৬ (পরিমিতি)",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "ict", "[আবশ্যিক] আইসিটি (নয়ন কুমার মন্ডল)",
          "পূর্ণমান ৫০ (MCQ ২৫ + ব্যবহারিক ২৫)",
          "প্রাক-নির্বাচনী", "৫ম ও ৬ষ্ঠ অধ্যায়",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "rel", "[আবশ্যিক] ধর্ম (আব্দুল লতিফ / সুমন মন্ডল)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "৪র্থ ও ৫ম অধ্যায়",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "phy", "[বিজ্ঞান] পদার্থবিজ্ঞান (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "প্রাক-নির্বাচনী", "অধ্যায় ৮ থেকে ১৪ পর্যন্ত",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "che", "[বিজ্ঞান] রসায়ন (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "প্রাক-নির্বাচনী", "অধ্যায় ৯ থেকে ১২ পর্যন্ত",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "bio", "[বিজ্ঞান] জীববিজ্ঞান (নির্ধারিত শিক্ষক)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "প্রাক-নির্বাচনী", "অধ্যায় ১০ থেকে ১৪ পর্যন্ত",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "hmath", "[বিজ্ঞান] উচ্চতর গণিত (মোহাঃ আসগার আলী)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "প্রাক-নির্বাচনী", "অধ্যায় ৬, ৯, ১০, ১২, ১৩, ১৪",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "bgs", "[বিজ্ঞান] বা. ও বিশ্বপরিচয় (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "অধ্যায় ১১ – ১৬",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "his", "[মানবিক] ইতিহাস ও বিশ্বসভ্যতা (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "অধ্যায় ১০ – ১৪",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "geo", "[মানবিক] ভূগোল ও পরিবেশ (নির্ধারিত শিক্ষক)",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "প্রাক-নির্বাচনী", "অধ্যায় ১০ – ১৪",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "civ", "[মানবিক] পৌরনীতি ও নাগরিকতা (মাহবুবা খানম)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "অধ্যায় ৮ – ১১",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "eco", "[মানবিক] অর্থনীতি (নির্ধারিত শিক্ষক)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "অধ্যায় ৭ – ১০",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "gsci", "[মানবিক] সাধারণ বিজ্ঞান (মোঃ মামুনুর রশিদ)",
          "পূর্ণমান ১০০ (সৃজনশীল ৭০ + MCQ ৩০)",
          "প্রাক-নির্বাচনী", "অধ্যায় ১০ – ১৪",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
        SylSpec(
          "১০", "agri", "[মানবিক/ঐচ্ছিক] কৃষি / গার্হস্থ্য বিজ্ঞান",
          "পূর্ণমান ১০০ (সৃজনশীল ৫০ + MCQ ২৫ + ব্যবহারিক ২৫)",
          "প্রাক-নির্বাচনী", "৫ম ও ৬ষ্ঠ অধ্যায়",
          "নির্বাচনী", "সম্পূর্ণ বই",
        ),
      )

    specs.flatMap { s ->
      val clsKey = SchoolFormatters.classToDocKey(s.cls)
      val ex1Key = SchoolFormatters.examToDocKey(s.firstExamType)
      val ex2Key = SchoolFormatters.examToDocKey(s.secondExamType)
      listOf(
        ExamSyllabusEntry(
          id = "syl_2026_c${clsKey}_${ex1Key}_${s.code}",
          schoolClass = s.cls,
          examType = s.firstExamType,
          subject = s.subject,
          topics = s.firstTopics,
          marksDistribution = s.marks,
        ),
        ExamSyllabusEntry(
          id = "syl_2026_c${clsKey}_${ex2Key}_${s.code}",
          schoolClass = s.cls,
          examType = s.secondExamType,
          subject = s.subject,
          topics = s.secondTopics,
          marksDistribution = s.marks,
        ),
      )
    }
  }

  val DEFAULT_CLASSROOM_CAMERAS: List<ClassroomCameraFeed> =
    listOf(
      ClassroomCameraFeed(
        id = "cam_room_6",
        roomNumber = "কক্ষ ৬",
        roomName = "ষষ্ঠ শ্রেণি কক্ষ",
        schoolClass = "৬",
        cameraLabel = "Room 06 HD IP Camera (North Wall)",
        streamUrl = "",
        isOnline = true,
        statusNote = "কক্ষ মনিটরিং ও লাইভ ক্লাস রুটিন সক্রিয়। এডমিন সেটিংস থেকে HTTPS ক্যামেরা স্ট্রিম লিংক যুক্ত করা যাবে।",
      ),
      ClassroomCameraFeed(
        id = "cam_room_7",
        roomNumber = "কক্ষ ৭",
        roomName = "সপ্তম শ্রেণি কক্ষ",
        schoolClass = "৭",
        cameraLabel = "Room 07 HD IP Camera (North Wall)",
        streamUrl = "",
        isOnline = true,
        statusNote = "কক্ষ মনিটরিং ও লাইভ ক্লাস রুটিন সক্রিয়। এডমিন HTTPS লাইভ ফিড সংযুক্ত করতে পারবেন।",
      ),
      ClassroomCameraFeed(
        id = "cam_room_8",
        roomNumber = "কক্ষ ৮",
        roomName = "অষ্টম শ্রেণি কক্ষ",
        schoolClass = "৮",
        cameraLabel = "Room 08 HD IP Camera (Front Corner)",
        streamUrl = "",
        isOnline = true,
        statusNote = "কক্ষ মনিটরিং ও লাইভ ক্লাস রুটিন সক্রিয়। এডমিন HTTPS লাইভ ফিড সংযুক্ত করতে পারবেন।",
      ),
      ClassroomCameraFeed(
        id = "cam_room_9",
        roomNumber = "কক্ষ ৯",
        roomName = "নবম শ্রেণি কক্ষ",
        schoolClass = "৯",
        cameraLabel = "Room 09 HD IP Camera (Front Corner)",
        streamUrl = "",
        isOnline = true,
        statusNote = "বিজ্ঞান ও মানবিক শাখার শ্রেণি কক্ষ মনিটরিং সক্রিয়।",
      ),
      ClassroomCameraFeed(
        id = "cam_room_10",
        roomNumber = "কক্ষ ১০",
        roomName = "দশম শ্রেণি (এসএসসি) কক্ষ",
        schoolClass = "১০",
        cameraLabel = "Room 10 HD IP Camera (Front Corner)",
        streamUrl = "",
        isOnline = true,
        statusNote = "এসএসসি পরীক্ষার্থীদের শ্রেণি কক্ষ মনিটরিং সক্রিয়।",
      ),
      ClassroomCameraFeed(
        id = "cam_room_lab",
        roomNumber = "ল্যাব-০১",
        roomName = "শেখ রাসেল কম্পিউটার ও বিজ্ঞান ল্যাব",
        schoolClass = "all",
        cameraLabel = "Computer & Science Lab HD Camera",
        streamUrl = "",
        isOnline = true,
        statusNote = "আইসিটি ও ব্যবহারিক ক্লাস মনিটরিং ক্যামেরা।",
      ),
    )

  const val SSC_COACHING_TITLE_BN = "২০২৭ সালের এস.এস.সি পরীক্ষার্থীদের অতিরিক্ত ক্লাস রুটিন"
  const val SSC_COACHING_INFO_BN =
    "সকাল ১০.০০ – দুপুর ২.০০ • প্রথম ৩ পিরিয়ড ৪৫ মি. ও পরবর্তী পিরিয়ড ৪০ মি. (মোট ৬ পিরিয়ড)"
  const val SSC_COACHING_MASTER_NOTES_BN =
    "বিঃদ্রঃ • অতিরিক্ত ক্লাস প্রতিদিন সকাল ১০:০০ টা থেকে শুরু হয়ে প্রথম ৩টি পিরিয়ড ৪৫ মিনিট করে (১০.০০–১২.১৫) এবং পরবর্তী পিরিয়ডগুলো ৪০ মিনিট করে মোট ৬টি ক্লাসে দুপুর ২:০০ টায় শেষ হবে।\n" +
      "• মূল রুটিনে ২য় ও ৩য় ঘণ্টা একত্রে দেখানো হয়েছে — এখানে বিজ্ঞান ও মানবিক উভয় গ্রুপের সময়সূচি আলাদাভাবে দেয়া হলো।\n" +
      "• প্রতিটি পিরিয়ড শুরুর আগে সংশ্লিষ্ট শিক্ষক ও শিক্ষার্থীর অ্যাপে স্বয়ংক্রিয় নোটিফিকেশন যাবে।"

  val DEFAULT_SSC_COACHING_SLOTS: List<SscCoachingSlot> =
    listOf(
      // রবিবার (১ম থেকে ৬ষ্ঠ পিরিয়ড: ১০.০০–২.০০)
      SscCoachingSlot(
        id = "ssc_sun_1",
        dayOfWeek = "রবিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.০০ – ১০.৪৫",
        subject = "গণিত",
        teacherName = "আসগার আলী",
        room = "কক্ষ ১০",
        topicNote = "১ম পিরিয়ড (৪৫ মি.) • সাধারণ গণিত সৃজনশীল ও অনুশীলন",
      ),
      SscCoachingSlot(
        id = "ssc_sun_2",
        dayOfWeek = "রবিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.৪৫ – ১১.৩০",
        subject = "বাংলা ১ম",
        teacherName = "সুমন কুমার মন্ডল",
        room = "কক্ষ ১০",
        topicNote = "২য় পিরিয়ড (৪৫ মি.) • গদ্য, কবিতা ও সৃজনশীল আলোচনা",
      ),
      SscCoachingSlot(
        id = "ssc_sun_3",
        dayOfWeek = "রবিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১১.৩০ – ১২.১৫",
        subject = "ইংরেজি ১ম",
        teacherName = "সেলিনা বেগম",
        room = "কক্ষ ১০",
        topicNote = "৩য় পিরিয়ড (৪৫ মি.) • Reading Passage ও Writing অনুশীলন",
      ),
      SscCoachingSlot(
        id = "ssc_sun_4",
        dayOfWeek = "রবিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.১৫ – ১২.৫৫",
        subject = "বিজ্ঞান / বাংলাদেশ ও বিশ্বপরিচয় (বাংঃবিঃপরিঃ)",
        teacherName = "ফজলুর রহমান / মাহবুবা খানম",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৪র্থ পিরিয়ড (৪০ মি.) • মানবিক: বিজ্ঞান (ফজলুর রহমান) | বিজ্ঞান: বাংঃবিঃপরিঃ (মাহবুবা খানম)",
      ),
      SscCoachingSlot(
        id = "ssc_sun_5",
        dayOfWeek = "রবিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.৫৫ – ১.৩৫",
        subject = "ভূগোল / পদার্থবিজ্ঞান",
        teacherName = "নয়ন কুমার মন্ডল / মামুনুর রশিদ",
        teacherEmail = SchoolOfficialInfo.APP_CREATOR_EMAIL,
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৫ম পিরিয়ড (৪০ মি.) • মানবিক: ভূগোল (নয়ন কুমার মন্ডল) | বিজ্ঞান: পদার্থবিজ্ঞান (মামুনুর রশিদ)",
      ),
      SscCoachingSlot(
        id = "ssc_sun_6",
        dayOfWeek = "রবিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১.৩৫ – ২.০০",
        subject = "পৌরনীতি / জীববিজ্ঞান",
        teacherName = "ছবি রানী মন্ডল / রাশেদুল ইসলাম",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৬ষ্ঠ পিরিয়ড (২:০০ সমাপ্ত) • মানবিক: পৌরনীতি (ছবি রানী মন্ডল) | বিজ্ঞান: জীববিজ্ঞান (রাশেদুল ইসলাম)",
      ),

      // সোমবার (১ম থেকে ৬ষ্ঠ পিরিয়ড: ১০.০০–২.০০)
      SscCoachingSlot(
        id = "ssc_mon_1",
        dayOfWeek = "সোমবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.০০ – ১০.৪৫",
        subject = "গণিত",
        teacherName = "আসগার আলী",
        room = "কক্ষ ১০",
        topicNote = "১ম পিরিয়ড (৪৫ মি.) • সাধারণ গণিত সৃজনশীল ও অনুশীলন",
      ),
      SscCoachingSlot(
        id = "ssc_mon_2",
        dayOfWeek = "সোমবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.৪৫ – ১১.৩০",
        subject = "বাংলা ১ম",
        teacherName = "সুমন কুমার মন্ডল",
        room = "কক্ষ ১০",
        topicNote = "২য় পিরিয়ড (৪৫ মি.) • গদ্য, কবিতা ও সৃজনশীল আলোচনা",
      ),
      SscCoachingSlot(
        id = "ssc_mon_3",
        dayOfWeek = "সোমবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১১.৩০ – ১২.১৫",
        subject = "ইংরেজি ১ম",
        teacherName = "সেলিনা বেগম",
        room = "কক্ষ ১০",
        topicNote = "৩য় পিরিয়ড (৪৫ মি.) • Reading Passage ও Writing অনুশীলন",
      ),
      SscCoachingSlot(
        id = "ssc_mon_4",
        dayOfWeek = "সোমবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.১৫ – ১২.৫৫",
        subject = "বিজ্ঞান / বাংলাদেশ ও বিশ্বপরিচয় (বাংঃবিঃপরিঃ)",
        teacherName = "ফজলুর রহমান / মাহবুবা খানম",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৪র্থ পিরিয়ড (৪০ মি.) • মানবিক: বিজ্ঞান (ফজলুর রহমান) | বিজ্ঞান: বাংঃবিঃপরিঃ (মাহবুবা খানম)",
      ),
      SscCoachingSlot(
        id = "ssc_mon_5",
        dayOfWeek = "সোমবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.৫৫ – ১.৩৫",
        subject = "ভূগোল / পদার্থবিজ্ঞান",
        teacherName = "নয়ন কুমার মন্ডল / মামুনুর রশিদ",
        teacherEmail = SchoolOfficialInfo.APP_CREATOR_EMAIL,
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৫ম পিরিয়ড (৪০ মি.) • মানবিক: ভূগোল (নয়ন কুমার মন্ডল) | বিজ্ঞান: পদার্থবিজ্ঞান (মামুনুর রশিদ)",
      ),
      SscCoachingSlot(
        id = "ssc_mon_6",
        dayOfWeek = "সোমবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১.৩৫ – ২.০০",
        subject = "পৌরনীতি / জীববিজ্ঞান",
        teacherName = "ছবি রানী মন্ডল / রাশেদুল ইসলাম",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৬ষ্ঠ পিরিয়ড (২:০০ সমাপ্ত) • মানবিক: পৌরনীতি (ছবি রানী মন্ডল) | বিজ্ঞান: জীববিজ্ঞান (রাশেদুল ইসলাম)",
      ),

      // মঙ্গলবার (১ম থেকে ৬ষ্ঠ পিরিয়ড: ১০.০০–২.০০)
      SscCoachingSlot(
        id = "ssc_tue_1",
        dayOfWeek = "মঙ্গলবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.০০ – ১০.৪৫",
        subject = "আইসিটি",
        teacherName = "নয়ন কুমার মন্ডল",
        room = "ল্যাব-০১ / কক্ষ ১০",
        topicNote = "১ম পিরিয়ড (৪৫ মি.) • তথ্য ও যোগাযোগ প্রযুক্তি ও ব্যবহারিক প্রস্তুতি",
      ),
      SscCoachingSlot(
        id = "ssc_tue_2",
        dayOfWeek = "মঙ্গলবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.৪৫ – ১১.৩০",
        subject = "ইতিহাস / রসায়ন",
        teacherName = "কায়েম উদ্দীন শাহ্ / মামুনুর রশিদ",
        teacherEmail = SchoolOfficialInfo.APP_CREATOR_EMAIL,
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "২য় পিরিয়ড (৪৫ মি.) • মানবিক: ইতিহাস (কায়েম উদ্দীন শাহ্) | বিজ্ঞান: রসায়ন (মামুনুর রশিদ)",
      ),
      SscCoachingSlot(
        id = "ssc_tue_3",
        dayOfWeek = "মঙ্গলবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১১.৩০ – ১২.১৫",
        subject = "ইতিহাস / রসায়ন",
        teacherName = "কায়েম উদ্দীন শাহ্ / রাশেদুল ইসলাম",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৩য় পিরিয়ড (৪৫ মি.) • মানবিক: ইতিহাস (কায়েম উদ্দীন শাহ্) | বিজ্ঞান: রসায়ন (রাশেদুল ইসলাম)",
      ),
      SscCoachingSlot(
        id = "ssc_tue_4",
        dayOfWeek = "মঙ্গলবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.১৫ – ১২.৫৫",
        subject = "হিন্দুধর্ম / ইসলাম ধর্ম",
        teacherName = "সুমন কুমার মন্ডল / রেজাউল করিম",
        room = "কক্ষ ১০",
        topicNote = "৪র্থ পিরিয়ড (৪০ মি.) • ধর্ম ও নৈতিক শিক্ষা",
      ),
      SscCoachingSlot(
        id = "ssc_tue_5",
        dayOfWeek = "মঙ্গলবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.৫৫ – ১.৩৫",
        subject = "বাংলা ২য়",
        teacherName = "অসিত চন্দ্র মন্ডল",
        room = "কক্ষ ১০",
        topicNote = "৫ম পিরিয়ড (৪০ মি.) • বাংলা ব্যাকরণ ও নির্মিতি",
      ),
      SscCoachingSlot(
        id = "ssc_tue_6",
        dayOfWeek = "মঙ্গলবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১.৩৫ – ২.০০",
        subject = "কৃষিশিক্ষা / উচ্চতর গণিত",
        teacherName = "মাহফুজার রহমান / আসগার আলী",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৬ষ্ঠ পিরিয়ড (২:০০ সমাপ্ত) • মানবিক: কৃষিশিক্ষা (মাহফুজার রহমান) | বিজ্ঞান: উচ্চতর গণিত (আসগার আলী)",
      ),

      // বুধবার (১ম থেকে ৬ষ্ঠ পিরিয়ড: ১০.০০–২.০০)
      SscCoachingSlot(
        id = "ssc_wed_1",
        dayOfWeek = "বুধবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.০০ – ১০.৪৫",
        subject = "গণিত",
        teacherName = "আসগার আলী",
        room = "কক্ষ ১০",
        topicNote = "১ম পিরিয়ড (৪৫ মি.) • জ্যামিতি ও পরিমিতি সৃজনশীল",
      ),
      SscCoachingSlot(
        id = "ssc_wed_2",
        dayOfWeek = "বুধবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.৪৫ – ১১.৩০",
        subject = "ইতিহাস / রসায়ন",
        teacherName = "কায়েম উদ্দীন শাহ্ / মামুনুর রশিদ",
        teacherEmail = SchoolOfficialInfo.APP_CREATOR_EMAIL,
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "২য় পিরিয়ড (৪৫ মি.) • মানবিক: ইতিহাস (কায়েম উদ্দীন শাহ্) | বিজ্ঞান: রসায়ন (মামুনুর রশিদ)",
      ),
      SscCoachingSlot(
        id = "ssc_wed_3",
        dayOfWeek = "বুধবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১১.৩০ – ১২.১৫",
        subject = "ইতিহাস / রসায়ন",
        teacherName = "কায়েম উদ্দীন শাহ্ / রাশেদুল ইসলাম",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৩য় পিরিয়ড (৪৫ মি.) • মানবিক: ইতিহাস (কায়েম উদ্দীন শাহ্) | বিজ্ঞান: রসায়ন (রাশেদুল ইসলাম)",
      ),
      SscCoachingSlot(
        id = "ssc_wed_4",
        dayOfWeek = "বুধবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.১৫ – ১২.৫৫",
        subject = "হিন্দুধর্ম / ইসলাম ধর্ম",
        teacherName = "সুমন কুমার মন্ডল / রেজাউল করিম",
        room = "কক্ষ ১০",
        topicNote = "৪র্থ পিরিয়ড (৪০ মি.) • ধর্ম ও নৈতিক শিক্ষা",
      ),
      SscCoachingSlot(
        id = "ssc_wed_5",
        dayOfWeek = "বুধবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.৫৫ – ১.৩৫",
        subject = "বাংলা ২য়",
        teacherName = "অসিত চন্দ্র মন্ডল",
        room = "কক্ষ ১০",
        topicNote = "৫ম পিরিয়ড (৪০ মি.) • বাংলা ব্যাকরণ ও নির্মিতি",
      ),
      SscCoachingSlot(
        id = "ssc_wed_6",
        dayOfWeek = "বুধবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১.৩৫ – ২.০০",
        subject = "কৃষিশিক্ষা / উচ্চতর গণিত",
        teacherName = "মাহফুজার রহমান / আসগার আলী",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৬ষ্ঠ পিরিয়ড (২:০০ সমাপ্ত) • মানবিক: কৃষিশিক্ষা (মাহফুজার রহমান) | বিজ্ঞান: উচ্চতর গণিত (আসগার আলী)",
      ),

      // বৃহস্পতিবার (১ম থেকে ৬ষ্ঠ পিরিয়ড: ১০.০০–২.০০)
      SscCoachingSlot(
        id = "ssc_thu_1",
        dayOfWeek = "বৃহস্পতিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.০০ – ১০.৪৫",
        subject = "গণিত",
        teacherName = "আসগার আলী",
        room = "কক্ষ ১০",
        topicNote = "১ম পিরিয়ড (৪৫ মি.) • সাধারণ গণিত অধ্যায়ভিত্তিক অনুশীলন",
      ),
      SscCoachingSlot(
        id = "ssc_thu_2",
        dayOfWeek = "বৃহস্পতিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১০.৪৫ – ১১.৩০",
        subject = "ইতিহাস / রসায়ন",
        teacherName = "কায়েম উদ্দীন শাহ্ / মামুনুর রশিদ",
        teacherEmail = SchoolOfficialInfo.APP_CREATOR_EMAIL,
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "২য় পিরিয়ড (৪৫ মি.) • মানবিক: ইতিহাস (কায়েম উদ্দীন শাহ্) | বিজ্ঞান: রসায়ন (মামুনুর রশিদ)",
      ),
      SscCoachingSlot(
        id = "ssc_thu_3",
        dayOfWeek = "বৃহস্পতিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১১.৩০ – ১২.১৫",
        subject = "ইতিহাস / রসায়ন",
        teacherName = "কায়েম উদ্দীন শাহ্ / রাশেদুল ইসলাম",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৩য় পিরিয়ড (৪৫ মি.) • মানবিক: ইতিহাস (কায়েম উদ্দীন শাহ্) | বিজ্ঞান: রসায়ন (রাশেদুল ইসলাম)",
      ),
      SscCoachingSlot(
        id = "ssc_thu_4",
        dayOfWeek = "বৃহস্পতিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.১৫ – ১২.৫৫",
        subject = "হিন্দুধর্ম / ইসলাম ধর্ম",
        teacherName = "সুমন কুমার মন্ডল / রেজাউল করিম",
        room = "কক্ষ ১০",
        topicNote = "৪র্থ পিরিয়ড (৪০ মি.) • ধর্ম ও নৈতিক শিক্ষা",
      ),
      SscCoachingSlot(
        id = "ssc_thu_5",
        dayOfWeek = "বৃহস্পতিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১২.৫৫ – ১.৩৫",
        subject = "বাংলা ২য়",
        teacherName = "অসিত চন্দ্র মন্ডল",
        room = "কক্ষ ১০",
        topicNote = "৫ম পিরিয়ড (৪০ মি.) • বাংলা ব্যাকরণ ও নির্মিতি",
      ),
      SscCoachingSlot(
        id = "ssc_thu_6",
        dayOfWeek = "বৃহস্পতিবার",
        batchName = "সকল ব্যাচ",
        timeRange = "১.৩৫ – ২.০০",
        subject = "কৃষিশিক্ষা / উচ্চতর গণিত",
        teacherName = "মাহফুজার রহমান / আসগার আলী",
        room = "কক্ষ ১০ (গ্রুপভিত্তিক)",
        topicNote = "৬ষ্ঠ পিরিয়ড (২:০০ সমাপ্ত) • মানবিক: কৃষিশিক্ষা (মাহফুজার রহমান) | বিজ্ঞান: উচ্চতর গণিত (আসগার আলী)",
      ),
    )

  val MODEL_TEST_2027_MATRIX: List<AnnualExamDateRow> =
    listOf(
      AnnualExamDateRow("2026-12-17", "১৭/১২/২৬", "বৃহস্পতিবার", mapOf("১০" to "বাংলা ১ম পত্র")),
      AnnualExamDateRow("2026-12-19", "১৯/১২/২৬", "শনিবার", mapOf("১০" to "বাংলা ২য় পত্র")),
      AnnualExamDateRow("2026-12-20", "২০/১২/২৬", "রবিবার", mapOf("১০" to "ইংরেজি ১ম পত্র")),
      AnnualExamDateRow("2026-12-21", "২১/১২/২৬", "সোমবার", mapOf("১০" to "ইংরেজি ২য় পত্র")),
      AnnualExamDateRow("2026-12-22", "২২/১২/২৬", "মঙ্গলবার", mapOf("১০" to "ইসলাম ধর্ম / হিন্দু ধর্ম")),
      AnnualExamDateRow("2026-12-23", "২৩/১২/২৬", "বুধবার", mapOf("১০" to "বাং. ও বিশ্বপরিচয় / বিজ্ঞান")),
      AnnualExamDateRow("2026-12-24", "২৪/১২/২৬", "বৃহস্পতিবার", mapOf("১০" to "পদার্থবিজ্ঞান / ইতিহাস")),
      AnnualExamDateRow("2026-12-26", "২৬/১২/২৬", "শনিবার", mapOf("১০" to "গণিত")),
      AnnualExamDateRow("2026-12-27", "২৭/১২/২৬", "রবিবার", mapOf("১০" to "রসায়ন / ভূগোল")),
      AnnualExamDateRow("2026-12-28", "২৮/১২/২৬", "সোমবার", mapOf("১০" to "জীববিজ্ঞান / পৌরনীতি")),
      AnnualExamDateRow("2026-12-29", "২৯/১২/২৬", "মঙ্গলবার", mapOf("১০" to "উচ্চতর গণিত / কৃষি শিক্ষা")),
      AnnualExamDateRow("2026-12-30", "৩০/১২/২৬", "বুধবার", mapOf("১০" to "তথ্য ও যোগাযোগ প্রযুক্তি")),
    )

  val JUNIOR_SCHOLARSHIP_2026_MATRIX: List<AnnualExamDateRow> =
    listOf(
      AnnualExamDateRow("2026-12-08", "০৮/১২/২০২৬", "মঙ্গলবার", mapOf("৮" to "বাংলা (বিষয় কোড: ১০১)")),
      AnnualExamDateRow("2026-12-10", "১০/১২/২০২৬", "বৃহস্পতিবার", mapOf("৮" to "ইংরেজি (বিষয় কোড: ১০৭)")),
      AnnualExamDateRow("2026-12-13", "১৩/১২/২০২৬", "রবিবার", mapOf("৮" to "গণিত (বিষয় কোড: ১০৯)")),
      AnnualExamDateRow("2026-12-15", "১৫/১২/২০২৬", "মঙ্গলবার", mapOf("৮" to "বিজ্ঞান (বিষয় কোড: ১২৭) ও বাংলাদেশ ও বিশ্ব পরিচয় (বিষয় কোড: ১৫০)")),
    )
}

