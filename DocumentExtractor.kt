package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class DocumentExtractor(private val context: Context) {

    @Volatile
    private var pdfBoxInitialized = false

    private fun ensurePdfBox() {
        if (!pdfBoxInitialized) {
            synchronized(this) {
                if (!pdfBoxInitialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxInitialized = true
                }
            }
        }
    }

    suspend fun extractFromUri(uri: Uri): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryFileName(uri)
            val lower = fileName.lowercase()
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                when {
                    lower.endsWith(".pdf") -> extractPdf(stream)
                    lower.endsWith(".docx") -> extractDocx(stream)
                    lower.endsWith(".xlsx") -> extractXlsx(stream)
                    lower.endsWith(".xls") -> error("Eski .xls formati qo’llab-quvvatlanmaydi, iltimos .xlsx formatiga o’tkazing")
                    lower.endsWith(".pptx") -> extractPptx(stream)
                    else -> stream.bufferedReader(StandardCharsets.UTF_8).readText()
                }
            } ?: error("Faylni ochib bo’lmadi")

            if (text.isBlank()) {
                error("Fayl ichidan o’qiladigan matn topilmadi")
            }
            fileName to text
        }
    }

    private fun queryFileName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Hujjat"
    }

    private fun extractPdf(stream: InputStream): String {
        ensurePdfBox()
        val text = PDDocument.load(stream).use { doc ->
            PDFTextStripper().getText(doc)
        }
        if (text.trim().length < 20) {
            error("Bu PDF rasm ko’rinishida (OCR keyingi versiyada)")
        }
        return text
    }

    private fun extractDocx(stream: InputStream): String {
        val entries = readZipEntries(stream, filter = { it == "word/document.xml" })
        val docBytes = entries["word/document.xml"] ?: error("Word hujjati matni topilmadi")
        val sb = StringBuilder()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(ByteArrayInputStream(docBytes), "UTF-8")
        }
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name
                    if (name == "w:t" || name == "t") {
                        sb.append(parser.nextText())
                    } else if (name == "w:tab" || name == "tab") {
                        sb.append(' ')
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name
                    if (name == "w:p" || name == "p") {
                        if (sb.isNotEmpty() && !sb.last().isWhitespace()) {
                            sb.append(' ')
                        }
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun extractPptx(stream: InputStream): String {
        val slideRegex = Regex("""^ppt/slides/slide(\d+)\.xml$""")
        val entries = readZipEntries(stream, filter = { slideRegex.matches(it) })
        val sortedSlides = entries.keys.sortedBy { path ->
            slideRegex.find(path)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE
        }
        if (sortedSlides.isEmpty()) error("PowerPoint slaydlari topilmadi")

        val out = StringBuilder()
        sortedSlides.forEachIndexed { idx, path ->
            val bytes = entries[path] ?: return@forEachIndexed
            val parser = Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(ByteArrayInputStream(bytes), "UTF-8")
            }
            val slideParts = mutableListOf<String>()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && (parser.name == "a:t" || parser.name == "t")) {
                    val txt = parser.nextText().trim()
                    if (txt.isNotEmpty()) slideParts.add(txt)
                }
                event = parser.next()
            }
            out.append("Slayd ").append(idx + 1).append(". ")
            if (slideParts.isNotEmpty()) {
                out.append(slideParts.joinToString(". ")).append(". ")
            }
        }
        return out.toString()
    }

    private fun extractXlsx(stream: InputStream): String {
        val entries = readZipEntries(stream) { name ->
            name == "xl/sharedStrings.xml" ||
                name == "xl/workbook.xml" ||
                name == "xl/_rels/workbook.xml.rels" ||
                (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml"))
        }
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        val sheetNames = entries["xl/workbook.xml"]?.let(::parseWorkbookSheetNames).orEmpty()
        val sheetFiles = entries.keys
            .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
            .sortedBy { path ->
                Regex("""sheet(\d+)\.xml$""").find(path)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE
            }
        if (sheetFiles.isEmpty()) error("Excel varaqlari topilmadi")

        val out = StringBuilder()
        sheetFiles.forEachIndexed { index, path ->
            val name = sheetNames.getOrNull(index) ?: "${index + 1}"
            out.append("Varaq ").append(name).append(". ")
            val bytes = entries[path] ?: return@forEachIndexed
            val rows = parseWorksheetRows(bytes, sharedStrings)
            rows.forEach { cells ->
                val line = cells.filter { it.isNotBlank() }.joinToString(", ")
                if (line.isNotBlank()) {
                    out.append(line).append(". ")
                }
            }
        }
        return out.toString()
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(ByteArrayInputStream(bytes), "UTF-8")
        }
        var inSi = false
        val current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            current.clear()
                        }
                        "t" -> if (inSi) current.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        list.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorkbookSheetNames(bytes: ByteArray): List<String> {
        val names = mutableListOf<String>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(ByteArrayInputStream(bytes), "UTF-8")
        }
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                val sheetName = parser.getAttributeValue(null, "name")
                if (!sheetName.isNullOrBlank()) names.add(sheetName)
            }
            event = parser.next()
        }
        return names
    }

    private fun parseWorksheetRows(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(ByteArrayInputStream(bytes), "UTF-8")
        }
        var currentRow = mutableListOf<String>()
        var currentCellType: String? = null
        var inInlineStr = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableListOf()
                        "c" -> currentCellType = parser.getAttributeValue(null, "t")
                        "is" -> inInlineStr = true
                        "v" -> {
                            val raw = parser.nextText()
                            val resolved = if (currentCellType == "s") {
                                raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                            } else {
                                raw
                            }
                            if (resolved.isNotBlank()) currentRow.add(resolved.trim())
                        }
                        "t" -> if (inInlineStr || currentCellType == "inlineStr") {
                            val txt = parser.nextText().trim()
                            if (txt.isNotBlank()) currentRow.add(txt)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "is" -> inInlineStr = false
                        "c" -> currentCellType = null
                        "row" -> if (currentRow.isNotEmpty()) rows.add(currentRow)
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun readZipEntries(
        stream: InputStream,
        filter: (String) -> Boolean,
    ): Map<String, ByteArray> {
        val result = mutableMapOf<String, ByteArray>()
        ZipInputStream(stream).use { zis ->
            val buffer = ByteArray(8192)
            while (true) {
                val entry = zis.nextEntry ?: break
                val name = entry.name
                if (!entry.isDirectory && filter(name)) {
                    val out = ByteArrayOutputStream()
                    var read: Int
                    while (zis.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                    }
                    result[name] = out.toByteArray()
                }
                zis.closeEntry()
            }
        }
        return result
    }

    companion object {
        private val sentenceRegex = Regex("""[^.!?…]+[.!?…]*\s*""")

        fun splitSentences(text: String): List<String> {
            val normalized = text.replace(Regex("""\s+"""), " ").trim()
            if (normalized.isEmpty()) return emptyList()

            val out = mutableListOf<String>()
            for (match in sentenceRegex.findAll(normalized)) {
                var s = match.value.trim()
                while (s.length > 220) {
                    var k = s.lastIndexOf(' ', startIndex = 200)
                    if (k < 50) k = 200
                    out.add(s.substring(0, k).trim())
                    s = s.substring(k).trim()
                }
                if (s.isNotEmpty()) out.add(s)
            }
            return out
        }
    }
}
