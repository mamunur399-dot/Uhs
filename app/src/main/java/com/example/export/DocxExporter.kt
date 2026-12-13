package com.example.export

import android.content.Context
import com.example.model.PadState
import com.example.model.SignatureMode
import com.example.model.formatBnDate
import com.example.security.CryptoVault
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object DocxExporter {

    private data class MediaRel(val id: String, val target: String)

    fun buildDocxBytes(context: Context, state: PadState): ByteArray {
        val out = ByteArrayOutputStream()
        val rels = mutableListOf<MediaRel>()
        var rIdCounter = 1
        fun nextRid(): String = "rId${rIdCounter++}"

        ZipOutputStream(out).use { zip ->
            val logoBytes = SealAndImageHelper.loadLogoPngBytes(context)
            var logoRid: String? = null
            if (logoBytes != null) {
                logoRid = nextRid()
                putEntry(zip, "word/media/logo.png", logoBytes)
                rels.add(MediaRel(logoRid, "media/logo.png"))
            }

            var sigRid: String? = null
            if (state.showSig &&
                (state.sigMode == SignatureMode.DRAW || state.sigMode == SignatureMode.UPLOAD) &&
                !state.sigImagePath.isNullOrBlank()
            ) {
                val bmp = SealAndImageHelper.loadDecryptedBitmap(state.sigImagePath)
                if (bmp != null) {
                    sigRid = nextRid()
                    putEntry(zip, "word/media/sig.png", SealAndImageHelper.bitmapToPngBytes(bmp))
                    rels.add(MediaRel(sigRid, "media/sig.png"))
                }
            }

            var sealRid: String? = null
            if (state.showSeal) {
                val sealBmp = SealAndImageHelper.renderSealBitmap(context, state, sizePx = 360)
                if (sealBmp != null) {
                    sealRid = nextRid()
                    putEntry(zip, "word/media/seal.png", SealAndImageHelper.bitmapToPngBytes(sealBmp))
                    rels.add(MediaRel(sealRid, "media/seal.png"))
                }
            }

            val bodyXml = buildBodyXml(state, logoRid, sigRid, sealRid)
            val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
            xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
            xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing">
  <w:body>
    $bodyXml
    <w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="850" w:right="900" w:bottom="850" w:left="900"/></w:sectPr>
  </w:body>
</w:document>"""

            val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  ${rels.joinToString("") { """<Relationship Id="${it.id}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="${it.target}"/>""" }}
</Relationships>"""

            val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Default Extension="png" ContentType="image/png"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

            val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

            putEntry(zip, "[Content_Types].xml", contentTypesXml.toByteArray(StandardCharsets.UTF_8))
            putEntry(zip, "_rels/.rels", rootRelsXml.toByteArray(StandardCharsets.UTF_8))
            putEntry(zip, "word/_rels/document.xml.rels", relsXml.toByteArray(StandardCharsets.UTF_8))
            putEntry(zip, "word/document.xml", documentXml.toByteArray(StandardCharsets.UTF_8))
        }
        return out.toByteArray()
    }

    private fun putEntry(zip: ZipOutputStream, path: String, data: ByteArray) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(data)
        zip.closeEntry()
    }

    private fun buildBodyXml(
        state: PadState,
        logoRid: String?,
        sigRid: String?,
        sealRid: String?
    ): String {
        val sb = StringBuilder()

        // Centered Bismillah & Office
        if (state.bismillah.isNotBlank()) {
            sb.append(p(state.bismillah, align = "center", bold = true, sz = 22, color = "065F46", after = 40))
        }
        if (state.officeTitle.isNotBlank()) {
            sb.append(p(state.officeTitle, align = "center", bold = true, sz = 24, color = "991B1B", after = 100))
        }

        // 3-column Header Table with double bottom border
        val logoRun = if (logoRid != null) "<w:r>${drawingXml(logoRid, 685800, 685800, 1, "Logo")}</w:r>" else ""
        sb.append(
            """
            <w:tbl>
              <w:tblPr>
                <w:tblW w:w="9600" w:type="dxa"/>
                <w:tblBorders>
                  <w:top w:val="none"/><w:left w:val="none"/><w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
                  <w:bottom w:val="double" w:sz="12" w:space="0" w:color="0F4C81"/>
                </w:tblBorders>
              </w:tblPr>
              <w:tr>
                <w:tc><w:tcPr><w:tcW w:w="1400" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  <w:p><w:pPr><w:jc w:val="center"/></w:pPr>$logoRun</w:p>
                </w:tc>
                <w:tc><w:tcPr><w:tcW w:w="6800" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  ${p(state.schoolName, align = "center", bold = true, sz = 34, color = "0F4C81", after = 40)}
                  ${p(state.schoolAddr, align = "center", sz = 20, color = "334155", after = 40)}
                  ${p(state.schoolMeta, align = "center", bold = true, sz = 18, color = "0F4C81", after = 80)}
                </w:tc>
                <w:tc><w:tcPr><w:tcW w:w="1400" w:type="dxa"/></w:tcPr><w:p/></w:tc>
              </w:tr>
            </w:tbl>
            """.trimIndent()
        )

        // Ref & Date Table
        val refTrim = state.refNo.trim()
        val dateTrim = state.docDate.trim()
        if (refTrim.isNotEmpty() || dateTrim.isNotEmpty()) {
            val leftText = if (refTrim.isNotEmpty()) "স্মারক নং: $refTrim" else ""
            val rightText = if (dateTrim.isNotEmpty()) "তারিখ: ${formatBnDate(dateTrim)}" else ""
            sb.append(
                """
                <w:tbl>
                  <w:tblPr><w:tblW w:w="9600" w:type="dxa"/><w:tblBorders><w:top w:val="none"/><w:bottom w:val="none"/><w:left w:val="none"/><w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/></w:tblBorders></w:tblPr>
                  <w:tr>
                    <w:tc><w:tcPr><w:tcW w:w="5200" w:type="dxa"/></w:tcPr>${p(leftText, before = 140, after = 120, sz = 21)}</w:tc>
                    <w:tc><w:tcPr><w:tcW w:w="4400" w:type="dxa"/></w:tcPr>${p(rightText, align = "right", before = 140, after = 120, sz = 21)}</w:tc>
                  </w:tr>
                </w:tbl>
                """.trimIndent()
            )
        }

        if (state.showPadType && state.padType.trim().isNotEmpty()) {
            sb.append(p("[ ${state.padType.trim()} ]", align = "center", bold = true, sz = 22, color = "0F4C81", after = 80))
        }
        if (state.title.trim().isNotEmpty()) {
            sb.append(p(state.title.trim(), align = "center", bold = true, underline = true, sz = 28, after = 140))
        }
        if (state.subject.trim().isNotEmpty()) {
            sb.append(p("বিষয়: ${state.subject.trim()}", bold = true, sz = 23, after = 120))
        }
        if (state.recipient.trim().isNotEmpty()) {
            state.recipient.trim().split("\n").forEach { line ->
                sb.append(p(line, sz = 22, after = 40))
            }
            sb.append(p("", after = 60))
        }

        state.body.split("\n").forEach { line ->
            sb.append(p(line, align = if (line.trim().isNotEmpty()) "both" else "left", sz = 23, after = 100, line = 320))
        }

        if (state.includeTable && state.table.columns.isNotEmpty()) {
            val colW = 9600 / state.table.columns.size
            sb.append(
                """
                <w:tbl><w:tblPr><w:tblW w:w="9600" w:type="dxa"/><w:tblBorders>
                  <w:top w:val="single" w:sz="6" w:color="475569"/><w:bottom w:val="single" w:sz="6" w:color="475569"/>
                  <w:left w:val="single" w:sz="6" w:color="475569"/><w:right w:val="single" w:sz="6" w:color="475569"/>
                  <w:insideH w:val="single" w:sz="4" w:color="475569"/><w:insideV w:val="single" w:sz="4" w:color="475569"/>
                </w:tblBorders></w:tblPr>
                """.trimIndent()
            )
            sb.append("<w:tr>")
            state.table.columns.forEach { col ->
                sb.append("""<w:tc><w:tcPr><w:tcW w:w="$colW" w:type="dxa"/><w:shd w:val="clear" w:color="auto" w:fill="F1F5F9"/></w:tcPr>${p(col, bold = true, sz = 20, color = "0F4C81", after = 40)}</w:tc>""")
            }
            sb.append("</w:tr>")
            state.table.rows.forEach { row ->
                sb.append("<w:tr>")
                state.table.columns.indices.forEach { ci ->
                    sb.append("""<w:tc><w:tcPr><w:tcW w:w="$colW" w:type="dxa"/></w:tcPr>${p(row.getOrElse(ci) { "" }, sz = 20, after = 40)}</w:tc>""")
                }
                sb.append("</w:tr>")
            }
            sb.append("</w:tbl>")
        }

        // Footer: Seal & Signature Table
        sb.append(p("", before = 280, after = 120))
        val sealRun = if (sealRid != null) "<w:r>${drawingXml(sealRid, 1143000, 1143000, 2, "Seal")}</w:r>" else ""
        val sigBlock = if (state.showSig) {
            val sigImgP = if (sigRid != null) {
                """<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:after="40"/></w:pPr><w:r>${drawingXml(sigRid, 1371600, 457200, 3, "Signature")}</w:r></w:p>"""
            } else ""
            """
            $sigImgP
            ${p("__________________________", align = "center", sz = 20, after = 40)}
            ${p(state.sigName, align = "center", bold = true, sz = 22, after = 20)}
            ${p(state.sigRole, align = "center", bold = true, sz = 20, after = 20)}
            ${p(state.sigOrg, align = "center", sz = 19, color = "475569", after = 20)}
            """.trimIndent()
        } else {
            "<w:p/>"
        }

        sb.append(
            """
            <w:tbl>
              <w:tblPr><w:tblW w:w="9600" w:type="dxa"/><w:tblBorders><w:top w:val="none"/><w:bottom w:val="none"/><w:left w:val="none"/><w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/></w:tblBorders></w:tblPr>
              <w:tr>
                <w:tc><w:tcPr><w:tcW w:w="4800" w:type="dxa"/><w:vAlign w:val="bottom"/></w:tcPr>
                  <w:p><w:pPr><w:jc w:val="center"/></w:pPr>$sealRun</w:p>
                </w:tc>
                <w:tc><w:tcPr><w:tcW w:w="4800" w:type="dxa"/><w:vAlign w:val="bottom"/></w:tcPr>
                  $sigBlock
                </w:tc>
              </w:tr>
            </w:tbl>
            """.trimIndent()
        )
        return sb.toString()
    }

    private fun drawingXml(rid: String, cx: Long, cy: Long, idNum: Int, name: String): String =
        """
        <w:drawing>
          <wp:inline distT="0" distB="0" distL="0" distR="0">
            <wp:extent cx="$cx" cy="$cy"/>
            <wp:docPr id="$idNum" name="$name"/>
            <a:graphic xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
              <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
                <pic:pic xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
                  <pic:nvPicPr><pic:cNvPr id="$idNum" name="$name"/><pic:cNvPicPr/></pic:nvPicPr>
                  <pic:blipFill><a:blip r:embed="$rid"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
                  <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
                </pic:pic>
              </a:graphicData>
            </a:graphic>
          </wp:inline>
        </w:drawing>
        """.trimIndent()

    private fun p(
        text: String,
        align: String? = null,
        before: Int = 0,
        after: Int = 80,
        line: Int = 280,
        bold: Boolean = false,
        underline: Boolean = false,
        sz: Int = 22,
        color: String? = null
    ): String {
        val alignXml = if (align != null) """<w:jc w:val="$align"/>""" else ""
        val spaceXml = """<w:spacing w:before="$before" w:after="$after" w:line="$line" w:lineRule="auto"/>"""
        val boldXml = if (bold) "<w:b/>" else ""
        val uXml = if (underline) """<w:u w:val="single"/>""" else ""
        val szXml = """<w:sz w:val="$sz"/><w:szCs w:val="$sz"/>"""
        val colorXml = if (color != null) """<w:color w:val="$color"/>""" else ""
        return """<w:p><w:pPr>$alignXml$spaceXml</w:pPr><w:r><w:rPr>$boldXml$uXml$szXml$colorXml</w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
    }

    private fun xmlEscape(str: String): String {
        val clean = CryptoVault.sanitizeXmlText(str)
        return buildString(clean.length) {
            for (ch in clean) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(ch)
                }
            }
        }
    }
}
