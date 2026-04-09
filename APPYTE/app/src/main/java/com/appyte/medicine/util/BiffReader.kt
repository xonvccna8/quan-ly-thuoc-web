package com.appyte.medicine.util

import java.io.ByteArrayOutputStream

/**
 * Minimal OLE2/BIFF8 reader – đọc file .xls binary trên Android
 * mà KHÔNG cần thư viện ngoài (Apache POI, JExcelAPI).
 *
 * Hỗ trợ: OLE2 Compound File → Workbook stream → BIFF8 records
 *   - SST (Shared String Table)
 *   - LABELSST, LABEL, NUMBER, RK, MULRK
 *
 * Trả về: List<List<String>> (hàng × cột)
 */
object BiffReader {

    private const val END_OF_CHAIN = -2
    private const val FREE_SECT = -1

    /**
     * Đọc file .xls binary và trả về dữ liệu dạng bảng 2 chiều.
     */
    fun readXls(bytes: ByteArray): List<List<String>> {
        val workbookData = extractWorkbookStream(bytes)
            ?: throw IllegalArgumentException("Không tìm thấy Workbook stream trong file XLS")
        return parseBiff8Records(workbookData)
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  OLE2 Compound File Parser
    // ═════════════════════════════════════════════════════════════════════════

    private fun extractWorkbookStream(data: ByteArray): ByteArray? {
        if (data.size < 512) return null
        // Verify OLE2 magic: D0 CF 11 E0 A1 B1 1A E1
        if (data[0] != 0xD0.toByte() || data[1] != 0xCF.toByte() ||
            data[2] != 0x11.toByte() || data[3] != 0xE0.toByte()
        ) return null

        val sectorPow = u16(data, 30)
        val sectorSize = 1 shl sectorPow
        val miniSectorPow = u16(data, 32)
        val miniSectorSize = 1 shl miniSectorPow

        val dirStart = i32(data, 48)
        val miniCutoff = i32(data, 56).let { if (it <= 0) 4096 else it }
        val miniFatStart = i32(data, 60)

        // ── Build FAT ──────────────────────────────────────────────
        val fat = buildFat(data, sectorSize)

        // ── Read directory ─────────────────────────────────────────
        val dirData = readChain(data, fat, dirStart, sectorSize)

        // ── Find Workbook/Book stream ──────────────────────────────
        var wbStart = -1; var wbSize = 0
        var rootStart = -1

        val entryCount = dirData.size / 128
        for (i in 0 until entryCount) {
            val base = i * 128
            val nameLen = u16(dirData, base + 64)
            if (nameLen < 4) continue // at least 2 chars + null terminator
            val name = try {
                String(dirData, base, nameLen - 2, Charsets.UTF_16LE)
            } catch (_: Exception) { continue }
            val type = dirData[base + 66].toInt() and 0xFF
            val startSec = i32(dirData, base + 116)
            val streamSize = i32(dirData, base + 120)

            when {
                type == 5 -> rootStart = startSec
                type == 2 && (name.equals("Workbook", true) || name.equals("Book", true)) -> {
                    wbStart = startSec; wbSize = streamSize
                }
            }
        }

        if (wbStart < 0) return null

        // ── Read workbook stream ───────────────────────────────────
        return if (wbSize in 1 until miniCutoff && rootStart >= 0) {
            val rootStream = readChain(data, fat, rootStart, sectorSize)
            val miniFat = buildMiniFat(data, fat, miniFatStart, sectorSize)
            readMiniChain(rootStream, miniFat, wbStart, wbSize, miniSectorSize)
        } else {
            val raw = readChain(data, fat, wbStart, sectorSize)
            if (wbSize in 1 until raw.size) raw.copyOf(wbSize) else raw
        }
    }

    /**
     * Build FAT (File Allocation Table) from DIFAT entries in header.
     */
    private fun buildFat(data: ByteArray, sectorSize: Int): IntArray {
        val maxSectors = (data.size - 512) / sectorSize
        val fat = IntArray(maxSectors) { FREE_SECT }

        // DIFAT entries from header (max 109)
        val difat = mutableListOf<Int>()
        for (i in 0 until 109) {
            val sid = i32(data, 76 + i * 4)
            if (sid < 0) break
            difat.add(sid)
        }
        // Additional DIFAT sectors
        val difatStart = i32(data, 68)
        val difatCount = i32(data, 72)
        if (difatCount > 0 && difatStart >= 0) {
            var cur = difatStart
            repeat(difatCount) {
                val off = 512 + cur * sectorSize
                if (off + sectorSize > data.size) return@repeat
                val entriesPerSec = sectorSize / 4 - 1
                for (i in 0 until entriesPerSec) {
                    val sid = i32(data, off + i * 4)
                    if (sid < 0) break
                    difat.add(sid)
                }
                cur = i32(data, off + entriesPerSec * 4)
                if (cur < 0) return@repeat
            }
        }

        // Fill FAT from FAT sectors
        var fatIdx = 0
        for (fatSecId in difat) {
            val off = 512 + fatSecId * sectorSize
            val entries = sectorSize / 4
            for (i in 0 until entries) {
                if (fatIdx >= fat.size) break
                val byteOff = off + i * 4
                if (byteOff + 4 <= data.size) {
                    fat[fatIdx] = i32(data, byteOff)
                }
                fatIdx++
            }
        }
        return fat
    }

    private fun buildMiniFat(
        data: ByteArray, fat: IntArray, miniFatStart: Int, sectorSize: Int
    ): IntArray {
        if (miniFatStart < 0) return IntArray(0)
        val mfData = readChain(data, fat, miniFatStart, sectorSize)
        return IntArray(mfData.size / 4) { i32(mfData, it * 4) }
    }

    /** Read a sector chain using FAT. */
    private fun readChain(data: ByteArray, fat: IntArray, start: Int, sectorSize: Int): ByteArray {
        if (start < 0) return ByteArray(0)
        val out = ByteArrayOutputStream()
        var cur = start
        val visited = mutableSetOf<Int>()
        while (cur >= 0 && cur < fat.size && cur !in visited) {
            visited.add(cur)
            val off = 512 + cur * sectorSize
            val end = minOf(off + sectorSize, data.size)
            if (off < data.size) out.write(data, off, end - off)
            cur = fat[cur]
        }
        return out.toByteArray()
    }

    /** Read a mini-sector chain. */
    private fun readMiniChain(
        rootStream: ByteArray, miniFat: IntArray,
        start: Int, size: Int, miniSectorSize: Int
    ): ByteArray {
        val out = ByteArrayOutputStream()
        var cur = start; var remaining = size
        val visited = mutableSetOf<Int>()
        while (cur >= 0 && remaining > 0 && cur !in visited) {
            visited.add(cur)
            val off = cur * miniSectorSize
            val toRead = minOf(miniSectorSize, remaining)
            if (off + toRead <= rootStream.size) out.write(rootStream, off, toRead)
            remaining -= toRead
            cur = if (cur < miniFat.size) miniFat[cur] else END_OF_CHAIN
        }
        return out.toByteArray()
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  BIFF8 Record Parser
    // ═════════════════════════════════════════════════════════════════════════

    private fun parseBiff8Records(data: ByteArray): List<List<String>> {
        // ── Giai đoạn 1: thu thập toàn bộ SST data (SST + CONTINUE) ────
        val sstBytes = collectSstData(data)
        val sst = parseSstStrings(sstBytes)

        // ── Giai đoạn 2: đọc cell records ──────────────────────────────
        val rows = mutableMapOf<Int, MutableMap<Int, String>>()
        var pos = 0

        while (pos + 4 <= data.size) {
            val recType = u16(data, pos)
            val recSize = u16(data, pos + 2)
            pos += 4
            if (pos + recSize > data.size) break
            val recEnd = pos + recSize

            try {
                when (recType) {
                    0x00FD -> { // LABELSST
                        if (recSize >= 10) {
                            val r = u16(data, pos); val c = u16(data, pos + 2)
                            val idx = i32(data, pos + 6)
                            rows.getOrPut(r) { mutableMapOf() }[c] = sst.getOrElse(idx) { "" }
                        }
                    }
                    0x0203 -> { // NUMBER
                        if (recSize >= 14) {
                            val r = u16(data, pos); val c = u16(data, pos + 2)
                            rows.getOrPut(r) { mutableMapOf() }[c] = fmtNum(f64(data, pos + 6))
                        }
                    }
                    0x027E -> { // RK
                        if (recSize >= 10) {
                            val r = u16(data, pos); val c = u16(data, pos + 2)
                            rows.getOrPut(r) { mutableMapOf() }[c] = fmtNum(decodeRk(i32(data, pos + 6)))
                        }
                    }
                    0x00BD -> { // MULRK
                        if (recSize >= 6) {
                            val r = u16(data, pos); val firstCol = u16(data, pos + 2)
                            val n = (recSize - 6) / 6
                            for (i in 0 until n) {
                                val rkOff = pos + 4 + i * 6 + 2 // skip XF index
                                if (rkOff + 4 <= recEnd) {
                                    rows.getOrPut(r) { mutableMapOf() }[firstCol + i] =
                                        fmtNum(decodeRk(i32(data, rkOff)))
                                }
                            }
                        }
                    }
                    0x0204 -> { // LABEL (inline string)
                        if (recSize >= 9) {
                            val r = u16(data, pos); val c = u16(data, pos + 2)
                            val strLen = u16(data, pos + 6)
                            val opts = data[pos + 8].toInt() and 0xFF
                            val isUtf16 = (opts and 0x01) != 0
                            rows.getOrPut(r) { mutableMapOf() }[c] =
                                readStr(data, pos + 9, strLen, isUtf16, recEnd)
                        }
                    }
                }
            } catch (_: Exception) { /* skip malformed record */ }

            pos = recEnd
        }

        if (rows.isEmpty()) return emptyList()
        val maxRow = rows.keys.max()
        val maxCol = rows.values.flatMap { it.keys }.maxOrNull() ?: 0
        return (0..maxRow).map { r -> (0..maxCol).map { c -> rows[r]?.get(c) ?: "" } }
    }

    // ── SST Collection & Parsing ────────────────────────────────────────

    /**
     * Collect raw SST data by concatenating SST record data + subsequent CONTINUE records.
     * Returns the combined byte array of SST string data (skipping the 8-byte SST header).
     */
    private fun collectSstData(data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        var pos = 0
        var foundSst = false

        while (pos + 4 <= data.size) {
            val recType = u16(data, pos)
            val recSize = u16(data, pos + 2)
            pos += 4
            if (pos + recSize > data.size) break

            when {
                recType == 0x00FC -> { // SST
                    foundSst = true
                    if (recSize > 8) {
                        // Skip 8-byte header (totalStrings + uniqueStrings)
                        out.write(data, pos + 8, recSize - 8)
                    }
                }
                recType == 0x003C && foundSst -> { // CONTINUE for SST
                    if (recSize > 0) out.write(data, pos, recSize)
                }
                foundSst && recType != 0x003C -> {
                    // Non-CONTINUE record after SST → stop collecting
                    break
                }
            }
            pos += recSize
        }
        return out.toByteArray()
    }

    /**
     * Parse SST strings from collected byte buffer.
     * Note: strings that span across SST→CONTINUE boundary may have a
     * compression flag byte at the CONTINUE start. We handle this gracefully.
     */
    private fun parseSstStrings(sstData: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        var pos = 0
        val end = sstData.size

        while (pos + 3 <= end) {
            try {
                val result = readBiffUnicodeString(sstData, pos, end) ?: break
                strings.add(result.first)
                pos = result.second
            } catch (_: Exception) {
                break // stop parsing on error — we have partial SST
            }
        }
        return strings
    }

    // ── String readers ──────────────────────────────────────────────────

    /**
     * Read a BIFF8 Unicode string at the given position.
     * Returns (string, newPosition) or null if not enough data.
     */
    private fun readBiffUnicodeString(data: ByteArray, start: Int, end: Int): Pair<String, Int>? {
        if (start + 3 > end) return null
        val len = u16(data, start)
        val opts = data[start + 2].toInt() and 0xFF
        val isUtf16 = (opts and 0x01) != 0
        val hasRichText = (opts and 0x08) != 0
        val hasExtRst = (opts and 0x04) != 0

        var pos = start + 3

        var rtRuns = 0
        if (hasRichText) {
            if (pos + 2 > end) return null
            rtRuns = u16(data, pos); pos += 2
        }
        var extSize = 0
        if (hasExtRst) {
            if (pos + 4 > end) return null
            extSize = i32(data, pos); if (extSize < 0) extSize = 0; pos += 4
        }

        val str = readStr(data, pos, len, isUtf16, end)
        pos += if (isUtf16) len * 2 else len
        pos += rtRuns * 4
        pos += extSize

        return Pair(str, minOf(pos, end))
    }

    private fun readStr(data: ByteArray, start: Int, charCount: Int, isUtf16: Boolean, maxEnd: Int): String {
        if (isUtf16) {
            val byteLen = minOf(charCount * 2, maxEnd - start, data.size - start)
            return if (byteLen <= 0) "" else String(data, start, byteLen, Charsets.UTF_16LE)
        } else {
            val byteLen = minOf(charCount, maxEnd - start, data.size - start)
            return if (byteLen <= 0) "" else String(data, start, byteLen, Charsets.ISO_8859_1)
        }
    }

    // ── RK number decoding ──────────────────────────────────────────────

    private fun decodeRk(rk: Int): Double {
        val isInt = (rk and 0x02) != 0
        val div100 = (rk and 0x01) != 0
        val v = if (isInt) {
            (rk shr 2).toDouble()
        } else {
            val bits = (rk.toLong() and 0xFFFFFFFC) shl 32
            java.lang.Double.longBitsToDouble(bits)
        }
        return if (div100) v / 100.0 else v
    }

    private fun fmtNum(v: Double): String {
        return if (v == v.toLong().toDouble() && v in Long.MIN_VALUE.toDouble()..Long.MAX_VALUE.toDouble()) {
            v.toLong().toString()
        } else {
            v.toString()
        }
    }

    // ── Little-endian byte helpers ──────────────────────────────────────

    private fun u16(d: ByteArray, o: Int): Int =
        (d[o].toInt() and 0xFF) or ((d[o + 1].toInt() and 0xFF) shl 8)

    private fun i32(d: ByteArray, o: Int): Int =
        (d[o].toInt() and 0xFF) or
        ((d[o + 1].toInt() and 0xFF) shl 8) or
        ((d[o + 2].toInt() and 0xFF) shl 16) or
        ((d[o + 3].toInt() and 0xFF) shl 24)

    private fun f64(d: ByteArray, o: Int): Double {
        val lo = i32(d, o).toLong() and 0xFFFFFFFFL
        val hi = i32(d, o + 4).toLong() and 0xFFFFFFFFL
        return java.lang.Double.longBitsToDouble(lo or (hi shl 32))
    }
}
