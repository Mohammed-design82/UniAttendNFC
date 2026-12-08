package com.uniattend.nfc.util

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.uniattend.nfc.data.entity.StudentEntity
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ExcelSheetSpec(
    val sheetName: String,
    val metaLines: List<Pair<String, String>>,
    val headers: List<String>,
    val rows: List<List<String>>,
    val isRtl: Boolean = true
)

object XlsxHelper {

    fun writeWorkbook(
        context: Context,
        fileName: String,
        sheets: List<ExcelSheetSpec>
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val outFile = File(dir, fileName)

        val sharedStrings = LinkedHashMap<String, Int>()
        fun strIdx(value: String): Int {
            val clean = sanitizeXmlText(value)
            return sharedStrings.getOrPut(clean) { sharedStrings.size }
        }

        // Pre-register all strings
        val preparedSheets = sheets.mapIndexed { idx, spec ->
            val safeName = sanitizeSheetName(spec.sheetName, idx + 1)
            val metaIndices = spec.metaLines.map { (k, v) -> strIdx(k) to strIdx(v) }
            val headerIndices = spec.headers.map { strIdx(it) }
            val rowIndices = spec.rows.map { row -> row.map { strIdx(it) } }
            Triple(safeName, spec, Triple(metaIndices, headerIndices, rowIndices))
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            // 1. [Content_Types].xml
            putEntry(zip, "[Content_Types].xml", buildContentTypesXml(preparedSheets.size))
            // 2. _rels/.rels
            putEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            // 3. xl/workbook.xml
            putEntry(zip, "xl/workbook.xml", buildWorkbookXml(preparedSheets.map { it.first }))
            // 4. xl/_rels/workbook.xml.rels
            putEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(preparedSheets.size))
            // 5. xl/styles.xml
            putEntry(zip, "xl/styles.xml", STYLES_XML)
            // 6. xl/worksheets/sheetN.xml
            preparedSheets.forEachIndexed { index, (_, spec, indices) ->
                val (metaIndices, headerIndices, rowIndices) = indices
                val xml = buildSheetXml(
                    spec = spec,
                    metaIndices = metaIndices,
                    headerIndices = headerIndices,
                    rowIndices = rowIndices
                )
                putEntry(zip, "xl/worksheets/sheet${index + 1}.xml", xml)
            }
            // 7. xl/sharedStrings.xml
            putEntry(zip, "xl/sharedStrings.xml", buildSharedStringsXml(sharedStrings.keys.toList()))
        }
        return outFile
    }

    private fun putEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildSheetXml(
        spec: ExcelSheetSpec,
        metaIndices: List<Pair<Int, Int>>,
        headerIndices: List<Int>,
        rowIndices: List<List<Int>>
    ): String {
        val sb = StringBuilder()
        val rtlAttr = if (spec.isRtl) """ rightToLeft="1"""" else ""
        val colCount = spec.headers.size.coerceAtLeast(2)
        val headerRowNum = metaIndices.size + 2

        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView$rtlAttr tabSelected="1" workbookViewId="0">""")
        sb.append("""<pane ySplit="$headerRowNum" topLeftCell="A${headerRowNum + 1}" activePane="bottomLeft" state="frozen"/>""")
        sb.append("""</sheetView></sheetViews>""")

        sb.append("""<cols>""")
        for (c in 1..colCount) {
            val width = when (c) {
                1 -> 8
                2 -> 16
                3 -> 28
                else -> 18
            }
            sb.append("""<col min="$c" max="$c" width="$width" customWidth="1"/>""")
        }
        sb.append("""</cols>""")

        sb.append("""<sheetData>""")
        var rowNum = 1
        for ((kIdx, vIdx) in metaIndices) {
            sb.append("""<row r="$rowNum">""")
            sb.append("""<c r="A$rowNum" t="s" s="2"><v>$kIdx</v></c>""")
            sb.append("""<c r="B$rowNum" t="s" s="3"><v>$vIdx</v></c>""")
            sb.append("""</row>""")
            rowNum++
        }
        // Blank spacer row
        sb.append("""<row r="$rowNum"/>""")
        rowNum++

        // Table Header Row
        val actualHeaderRow = rowNum
        sb.append("""<row r="$actualHeaderRow" ht="24" customHeight="1">""")
        headerIndices.forEachIndexed { cIdx, sIdx ->
            val ref = "${colLetters(cIdx)}$actualHeaderRow"
            sb.append("""<c r="$ref" t="s" s="1"><v>$sIdx</v></c>""")
        }
        sb.append("""</row>""")
        rowNum++

        // Data Rows
        for (r in rowIndices) {
            sb.append("""<row r="$rowNum">""")
            r.forEachIndexed { cIdx, sIdx ->
                val ref = "${colLetters(cIdx)}$rowNum"
                sb.append("""<c r="$ref" t="s" s="4"><v>$sIdx</v></c>""")
            }
            sb.append("""</row>""")
            rowNum++
        }
        sb.append("""</sheetData>""")

        val lastRow = (rowNum - 1).coerceAtLeast(actualHeaderRow)
        val lastCol = colLetters(colCount - 1)
        sb.append("""<autoFilter ref="A$actualHeaderRow:$lastCol$lastRow"/>""")
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    private fun buildContentTypesXml(sheetCount: Int): String {
        val overrides = (1..sheetCount).joinToString("") {
            """<Override PartName="/xl/worksheets/sheet$it.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
  $overrides
</Types>""".trimIndent()
    }

    private fun buildWorkbookXml(sheetNames: List<String>): String {
        val sheetsXml = sheetNames.mapIndexed { idx, name ->
            """<sheet name="${escapeXml(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }.joinToString("")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>$sheetsXml</sheets>
</workbook>""".trimIndent()
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String {
        val sheetRels = (1..sheetCount).joinToString("") {
            """<Relationship Id="rId$it" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$it.xml"/>"""
        }
        val stylesId = sheetCount + 1
        val stringsId = sheetCount + 2
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  $sheetRels
  <Relationship Id="rId$stylesId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId$stringsId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>""".trimIndent()
    }

    private fun buildSharedStringsXml(strings: List<String>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${strings.size}" uniqueCount="${strings.size}">""")
        for (s in strings) {
            sb.append("""<si><t xml:space="preserve">${escapeXml(s)}</t></si>""")
        }
        sb.append("""</sst>""")
        return sb.toString()
    }

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    // Style indices:
    // 0 = default, 1 = blue header white bold, 2 = meta label bold shaded, 3 = meta value, 4 = bordered cell
    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF0F4C81"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F4C81"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE8F1FA"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD0D7DE"/></left>
      <right style="thin"><color rgb="FFD0D7DE"/></right>
      <top style="thin"><color rgb="FFD0D7DE"/></top>
      <bottom style="thin"><color rgb="FFD0D7DE"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun colLetters(indexZeroBased: Int): String {
        var n = indexZeroBased
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun sanitizeSheetName(raw: String, fallbackIdx: Int): String {
        val cleaned = raw.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim()
        return if (cleaned.isEmpty()) "Sheet$fallbackIdx" else cleaned.take(31)
    }

    private fun sanitizeXmlText(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (ch == '\t' || ch == '\n' || ch == '\r' || ch.code >= 0x20) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    /**
     * Imports students from either .xlsx or .csv file Uri.
     * Expected columns (order flexible or standard):
     * universityId, fullName, [collegeName], [stageNumber], [groupName], [nfcUid]
     */
    fun importStudentsFromUri(
        context: Context,
        uri: Uri,
        defaultCollegeName: String,
        defaultDepartmentId: Long
    ): List<StudentEntity> {
        val mime = context.contentResolver.getType(uri) ?: ""
        val name = uri.lastPathSegment?.lowercase() ?: ""
        val rows: List<List<String>> = context.contentResolver.openInputStream(uri)?.use { stream ->
            if (name.endsWith(".csv") || mime.contains("csv") || mime.contains("text")) {
                parseCsv(stream)
            } else {
                parseFirstXlsxSheet(stream)
            }
        } ?: emptyList()

        if (rows.isEmpty()) return emptyList()

        // Skip header row if first cell looks like text header ("الرقم" / "university" / "id" / "ت")
        val firstCell = rows.firstOrNull()?.firstOrNull()?.lowercase()?.trim() ?: ""
        val startIdx = if (firstCell.contains("id") || firstCell.contains("رقم") || firstCell == "ت" || firstCell == "#") 1 else 0

        val result = mutableListOf<StudentEntity>()
        for (i in startIdx until rows.size) {
            val cols = rows[i].map { it.trim() }
            if (cols.size < 2) continue
            // Handle optional leading sequence number column
            val offset = if (cols.size >= 3 && cols[0].toIntOrNull() != null && cols[0].length <= 4 && cols[1].length >= 4) 1 else 0
            val univId = cols.getOrNull(offset).orEmpty()
            val fullName = cols.getOrNull(offset + 1).orEmpty()
            if (univId.isBlank() || fullName.isBlank()) continue

            val stageRaw = cols.getOrNull(offset + 2).orEmpty()
            val stage = parseStageNumber(stageRaw)
            val group = cols.getOrNull(offset + 3).orEmpty().ifBlank { "A" }.uppercase()
            val nfcUid = cols.getOrNull(offset + 4)?.takeIf { it.isNotBlank() }?.uppercase()
            val college = cols.getOrNull(offset + 5)?.takeIf { it.isNotBlank() } ?: defaultCollegeName

            result.add(
                StudentEntity(
                    universityId = univId,
                    fullName = fullName,
                    collegeName = college,
                    departmentId = defaultDepartmentId,
                    stageNumber = stage,
                    groupName = group,
                    nfcUid = nfcUid,
                    academicStatus = "ACTIVE",
                    cardStatus = "ACTIVE"
                )
            )
        }
        return result
    }

    private fun parseStageNumber(raw: String): Int {
        raw.toIntOrNull()?.let { return it.coerceIn(1, 6) }
        return when {
            raw.contains("أول") || raw.contains("اول") -> 1
            raw.contains("ثان") -> 2
            raw.contains("ثالث") -> 3
            raw.contains("رابع") -> 4
            raw.contains("خامس") -> 5
            else -> 1
        }
    }

    private fun parseCsv(input: InputStream): List<List<String>> {
        val text = input.bufferedReader(Charsets.UTF_8).readText().removePrefix("\uFEFF")
        return text.lines()
            .filter { it.isNotBlank() }
            .map { line ->
                val separator = if (line.contains(';')) ';' else ','
                line.split(separator).map { it.trim().trim('"') }
            }
    }

    private fun parseFirstXlsxSheet(input: InputStream): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var sheet1Bytes: ByteArray? = null
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> sharedStringsBytes = readEntryBytes(zip)
                    "xl/worksheets/sheet1.xml" -> sheet1Bytes = readEntryBytes(zip)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val sheetData = sheet1Bytes ?: return emptyList()
        val shared = sharedStringsBytes?.let { parseSharedStringsXml(it) } ?: emptyList()
        return parseSheetXml(sheetData, shared)
    }

    private fun readEntryBytes(zip: ZipInputStream): ByteArray {
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var n: Int
        while (zip.read(buf).also { n = it } > 0) {
            bos.write(buf, 0, n)
        }
        return bos.toByteArray()
    }

    private fun parseSharedStringsXml(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var inSi = false
        val current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        current.clear()
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi) current.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        inSi = false
                        list.add(current.toString())
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseSheetXml(bytes: ByteArray, shared: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var currentRow = mutableListOf<String>()
        var currentColIdx = -1
        var cellType = ""
        var inValue = false
        var inInline = false
        val valueBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> {
                        currentRow = mutableListOf()
                        currentColIdx = -1
                    }
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r") ?: ""
                        currentColIdx = colIndexFromRef(ref).let { if (it >= 0) it else currentColIdx + 1 }
                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        valueBuf.clear()
                    }
                    "v" -> {
                        inValue = true
                        valueBuf.clear()
                    }
                    "t" -> {
                        if (cellType == "inlineStr") {
                            inInline = true
                            valueBuf.clear()
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInline) valueBuf.append(parser.text)
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> {
                        inValue = false
                        val raw = valueBuf.toString()
                        val resolved = if (cellType == "s") {
                            shared.getOrElse(raw.toIntOrNull() ?: -1) { "" }
                        } else {
                            raw
                        }
                        while (currentRow.size <= currentColIdx) currentRow.add("")
                        if (currentColIdx >= 0) currentRow[currentColIdx] = resolved
                    }
                    "t" -> {
                        if (inInline) {
                            inInline = false
                            while (currentRow.size <= currentColIdx) currentRow.add("")
                            if (currentColIdx >= 0) currentRow[currentColIdx] = valueBuf.toString()
                        }
                    }
                    "row" -> {
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun colIndexFromRef(ref: String): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return -1
        var idx = 0
        for (ch in letters) {
            idx = idx * 26 + (ch - 'A' + 1)
        }
        return idx - 1
    }
}
