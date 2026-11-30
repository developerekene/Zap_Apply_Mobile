package com.devekene.zapapply.domain.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.util.Locale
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

            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            if (fileSizeBytes <= 0L) fileSizeBytes = bytes.size.toLong()

            val lowerName = fileName.lowercase(Locale.US)
            var bitmap: Bitmap? = null
            val text = when {
                lowerName.endsWith(".docx") || mimeType.contains("wordprocessingml") -> {
                    extractDocxText(bytes)
                }
                lowerName.endsWith(".txt") || mimeType.startsWith("text/") -> {
                    bytes.toString(Charsets.UTF_8)
                }
                lowerName.endsWith(".pdf") || mimeType.contains("pdf") -> {
                    extractBasicPdfText(bytes)
                }
                mimeType.startsWith("image/") ||
                    lowerName.endsWith(".png") ||
                    lowerName.endsWith(".jpg") ||
                    lowerName.endsWith(".jpeg") ||
                    lowerName.endsWith(".webp") -> {
                    bitmap = decodeScaledBitmap(bytes)
                    ""
                }
                else -> ""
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
        val sb = StringBuilder()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xmlBytes = zis.readBytes()
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        when (eventType) {
                            XmlPullParser.TEXT -> sb.append(parser.text)
                            XmlPullParser.END_TAG -> {
                                if (parser.name == "p" || parser.name == "br") {
                                    sb.append("\n")
                                }
                            }
                        }
                        eventType = parser.next()
                    }
                    break
                }
                entry = zis.nextEntry
            }
        }
        return sb.toString()
    }

    private fun extractBasicPdfText(bytes: ByteArray): String {
        val raw = bytes.toString(Charsets.ISO_8859_1)
        val matches = Regex("""\(([^()\\]{3,120})\)""").findAll(raw)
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
