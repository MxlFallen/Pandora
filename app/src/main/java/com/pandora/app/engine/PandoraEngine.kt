package com.pandora.app.engine

import java.io.File

enum class FileCategory {
    IMAGE, VIDEO, AUDIO, DOCUMENT, BOOK, COMIC, ARCHIVE, APK, CODE, TEXT, UNKNOWN
}

enum class PandoraModule {
    GALLERY, IMAGES, VIDEO, MUSIC, LIBRARY, ARCHIVES, APPS, EXPLORER, NONE
}

data class FileInfo(
    val file: File,
    val category: FileCategory,
    val suggestedModule: PandoraModule,
    val mimeType: String? = null
)

object PandoraEngine {

    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "svg", "psd", "ipv")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "wmv")
    private val audioExtensions = setOf("mp3", "flac", "wav", "ogg", "m4a", "aac", "wma")
    private val documentExtensions = setOf("pdf", "doc", "docx", "odt", "rtf")
    private val bookExtensions = setOf("epub", "mobi", "azw", "azw3")
    private val comicExtensions = setOf("cbz", "cbr")
    private val archiveExtensions = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")
    private val apkExtensions = setOf("apk", "xapk", "aps")
    private val codeExtensions = setOf("json", "xml", "html", "css", "js", "kt", "java", "py", "cpp", "c")
    private val textExtensions = setOf("txt", "md", "log", "csv")

    private val magicSignatures: Map<String, ByteArray> = mapOf(
        "jpg" to byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()),
        "png" to byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte()),
        "gif" to byteArrayOf(0x47.toByte(), 0x49.toByte(), 0x46.toByte()),
        "pdf" to byteArrayOf(0x25.toByte(), 0x50.toByte(), 0x44.toByte(), 0x46.toByte()),
        "zip" to byteArrayOf(0x50.toByte(), 0x4B.toByte(), 0x03.toByte(), 0x04.toByte()),
        "apk" to byteArrayOf(0x50.toByte(), 0x4B.toByte(), 0x03.toByte(), 0x04.toByte()),
        "rar" to byteArrayOf(0x52.toByte(), 0x61.toByte(), 0x72.toByte(), 0x21.toByte()),
        "7z" to byteArrayOf(0x37.toByte(), 0x7A.toByte(), 0xBC.toByte(), 0xAF.toByte(), 0x27.toByte(), 0x1C.toByte()),
        "mp4" to byteArrayOf(0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x18.toByte(), 0x66.toByte(), 0x74.toByte(), 0x79.toByte(), 0x70.toByte()),
        "mp3" to byteArrayOf(0x49.toByte(), 0x44.toByte(), 0x33.toByte()),
        "flac" to byteArrayOf(0x66.toByte(), 0x4C.toByte(), 0x61.toByte(), 0x43.toByte()),
        "epub" to byteArrayOf(0x50.toByte(), 0x4B.toByte(), 0x03.toByte(), 0x04.toByte())
    )

    fun identify(file: File): FileInfo {
        val ext = file.extension.lowercase()
        val category = categoryFromExtension(ext)
        val module = moduleFromCategory(category)
        val mime = mimeFromExtension(ext)
        return FileInfo(file, category, module, mime)
    }

    fun identifyWithSignature(file: File): FileInfo {
        val ext = file.extension.lowercase()
        val signature = readSignature(file)
        val signatureExtension = detectFromSignature(signature)
        val zipBasedExtensions = apkExtensions + bookExtensions + comicExtensions + setOf("odt", "docx")
        val detectedExt = if (signatureExtension == "zip" && ext in zipBasedExtensions) {
            ext
        } else {
            signatureExtension ?: ext
        }
        val category = categoryFromExtension(detectedExt)
        val module = moduleFromCategory(category)
        val mime = mimeFromExtension(detectedExt)
        return FileInfo(file, category, module, mime)
    }

    private fun categoryFromExtension(ext: String): FileCategory = when (ext) {
        in imageExtensions -> FileCategory.IMAGE
        in videoExtensions -> FileCategory.VIDEO
        in audioExtensions -> FileCategory.AUDIO
        in documentExtensions -> FileCategory.DOCUMENT
        in bookExtensions -> FileCategory.BOOK
        in comicExtensions -> FileCategory.COMIC
        in archiveExtensions -> FileCategory.ARCHIVE
        in apkExtensions -> FileCategory.APK
        in codeExtensions -> FileCategory.CODE
        in textExtensions -> FileCategory.TEXT
        else -> FileCategory.UNKNOWN
    }

    private fun moduleFromCategory(category: FileCategory): PandoraModule = when (category) {
        FileCategory.IMAGE -> PandoraModule.IMAGES
        FileCategory.VIDEO -> PandoraModule.VIDEO
        FileCategory.AUDIO -> PandoraModule.MUSIC
        FileCategory.BOOK, FileCategory.COMIC, FileCategory.DOCUMENT -> PandoraModule.LIBRARY
        FileCategory.ARCHIVE -> PandoraModule.ARCHIVES
        FileCategory.APK -> PandoraModule.APPS
        else -> PandoraModule.EXPLORER
    }

    private fun mimeFromExtension(ext: String): String? = when (ext) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "svg" -> "image/svg+xml"
        "pdf" -> "application/pdf"
        "mp4" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "mp3" -> "audio/mpeg"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "epub" -> "application/epub+zip"
        "cbz", "zip" -> "application/zip"
        "cbr", "rar" -> "application/vnd.rar"
        "7z" -> "application/x-7z-compressed"
        "apk" -> "application/vnd.android.package-archive"
        "json" -> "application/json"
        "xml" -> "application/xml"
        "html" -> "text/html"
        "txt" -> "text/plain"
        else -> null
    }

    private fun readSignature(file: File, maxBytes: Int = 16): ByteArray {
        return try {
            file.inputStream().use { input ->
                val buffer = ByteArray(maxBytes)
                var total = 0
                while (total < maxBytes) {
                    val read = input.read(buffer, total, maxBytes - total)
                    if (read < 0) break
                    total += read
                }
                buffer.copyOf(total)
            }
        } catch (e: Exception) {
            ByteArray(0)
        }
    }

    private fun detectFromSignature(signature: ByteArray): String? {
        if (signature.size < 3) return null
        for ((ext, magic) in magicSignatures) {
            if (signature.size >= magic.size && magic.indices.all { signature[it] == magic[it] }) {
                return ext
            }
        }
        return null
    }
}
