package com.example.util

import java.text.Normalizer
import java.util.Locale

/**
 * Generates an official EMVCo BR Code (Pix Copia e Cola) payload with CRC-16/CCITT-FALSE
 * using the Personal Trainer's own Pix key, recipient name, and student's coaching fee.
 */
object PixPayloadGenerator {

    private fun tlv(id: String, value: String): String {
        val len = value.length.toString().padStart(2, '0')
        return "$id$len$value"
    }

    private fun sanitizeAscii(input: String, maxLen: Int): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^A-Za-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .uppercase(Locale.US)
        return normalized.take(maxLen).ifBlank { "PERSONAL PRO" }
    }

    private fun crc16Ccitt(payload: String): String {
        var crc = 0xFFFF
        val bytes = payload.toByteArray(Charsets.UTF_8)
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc.toString(16).uppercase(Locale.US).padStart(4, '0')
    }

    fun generateBrCode(
        pixKey: String,
        recipientName: String,
        amountCents: Long,
        txId: String = "PERSONALPRO",
        city: String = "BRASIL"
    ): String {
        val cleanKey = pixKey.trim()
        if (cleanKey.isBlank()) return ""

        val cleanName = sanitizeAscii(recipientName, 25)
        val cleanCity = sanitizeAscii(city, 15)
        val cleanTxId = txId.filter { it.isLetterOrDigit() }.take(25).ifBlank { "PERSONALPRO" }

        val gui = tlv("00", "br.gov.bcb.pix")
        val keyField = tlv("01", cleanKey.take(77))
        val merchantAccount = tlv("26", gui + keyField)

        val payloadWithoutCrc = buildString {
            append(tlv("00", "01")) // Payload Format Indicator
            append(merchantAccount) // Merchant Account Info (Pix)
            append(tlv("52", "0000")) // Merchant Category Code
            append(tlv("53", "986")) // Currency BRL (986)
            if (amountCents > 0L) {
                val amountStr = String.format(Locale.US, "%.2f", amountCents / 100.0)
                append(tlv("54", amountStr))
            }
            append(tlv("58", "BR")) // Country Code
            append(tlv("59", cleanName)) // Merchant Name
            append(tlv("60", cleanCity)) // Merchant City
            append(tlv("62", tlv("05", cleanTxId))) // Reference Label (txid)
            append("6304") // CRC16 header
        }

        return payloadWithoutCrc + crc16Ccitt(payloadWithoutCrc)
    }
}
