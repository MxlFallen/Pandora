package com.pandora.app.services

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class FileOperationsTest {
    private lateinit var root: File

    @Before
    fun setUp() {
        root = Files.createTempDirectory("pandora-files").toFile()
    }

    @After
    fun tearDown() {
        FileOperations.deleteRecursively(root)
    }

    @Test
    fun copiesAndMovesDirectories() {
        val source = File(root, "source").apply { mkdirs() }
        File(source, "note.txt").writeText("pandora")
        val copied = File(root, "copied")
        FileOperations.copyRecursively(source, copied)
        assertEquals("pandora", File(copied, "note.txt").readText())

        val moved = File(root, "moved")
        FileOperations.moveRecursively(copied, moved)
        assertFalse(copied.exists())
        assertEquals("pandora", File(moved, "note.txt").readText())
    }

    @Test
    fun renamesWithoutOverwriting() {
        val first = File(root, "same.txt").apply { writeText("first") }
        val second = File(root, "other.txt").apply { writeText("second") }
        val renamed = FileOperations.rename(second, "same.txt")
        assertTrue(renamed.exists())
        assertTrue(first.exists())
        assertEquals("second", renamed.readText())
        assertEquals(first, FileOperations.rename(first, "same.txt"))
    }

    @Test
    fun createsUniqueFolderNames() {
        File(root, "folder").mkdirs()
        val created = FileOperations.createFolder(root, "folder")
        assertTrue(created.isDirectory)
        assertEquals("folder (1)", created.name)
    }
}
