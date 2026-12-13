package com.example.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SignatureMode(val key: String, val labelBn: String) {
    LINE("line", "খালি স্বাক্ষর রেখা"),
    DRAW("draw", "স্বাক্ষর আঁকুন"),
    UPLOAD("upload", "স্বাক্ষর ছবি আপলোড");

    companion object {
        fun fromKey(key: String?): SignatureMode = entries.firstOrNull { it.key == key } ?: LINE
    }
}

enum class SealMode(val key: String, val labelBn: String) {
    ROUND("round", "বৃত্তাকার সিল"),
    RECT("rect", "আয়তাকার সিল"),
    UPLOAD("upload", "সিল ছবি আপলোড");

    companion object {
        fun fromKey(key: String?): SealMode = entries.firstOrNull { it.key == key } ?: ROUND
    }
}

enum class SealColorOption(val hex: String, val labelBn: String, val color: Color) {
    BLUE("#1E3A8A", "অফিশিয়াল নীল", Color(0xFF1E3A8A)),
    INDIGO("#4338CA", "নীল-বেগুনি", Color(0xFF4338CA)),
    BLACK("#0F172A", "কালো", Color(0xFF0F172A)),
    RED("#991B1B", "লাল", Color(0xFF991B1B));

    companion object {
        fun fromHex(hex: String?): SealColorOption =
            entries.firstOrNull { it.hex.equals(hex, ignoreCase = true) } ?: BLUE
    }
}

data class PadTableData(
    val columns: List<String>,
    val rows: List<List<String>>
)

enum class PadTemplateKey(val key: String, val chipLabel: String) {
    NONE("none", "কোনোটিই নয় (খালি)"),
    ATTESTATION("attestation", "প্রত্যয়নপত্র"),
    TESTIMONIAL("testimonial", "প্রশংসাপত্র"),
    CHARACTER("character", "চারিত্রিক সনদপত্র"),
    TRANSFER("transfer", "ছাড়পত্র (TC)"),
    BONAFIDE("bonafide", "অধ্যয়নরত সনদ"),
    APPLICATION("application", "আবেদনপত্র"),
    NOTICE("notice", "অফিশিয়াল বিজ্ঞপ্তি"),
    MEETING("meeting", "সভা/অনুষ্ঠান নোটিশ"),
    CUSTOM_TABLE("custom_table", "ছক প্রতিবেদন"),
    REGISTRATION("registration", "রেজিস্ট্রেশন"),
    FORM_FILLUP("form_fillup", "ফরম ফিলাপ"),
    UPOBRITTI("upobritti", "উপবৃত্তির আবেদন");

    companion object {
        fun fromKey(key: String?): PadTemplateKey = entries.firstOrNull { it.key == key } ?: ATTESTATION
    }
}

data class PadTemplate(
    val key: PadTemplateKey,
    val padType: String,
    val showPadType: Boolean,
    val title: String,
    val subject: String,
    val recipient: String,
    val body: String,
    val includeTable: Boolean,
    val table: PadTableData
)

data class QuickPortalLink(
    val title: String,
    val url: String,
    val accentHex: Long
)

