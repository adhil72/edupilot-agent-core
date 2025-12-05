package com.edupilot.libs

import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.jvm.javaClass

fun File.getMimeType(): String {
    return when (this.extension.lowercase()) {
        // Images
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "webp" -> "image/webp"
        "svg" -> "image/svg+xml"

        // Documents
        "pdf" -> "application/pdf"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "ppt" -> "application/vnd.ms-powerpoint"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"

        // Text
        "txt" -> "text/plain"
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js" -> "application/javascript"
        "json" -> "application/json"
        "xml" -> "application/xml"

        // Archives
        "zip" -> "application/zip"
        "rar" -> "application/x-rar-compressed"
        "7z" -> "application/x-7z-compressed"
        "tar" -> "application/x-tar"
        "gz" -> "application/gzip"

        // Audio
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"

        // Video
        "mp4" -> "video/mp4"
        "avi" -> "video/x-msvideo"
        "mov" -> "video/quicktime"
        "mkv" -> "video/x-matroska"

        else -> "application/octet-stream"
    }
}

object FilePicker {
    fun pickFile(
        title: String = "Select a file",
        allowedExtensions: List<String>? = null,
        extensionDescription: String = "Files"
    ): File? {
        val fileChooser = JFileChooser()
        fileChooser.dialogTitle = title

        if (allowedExtensions != null && allowedExtensions.isNotEmpty()) {
            val filter = FileNameExtensionFilter(
                extensionDescription,
                *allowedExtensions.toTypedArray()
            )
            fileChooser.fileFilter = filter
        }

        val result = fileChooser.showOpenDialog(null)
        return if (result == JFileChooser.APPROVE_OPTION) {
            fileChooser.selectedFile
        } else {
            null
        }
    }

    fun pickFiles(
        title: String = "Select files",
        allowedExtensions: List<String>? = null,
        extensionDescription: String = "Files"
    ): List<File>? {
        val fileChooser = JFileChooser()
        fileChooser.dialogTitle = title
        fileChooser.isMultiSelectionEnabled = true

        if (allowedExtensions != null && allowedExtensions.isNotEmpty()) {
            val filter = FileNameExtensionFilter(
                extensionDescription,
                *allowedExtensions.toTypedArray()
            )
            fileChooser.fileFilter = filter
        }

        val result = fileChooser.showOpenDialog(null)
        return if (result == JFileChooser.APPROVE_OPTION) {
            fileChooser.selectedFiles.toList()
        } else {
            null
        }
    }

    fun pickDirectory(
        title: String = "Select a directory"
    ): File? {
        val fileChooser = JFileChooser()
        fileChooser.dialogTitle = title
        fileChooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY

        val result = fileChooser.showOpenDialog(null)
        return if (result == JFileChooser.APPROVE_OPTION) {
            fileChooser.selectedFile
        } else {
            null
        }
    }

    fun saveFile(
        title: String = "Save file",
        defaultFileName: String? = null,
        allowedExtensions: List<String>? = null,
        extensionDescription: String = "Files"
    ): File? {
        val fileChooser = JFileChooser()
        fileChooser.dialogTitle = title

        if (defaultFileName != null) {
            fileChooser.selectedFile = File(defaultFileName)
        }

        if (allowedExtensions != null && allowedExtensions.isNotEmpty()) {
            val filter = FileNameExtensionFilter(
                extensionDescription,
                *allowedExtensions.toTypedArray()
            )
            fileChooser.fileFilter = filter
        }

        val result = fileChooser.showSaveDialog(null)
        return if (result == JFileChooser.APPROVE_OPTION) {
            fileChooser.selectedFile
        } else {
            null
        }
    }
}

fun input(message:String): String {
    print(message)
    return readlnOrNull() ?: ""
}

fun getTextResource(path: String): String {
    return {}.javaClass.getResource("/$path")?.readText() ?: throw IllegalArgumentException("Resource not found: $path")
}