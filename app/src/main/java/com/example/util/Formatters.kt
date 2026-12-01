package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private val ptBrLocale = Locale("pt", "BR")

fun formatCurrency(value: Double): String {
    val fmt = NumberFormat.getCurrencyInstance(ptBrLocale)
    return fmt.format(value)
}

fun formatNumberBr(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(ptBrLocale, "%.2f", value)
    }
}

fun formatDate(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd/MM/yyyy", ptBrLocale).format(Date(millis))
}

fun formatDateTime(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", ptBrLocale).format(Date(millis))
}

fun formatMonthYear(millis: Long): String {
    return SimpleDateFormat("MMM/yy", ptBrLocale).format(Date(millis))
        .replaceFirstChar { it.uppercase(ptBrLocale) }
}

fun isInSameMonth(millis: Long, year: Int, monthZeroBased: Int): Boolean {
    if (millis <= 0L) return false
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
}

fun parseDecimalInput(raw: String): Double {
    val normalized = raw.trim()
        .replace("R$", "")
        .replace(" ", "")
        .let { s ->
            if (s.contains(",") && s.contains(".")) {
                s.replace(".", "").replace(",", ".")
            } else {
                s.replace(",", ".")
            }
        }
    return normalized.toDoubleOrNull() ?: 0.0
}

fun openWhatsApp(context: Context, phoneRaw: String, message: String = "") {
    val digits = phoneRaw.filter { it.isDigit() }
    if (digits.isBlank()) return
    val formatted = if (digits.length in 10..11) "55$digits" else digits
    val encodedMsg = URLEncoder.encode(message, "UTF-8")
    val url = if (message.isBlank()) "https://wa.me/$formatted" else "https://wa.me/$formatted?text=$encodedMsg"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

fun openDialer(context: Context, phoneRaw: String) {
    val digits = phoneRaw.filter { it.isDigit() || it == '+' }
    if (digits.isBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

fun createCameraTempUri(context: Context): Pair<Uri, File> {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return uri to file
}

fun copyUriToPermanentPhotoFile(context: Context, sourceUri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "reforma_photos").apply { mkdirs() }
        val destFile = File(dir, "foto_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            val bitmap = BitmapFactory.decodeStream(input)
            if (bitmap != null) {
                val maxDim = 1600
                val scale = minOf(1f, maxDim.toFloat() / maxOf(bitmap.width, bitmap.height))
                val finalBmp = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * scale).toInt(),
                        (bitmap.height * scale).toInt(),
                        true
                    )
                } else {
                    bitmap
                }
                FileOutputStream(destFile).use { out ->
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                if (finalBmp !== bitmap) bitmap.recycle()
                finalBmp.recycle()
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                    FileOutputStream(destFile).use { out -> rawIn.copyTo(out) }
                }
            }
        }
        if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
    } catch (_: Exception) {
        null
    }
}

fun copyFileToPermanentPhotoFile(context: Context, sourceFile: File): String? {
    if (!sourceFile.exists() || sourceFile.length() == 0L) return null
    return copyUriToPermanentPhotoFile(context, Uri.fromFile(sourceFile))
}