data class PadState(
    val activeTemplate: PadTemplateKey = PadTemplateKey.ATTESTATION,
    val padType: String = PadTemplates.ATTESTATION.padType,
    val showPadType: Boolean = PadTemplates.ATTESTATION.showPadType,
    val bismillah: String = "বিসমিল্লাহির রাহমানির রাহিম",
    val officeTitle: String = "প্রধান শিক্ষকের কার্যালয়",
    val schoolName: String = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়",
    val schoolAddr: String = "ডাকঘরঃ উত্তরগ্রাম, উপজেলাঃ মহাদেবপুর, জেলাঃ নওগাঁ",
    val schoolMeta: String = "EIIN: ১২৩৩৫১ • MPO: ৮৩০৫০৬১৩০২ • স্থাপিত: ১৯৪২ • মোবাইল: +৮৮০ ১৭১৮-২২০২৬৯",
    val refNo: String = "উঃদ্বিঃউঃবিঃ/২০২৬/০১",
    val docDate: String = todayIsoDate(),
    val title: String = PadTemplates.ATTESTATION.title,
    val subject: String = PadTemplates.ATTESTATION.subject,
    val recipient: String = PadTemplates.ATTESTATION.recipient,
    val body: String = PadTemplates.ATTESTATION.body,
    val includeTable: Boolean = PadTemplates.ATTESTATION.includeTable,
    val table: PadTableData = PadTemplates.ATTESTATION.table,
    val showSig: Boolean = true,
    val sigName: String = "মোঃ ফজলুর রহমান",
    val sigRole: String = "প্রধান শিক্ষক",
    val sigOrg: String = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়",
    val sigMode: SignatureMode = SignatureMode.LINE,
    val sigImagePath: String? = null,
    val showSeal: Boolean = false,
    val sealMode: SealMode = SealMode.ROUND,
    val sealTop: String = "প্রধান শিক্ষক",
    val sealMid: String = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়",
    val sealBot: String = "মহাদেবপুর, নওগাঁ",
    val sealColorHex: String = SealColorOption.BLUE.hex,
    val sealImagePath: String? = null,
    val showWatermark: Boolean = true
) {
    fun safeExportBaseName(): String {
        val raw = title.ifBlank { subject.ifBlank { padType.ifBlank { "uttargram_pad" } } }
        val cleaned = raw.replace(Regex("[^\\u0980-\\u09FFa-zA-Z0-9_-]+"), "_").trim('_')
        return cleaned.ifBlank { "uttargram_pad" }.take(48)
    }
}

data class SavedPadSummary(
    val id: Long,
    val title: String,
    val refNo: String,
    val docDate: String,
    val createdAtEpochMs: Long,
    val state: PadState
)

object PadTemplates {
    val NONE = PadTemplate(
        key = PadTemplateKey.NONE,
        padType = "",
        showPadType = false,
        title = "",
        subject = "",
        recipient = "",
        body = "এখানে আপনার প্রয়োজনীয় চিঠি, প্রত্যয়ন, নোটিশ বা দাপ্তরিক বক্তব্য লিখুন...",
        includeTable = false,
        table = PadTableData(
            columns = listOf("ক্রমিক", "বিবরণ", "মন্তব্য"),
            rows = listOf(listOf("০১", "", ""), listOf("০২", "", ""))
        )
    )

    val ATTESTATION = PadTemplate(
        key = PadTemplateKey.ATTESTATION,
        padType = "প্রত্যয়নপত্র",
        showPadType = false,
        title = "ছাত্র/ছাত্রী প্রত্যয়নপত্র",
        subject = "নিয়মিত শিক্ষার্থী ও চারিত্রিক প্রত্যয়নপত্র প্রদান প্রসঙ্গে",
        recipient = "সংশ্লিষ্ট সকলের অবগতির জন্য:",
        body = "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, ........................................, পিতা: ........................................, মাতা: ........................................, গ্রাম: ........................, ডাকঘর: উত্তরগ্রাম, উপজেলা: মহাদেবপুর, জেলা: নওগাঁ; অত্র উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের ........ শ্রেণির একজন নিয়মিত শিক্ষার্থী। তাহার শ্রেণি রোল নং- ........ এবং জন্ম তারিখ: ......................।\n\nআমার জানামতে তাহার স্বভাব ও চরিত্র উত্তম এবং সে রাষ্ট্র ও সমাজবিরোধী কোনো কার্যকলাপে জড়িত নহে। আমি তাহার উজ্জ্বল ভবিষ্যৎ ও সর্বাঙ্গীণ মঙ্গল কামনা করি।",
        includeTable = false,
        table = PadTableData(
            columns = listOf("তথ্য", "বিবরণ"),
            rows = listOf(listOf("শিক্ষার্থীর নাম", ""), listOf("শ্রেণি ও রোল", ""))
        )
    )

