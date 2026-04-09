package com.appyte.medicine.util

import com.appyte.medicine.data.Medicine
import java.io.InputStream
import java.io.OutputStream
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipInputStream

/**
 * Xuất/Nhập Excel không dùng thư viện ngoài — tương thích 100% Android.
 *
 * EXPORT: SpreadsheetML XML (.xls) — Excel/WPS/LibreOffice mở được
 * IMPORT: tự nhận dạng 3 định dạng:
 *   1. SpreadsheetML XML (file do app xuất ra)
 *   2. XLSX (ZIP + XML, từ web hệ thống hoặc Excel hiện đại)
 *   3. Binary XLS → thông báo lỗi hữu ích
 */
object ExcelHelper {

    // Web-like format (khớp mẫu bảng hệ thống)
    private val HEADERS = arrayOf(
        "Mã VT", "Tên vật tư", "Hoạt chất", "Hàm lượng", "ĐVT",
        "SL tồn", "Đơn giá", "Thành tiền", "Số lô", "Hạn dùng", "Số thầu",
        "Nhóm thuốc", "Danh mục"
    )

    private val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    private data class WebHeaderMap(
        val itemCodeIdx: Int = -1,
        val nameIdx: Int = -1,
        val activeIdx: Int = -1,
        val dosageIdx: Int = -1,
        val unitIdx: Int = -1,
        val qtyIdx: Int = -1,
        val unitPriceIdx: Int = -1,
        val batchIdx: Int = -1,
        val expiryIdx: Int = -1,
        val soThauIdx: Int = -1,
        val groupIdx: Int = -1,
        val categoryIdx: Int = -1
    )

