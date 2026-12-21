package com.example.data.pdf

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.util.NaturalNameComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

data class ImportedChapterFile(
    val title: String,
    val originalFileName: String,
    val localFile: File,
    val pageCount: Int,
)

data class ImportProgress(
    val processedCount: Int,
    val totalCount: Int?,
    val currentName: String,
)

sealed class ImportResult {
    data class Success(
        val bookTitle: String,
        val sourceFileName: String,
        val bookDir: File,
        val chapters: List<ImportedChapterFile>,
    ) : ImportResult()

    data class NoPdfsFound(val sourceFileName: String) : ImportResult()
    data class Error(val message: String) : ImportResult()
}

class PdfImportEngine(private val context: Context) {

    private companion object {
        const val MAX_PDF_ENTRIES = 250
        const val MAX_TOTAL_BYTES = 512L * 1024L * 1024L // 512 MB cap against zip bombs
        const val MAX_SINGLE_PDF_BYTES = 128L * 1024L * 1024L // 128 MB per PDF
        val PDF_MAGIC = byteArrayOf('%'.code.toByte(), 'P'.code.toByte(), 'D'.code.toByte(), 'F'.code.toByte(), '-'.code.toByte())
    }

    private val booksRootDir: File
        get() = File(context.filesDir, "books").apply { mkdirs() }