    val TESTIMONIAL = PadTemplate(
        key = PadTemplateKey.TESTIMONIAL,
        padType = "প্রশংসাপত্র",
        showPadType = false,
        title = "প্রশংসাপত্র (Testimonial)",
        subject = "প্রশংসাপত্র প্রদান প্রসঙ্গে",
        recipient = "সংশ্লিষ্ট কর্তৃপক্ষ সমীপে:",
        body = "এই মর্মে প্রশংসাপত্র প্রদান করা যাইতেছে যে, ........................................, পিতা: ........................................, মাতা: ........................................; অত্র বিদ্যালয় হইতে মাধ্যমিক স্কুল সার্টিফিকেট (SSC) / অভ্যন্তরীণ পরীক্ষা ........ সনে নিয়মিত পরীক্ষার্থী হিসাবে অংশগ্রহণ করিয়া ........ বিভাগে জিপিএ ........ অর্জনপূর্বক উত্তীর্ণ হইয়াছে।\n\nবিদ্যালয়ে অধ্যয়নকালে তাহার চালচলন, শৃঙ্খলাবোধ ও চরিত্র অত্যন্ত সন্তোষজনক ছিল। আমি তাহার জীবনের সর্বক্ষেত্রে সাফল্য কামনা করি।",
        includeTable = true,
        table = PadTableData(
            columns = listOf("পরীক্ষার নাম", "সাল", "রোল/রেজিঃ", "অর্জিত জিপিএ"),
            rows = listOf(listOf("এসএসসি / বার্ষিক", "২০২৬", "", ""))
        )
    )

    val APPLICATION = PadTemplate(
        key = PadTemplateKey.APPLICATION,
        padType = "আবেদনপত্র",
        showPadType = false,
        title = "দাপ্তরিক আবেদনপত্র / সুপারিশ",
        subject = "দাপ্তরিক অনুমোদন ও প্রয়োজনীয় ব্যবস্থা গ্রহণ প্রসঙ্গে",
        recipient = "বরাবর,\nউপজেলা মাধ্যমিক শিক্ষা অফিসার,\nমহাদেবপুর, নওগাঁ।",
        body = "মহোদয়,\nসবিনয় নিবেদন এই যে, উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের পক্ষ হইতে নিম্নোক্ত বিষয়ে সদয় বিবেচনা ও প্রয়োজনীয় ব্যবস্থা গ্রহণের জন্য বিনীত অনুরোধ জানাইতেছি।\n\nঅতএব, মহোদয় সমীপে বিনীত প্রার্থনা এই যে, উক্ত বিষয়ে প্রয়োজনীয় অনুমতি ও সহায়তা প্রদানে বাধিত করিবেন।",
        includeTable = false,
        table = PadTableData(
            columns = listOf("ক্রমিক", "বিবরণ", "মন্তব্য"),
            rows = listOf(listOf("০১", "", ""))
        )
    )

    val NOTICE = PadTemplate(
        key = PadTemplateKey.NOTICE,
        padType = "অফিশিয়াল বিজ্ঞপ্তি",
        showPadType = true,
        title = "জরুরি বিজ্ঞপ্তি / নির্দেশনা",
        subject = "বিদ্যালয়ের কার্যক্রম ও সময়সূচি সংক্রান্ত বিজ্ঞপ্তি",
        recipient = "সকল শিক্ষক, শিক্ষার্থী ও অভিভাবকবৃন্দ:",
        body = "এতদ্বারা উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের সকল শ্রেণির শিক্ষার্থী, সম্মানিত শিক্ষক-কর্মচারী এবং অভিভাবকবৃন্দের অবগতির জন্য জানানো যাইতেছে যে, নিচের সময়সূচি ও ছক অনুযায়ী বিদ্যালয়ের কার্যক্রম পরিচালিত হইবে। সংশ্লিষ্ট সকলকে যথাসময়ে উপস্থিত থাকার নির্দেশ প্রদান করা হইল।",
        includeTable = true,
        table = PadTableData(
            columns = listOf("ক্রমিক", "তারিখ / সময়", "কার্যক্রম / বিষয়", "মন্তব্য"),
            rows = listOf(listOf("০১", "", "", ""), listOf("০২", "", "", ""))
        )
    )