    // =========================================================================
    // XUẤT — SpreadsheetML XML  (.xls, mở được trong Excel / WPS / LibreOffice)
    // =========================================================================
    fun exportToXls(medicines: List<Medicine>, outputStream: OutputStream) {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"""")
        sb.appendLine(""" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"""")
        sb.appendLine(""" xmlns:x="urn:schemas-microsoft-com:office:excel">""")

        // Styles
        sb.appendLine("<Styles>")
        sb.appendLine("""<Style ss:ID="hdr">""")
        sb.appendLine("""  <Font ss:Bold="1" ss:Color="#FFFFFF" ss:Size="11"/>""")
        sb.appendLine("""  <Interior ss:Color="#007B6E" ss:Pattern="Solid"/>""")
        sb.appendLine("""  <Alignment ss:Horizontal="Center"/>""")
        sb.appendLine("</Style>")
        sb.appendLine("""<Style ss:ID="alt">""")
        sb.appendLine("""  <Interior ss:Color="#E8F5E9" ss:Pattern="Solid"/>""")
        sb.appendLine("</Style>")
        sb.appendLine("""<Style ss:ID="num">""")
        sb.appendLine("""  <NumberFormat ss:Format="#,##0"/>""")
        sb.appendLine("</Style>")
        sb.appendLine("""<Style ss:ID="numalt">""")
        sb.appendLine("""  <Interior ss:Color="#E8F5E9" ss:Pattern="Solid"/>""")
        sb.appendLine("""  <NumberFormat ss:Format="#,##0"/>""")
        sb.appendLine("</Style>")
        sb.appendLine("</Styles>")

        sb.appendLine("""<Worksheet ss:Name="Du Lieu Kho">""")
        sb.appendLine("<Table>")

        // Header row
        sb.appendLine("<Row>")
        HEADERS.forEach { h ->
            sb.appendLine("""<Cell ss:StyleID="hdr"><Data ss:Type="String">${h.xe()}</Data></Cell>""")
        }
        sb.appendLine("</Row>")

        // Data rows
        medicines.forEachIndexed { idx, m ->
            val isAlt = (idx % 2 == 1)
            val sStr = if (isAlt) """ss:StyleID="alt"""" else ""
            val sNum = if (isAlt) """ss:StyleID="numalt"""" else """ss:StyleID="num""""
            val hsd = if (m.expiryDate > 0) sdf.format(Date(m.expiryDate)) else ""

            sb.appendLine("<Row>")
            val thanhTien = m.quantity.toLong() * m.unitPrice
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.itemCode.xe()}</Data></Cell>""")           // Mã VT
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.name.xe()}</Data></Cell>""")               // Tên vật tư
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.activeIngredient.xe()}</Data></Cell>""")   // Hoạt chất
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.dosage.xe()}</Data></Cell>""")             // Hàm lượng
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.unit.xe()}</Data></Cell>""")               // ĐVT
            sb.appendLine("""<Cell $sNum><Data ss:Type="Number">${m.quantity}</Data></Cell>""")                // SL tồn
            sb.appendLine("""<Cell $sNum><Data ss:Type="Number">${m.unitPrice}</Data></Cell>""")               // Đơn giá
            sb.appendLine("""<Cell $sNum><Data ss:Type="Number">${thanhTien}</Data></Cell>""")                 // Thành tiền
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.batchNumber.xe()}</Data></Cell>""")        // Số lô
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${hsd.xe()}</Data></Cell>""")                  // Hạn dùng
            sb.appendLine("""<Cell $sStr><Data ss:Type="String"></Data></Cell>""")                             // Số thầu
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.group.xe()}</Data></Cell>""")             // Nhóm thuốc
            sb.appendLine("""<Cell $sStr><Data ss:Type="String">${m.category.xe()}</Data></Cell>""")          // Danh mục
            sb.appendLine("</Row>")
        }

        sb.appendLine("</Table>")
        sb.appendLine("</Worksheet>")
        sb.appendLine("</Workbook>")

        outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    /** Escape XML special characters */
    private fun String.xe() = replace("&", "&amp;").replace("<", "&lt;")
        .replace(">", "&gt;").replace("\"", "&quot;")

    // =========================================================================
    // NHẬP
    // =========================================================================
    data class ImportResult(
        val medicines: List<Medicine>,
        val skippedRows: Int,
        val errorMessage: String = ""
    )

    fun importFromXls(inputStream: InputStream): ImportResult {
        // Đọc toàn bộ content để kiểm tra magic bytes
        val bytes = inputStream.readBytes()

        return when {
            // XLSX (ZIP format: magic 50 4B 03 04)
            bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() ->
                importFromXlsx(bytes)

            // SpreadsheetML XML (text-based XML)
            bytes.size > 5 && String(bytes.take(200).toByteArray(), Charsets.UTF_8)
                .contains("Workbook", ignoreCase = true) ->
                importFromSpreadsheetML(bytes)

            // Binary XLS (OLE2/BIFF: magic D0 CF 11 E0)
            bytes.size > 4 && bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() ->
                importFromBinaryXls(bytes)

            else ->
                ImportResult(emptyList(), 0, "Định dạng file không nhận dạng được.")
        }
    }

    // ── Import SpreadsheetML XML (do app xuất ra) ─────────────────────────────
    private fun importFromSpreadsheetML(bytes: ByteArray): ImportResult {
        val medicines = mutableListOf<Medicine>()
        var skipped = 0
        var isFirstRow = true
        var isWebFormat: Boolean? = null
        var webHeaderMap: WebHeaderMap? = null

        try {
            val xml = String(bytes, Charsets.UTF_8)
            // Parse rows: mỗi <Row>…</Row>
            val rowPattern = Regex("<Row[^>]*>(.*?)</Row>", RegexOption.DOT_MATCHES_ALL)
            val cellPattern = Regex("<Data[^>]*>(.*?)</Data>", RegexOption.DOT_MATCHES_ALL)

            rowPattern.findAll(xml).forEach { rowMatch ->
                val cells = cellPattern.findAll(rowMatch.groupValues[1])
                    .map { it.groupValues[1].xmlUnescape() }
                    .toList()

                if (isFirstRow) {
                    isFirstRow = false
                    // Detect format from header row
                    isWebFormat = cells.any {
                        it.contains("vật tư", ignoreCase = true) ||
                        it.contains("SL tồn", ignoreCase = true) ||
                        it.contains("MAVATTU", ignoreCase = true) ||
                        it.contains("HANSUDUNG", ignoreCase = true) ||
                        it.contains("TENMATHUOC", ignoreCase = true)
                    }
                    if (isWebFormat == true) webHeaderMap = detectWebHeaderMap(cells)
                    return@forEach
                }

                try {
                    val medicine = if (isWebFormat == true)
                        parseWebFormatCells(cells, webHeaderMap)
                    else
                        parseAppFormatCells(cells)
                    if (medicine == null) { skipped++; return@forEach }
                    medicines.add(medicine)
                } catch (e: Exception) { skipped++ }
            }
        } catch (e: Exception) {
            return ImportResult(emptyList(), skipped, "Lỗi đọc XML: ${e.message}")
        }

        return ImportResult(medicines, skipped)
    }

    // ── Import XLSX (ZIP + XML) ───────────────────────────────────────────────
    private fun importFromXlsx(bytes: ByteArray): ImportResult {
        val medicines = mutableListOf<Medicine>()
        var skipped = 0

        try {
            val zipStream = ZipInputStream(bytes.inputStream())
            val sharedStrings = mutableListOf<String>()
            var sheetXml = ""

            // Pass 1: đọc sharedStrings và sheet1
            var entry = zipStream.nextEntry
            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> {
                        val content = zipStream.readBytes().toString(Charsets.UTF_8)
                        val siPattern = Regex("<si>(.*?)</si>", RegexOption.DOT_MATCHES_ALL)
                        val tPattern  = Regex("<t[^>]*>(.*?)</t>", RegexOption.DOT_MATCHES_ALL)
                        siPattern.findAll(content).forEach { si ->
                            val text = tPattern.findAll(si.groupValues[1])
                                .joinToString("") { it.groupValues[1].xmlUnescape() }
                            sharedStrings.add(text)
                        }
                    }
                    entry.name == "xl/worksheets/sheet1.xml" -> {
                        sheetXml = zipStream.readBytes().toString(Charsets.UTF_8)
                    }
                }
                entry = zipStream.nextEntry
            }
            zipStream.close()

            if (sheetXml.isEmpty()) return ImportResult(emptyList(), 0, "Không tìm thấy sheet trong file XLSX")

            // Parse rows
            val rowPattern  = Regex("<row[^>]*>(.*?)</row>", RegexOption.DOT_MATCHES_ALL)
            val cellPattern = Regex("""<c\s([^>]*)>(.*?)</c>""", RegexOption.DOT_MATCHES_ALL)
            val valuePattern = Regex("<v>(.*?)</v>")

            var isFirstRow = true
            var isWebFormat: Boolean? = null
            var webHeaderMap: WebHeaderMap? = null

            rowPattern.findAll(sheetXml).forEach rowLoop@{ rowMatch ->
                val cells = mutableListOf<String>()

                // Determine max column index in this row for sparse sheet support
                var lastColIdx = -1
                val cellMatches = cellPattern.findAll(rowMatch.groupValues[1]).toList()
                cellMatches.forEach { cm ->
                    val colRef = Regex("r=\"([A-Z]+)").find(cm.groupValues[1])?.groupValues?.get(1) ?: ""
                    val colIdx = colLetterToIndex(colRef)
                    if (colIdx > lastColIdx) lastColIdx = colIdx
                }
                // Build sparse array filled with ""
                val sparseRow = Array(lastColIdx + 1) { "" }
                cellMatches.forEach { cm ->
                    val attrs = cm.groupValues[1]
                    val colRef = Regex("r=\"([A-Z]+)").find(attrs)?.groupValues?.get(1) ?: return@forEach
                    val colIdx = colLetterToIndex(colRef)
                    val typeAttr = Regex("""t="([^"]*)""").find(attrs)?.groupValues?.get(1) ?: ""
                    val rawVal = valuePattern.find(cm.groupValues[2])?.groupValues?.get(1) ?: ""
                    val cellVal = when (typeAttr) {
                        "s" -> sharedStrings.getOrElse(rawVal.toIntOrNull() ?: -1) { "" }
                        else -> rawVal
                    }
                    if (colIdx < sparseRow.size) sparseRow[colIdx] = cellVal
                }
                cells.addAll(sparseRow)

                if (isFirstRow) {
                    isFirstRow = false
                    // Detect web format by looking at header
                    isWebFormat = cells.any { it.contains("vật tư", ignoreCase = true) ||
                                              it.contains("SL tồn", ignoreCase = true) ||
                                              it.contains("MAVATTU", ignoreCase = true) ||
                                              it.contains("HANSUDUNG", ignoreCase = true) ||
                                              it.contains("TENMATHUOC", ignoreCase = true) }
                    if (isWebFormat == true) webHeaderMap = detectWebHeaderMap(cells)
                    return@rowLoop
                }

                try {
                    val medicine = if (isWebFormat == true)
                        parseWebFormatCells(cells, webHeaderMap)
                    else
                        parseAppFormatCells(cells)

                    if (medicine == null) { skipped++; return@rowLoop }
                    medicines.add(medicine)
                } catch (e: Exception) { skipped++ }
            }
        } catch (e: Exception) {
            return ImportResult(emptyList(), skipped, "Lỗi đọc XLSX: ${e.message}")
        }

        return ImportResult(medicines, skipped)
    }

    /** Chuyển cột chữ (A, B, AA ...) sang chỉ số 0-based */
    private fun colLetterToIndex(col: String): Int {
        var result = 0
        for (ch in col) result = result * 26 + (ch - 'A' + 1)
        return result - 1
    }

    private fun String.xmlUnescape() = replace("&amp;", "&").replace("&lt;", "<")
        .replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")

    // ── Import Binary XLS (OLE2/BIFF8) ──────────────────────────────────────
    private fun importFromBinaryXls(bytes: ByteArray): ImportResult {
        return try {
            val rows = BiffReader.readXls(bytes)
            if (rows.isEmpty()) return ImportResult(emptyList(), 0, "File XLS rỗng")

            val medicines = mutableListOf<Medicine>()
            var skipped = 0
            var isWebFormat: Boolean? = null
            var webHeaderMap: WebHeaderMap? = null

            rows.forEachIndexed { index, cells ->
                if (index == 0) {
                    // Detect format from header row
                    isWebFormat = cells.any {
                        it.contains("vật tư", ignoreCase = true) ||
                        it.contains("SL tồn", ignoreCase = true) ||
                        it.contains("MAVATTU", ignoreCase = true) ||
                        it.contains("HANSUDUNG", ignoreCase = true) ||
                        it.contains("TENMATHUOC", ignoreCase = true)
                    }
                    if (isWebFormat == true) webHeaderMap = detectWebHeaderMap(cells)
                    return@forEachIndexed
                }

                try {
                    val medicine = if (isWebFormat == true)
                        parseWebFormatCells(cells, webHeaderMap)
                    else
                        parseAppFormatCells(cells)

                    if (medicine == null) { skipped++; return@forEachIndexed }
                    medicines.add(medicine)
                } catch (_: Exception) { skipped++ }
            }

            ImportResult(medicines, skipped)
        } catch (e: Exception) {
            ImportResult(emptyList(), 0, "Lỗi đọc file XLS binary: ${e.message}")
        }
    }

    // =========================================================================
    // Row parsers
    // =========================================================================

    /**
     * Web format (yte.nghean):
     * 0:MãVT, 1:TênVậtTư, 2:HoạtChất, 3:HàmLượng, 4:ĐVT,
     * 5:SLTồn, 6:ĐơnGiá, 7:ThànhTiền(bỏ), 8:SốLô, 9:HạnDùng, 10:SốThầu
     */
    private fun parseWebFormatCells(cells: List<String>, headerMap: WebHeaderMap? = null): Medicine? {
        val itemCode = getByIdx(cells, headerMap?.itemCodeIdx, 0)
            .replace(Regex("[^0-9]"), "")
            .take(10)
        if (itemCode.isBlank()) return null

        val nameCandidate1 = getByIdx(cells, headerMap?.nameIdx, 1).trim()
        val nameCandidate2 = getByIdx(cells, null, 10).trim()
        val batchLikeRegex = Regex("^[A-Za-z]?\\d{3,}$")
        val name = when {
            nameCandidate1.isNotBlank() && !batchLikeRegex.matches(nameCandidate1) -> nameCandidate1
            nameCandidate2.isNotBlank() -> nameCandidate2
            else -> nameCandidate1
        }
        if (name.isBlank()) return null

        val hsdStr = listOf(
            getByIdx(cells, headerMap?.expiryIdx, -1),
            getByIdx(cells, null, 9),
            getByIdx(cells, null, 8),
            cells.firstOrNull { it.contains(Regex("\\d{1,2}[/-]\\d{1,2}[/-]\\d{4}")) } ?: ""
        ).firstOrNull { it.isNotBlank() } ?: ""
        val expiry = parseDateFlexible(hsdStr)
        if (expiry <= 0L) return null

        // Số lô: ưu tiên cột 8 (app xuất), nếu không thì dùng cột 1 (web thường để số lô ở đây)
        val batchNumber = when {
            getByIdx(cells, headerMap?.batchIdx, 8).isNotBlank() && !getByIdx(cells, headerMap?.batchIdx, 8).contains("/") ->
                getByIdx(cells, headerMap?.batchIdx, 8)
            else -> getByIdx(cells, null, 1)
        }
        val soThau = getByIdx(cells, headerMap?.soThauIdx, 10)
        val rawGroup = getByIdx(cells, headerMap?.groupIdx, 11)
        val rawCategory = getByIdx(cells, headerMap?.categoryIdx, 12)
        val inferred = inferGroupAndCategory(name, getByIdx(cells, headerMap?.activeIdx, 2), getByIdx(cells, headerMap?.dosageIdx, 3), getByIdx(cells, headerMap?.unitIdx, 4))
        val group = canonicalGroup(rawGroup) ?: inferred.first
        val category = canonicalCategory(rawCategory, group) ?: inferred.second

        return Medicine(
            itemCode         = itemCode,
            name             = name,
            activeIngredient = getByIdx(cells, headerMap?.activeIdx, 2),
            dosage           = getByIdx(cells, headerMap?.dosageIdx, 3),
            dosageForm       = Medicine.FORM_TABLET,
            group            = group,
            category         = category,
            source           = Medicine.SOURCE_ALLOCATED,
            sourceDetail     = "",
            quantity         = getByIdx(cells, headerMap?.qtyIdx, 5).replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0,
            unit             = getByIdx(cells, headerMap?.unitIdx, 4).ifEmpty { "viên" },
            unitPrice        = getByIdx(cells, headerMap?.unitPriceIdx, 6).replace(Regex("[^0-9]"), "").toLongOrNull() ?: 0L,
            minStock         = 10,
            expiryDate       = expiry,
            batchNumber      = batchNumber,
            essentialLevel   = Medicine.ESSENTIAL_NORMAL,
            description      = "",
            note             = if (soThau.isNotBlank()) "Số thầu: $soThau" else ""
        )
    }

    /**
     * App format (do app xuất ra, 18 cột):
     * 0:MãVT, 1:Tên, 2:HoạtChất, 3:HàmLượng, 4:DạngBC, 5:Nhóm, 6:DanhMục,
     * 7:Nguồn, 8:ChiTiết, 9:SL, 10:ĐVT, 11:ĐơnGiá, 12:TồnMin,
     * 13:HSD, 14:SốLô, 15:ThiếtYếu, 16:MôTả, 17:GhiChú
     */
    private fun parseAppFormatCells(cells: List<String>): Medicine? {
        val name = cells.getOrElse(1) { "" }.trim()
        if (name.isBlank()) return null

        val hsdStr = cells.getOrElse(13) { "" }
        val expiry = try { sdf.parse(hsdStr)?.time ?: 0L } catch (e: Exception) { 0L }
        val rawGroup = cells.getOrElse(5) { "" }
        val rawCategory = cells.getOrElse(6) { "" }
        val inferred = inferGroupAndCategory(name, cells.getOrElse(2) { "" }, cells.getOrElse(3) { "" }, cells.getOrElse(10) { "" })
        val group = canonicalGroup(rawGroup) ?: inferred.first
        val category = canonicalCategory(rawCategory, group) ?: inferred.second

        return Medicine(
            itemCode         = cells.getOrElse(0) { "" },
            name             = name,
            activeIngredient = cells.getOrElse(2) { "" },
            dosage           = cells.getOrElse(3) { "" },
            dosageForm       = cells.getOrElse(4) { "" }.ifEmpty { Medicine.FORM_TABLET },
            group            = group,
            category         = category,
            source           = cells.getOrElse(7) { "" }.ifEmpty { Medicine.SOURCE_ALLOCATED },
            sourceDetail     = cells.getOrElse(8) { "" },
            quantity         = cells.getOrElse(9) { "0" }.replace(",", "").trim().toDoubleOrNull()?.toInt() ?: 0,
            unit             = cells.getOrElse(10) { "" }.ifEmpty { "viên" },
            unitPrice        = cells.getOrElse(11) { "0" }.replace(",", "").trim().toLongOrNull() ?: 0L,
            minStock         = cells.getOrElse(12) { "10" }.replace(",", "").trim().toIntOrNull()?.coerceAtLeast(0) ?: 10,
            expiryDate       = expiry,
            batchNumber      = cells.getOrElse(14) { "" },
            essentialLevel   = cells.getOrElse(15) { "" }.toIntOrNull() ?: Medicine.ESSENTIAL_NORMAL,
            description      = cells.getOrElse(16) { "" },
            note             = cells.getOrElse(17) { "" }
        )
    }

    /** Nhận dạng định dạng Web từ header XLSX row */
    fun detectWebFormatFromCells(cells: List<String>): Boolean =
        cells.any { it.contains("vật tư", ignoreCase = true) ||
                    it.contains("SL tồn", ignoreCase = true) }

    private fun getByIdx(cells: List<String>, idx: Int?, fallbackIdx: Int): String {
        val i = idx ?: fallbackIdx
        return if (i in cells.indices) cells[i].trim() else ""
    }

    private fun parseDateFlexible(raw: String): Long {
        val s = raw.trim()
        if (s.isEmpty()) return 0L
        return try {
            // dd/MM/yyyy hoặc dd-MM-yyyy
            sdf.parse(s.replace('-', '/'))?.time
                ?: run {
                    // Excel serial date
                    val serial = s.replace(",", ".").toDoubleOrNull()
                    if (serial != null && serial > 20000) {
                        val millis = ((serial - 25569.0) * 86400_000L).toLong()
                        millis
                    } else 0L
                }
        } catch (_: Exception) {
            0L
        }
    }

    private fun detectWebHeaderMap(cells: List<String>): WebHeaderMap {
        fun normalize(v: String): String {
            val lower = v.lowercase(Locale.getDefault())
            return lower
                .replace("đ", "d")
                .replace(Regex("[^a-z0-9]"), "")
        }
        val n = cells.map { normalize(it) }
        fun find(vararg keys: String): Int = n.indexOfFirst { v -> keys.any { k -> v.contains(k) } }

        return WebHeaderMap(
            itemCodeIdx = find("mavattu", "mavt", "mavat"),
            nameIdx = find("tenvattu", "tenmathuoc", "tenthuoc", "ten"),
            activeIdx = find("hoatchat"),
            dosageIdx = find("hamluong", "nongdo"),
            unitIdx = find("dvt", "donvitinh"),
            qtyIdx = find("slton", "soluong"),
            unitPriceIdx = find("dongia"),
            batchIdx = find("solo", "solonhap"),
            expiryIdx = find("handung", "hansudung", "ngayhethan"),
            soThauIdx = find("sothau"),
            groupIdx = find("nhomthuoc", "tennhom", "loainhom", "tenloaivattu"),
            categoryIdx = find("danhmuc", "tendanhmuc", "loaithuoc", "phanloai")
        )
    }

    private fun normalizeKeyword(text: String): String {
        val noAccent = Normalizer.normalize(text.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return noAccent.replace('đ', 'd')
    }

    private fun canonicalGroup(raw: String): String? {
        val n = normalizeKeyword(raw)
        if (n.isBlank() || n.contains("khac")) return null
        return when {
            n.contains("khang sinh") -> Medicine.GROUP_ANTIBIOTIC
            n.contains("giam dau") || n.contains("ha sot") -> Medicine.GROUP_PAIN
            n.contains("cam cum") -> Medicine.GROUP_COLD
            n.contains("tieu hoa") -> Medicine.GROUP_STOMACH
            n.contains("da lieu") -> Medicine.GROUP_SKIN
            n.contains("vitamin") || n.contains("bo sung") -> Medicine.GROUP_VITAMIN
            n.contains("so cuu") -> Medicine.GROUP_FIRST_AID
            n.contains("man tinh") -> Medicine.GROUP_CHRONIC
            n.contains("nhi khoa") -> Medicine.GROUP_PEDIATRIC
            n.contains("yhct") || n.contains("thao duoc") -> Medicine.GROUP_HERBAL
            n.contains("dien giai") || n.contains("dich truyen") -> Medicine.GROUP_ELECTROLYTE
            n.contains("tim mach") || n.contains("huyet ap") -> Medicine.GROUP_CARDIOVASCULAR
            else -> null
        }
    }

    private fun canonicalCategory(raw: String, group: String): String? {
        val n = normalizeKeyword(raw)
        if (n.isNotBlank() && !n.contains("khac")) {
            return when {
                n.contains("khang sinh") -> "Kháng sinh"
                n.contains("giam dau") || n.contains("ha sot") -> "Giảm đau/Hạ sốt"
                n.contains("cam cum") -> "Cảm cúm"
                n.contains("tieu hoa") -> "Tiêu hóa"
                n.contains("da lieu") -> "Da liễu"
                n.contains("vitamin") || n.contains("bo sung") -> "Vitamin/Bổ sung"
                n.contains("so cuu") -> "Sơ cứu"
                n.contains("man tinh") -> "Mãn tính"
                n.contains("nhi khoa") -> "Nhi khoa"
                n.contains("yhct") || n.contains("thao duoc") -> "Thuốc YHCT/Thảo dược"
                n.contains("dien giai") || n.contains("dich truyen") -> "Điện giải/Dịch truyền"
                n.contains("tim mach") || n.contains("huyet ap") -> "Tim mạch/Huyết áp"
                else -> raw.trim()
            }
        }
        return when (group) {
            Medicine.GROUP_ANTIBIOTIC -> "Kháng sinh"
            Medicine.GROUP_PAIN -> "Giảm đau/Hạ sốt"
            Medicine.GROUP_COLD -> "Cảm cúm"
            Medicine.GROUP_STOMACH -> "Tiêu hóa"
            Medicine.GROUP_SKIN -> "Da liễu"
            Medicine.GROUP_VITAMIN -> "Vitamin/Bổ sung"
            Medicine.GROUP_FIRST_AID -> "Sơ cứu"
            Medicine.GROUP_CHRONIC -> "Mãn tính"
            Medicine.GROUP_PEDIATRIC -> "Giảm đau/Hạ sốt"
            Medicine.GROUP_HERBAL -> "Thuốc YHCT/Thảo dược"
            Medicine.GROUP_ELECTROLYTE -> "Điện giải/Dịch truyền"
            Medicine.GROUP_CARDIOVASCULAR -> "Tim mạch/Huyết áp"
            else -> null
        }
    }

    private fun inferGroupAndCategory(name: String, active: String, dosage: String, unit: String): Pair<String, String> {
        val content = normalizeKeyword("$name $active $dosage")
        val unitN = normalizeKeyword(unit)

        val group = when {
            content.contains("candesartan") || content.contains("cardesartan") ->
                Medicine.GROUP_CARDIOVASCULAR
            content.contains("cefadroxil") || content.contains("amoxicillin") || content.contains("metronidazol") || content.contains("metronidazole") ->
                Medicine.GROUP_ANTIBIOTIC
            content.contains("cimetidin") || content.contains("cimetidine") ->
                Medicine.GROUP_STOMACH
            content.contains("paracetamol") || content.contains("hapacol") || content.contains("para max") ->
                if (unitN.contains("chai") || content.contains("160mg")) Medicine.GROUP_PEDIATRIC else Medicine.GROUP_PAIN
            content.contains("natri clorid") || content.contains("natri citrat") || content.contains("theresol") || content.contains("oresol") ->
                Medicine.GROUP_ELECTROLYTE
            content.contains("boganic") || content.contains("bo huyet") || content.contains("bach bo") ||
                content.contains("hydan") || content.contains("phalintop") || content.contains("doc hoat") ||
                content.contains("duong quy") || content.contains("cam thao") ->
                Medicine.GROUP_HERBAL
            else -> Medicine.GROUP_OTHER
        }

        val category = canonicalCategory("", group) ?: "Khác"
        return group to category
    }
}
