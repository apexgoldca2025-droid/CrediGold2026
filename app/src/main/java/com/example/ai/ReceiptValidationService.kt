package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.coroutines.cancellation.CancellationException

data class ReceiptValidationResult(
    val isPaymentReceipt: Boolean,
    val detectedAmountBs: Double,
    val referenceNumber: String,
    val bankName: String,
    val matchesExpectedAmount: Boolean,
    val confidence: Double,
    val summarySpanish: String
)

class ReceiptValidationService {
    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "isPaymentReceipt" to Schema.boolean(description = "True if the image is a genuine Venezuelan bank transfer, Pago Movil, or payment receipt screenshot"),
            "detectedAmountBs" to Schema.double(description = "Numeric payment amount in Bolivares (Bs) visible on the receipt, or 0.0 if unclear"),
            "referenceNumber" to Schema.string(description = "Transaction reference number or confirmation code extracted from the receipt"),
            "bankName" to Schema.string(description = "Source or destination bank name visible on the receipt"),
            "matchesExpectedAmount" to Schema.boolean(description = "True if the detected amount in Bs covers at least 98% of the expected installment amount"),
            "confidence" to Schema.double(description = "Confidence score between 0.0 and 1.0"),
            "summarySpanish" to Schema.string(description = "Clear 1-2 sentence validation summary in Spanish explaining what was detected")
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = receiptSchema
            }
        )
    }

    suspend fun validateReceipt(
        bitmap: Bitmap,
        expectedAmountBs: Double,
        expectedBank: String,
        expectedPhone: String
    ): Result<ReceiptValidationResult> {
        return try {
            val promptText = """
                Analiza esta imagen de comprobante de pago (Pago Móvil o transferencia bancaria en Venezuela) para ApexGold / CREDIGOLD.
                Monto esperado de la cuota: Bs. $expectedAmountBs
                Cuenta receptora esperada: Banco $expectedBank, Teléfono $expectedPhone.
                Verifica si la imagen es un comprobante de pago real, extrae el monto en bolívares (Bs.), el número de referencia y el banco, y determina si coincide con el monto esperado (tolerancia +/- 2%).
                Responde estrictamente en JSON.
            """.trimIndent()

            val response = withTimeout(45_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(promptText)
                    }
                )
            }
            val rawJson = response.text ?: throw IllegalStateException("El validador devolvió una respuesta vacía.")
            val json = JSONObject(rawJson)
            Result.success(
                ReceiptValidationResult(
                    isPaymentReceipt = json.optBoolean("isPaymentReceipt", false),
                    detectedAmountBs = json.optDouble("detectedAmountBs", 0.0),
                    referenceNumber = json.optString("referenceNumber", "").take(60),
                    bankName = json.optString("bankName", "").take(60),
                    matchesExpectedAmount = json.optBoolean("matchesExpectedAmount", false),
                    confidence = json.optDouble("confidence", 0.0).coerceIn(0.0, 1.0),
                    summarySpanish = json.optString("summarySpanish", "Comprobante recibido.").take(480)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Receipt validation timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Receipt validation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "ReceiptValidator"
    }
}