    val CUSTOM_TABLE = PadTemplate(
        key = PadTemplateKey.CUSTOM_TABLE,
        padType = "ছক প্রতিবেদন",
        showPadType = false,
        title = "বিদ্যালয়ের তথ্য ও ছক প্রতিবেদন",
        subject = "",
        recipient = "",
        body = "উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের সংরক্ষিত ছক ভিত্তিক প্রতিবেদন নিচে উপস্থাপন করা হইল:",
        includeTable = true,
        table = PadTableData(
            columns = listOf("ক্রমিক", "নাম / বিবরণ", "শ্রেণি / তথ্য", "মন্তব্য"),
            rows = listOf(listOf("০১", "", "", ""), listOf("০২", "", "", ""), listOf("০৩", "", "", ""))
        )
    )

    val REGISTRATION = PadTemplate(
        key = PadTemplateKey.REGISTRATION,
        padType = "রেজিস্ট্রেশন",
        showPadType = false,
        title = "শিক্ষার্থী রেজিস্ট্রেশন সংক্রান্ত প্রত্যয়ন / অগ্রায়নপত্র",
        subject = "অত্র বিদ্যালয়ের নিয়মিত শিক্ষার্থীদের অনলাইন রেজিস্ট্রেশন প্রসঙ্গে",
        recipient = "বরাবর,\nপরীক্ষা নিয়ন্ত্রক / বিদ্যালয় পরিদর্শক,\nমাধ্যমিক ও উচ্চ মাধ্যমিক শিক্ষা বোর্ড, রাজশাহী।",
        body = "মহোদয়,\nসবিনয় নিবেদন এই যে, উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের (EIIN: ১২৩৩৫১) ...... শ্রেণির নিয়মিত শিক্ষার্থীদের ২০২৬ শিক্ষাবর্ষের রেজিস্ট্রেশন কার্যক্রম বোর্ডের নির্দেশনা অনুযায়ী সম্পন্ন করিয়া নিম্নে তালিকা ও তথ্যাদি সদয় অবগতি ও অনুমোদনের জন্য প্রেরণ করা হইল।",
        includeTable = true,
        table = PadTableData(
            columns = listOf("ক্রমিক", "শিক্ষার্থীর নাম", "পিতার নাম", "জন্ম নিবন্ধন / রোল", "মন্তব্য"),
            rows = listOf(
                listOf("০১", "", "", "", "নিয়মিত"),
                listOf("০২", "", "", "", "নিয়মিত")
            )
        )
    )

    val FORM_FILLUP = PadTemplate(
        key = PadTemplateKey.FORM_FILLUP,
        padType = "ফরম ফিলাপ",
        showPadType = false,
        title = "এসএসসি / বার্ষিক পরীক্ষার ফরম ফিলাপ সংক্রান্ত বিজ্ঞপ্তি ও তালিকা",
        subject = "অনলাইন ফরম ফিলাপ ও নির্ধারিত ফি জমাদান প্রসঙ্গে",
        recipient = "সংশ্লিষ্ট পরীক্ষার্থী ও অভিভাবকবৃন্দ / পরীক্ষা নিয়ন্ত্রক সমীপে:",
        body = "এতদ্বারা উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের সকল পরীক্ষার্থীর অবগতির জন্য জানানো যাইতেছে যে, বোর্ডের নির্দেশনা অনুযায়ী নির্ধারিত সময়সূচি ও ফি'র তালিকা মোতাবেক ফরম ফিলাপ কার্যক্রম পরিচালিত হইবে। নিম্নে পরীক্ষার্থীদের বিবরণ ও প্রয়োজনীয় তথ্য উল্লেখ করা হইল:",
        includeTable = true,
        table = PadTableData(
            columns = listOf("ক্রমিক", "পরীক্ষার্থীর নাম", "রেজিস্ট্রেশন নং", "বিভাগ ও ফি", "মন্তব্য"),
            rows = listOf(
                listOf("০১", "", "", "", ""),
                listOf("০২", "", "", "", "")
            )
        )
    )

