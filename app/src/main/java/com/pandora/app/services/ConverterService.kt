package com.pandora.app.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import com.pandora.app.engine.FileCategory
import com.pandora.app.engine.PandoraEngine
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object ConverterService {

    fun imagesToPdf(context: Context, uris: List<Uri>, output: OutputStream) {
        val document = PdfDocument()
        try {
            uris.forEachIndexed { index, uri ->
                val bitmap = decodeUri(context, uri) ?: throw IllegalArgumentException("Imagem inválida: ${displayName(context, uri)}")
                try {
                    addPage(document, bitmap, index + 1)
                } finally {
                    bitmap.recycle()
                }
            }
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    fun imagesToCbz(context: Context, uris: List<Uri>, output: OutputStream) {
        ZipOutputStream(output.buffered()).use { zip ->
            uris.forEachIndexed { index, uri ->
                val originalName = displayName(context, uri) ?: "page_${index + 1}.img"
                val safeName = originalName.replace('/', '_').replace('\\', '_')
                val entry = ZipEntry("page_%04d_%s".format(index + 1, safeName))
                zip.putNextEntry(entry)
                context.contentResolver.openInputStream(uri)?.use { input -> input.copyTo(zip) }
                    ?: throw IllegalArgumentException("Não foi possível ler a imagem")
                zip.closeEntry()
            }
        }
    }

    fun cbzToPdf(context: Context, uri: Uri, output: OutputStream) {
        val temporary = File(context.cacheDir, "pandora_convert_${System.currentTimeMillis()}.cbz")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                temporary.outputStream().use { fileOutput -> input.copyTo(fileOutput) }
            } ?: throw IllegalArgumentException("Não foi possível ler o CBZ")
            val document = PdfDocument()
            try {
                var page = 0
                ZipFile(temporary).use { zip ->
                    zip.entries().toList().forEach { entry ->
                        if (!entry.isDirectory && PandoraEngine.identify(File(entry.name)).category == FileCategory.IMAGE) {
                            page++
                            val bitmap = zip.getInputStream(entry).use { input -> BitmapFactory.decodeStream(input) }
                                ?: throw IllegalArgumentException("Imagem inválida no CBZ: ${entry.name}")
                            try {
                                addPage(document, bitmap, page)
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
                if (page == 0) throw IllegalArgumentException("O CBZ não contém imagens compatíveis")
                document.writeTo(output)
            } finally {
                document.close()
            }
        } finally {
            temporary.delete()
        }
    }

    private fun addPage(document: PdfDocument, bitmap: Bitmap, pageNumber: Int) {
        val pageWidth = 1240
        val pageHeight = 1754
        val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        val page = document.startPage(info)
        val scale = minOf(pageWidth.toFloat() / bitmap.width, pageHeight.toFloat() / bitmap.height)
        val left = (pageWidth - bitmap.width * scale) / 2f
        val top = (pageHeight - bitmap.height * scale) / 2f
        page.canvas.save()
        page.canvas.translate(left, top)
        page.canvas.scale(scale, scale)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        page.canvas.restore()
        document.finishPage(page)
    }

    private fun decodeUri(context: Context, uri: Uri): Bitmap? {
        return context.contentResolver.openInputStream(uri)?.use { input -> BitmapFactory.decodeStream(input) }
    }

    private fun displayName(context: Context, uri: Uri): String? {
        var name: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index)
            }
        }
        return name
    }
}
