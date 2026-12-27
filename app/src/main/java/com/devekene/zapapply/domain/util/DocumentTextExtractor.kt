package com.devekene.zapapply.domain.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

data class ExtractedDocument(
    val fileName: String,
    val fileSizeFormatted: String,
    val mimeType: String,
    val extractedText: String,
    val imageBitmap: Bitmap? = null
)

object DocumentTextExtractor {

    fun extractFromUri(context: Context, uri: Uri): Result<ExtractedDocument> {
        return try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
            var fileName = "uploaded_cv"
            var fileSizeBytes = 0L

            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex >= 0) fileName = cursor.getString(nameIndex) ?: fileName
                    if (sizeIndex >= 0) fileSizeBytes = cursor.getLong(sizeIndex)
                }
            }

            val maxBytes = 15 * 1024 * 1024
            val bytes = contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16_384)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        return Result.failure(
                            IllegalArgumentException("CV file exceeds 15 MB limit. Please upload a smaller PDF, DOCX, TXT, or image.")
                        )
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: ByteArray(0)
            if (fileSizeBytes <= 0L) fileSizeBytes = bytes.size.toLong()

            val lowerName = fileName.lowercase(Locale.US)
            var bitmap: Bitmap? = null
            val text = when {
                lowerName.endsWith(".docx") || mimeType.contains("wordprocessingml") -> {
                    extractDocxText(bytes)
                }
                lowerName.endsWith(".txt") || lowerName.endsWith(".md") || mimeType.startsWith("text/") -> {
                    bytes.toString(Charsets.UTF_8)
                }
                lowerName.endsWith(".pdf") || mimeType.contains("pdf") -> {
                    val extracted = extractPdfText(bytes)
                    if (extracted.count { it.isLetter() } < 40) {
                        // Scanned/image-only PDF (e.g., Canva/Figma): render first page for Gemini Vision parsing
                        bitmap = renderPdfFirstPageBitmap(context, uri)
                    }
                    extracted
                }
                mimeType.startsWith("image/") ||
                    lowerName.endsWith(".png") ||
                    lowerName.endsWith(".jpg") ||
                    lowerName.endsWith(".jpeg") ||
                    lowerName.endsWith(".webp") -> {
                    bitmap = decodeScaledBitmap(bytes)
                    ""
                }
                else -> {
                    val utf8 = bytes.toString(Charsets.UTF_8)
                    val printableRatio = if (utf8.isEmpty()) 0.0 else {
                        utf8.count { it == '\n' || it == '\r' || it == '\t' || it.code in 32..126 }.toDouble() / utf8.length
                    }
                    if (printableRatio > 0.85) utf8 else ""
                }
            }

            Result.success(
                ExtractedDocument(
                    fileName = fileName,
                    fileSizeFormatted = formatFileSize(fileSizeBytes),
                    mimeType = mimeType,
                    extractedText = text.trim(),
                    imageBitmap = bitmap
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun renderPdfFirstPageBitmap(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@use null
                    renderer.openPage(0).use { page ->
                        val maxDim = 1600f
                        val scale = minOf(maxDim / page.width.coerceAtLeast(1), maxDim / page.height.coerceAtLeast(1), 2f)
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxDim = 2048
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val parts = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name == "word/document.xml" || name.startsWith("word/header") && name.endsWith(".xml")) {
                    val xmlBytes = zis.readBytes()
                    parts[name] = parseWordXml(xmlBytes)
                }
                entry = zis.nextEntry
            }
        }
        val ordered = buildList {
            parts.entries.filter { it.key.startsWith("word/header") }.sortedBy { it.key }.forEach { add(it.value) }
            parts["word/document.xml"]?.let { add(it) }
        }
        return ordered.filter { it.isNotBlank() }.joinToString("\n")
    }

    private fun parseWordXml(xmlBytes: ByteArray): String {
        val sb = StringBuilder()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.TEXT -> sb.append(parser.text)
                XmlPullParser.END_TAG -> {
                    if (parser.name == "p" || parser.name == "br" || parser.name == "tr") {
                        sb.append("\n")
                    } else if (parser.name == "tc" || parser.name == "tab") {
                        sb.append(" ")
                    }
                }
            }
            eventType = parser.next()
        }
        return sb.toString()
    }

    /**
     * Built-in PDF text extractor supporting both uncompressed and FlateDecode-compressed
     * content streams (standard across Word, Google Docs, Canva, and LaTeX PDFs) without
     * any third-party PDF library.
     */
    internal fun extractPdfText(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val raw = bytes.toString(Charsets.ISO_8859_1)
        val extractedChunks = mutableListOf<String>()
        val unicodeMap = mutableMapOf<Int, String>()

        // 1. Decompress all stream ... endstream blocks using built-in java.util.zip.Inflater
        val streamBytesList = extractPdfStreams(bytes)
        val decompressedStreams = mutableListOf<String>()
        for (streamBytes in streamBytesList) {
            val inflated = tryInflate(streamBytes)
            val content = if (inflated != null) {
                inflated.toString(Charsets.ISO_8859_1)
            } else {
                streamBytes.toString(Charsets.ISO_8859_1)
            }
            if (content.contains("beginbfchar") || content.contains("beginbfrange")) {
                parseToUnicodeCMap(content, unicodeMap)
            } else if (content.contains("BT") && (content.contains("Tj") || content.contains("TJ"))) {
                decompressedStreams.add(content)
            }
        }

        // 2. Parse text operators from decompressed content streams
        for (streamText in decompressedStreams) {
            val parsed = parsePdfTextOperators(streamText, unicodeMap)
            if (parsed.isNotBlank()) {
                extractedChunks.add(parsed)
            }
        }

        // 3. Fallback: scan raw PDF bytes for uncompressed text blocks / literal strings
        if (extractedChunks.joinToString("\n").count { it.isLetter() } < 40) {
            val fromRawOps = parsePdfTextOperators(raw, unicodeMap)
            if (fromRawOps.count { it.isLetter() } >= 40) {
                extractedChunks.add(fromRawOps)
            } else {
                val basic = extractRawPdfLiterals(raw)
                if (basic.isNotBlank()) extractedChunks.add(basic)
            }
        }

        return extractedChunks
            .joinToString("\n")
            .replace(Regex("""[ \t]{2,}"""), " ")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
            .take(25_000)
    }

    private fun extractPdfStreams(bytes: ByteArray): List<ByteArray> {
        val result = mutableListOf<ByteArray>()
        val startMarker = "stream".toByteArray(Charsets.ISO_8859_1)
        val endMarker = "endstream".toByteArray(Charsets.ISO_8859_1)

        var pos = 0
        while (pos < bytes.size) {
            val startIdx = indexOfBytes(bytes, startMarker, pos)
            if (startIdx < 0) break
            var dataStart = startIdx + startMarker.size
            // Skip CRLF or LF immediately following "stream"
            if (dataStart < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) dataStart++

            val endIdx = indexOfBytes(bytes, endMarker, dataStart)
            if (endIdx < 0) break
            var dataEnd = endIdx
            while (dataEnd > dataStart && (bytes[dataEnd - 1] == '\n'.code.toByte() || bytes[dataEnd - 1] == '\r'.code.toByte())) {
                dataEnd--
            }
            if (dataEnd > dataStart && dataEnd - dataStart <= 4_000_000) {
                result.add(bytes.copyOfRange(dataStart, dataEnd))
            }
            pos = endIdx + endMarker.size
        }
        return result
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, start: Int): Int {
        if (needle.isEmpty() || start < 0) return -1
        val limit = haystack.size - needle.size
        outer@ for (i in start..limit) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun tryInflate(compressed: ByteArray): ByteArray? {
        if (compressed.size < 2) return null
        return inflateWithMode(compressed, nowrap = false) ?: inflateWithMode(compressed, nowrap = true)
    }

    private fun inflateWithMode(compressed: ByteArray, nowrap: Boolean): ByteArray? {
        val inflater = Inflater(nowrap)
        return try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (!inflater.finished() && total < 2_500_000) {
                val count = inflater.inflate(buffer)
                if (count > 0) {
                    out.write(buffer, 0, count)
                    total += count
                } else {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                }
            }
            if (total > 0) out.toByteArray() else null
        } catch (_: Throwable) {
            null
        } finally {
            inflater.end()
        }
    }

    private fun parseToUnicodeCMap(cmap: String, outMap: MutableMap<Int, String>) {
        // Parse <src> <dst> pairs inside beginbfchar ... endbfchar
        Regex("""<([0-9A-Fa-f]{2,4})>\s*<([0-9A-Fa-f]{2,8})>""").findAll(cmap).forEach { m ->
            val src = m.groupValues[1].toIntOrNull(16) ?: return@forEach
            val dst = decodeUtf16Hex(m.groupValues[2])
            if (dst.isNotEmpty()) outMap[src] = dst
        }
        // Parse <start> <end> <dstStart> inside beginbfrange ... endbfrange
        Regex("""<([0-9A-Fa-f]{2,4})>\s*<([0-9A-Fa-f]{2,4})>\s*<([0-9A-Fa-f]{2,4})>""").findAll(cmap).forEach { m ->
            val start = m.groupValues[1].toIntOrNull(16) ?: return@forEach
            val end = m.groupValues[2].toIntOrNull(16) ?: return@forEach
            val dstStart = m.groupValues[3].toIntOrNull(16) ?: return@forEach
            if (end >= start && (end - start) <= 256) {
                for (code in start..end) {
                    val mapped = (dstStart + (code - start)).toChar()
                    if (!mapped.isISOControl()) outMap[code] = mapped.toString()
                }
            }
        }
    }

    private fun parsePdfTextOperators(stream: String, unicodeMap: Map<Int, String>): String {
        val sb = StringBuilder()
        val btRegex = Regex("""BT\b(.*?)\bET""", setOf(RegexOption.DOT_MATCHES_ALL))
        val blocks = btRegex.findAll(stream).map { it.groupValues[1] }.toList()
        val targetSegments = if (blocks.isNotEmpty()) blocks else listOf(stream)

        for (block in targetSegments) {
            // Split into lines/operations
            val tokenRegex = Regex("""\[((?:[^\[\]]|\([^()]*\))*)\]\s*TJ|\(([^()\\]*(?:\\.[^()\\]*)*)\)\s*(?:Tj|'|\")|<([0-9A-Fa-f\s]+)>\s*Tj|\b(?:T\*|Td|TD|Tm)\b""")
            tokenRegex.findAll(block).forEach { m ->
                val tjArray = m.groupValues[1]
                val literal = m.groupValues[2]
                val hex = m.groupValues[3]
                when {
                    tjArray.isNotEmpty() -> {
                        val innerRegex = Regex("""\(([^()\\]*(?:\\.[^()\\]*)*)\)|<([0-9A-Fa-f\s]+)>|(-?\d+(?:\.\d+)?)""")
                        innerRegex.findAll(tjArray).forEach { inner ->
                            val litPart = inner.groupValues[1]
                            val hexPart = inner.groupValues[2]
                            val numPart = inner.groupValues[3]
                            when {
                                litPart.isNotEmpty() -> sb.append(unescapePdfString(litPart))
                                hexPart.isNotEmpty() -> sb.append(decodePdfHexString(hexPart, unicodeMap))
                                numPart.isNotEmpty() -> {
                                    val kerning = numPart.toDoubleOrNull() ?: 0.0
                                    if (kerning < -140.0 && sb.isNotEmpty() && !sb.last().isWhitespace()) {
                                        sb.append(' ')
                                    }
                                }
                            }
                        }
                    }
                    literal.isNotEmpty() -> sb.append(unescapePdfString(literal))
                    hex.isNotEmpty() -> sb.append(decodePdfHexString(hex, unicodeMap))
                    else -> {
                        // Line-positioning operator (T*, Td, TD, Tm)
                        if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    }
                }
            }
            if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
        }

        return sb.toString()
            .lines()
            .map { line -> line.replace(Regex("""[^\x20-\x7E•–—£€$@]"""), " ").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    private fun unescapePdfString(input: String): String {
        val out = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '\\' && i + 1 < input.length) {
                when (val next = input[i + 1]) {
                    'n' -> { out.append('\n'); i += 2 }
                    'r' -> { out.append('\r'); i += 2 }
                    't' -> { out.append('\t'); i += 2 }
                    '(', ')', '\\' -> { out.append(next); i += 2 }
                    in '0'..'7' -> {
                        var octEnd = i + 2
                        while (octEnd < input.length && octEnd < i + 4 && input[octEnd] in '0'..'7') octEnd++
                        val code = input.substring(i + 1, octEnd).toIntOrNull(8) ?: 32
                        if (code in 32..126) out.append(code.toChar())
                        i = octEnd
                    }
                    else -> { out.append(next); i += 2 }
                }
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    private fun decodePdfHexString(rawHex: String, unicodeMap: Map<Int, String>): String {
        val hex = rawHex.replace(Regex("""\s+"""), "")
        if (hex.length < 2) return ""
        val sb = StringBuilder()
        // Try 2-byte glyph codes with ToUnicode map first
        if (unicodeMap.isNotEmpty() && hex.length % 4 == 0) {
            var matched = 0
            val mappedSb = StringBuilder()
            var i = 0
            while (i + 4 <= hex.length) {
                val code = hex.substring(i, i + 4).toIntOrNull(16)
                val mapped = if (code != null) unicodeMap[code] else null
                if (mapped != null) {
                    mappedSb.append(mapped)
                    matched++
                }
                i += 4
            }
            if (matched > 0) return mappedSb.toString()
        }
        // Try 1-byte glyph codes with ToUnicode map or ASCII
        if (unicodeMap.isNotEmpty() && hex.length % 2 == 0) {
            var matched = 0
            val mappedSb = StringBuilder()
            var i = 0
            while (i + 2 <= hex.length) {
                val code = hex.substring(i, i + 2).toIntOrNull(16)
                val mapped = if (code != null) unicodeMap[code] else null
                if (mapped != null) {
                    mappedSb.append(mapped)
                    matched++
                }
                i += 2
            }
            if (matched > 0) return mappedSb.toString()
        }
        // Fallback: UTF-16BE or plain ASCII hex
        if (hex.startsWith("FEFF", ignoreCase = true) || (hex.length % 4 == 0 && hex.startsWith("00"))) {
            return decodeUtf16Hex(hex.removePrefix("FEFF").removePrefix("feff"))
        }
        var i = 0
        while (i + 2 <= hex.length) {
            val code = hex.substring(i, i + 2).toIntOrNull(16) ?: 0
            if (code in 32..126) sb.append(code.toChar())
            i += 2
        }
        return sb.toString()
    }

    private fun decodeUtf16Hex(hex: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i + 4 <= hex.length) {
            val code = hex.substring(i, i + 4).toIntOrNull(16) ?: 0
            if (code in 32..0xD7FF) sb.append(code.toChar())
            i += 4
        }
        return sb.toString()
    }

    private fun extractRawPdfLiterals(raw: String): String {
        val matches = Regex("""\(([^()\\]{3,160})\)""").findAll(raw)
        val lines = matches.mapNotNull { m ->
            val cleaned = m.groupValues[1].replace(Regex("""[^\x20-\x7E]"""), " ").trim()
            if (cleaned.any { it.isLetter() } && cleaned.length >= 3) cleaned else null
        }.toList()
        return lines.joinToString("\n").take(12_000)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }
}