    val UPOBRITTI = PadTemplate(
        key = PadTemplateKey.UPOBRITTI,
        padType = "উপবৃত্তির আবেদন",
        showPadType = false,
        title = "সমন্বিত উপবৃত্তি কর্মসূচি (HSP-MIS) আবেদন ও প্রত্যয়ন",
        subject = "দরিদ্র ও মেধাবী শিক্ষার্থীদের উপবৃত্তির জন্য আবেদন ও তথ্য অগ্রায়ন প্রসঙ্গে",
        recipient = "বরাবর,\nউপজেলা মাধ্যমিক শিক্ষা অফিসার,\nমহাদেবপুর, নওগাঁ।",
        body = "মহোদয়,\nসবিনয় নিবেদন এই যে, প্রধানমন্ত্রীর শিক্ষা সহায়তা ট্রাস্টের আওতাধীন সমন্বিত উপবৃত্তি কর্মসূচি (HSP-MIS)-এর জন্য অত্র উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের ৬ষ্ঠ–১০ম শ্রেণির যোগ্য শিক্ষার্থীদের তথ্যাদি যাচাই-বাছাইপূর্বক নিম্নে উপস্থাপন করা হইল। বর্ণিত শিক্ষার্থীদের শ্রেণি উপস্থিতি ও ফলাফল সন্তোষজনক।",
        includeTable = true,
        table = PadTableData(
            columns = listOf("ক্রমিক", "শিক্ষার্থীর নাম", "শ্রেণি ও রোল", "অভিভাবকের NID/মোবাইল", "ব্যাংক / বিকাশ / নগদ"),
            rows = listOf(
                listOf("০১", "", "", "", ""),
                listOf("০২", "", "", "", "")
            )
        )
    )

    val CHARACTER = PadTemplate(
        key = PadTemplateKey.CHARACTER,
        padType = "চারিত্রিক সনদপত্র",
        showPadType = false,
        title = "চারিত্রিক সনদপত্র (Character Certificate)",
        subject = "চারিত্রিক সনদপত্র প্রদান প্রসঙ্গে",
        recipient = "সংশ্লিষ্ট কর্তৃপক্ষ সমীপে:",
        body = "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, ........................................, পিতা/মাতা: ........................................, শ্রেণি: ........, রোল: ........, শিক্ষাবর্ষ: ২০২৬; অত্র উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের একজন শিক্ষার্থী।\n\nবিদ্যালয়ে অধ্যয়নকালে তাহার আচার-আচরণ, নৈতিকতা, শৃঙ্খলা ও চরিত্র অত্যন্ত সন্তোষজনক। যাচাইকৃত বিদ্যালয় রেকর্ডের ভিত্তিতে এই চারিত্রিক সনদপত্র প্রদান করা হইল।",
        includeTable = false,
        table = PadTableData(
            columns = listOf("তথ্য", "বিবরণ"),
            rows = listOf(listOf("শিক্ষার্থীর নাম", ""), listOf("শ্রেণি ও রোল", ""))
        )
    )

    val TRANSFER = PadTemplate(
        key = PadTemplateKey.TRANSFER,
        padType = "ছাড়পত্র (TC)",
        showPadType = false,
        title = "বিদ্যালয় পরিত্যাগের ছাড়পত্র (Transfer Certificate)",
        subject = "বিদ্যালয় পরিত্যাগের ছাড়পত্র (TC) প্রদান প্রসঙ্গে",
        recipient = "সংশ্লিষ্ট সকলের অবগতির জন্য:",
        body = "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, ........................................, পিতা/মাতা: ........................................, শ্রেণি: ........, রোল: ........, শিক্ষাবর্ষ: ২০২৬; অত্র উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ে অধ্যয়নরত ছিল।\n\nছাড়পত্র প্রদানের কারণ: ........................................।\nবিদ্যালয়ের সমুদয় পাওনা ও নথি যাচাই সাপেক্ষে এবং অভিভাবকের আবেদনের প্রেক্ষিতে তাহাকে এই ছাড়পত্র প্রদান করা হইল। আমি তাহার ভবিষ্যৎ জীবনের সাফল্য কামনা করি।",
        includeTable = false,
        table = PadTableData(
            columns = listOf("তথ্য", "বিবরণ"),
            rows = listOf(listOf("শিক্ষার্থীর নাম", ""), listOf("শেষ অধ্যয়নরত শ্রেণি", ""))
        )
    )

