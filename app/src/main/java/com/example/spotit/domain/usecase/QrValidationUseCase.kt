package com.example.spotit.domain.usecase

import com.example.spotit.core.common.AppConstants
import java.util.UUID
import javax.inject.Inject

sealed interface ParsedQrPayload {
    data class Box(val qrCodeId: String) : ParsedQrPayload
    data class Item(val itemId: String) : ParsedQrPayload
    data object Invalid : ParsedQrPayload
}

class QrValidationUseCase @Inject constructor() {

    private val idPattern = Regex("^[a-zA-Z0-9_-]{4,64}$")

    fun generateBoxQrId(): String {
        val short = UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
        return "BOX-$short"
    }

    fun formatBoxQrPayload(qrCodeId: String): String =
        "${AppConstants.QR_SCHEME_BOX_PREFIX}$qrCodeId"

    fun formatItemQrPayload(itemId: String): String =
        "${AppConstants.QR_SCHEME_ITEM_PREFIX}$itemId"

    fun parseQrPayload(rawValue: String?): ParsedQrPayload {
        val trimmed = rawValue?.trim().orEmpty()
        if (trimmed.isEmpty()) return ParsedQrPayload.Invalid

        return when {
            trimmed.startsWith(AppConstants.QR_SCHEME_BOX_PREFIX, ignoreCase = true) -> {
                val id = trimmed.substringAfter(AppConstants.QR_SCHEME_BOX_PREFIX).trim()
                if (idPattern.matches(id)) ParsedQrPayload.Box(id) else ParsedQrPayload.Invalid
            }
            trimmed.startsWith(AppConstants.QR_SCHEME_ITEM_PREFIX, ignoreCase = true) -> {
                val id = trimmed.substringAfter(AppConstants.QR_SCHEME_ITEM_PREFIX).trim()
                if (idPattern.matches(id)) ParsedQrPayload.Item(id) else ParsedQrPayload.Invalid
            }
            trimmed.startsWith("BOX-", ignoreCase = true) && idPattern.matches(trimmed) -> {
                ParsedQrPayload.Box(trimmed.uppercase())
            }
            else -> ParsedQrPayload.Invalid
        }
    }
}
