package com.pandora.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PandoraEngineTest {
    @Test
    fun identifiesCategoryFromExtension() {
        assertEquals(FileCategory.IMAGE, PandoraEngine.identify(File("photo.JPG")).category)
        assertEquals(FileCategory.AUDIO, PandoraEngine.identify(File("song.flac")).category)
        assertEquals(FileCategory.COMIC, PandoraEngine.identify(File("pages.cbz")).category)
        assertEquals(FileCategory.ARCHIVE, PandoraEngine.identify(File("pages.zip")).category)
        assertEquals(FileCategory.APK, PandoraEngine.identify(File("app.apk")).category)
    }

    @Test
    fun detectsContentSignature() {
        val file = File.createTempFile("pandora-engine", ".bin")
        try {
            file.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0, 0, 0, 0))
            assertEquals(FileCategory.IMAGE, PandoraEngine.identifyWithSignature(file).category)
        } finally {
            file.delete()
        }
    }

    @Test
    fun detectsApkFromInternalStructure() {
        val file = File.createTempFile("pandora-apk", ".apk")
        try {
            writeZip(file, "AndroidManifest.xml" to "manifest", "classes.dex" to "dex")
            assertEquals(FileCategory.APK, PandoraEngine.identifyWithSignature(file).category)
        } finally {
            file.delete()
        }
    }

    @Test
    fun detectsEpubFromInternalStructure() {
        val file = File.createTempFile("pandora-epub", ".bin")
        try {
            writeZip(
                file,
                "META-INF/mimetype" to "application/epub+zip",
                "META-INF/container.xml" to "container",
                "OEBPS/content.opf" to "opf"
            )
            assertEquals(FileCategory.BOOK, PandoraEngine.identifyWithSignature(file).category)
        } finally {
            file.delete()
        }
    }

    @Test
    fun detectsComicFromImageEntries() {
        val file = File.createTempFile("pandora-comic", ".zip")
        try {
            writeZip(file, "page1.png" to "image", "ComicInfo.xml" to "comic")
            assertEquals(FileCategory.COMIC, PandoraEngine.identifyWithSignature(file).category)
        } finally {
            file.delete()
        }
    }

    @Test
    fun doesNotTrustMisleadingExtension() {
        val file = File.createTempFile("pandora-misleading", ".apk")
        try {
            writeZip(file, "readme.txt" to "not an apk")
            assertEquals(FileCategory.ARCHIVE, PandoraEngine.identifyWithSignature(file).category)
        } finally {
            file.delete()
        }
    }

    @Test
    fun routesBookAndComicToLibrary() {
        assertEquals(PandoraModule.LIBRARY, PandoraEngine.identify(File("book.epub")).suggestedModule)
        assertEquals(PandoraModule.LIBRARY, PandoraEngine.identify(File("comic.cbr")).suggestedModule)
    }

    private fun writeZip(file: File, vararg entries: Pair<String, String>) {
        ZipOutputStream(file.outputStream()).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
    }
}