    val BONAFIDE = PadTemplate(
        key = PadTemplateKey.BONAFIDE,
        padType = "অধ্যয়নরত সনদ",
        showPadType = false,
        title = "অধ্যয়নরত শিক্ষার্থী সনদপত্র (Bonafide)",
        subject = "বর্তমান অধ্যয়নরত শিক্ষার্থী সনদ প্রদান প্রসঙ্গে",
        recipient = "সংশ্লিষ্ট কর্তৃপক্ষ সমীপে:",
        body = "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, ........................................, পিতা/মাতা: ........................................, শ্রেণি: ........, রোল: ........, শিক্ষাবর্ষ: ২০২৬; বর্তমানে উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের (EIIN: ১২৩৩৫১) একজন নিয়মিত অধ্যয়নরত শিক্ষার্থী।\n\nঅতিরিক্ত তথ্য: ........................................। প্রয়োজনীয় কাজে ব্যবহারের জন্য এই অধ্যয়নরত সনদপত্র প্রদান করা হইল।",
        includeTable = false,
        table = PadTableData(
            columns = listOf("তথ্য", "বিবরণ"),
            rows = listOf(listOf("শিক্ষার্থীর নাম", ""), listOf("শ্রেণি ও রোল", ""))
        )
    )

    val MEETING = PadTemplate(
        key = PadTemplateKey.MEETING,
        padType = "সভা/অনুষ্ঠান নোটিশ",
        showPadType = true,
        title = "সভা / বিশেষ অনুষ্ঠানের বিজ্ঞপ্তি",
        subject = "জরুরি সভা ও অনুষ্ঠানে উপস্থিতি প্রসঙ্গে",
        recipient = "সকল শিক্ষক, অভিভাবক ও পরিচালনা পর্ষদ:",
        body = "সংশ্লিষ্ট সকলের অবগতির জন্য জানানো যাইতেছে যে, উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয় প্রাঙ্গণে নির্ধারিত সময়সূচি অনুযায়ী এক জরুরি সভা/অনুষ্ঠান অনুষ্ঠিত হইবে।\n\nঅতিরিক্ত বিবরণ: ........................................।\nসংশ্লিষ্ট সকলকে যথাসময়ে উপস্থিত থাকার জন্য বিশেষভাবে অনুরোধ করা হইল।",
        includeTable = true,
        table = PadTableData(
            columns = listOf("ক্রমিক", "আলোচ্য বিষয় / কর্মসূচি", "সময়", "দায়িত্বপ্রাপ্ত"),
            rows = listOf(listOf("০১", "", "", ""), listOf("০২", "", "", ""))
        )
    )

    val chipTemplates = listOf(
        NONE,
        ATTESTATION,
        TESTIMONIAL,
        CHARACTER,
        TRANSFER,
        BONAFIDE,
        APPLICATION,
        NOTICE,
        MEETING,
        CUSTOM_TABLE
    )

    val quickServiceLinks = listOf(
        QuickPortalLink("রাজশাহী বোর্ড পোর্টাল ↗", "https://rajshahieducationboard.gov.bd/", 0xFF0F4C81),
        QuickPortalLink("HSP-MIS উপবৃত্তি পোর্টাল ↗", "https://hsp.pmeat.gov.bd/HSP-MIS/", 0xFF4338CA),
        QuickPortalLink("PMEAT নোটিশ ↗", "https://pmeat.gov.bd/", 0xFF0D9488)
    )

