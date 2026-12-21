package com.pandora.app.services

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveServiceTest {
    private lateinit var root: File

    @Before
    fun setUp() {
        root = Files.createTempDirectory("pandora-zip").toFile()
    }

    @After
    fun tearDown() {
        FileOperations.deleteRecursively(root)
    }

    @Test
    fun extractsAndCreatesZip() {
        val archive = File(root, "pages.cbz")
        ZipOutputStream(archive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("folder/page.txt"))
            zip.write("conteúdo".toByteArray())
            zip.closeEntry()
        }
        val destination = File(root, "output")
        destination.mkdirs()
        assertEquals(1, ArchiveService.extractAll(archive, destination))
        assertEquals("conteúdo", File(destination, "folder/page.txt").readText())

        val created = File(root, "created.zip")
        ArchiveService.createZip(listOf(File(destination, "folder")), created)
        assertTrue(ArchiveService.entries(created).any { it.name.contains("page.txt") })
    }

    @Test
    fun rejectsDestinationInsideSource() {
        val source = File(root, "source").apply { mkdirs() }
        File(source, "page.txt").writeText("page")
        assertThrows(IOException::class.java) {
            ArchiveService.createZip(listOf(source), File(source, "archive.zip"))
        }
    }

    @Test
    fun rejectsZipSlip() {
        val archive = File(root, "unsafe.zip")
        ZipOutputStream(archive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("../outside.txt"))
            zip.write("bad".toByteArray())
            zip.closeEntry()
        }
        val destination = File(root, "safe")
        destination.mkdirs()
        assertThrows(IOException::class.java) {
            ArchiveService.extractAll(archive, destination)
        }
    }
}