    suspend fun importFromZipUri(
        uri: Uri,
        customTitle: String? = null,
        onProgress: (ImportProgress) -> Unit = {},
    ): ImportResult = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri) ?: "archive.zip"
        val bookFolder = File(booksRootDir, "book_${UUID.randomUUID()}").apply { mkdirs() }
        val extracted = mutableListOf<Triple<String, String, File>>() // (sortKey, rawDisplayName, localFile)

        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext ImportResult.Error("Cannot open selected file")

            var totalBytesRead = 0L
            var counter = 0

            inputStream.use { raw ->
                ZipInputStream(raw.buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && isCandidatePdfEntry(entry.name)) {
                            if (counter >= MAX_PDF_ENTRIES) break
                            val baseName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                            val safeLocalFile = File(bookFolder, "ch_${UUID.randomUUID()}.pdf")
                            onProgress(ImportProgress(counter, null, cleanChapterTitle(baseName)))

                            val bytesWritten = copyStreamLimited(
                                input = zis,
                                dest = safeLocalFile,
                                maxBytes = minOf(MAX_SINGLE_PDF_BYTES, MAX_TOTAL_BYTES - totalBytesRead),
                            )
                            if (bytesWritten > 0 && hasPdfHeader(safeLocalFile)) {
                                totalBytesRead += bytesWritten
                                extracted.add(Triple(entry.name, baseName, safeLocalFile))
                                counter++
                            } else {
                                safeLocalFile.delete()
                            }
                            if (totalBytesRead >= MAX_TOTAL_BYTES) {
                                zis.closeEntry()
                                break
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            if (extracted.isEmpty()) {
                bookFolder.deleteRecursively()
                return@withContext ImportResult.NoPdfsFound(displayName)
            }

            // Sort naturally using the full relative entry path (preserves folder/chapter order)
            extracted.sortWith { a, b -> NaturalNameComparator.compare(a.first, b.first) }

            val chapterFiles = mutableListOf<ImportedChapterFile>()
            extracted.forEachIndexed { index, (_, rawName, file) ->
                val title = cleanChapterTitle(rawName)
                onProgress(ImportProgress(index + 1, extracted.size, title))
                val pageCount = countPdfPages(file)
                if (pageCount > 0) {
                    chapterFiles.add(
                        ImportedChapterFile(
                            title = title,
                            originalFileName = rawName,
                            localFile = file,
                            pageCount = pageCount,
                        )
                    )
                } else {
                    file.delete()
                }
            }

            if (chapterFiles.isEmpty()) {
                bookFolder.deleteRecursively()
                return@withContext ImportResult.NoPdfsFound(displayName)
            }

            val resolvedTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() }
                ?: cleanBookTitle(displayName)

            ImportResult.Success(
                bookTitle = resolvedTitle,
                sourceFileName = displayName,
                bookDir = bookFolder,
                chapters = chapterFiles,
            )
        } catch (e: Exception) {
            bookFolder.deleteRecursively()
            ImportResult.Error(e.localizedMessage ?: "Failed to read ZIP archive")
        }
    }

    suspend fun importFromPdfUris(
        uris: List<Uri>,
        targetDir: File? = null,
        customTitle: String? = null,
        onProgress: (ImportProgress) -> Unit = {},
    ): ImportResult = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext ImportResult.NoPdfsFound("PDF")
        val isNewBook = targetDir == null
        val bookFolder = targetDir ?: File(booksRootDir, "book_${UUID.randomUUID()}").apply { mkdirs() }
        val copied = mutableListOf<Pair<String, File>>()

        try {
            uris.take(MAX_PDF_ENTRIES).forEachIndexed { index, uri ->
                val name = resolveDisplayName(uri) ?: "Chapter_${index + 1}.pdf"
                onProgress(ImportProgress(index, uris.size, cleanChapterTitle(name)))
                val localFile = File(bookFolder, "ch_${UUID.randomUUID()}.pdf")
                val ok = context.contentResolver.openInputStream(uri)?.use { input ->
                    copyStreamLimited(input, localFile, MAX_SINGLE_PDF_BYTES) > 0 && hasPdfHeader(localFile)
                } ?: false
                if (ok) {
                    copied.add(name to localFile)
                } else {
                    localFile.delete()
                }
            }

            if (copied.isEmpty()) {
                if (isNewBook) bookFolder.deleteRecursively()
                return@withContext ImportResult.NoPdfsFound("PDF")
            }

            copied.sortWith { a, b -> NaturalNameComparator.compare(a.first, b.first) }

            val chapters = mutableListOf<ImportedChapterFile>()
            copied.forEachIndexed { index, (rawName, file) ->
                val title = cleanChapterTitle(rawName)
                onProgress(ImportProgress(index + 1, copied.size, title))
                val pageCount = countPdfPages(file)
                if (pageCount > 0) {
                    chapters.add(
                        ImportedChapterFile(
                            title = title,
                            originalFileName = rawName,
                            localFile = file,
                            pageCount = pageCount,
                        )
                    )
                } else {
                    file.delete()
                }
            }

            if (chapters.isEmpty()) {
                if (isNewBook) bookFolder.deleteRecursively()
                return@withContext ImportResult.NoPdfsFound("PDF")
            }

            val firstBase = cleanBookTitle(copied.first().first)
            val resolvedTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (chapters.size == 1) firstBase else "$firstBase ও অন্যান্য"

            ImportResult.Success(
                bookTitle = resolvedTitle,
                sourceFileName = if (chapters.size == 1) chapters.first().originalFileName else "${chapters.size} PDFs",
                bookDir = bookFolder,
                chapters = chapters,
            )
        } catch (e: Exception) {
            if (isNewBook) bookFolder.deleteRecursively()
            ImportResult.Error(e.localizedMessage ?: "Failed to import PDF files")
        }
    }

    /**
     * Checks app/src/main/assets/chapters for pre-bundled PDFs (so when a user uploads a ZIP
     * to be built directly into the APK, dropping them into assets/chapters auto-populates a book).
     */
    suspend fun loadBundledChaptersIfPresent(
        assetDir: String = "chapters",
        defaultBookTitle: String = "সংকলিত অধ্যায়সমূহ",
        onProgress: (ImportProgress) -> Unit = {},
    ): ImportResult? = withContext(Dispatchers.IO) {
        val entries = try {
            context.assets.list(assetDir)?.filter {
                it.lowercase(Locale.ROOT).endsWith(".pdf")
            }?.sortedWith(NaturalNameComparator).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        if (entries.isEmpty()) return@withContext null

        val resolvedBookTitle = try {
            context.assets.open("$assetDir/title.txt").bufferedReader().use { it.readText().trim() }
                .takeIf { it.isNotEmpty() } ?: defaultBookTitle
        } catch (_: Exception) {
            defaultBookTitle
        }

        val bookFolder = File(booksRootDir, "bundled_${assetDir}").apply { mkdirs() }
        val chapters = mutableListOf<ImportedChapterFile>()
        try {
            entries.forEachIndexed { index, entryName ->
                val title = cleanChapterTitle(entryName)
                onProgress(ImportProgress(index + 1, entries.size, title))
                val dest = File(bookFolder, "ch_${entryName.hashCode().toUInt()}.pdf")
                if (!dest.exists() || dest.length() == 0L) {
                    context.assets.open("$assetDir/$entryName").use { input ->
                        copyStreamLimited(input, dest, MAX_SINGLE_PDF_BYTES)
                    }
                }
                if (hasPdfHeader(dest)) {
                    val pageCount = countPdfPages(dest)
                    if (pageCount > 0) {
                        chapters.add(
                            ImportedChapterFile(
                                title = title,
                                originalFileName = entryName,
                                localFile = dest,
                                pageCount = pageCount,
                            )
                        )
                    }
                }
            }
            if (chapters.isEmpty()) return@withContext null
            ImportResult.Success(
                bookTitle = resolvedBookTitle,
                sourceFileName = "bundled:$assetDir",
                bookDir = bookFolder,
                chapters = chapters,
            )
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFileQuietly(path: String) {
        try {
            val file = File(path)
            if (file.exists()) {
                val parent = file.parentFile
                file.delete()
                if (parent != null && parent != booksRootDir && parent.listFiles().isNullOrEmpty()) {
                    parent.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    fun resolveBookDirFromChapterPath(chapterFilePath: String): File? {
        val parent = File(chapterFilePath).parentFile ?: return null
        return if (parent != booksRootDir) parent else null
    }

    private fun isCandidatePdfEntry(rawEntryName: String): Boolean {
        val normalized = rawEntryName.replace('\\', '/')
        if (normalized.contains("__MACOSX/")) return false
        val base = normalized.substringAfterLast('/')
        if (base.isEmpty() || base.startsWith("._") || base.startsWith(".")) return false
        return base.lowercase(Locale.ROOT).endsWith(".pdf")
    }

    private fun copyStreamLimited(input: InputStream, dest: File, maxBytes: Long): Long {
        if (maxBytes <= 0) return -1L
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        FileOutputStream(dest).use { out ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    return -1L
                }
                out.write(buffer, 0, read)
            }
            out.flush()
        }
        return total
    }

    private fun hasPdfHeader(file: File): Boolean {
        if (!file.exists() || file.length() < PDF_MAGIC.size) return false
        return try {
            val header = ByteArray(1024)
            val bytesRead = FileInputStream(file).use { it.read(header) }
            if (bytesRead < PDF_MAGIC.size) return false
            // Search first 1024 bytes per PDF spec tolerance
            for (i in 0..(bytesRead - PDF_MAGIC.size)) {
                var matched = true
                for (j in PDF_MAGIC.indices) {
                    if (header[i + j] != PDF_MAGIC[j]) {
                        matched = false
                        break
                    }
                }
                if (matched) return true
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun countPdfPages(file: File): Int {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    fun cleanChapterTitle(fileName: String): String {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\')
        val withoutExt = base.replace(Regex("\\.[pP][dD][fF]$"), "").trim()
        val withoutPrefix = withoutExt
            .replace(Regex("^[0-9০-৯]+\\s*[-_.]\\s*"), "")
            .trim()
            .ifEmpty { withoutExt }
        return withoutPrefix
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { "অধ্যায়" }
    }

    fun cleanBookTitle(fileName: String): String {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\')
        val withoutExt = base
            .replace(Regex("\\.[zZ][iI][pP]$"), "")
            .replace(Regex("\\.[pP][dD][fF]$"), "")
        return withoutExt
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { "নতুন বই" }
    }
}
