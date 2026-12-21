package com.pandora.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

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
    fun preservesSpecificZipBasedExtension() {
        val file = File.createTempFile("pandora-apk", ".apk")
        try {
            file.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0, 0))
            assertEquals(FileCategory.APK, PandoraEngine.identifyWithSignature(file).category)
        } finally {
            file.delete()
        }
    }

    @Test
    fun routesBookAndComicToLibrary() {
        assertEquals(PandoraModule.LIBRARY, PandoraEngine.identify(File("book.epub")).suggestedModule)
        assertEquals(PandoraModule.LIBRARY, PandoraEngine.identify(File("comic.cbr")).suggestedModule)
    }
}
