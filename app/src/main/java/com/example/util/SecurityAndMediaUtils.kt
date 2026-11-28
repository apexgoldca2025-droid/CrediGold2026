package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SecurityUtils {
    private val random = SecureRandom()

    fun normalizeClaimValue(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace("\\s+".toRegex(), "")

    fun buildClaimDocId(type: String, rawValue: String): String {
        val normalized = normalizeClaimValue(rawValue)
        val digest = sha256Hex("${type.lowercase(Locale.ROOT)}:$normalized").take(40)
        return "${type.lowercase(Locale.ROOT)}_$digest"
    }

    fun generateSaltHex(bytes: Int = 16): String {
        val arr = ByteArray(bytes)
        random.nextBytes(arr)
        return arr.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String =
        sha256Hex("$salt:$pin")

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        if (pin.isBlank() || salt.isBlank() || expectedHash.length != 64) return false
        return hashPin(pin, salt).equals(expectedHash, ignoreCase = true)
    }
}

object FormatUtils {
    private val veLocale = Locale("es", "VE")
    private val bsIntFormat = NumberFormat.getNumberInstance(veLocale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }
    private val bsDecFormat = NumberFormat.getNumberInstance(veLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    private val dateShortFmt = SimpleDateFormat("dd MMM yyyy", veLocale)
    private val dateWithDayFmt = SimpleDateFormat("EEE, dd MMM", veLocale)
    private val dateTimeFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", veLocale)

    @Synchronized
    fun formatBs(amount: Double): String {
        val rounded = kotlin.math.round(amount * 100.0) / 100.0
        val whole = kotlin.math.round(rounded)
        val formatted = if (kotlin.math.abs(rounded - whole) < 0.005) {
            bsIntFormat.format(whole.toLong())
        } else {
            bsDecFormat.format(rounded)
        }
        return "Bs. $formatted"
    }

    @Synchronized
    fun formatDateShort(epochMs: Long): String =
        if (epochMs <= 0L) "Sin fecha" else dateShortFmt.format(Date(epochMs))

    @Synchronized
    fun formatDateWithDay(epochMs: Long): String =
        if (epochMs <= 0L) "Sin fecha" else dateWithDayFmt.format(Date(epochMs))
            .replaceFirstChar { it.titlecase(veLocale) }

    @Synchronized
    fun formatDateTime(epochMs: Long): String =
        if (epochMs <= 0L) "Sin registro" else dateTimeFmt.format(Date(epochMs))
}

object MediaUtils {
    fun decodeAndCompressReceipt(context: Context, uri: Uri): Pair<Bitmap, String>? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            var scaled = scaleBitmap(original, maxDimension = 1024)
            var bytes = compressJpegWithinLimit(scaled, targetMaxBytes = 240_000, minQuality = 35)
            if (bytes.size > 270_000) {
                scaled = scaleBitmap(original, maxDimension = 720)
                bytes = compressJpegWithinLimit(scaled, targetMaxBytes = 240_000, minQuality = 30)
            }
            if (bytes.size > 270_000) {
                scaled = scaleBitmap(original, maxDimension = 540)
                bytes = compressJpegWithinLimit(scaled, targetMaxBytes = 240_000, minQuality = 25)
            }

            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            scaled to base64
        } catch (e: Exception) {
            Log.e("MediaUtils", "Failed to decode/compress receipt", e)
            null
        }
    }

    private fun compressJpegWithinLimit(bitmap: Bitmap, targetMaxBytes: Int, minQuality: Int): ByteArray {
        var quality = 80
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > targetMaxBytes && quality >= minQuality)
        return bytes
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDimension && h <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / maxOf(w, h).toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}

object ContractPdfHelper {
    fun generatePdfAndOpenEmail(
        context: Context,
        contractNumber: String,
        borrowerEmail: String,
        borrowerName: String,
        contractText: String
    ): Boolean {
        return try {
            val contractsDir = File(context.cacheDir, "contracts").apply { mkdirs() }
            val pdfFile = File(contractsDir, "$contractNumber.pdf")
            FileOutputStream(pdfFile).use { out ->
                writeContractPdf(out, contractNumber, contractText)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(borrowerEmail))
                putExtra(Intent.EXTRA_SUBJECT, "Contrato ApexGold CREDIGOLD #$contractNumber")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Hola $borrowerName,\n\nAdjunto encontrarás tu contrato digital oficial completo de financiamiento ApexGold / CREDIGOLD ($contractNumber).\n\n$contractText"
                )
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(sendIntent, "Enviar contrato por correo")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e("ContractPdfHelper", "Failed launching email chooser", e)
            false
        }
    }

    fun writeContractPdfToUri(
        context: Context,
        uri: Uri,
        contractNumber: String,
        contractText: String
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writeContractPdf(out, contractNumber, contractText)
            } != null
        } catch (e: Exception) {
            Log.e("ContractPdfHelper", "Failed saving contract PDF to Uri", e)
            false
        }
    }

    private fun writeContractPdf(outputStream: OutputStream, contractNumber: String, contractText: String) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val footerLimit = pageHeight - 54f

        val headerPaint = Paint().apply {
            color = Color.parseColor("#0B172D")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.WHITE
            textSize = 11f
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0B172D")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val footerPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, headerPaint)
        canvas.drawText("APEXGOLD • CREDIGOLD", margin, 34f, titlePaint)
        canvas.drawText("Contrato Digital N° $contractNumber", margin, 54f, subPaint)

        fun drawFooter(c: Canvas, num: Int) {
            c.drawText(
                "ApexGold • CREDIGOLD — Contrato $contractNumber — Página $num",
                margin,
                pageHeight - 24f,
                footerPaint
            )
        }

        var y = 104f
        val maxWidth = pageWidth - margin * 2
        val rawLines = contractText.lines()
        for (rawLine in rawLines) {
            val trimmed = rawLine.trimStart()
            val isHeading = trimmed.matches(Regex("^\\d+\\.\\s+.*")) ||
                trimmed.startsWith("CONTRATO ") ||
                trimmed.startsWith("APEXGOLD")
            val activePaint = if (isHeading) sectionPaint else bodyPaint
            val lineStep = if (rawLine.isBlank()) 10f else if (isHeading) 17f else 15f
            val wrapped = wrapLine(rawLine, activePaint, maxWidth)
            for (line in wrapped) {
                if (y > footerLimit) {
                    drawFooter(canvas, pageNumber)
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 50f
                }
                if (line.isNotEmpty()) {
                    canvas.drawText(line, margin, y, activePaint)
                }
                y += lineStep
            }
        }
        drawFooter(canvas, pageNumber)
        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    private fun wrapLine(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (paint.measureText(word) > maxWidth) {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    current = StringBuilder()
                }
                var chunk = StringBuilder()
                for (ch in word) {
                    val candidate = chunk.toString() + ch
                    if (paint.measureText(candidate) <= maxWidth) {
                        chunk.append(ch)
                    } else {
                        if (chunk.isNotEmpty()) lines.add(chunk.toString())
                        chunk = StringBuilder(ch.toString())
                    }
                }
                if (chunk.isNotEmpty()) current = chunk
                continue
            }
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(word)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}

object BiometricHelper {
    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val status = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return status == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Huella no reconocida. Intenta nuevamente.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()

        prompt.authenticate(promptInfo)
    }
}