    fun byKey(key: PadTemplateKey): PadTemplate = when (key) {
        PadTemplateKey.NONE -> NONE
        PadTemplateKey.ATTESTATION -> ATTESTATION
        PadTemplateKey.TESTIMONIAL -> TESTIMONIAL
        PadTemplateKey.CHARACTER -> CHARACTER
        PadTemplateKey.TRANSFER -> TRANSFER
        PadTemplateKey.BONAFIDE -> BONAFIDE
        PadTemplateKey.APPLICATION -> APPLICATION
        PadTemplateKey.NOTICE -> NOTICE
        PadTemplateKey.MEETING -> MEETING
        PadTemplateKey.CUSTOM_TABLE -> CUSTOM_TABLE
        PadTemplateKey.REGISTRATION -> REGISTRATION
        PadTemplateKey.FORM_FILLUP -> FORM_FILLUP
        PadTemplateKey.UPOBRITTI -> UPOBRITTI
    }

    fun formatStudentDocumentBody(
        templateKey: PadTemplateKey,
        studentName: String,
        guardianName: String,
        schoolClass: String,
        rollNo: String,
        academicYear: String,
        subjectOrReason: String,
        extraDetails: String
    ): String {
        val name = studentName.trim().ifBlank { "........................................" }
        val parent = guardianName.trim().ifBlank { "........................................" }
        val cls = schoolClass.trim().ifBlank { "........" }
        val roll = toBengaliDigits(rollNo.trim()).ifBlank { "........" }
        val year = toBengaliDigits(academicYear.trim()).ifBlank { "২০২৬" }
        val subj = subjectOrReason.trim().ifBlank { "প্রয়োজনীয় ব্যবস্থা গ্রহণ" }
        val details = extraDetails.trim().ifBlank { "বিদ্যালয়ের রেকর্ড অনুযায়ী তথ্যাদি সঠিক রহিয়াছে।" }

        val identityBlock = "নাম: $name\nপিতা/মাতার নাম: $parent\nশ্রেণি: $cls    রোল: $roll    শিক্ষাবর্ষ: $year"

        return when (templateKey) {
            PadTemplateKey.ATTESTATION ->
                "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, $name, পিতা/মাতা: $parent; অত্র উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের $cls শ্রেণির একজন নিয়মিত শিক্ষার্থী। তাহার শ্রেণি রোল নং- $roll এবং শিক্ষাবর্ষ: $year।\n\nআমার জানামতে তাহার স্বভাব ও চরিত্র উত্তম। $details আমি তাহার উজ্জ্বল ভবিষ্যৎ ও সর্বাঙ্গীণ মঙ্গল কামনা করি।"
            PadTemplateKey.TESTIMONIAL ->
                "এই মর্মে প্রশংসাপত্র প্রদান করা যাইতেছে যে, $identityBlock\n\nসে/তিনি অত্র বিদ্যালয় হইতে $year সনের পরীক্ষায় অংশগ্রহণ করিয়া কৃতিত্বের সহিত উত্তীর্ণ হইয়াছে। বিদ্যালয়ে অধ্যয়নকালে তাহার আচরণ, শৃঙ্খলাবোধ ও শিক্ষাগত অগ্রগতি অত্যন্ত সন্তোষজনক ছিল। মন্তব্য: $details"
            PadTemplateKey.CHARACTER ->
                "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, $identityBlock\n\nবিদ্যালয়ে অধ্যয়নকালে তাহার আচার-আচরণ, নৈতিকতা ও চরিত্র সম্পর্কে: $details\n\nযাচাইকৃত বিদ্যালয় রেকর্ডের ভিত্তিতে এই চারিত্রিক সনদপত্র প্রদান করা হইল।"
            PadTemplateKey.TRANSFER ->
                "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, $identityBlock\n\nছাড়পত্র প্রদানের কারণ: $details\n\nবিদ্যালয়ের সমুদয় পাওনা ও নথি যাচাই সাপেক্ষে তাহাকে এই ছাড়পত্র প্রদান করা হইল।"
            PadTemplateKey.BONAFIDE ->
                "এই মর্মে প্রত্যয়ন করা যাইতেছে যে, $identityBlock\n\nসে/তিনি বর্তমানে অত্র উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ে (EIIN: ১২৩৩৫১) নিয়মিত অধ্যয়নরত। প্রয়োজনীয় কাজে ব্যবহারের জন্য এই অধ্যয়নরত সনদপত্র প্রদান করা হইল।\n\nঅতিরিক্ত তথ্য: $details"
            PadTemplateKey.APPLICATION ->
                "জনাব,\nবিনীত নিবেদন এই যে, আমি $name, পিতা/মাতা: $parent, শ্রেণি: $cls, রোল: $roll, শিক্ষাবর্ষ: $year।\n\nবিষয়: $subj।\nবিস্তারিত বিবরণ: $details\n\nঅতএব, উপরোক্ত বিষয়টি সদয় বিবেচনা করিয়া প্রয়োজনীয় ব্যবস্থা গ্রহণের জন্য বিনীত প্রার্থনা করিতেছি।\n\nবিনীত নিবেদক,\n$name (শ্রেণি: $cls, রোল: $roll)"
            PadTemplateKey.MEETING ->
                "সংশ্লিষ্ট সকলের অবগতির জন্য জানানো যাইতেছে যে, '$subj' ($year) উপলক্ষে বিদ্যালয়ে এক বিশেষ সভা/অনুষ্ঠানের আয়োজন করা হইয়াছে।\n\nবিস্তারিত তথ্য ও নির্দেশনা: $details\n\nসংশ্লিষ্ট সকলকে যথাসময়ে উপস্থিত থাকার জন্য অনুরোধ করা হইল।"
            PadTemplateKey.NOTICE ->
                "এতদ্বারা উত্তরগ্রাম দ্বিমুখী উচ্চ বিদ্যালয়ের সংশ্লিষ্ট সকলের অবগতির জন্য জানানো যাইতেছে যে, $details\n\n(সংশ্লিষ্ট শ্রেণি: $cls, শিক্ষাবর্ষ: $year) সকলকে নির্ধারিত সময়সূচি অনুসরণ করার নির্দেশ প্রদান করা হইল।"
            else ->
                "$identityBlock\n\n$details"
        }
    }

