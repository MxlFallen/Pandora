package com.pandora.app.engine

import java.io.File
import java.util.zip.ZipFile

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
    private val zipContainerExtensions = setOf("apk", "xapk", "aps", "epub", "cbz", "odt", "docx")

    private val magicSignatures: Map<String, ByteArray> = mapOf(
        "jpg" to byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()),
        "png" to byteArrayOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte()),
        "gif" to byteArrayOf(0x47.toByte(), 0x49.toByte(), 0x46.toByte()),
        "pdf" to byteArrayOf(0x25.toByte(), 0x50.toByte(), 0x44.toByte(), 0x46.toByte()),
        "zip" to byteArrayOf(0x50.toByte(), 0x4B.toByte(), 0x03.toByte(), 0x04.toByte()),
        "rar" to byteArrayOf(0x52.toByte(), 0x61.toByte(), 0x72.toByte(), 0x21.toByte()),
        "7z" to byteArrayOf(0x37.toByte(), 0x7A.toByte(), 0xBC.toByte(), 0xAF.toByte(), 0x27.toByte(), 0x1C.toByte()),
        "mp4" to byteArrayOf(0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x18.toByte(), 0x66.toByte(), 0x74.toByte(), 0x79.toByte(), 0x70.toByte()),
        "mp3" to byteArrayOf(0x49.toByte(), 0x44.toByte(), 0x33.toByte()),
        "flac" to byteArrayOf(0x66.toByte(), 0x4C.toByte(), 0x61.toByte(), 0x43.toByte())
    )

    private data class ZipStructure(
        val androidManifest: Boolean,
        val classesDex: Boolean,
        val resourcesArsc: Boolean,
        val metaInf: Boolean,
        val epubMimetype: Boolean,
        val containerXml: Boolean,
        val opf: Boolean,
        val odtMimetype: Boolean,
        val docxContentTypes: Boolean,
        val wordEntries: Boolean,
        val apkEntries: Int,
        val manifestJson: Boolean,
        val imageEntries: Int,
        val otherEntries: List<String>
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
        val shouldInspectZip = signatureExtension == "zip" || ext in zipContainerExtensions
        val structure = if (shouldInspectZip) inspectZip(file) else null
        val detectedExt = when {
            structure != null -> detectZipExtension(structure)
            signatureExtension == "zip" -> "zip"
            signatureExtension != null -> signatureExtension
            else -> ext
        }
        val category = categoryFromExtension(detectedExt)
        val module = moduleFromCategory(category)
        val mime = mimeFromExtension(detectedExt)
        return FileInfo(file, category, module, mime)
    }

    private fun detectZipExtension(structure: ZipStructure): String = when {
        structure.epubMimetype || (structure.containerXml && structure.opf) -> "epub"
        structure.odtMimetype -> "odt"
        structure.docxContentTypes && structure.wordEntries -> "docx"
        structure.apkEntries > 0 && structure.manifestJson -> "xapk"
        structure.androidManifest && (structure.classesDex || structure.resourcesArsc || structure.metaInf) -> "apk"
        structure.imageEntries > 0 && structure.otherEntries.all { it.equals("ComicInfo.xml", ignoreCase = true) } -> "cbz"
        else -> "zip"
    }

    private fun inspectZip(file: File): ZipStructure? {
        return try {
            ZipFile(file).use { zip ->
                val entries = zip.entries().toList()
                var androidManifest = false
                var classesDex = false
                var resourcesArsc = false
                var metaInf = false
                var containerXml = false
                var opf = false
                var docxContentTypes = false
                var wordEntries = false
                var apkEntries = 0
                var manifestJson = false
                var imageEntries = 0
                val otherEntries = mutableListOf<String>()
                entries.forEach { entry ->
                    val name = entry.name
                    if (entry.isDirectory) return@forEach
                    when {
                        name == "AndroidManifest.xml" -> androidManifest = true
                        name == "classes.dex" || (name.startsWith("classes") && name.endsWith(".dex")) -> classesDex = true
                        name == "resources.arsc" -> resourcesArsc = true
                        name.startsWith("META-INF/") -> metaInf = true
                        name == "META-INF/container.xml" -> containerXml = true
                        name.endsWith(".opf") -> opf = true
                        name == "[Content_Types].xml" -> docxContentTypes = true
                        name.startsWith("word/") -> wordEntries = true
                        name.equals("manifest.json", ignoreCase = true) || name.endsWith("/manifest.json") -> manifestJson = true
                    }
                    if (name.endsWith(".apk", ignoreCase = true)) apkEntries++
                    if (isImageName(name)) {
                        imageEntries++
                    } else if (!name.equals("ComicInfo.xml", ignoreCase = true) &&
                        !name.equals(".DS_Store", ignoreCase = true) &&
                        !name.startsWith("__MACOSX/")
                    ) {
                        otherEntries.add(name)
                    }
                }
                ZipStructure(
                    androidManifest = androidManifest,
                    classesDex = classesDex,
                    resourcesArsc = resourcesArsc,
                    metaInf = metaInf,
                    epubMimetype = readZipEntry(zip, "META-INF/mimetype") == "application/epub+zip",
                    containerXml = containerXml,
                    opf = opf,
                    odtMimetype = readZipEntry(zip, "mimetype") == "application/vnd.oasis.opendocument.text",
                    docxContentTypes = docxContentTypes,
                    wordEntries = wordEntries,
                    apkEntries = apkEntries,
                    manifestJson = manifestJson,
                    imageEntries = imageEntries,
                    otherEntries = otherEntries
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun readZipEntry(zip: ZipFile, name: String, maxBytes: Int = 128): String? {
        val entry = zip.getEntry(name) ?: return null
        return try {
            zip.getInputStream(entry).use { input ->
                val buffer = ByteArray(maxBytes)
                var total = 0
                while (total < maxBytes) {
                    val read = input.read(buffer, total, maxBytes - total)
                    if (read < 0) break
                    total += read
                }
                String(buffer, 0, total, Charsets.UTF_8).trim()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun isImageName(name: String): Boolean {
        return name.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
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
        "cbz" -> "application/vnd.comicbook+zip"
        "zip" -> "application/zip"
        "cbr", "rar" -> "application/vnd.rar"
        "7z" -> "application/x-7z-compressed"
        "apk", "xapk", "aps" -> "application/vnd.android.package-archive"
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
