package com.pandora.app.services

import com.pandora.app.engine.FileCategory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MediaLibraryTest {
    private lateinit var root: File

    @Before
    fun setUp() {
        root = Files.createTempDirectory("pandora-media").toFile()
    }

    @After
    fun tearDown() {
        FileOperations.deleteRecursively(root)
    }

    @Test
    fun scansAllItemsAndDepthWithoutArtificialLimit() {
        val deepDirectory = generateSequence(root) { current ->
            File(current, "nested").apply { mkdirs() }
        }.take(12).last()
        repeat(405) { index ->
            File(deepDirectory, "image_$index.png").writeBytes(byteArrayOf(1))
        }
        val result = MediaLibrary.scan(root, setOf(FileCategory.IMAGE), setOf("png"))
        assertEquals(405, result.size)
    }

    @Test
    fun scansMultipleRootsAndRemovesDuplicates() {
        val secondRoot = File(root, "second").apply { mkdirs() }
        File(root, "one.png").writeBytes(byteArrayOf(1))
        File(secondRoot, "two.png").writeBytes(byteArrayOf(2))
        val result = MediaLibrary.scan(
            listOf(root, secondRoot, root),
            setOf(FileCategory.IMAGE),
            setOf("png")
        )
        assertEquals(2, result.size)
    }
}