    fun buildPlainTextExport(state: PadState): String = buildString {
        if (state.bismillah.isNotBlank()) appendLine(state.bismillah)
        if (state.officeTitle.isNotBlank()) appendLine(state.officeTitle)
        appendLine(state.schoolName)
        if (state.schoolAddr.isNotBlank()) appendLine(state.schoolAddr)
        if (state.schoolMeta.isNotBlank()) appendLine(state.schoolMeta)
        appendLine("==================================================")
        appendLine("স্মারক নং: ${state.refNo.ifBlank { "...................." }}    তারিখ: ${formatBnDate(state.docDate).ifBlank { "...................." }}")
        if (state.showPadType && state.padType.isNotBlank()) {
            appendLine("[${state.padType}]")
        }
        if (state.title.isNotBlank()) {
            appendLine()
            appendLine(state.title)
        }
        if (state.subject.isNotBlank()) {
            appendLine("বিষয়: ${state.subject}")
        }
        if (state.recipient.isNotBlank()) {
            appendLine()
            appendLine(state.recipient)
        }
        appendLine()
        appendLine(state.body)
        if (state.includeTable && state.table.columns.isNotEmpty()) {
            appendLine()
            appendLine(state.table.columns.joinToString(" | "))
            appendLine("--------------------------------------------------")
            state.table.rows.forEach { row ->
                appendLine(state.table.columns.indices.joinToString(" | ") { i -> row.getOrElse(i) { "" } })
            }
        }
        if (state.showSig) {
            appendLine()
            appendLine("------------------------------")
            appendLine(state.sigName)
            appendLine(state.sigRole)
            appendLine(state.sigOrg)
        }
    }
}

private val bnDigitMap = mapOf(
    '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
    '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
)

fun toBengaliDigits(input: String): String =
    buildString(input.length) {
        for (ch in input) {
            append(bnDigitMap[ch] ?: ch)
        }
    }

fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun formatBnDate(isoDate: String): String {
    val trimmed = isoDate.trim()
    if (trimmed.isEmpty()) return ""
    val parts = trimmed.split("-")
    return if (parts.size == 3) {
        toBengaliDigits("${parts[2]}/${parts[1]}/${parts[0]}")
    } else {
        toBengaliDigits(trimmed)
    }
}
