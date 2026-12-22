package com.example.spotit

import com.example.spotit.domain.usecase.ParsedQrPayload
import com.example.spotit.domain.usecase.QrValidationUseCase
import com.example.spotit.domain.usecase.ValidateItemUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrAndValidationUseCasesTest {

    private val qrUseCase = QrValidationUseCase()
    private val itemValidator = ValidateItemUseCase()

    @Test
    fun generateBoxQrId_usesOpaquePrefixedIdentifier() {
        val id = qrUseCase.generateBoxQrId()
        assertTrue(id.startsWith("BOX-"))
        val payload = qrUseCase.formatBoxQrPayload(id)
        val parsed = qrUseCase.parseQrPayload(payload)
        assertEquals(ParsedQrPayload.Box(id), parsed)
    }

    @Test
    fun parseQrPayload_handlesItemsAndRejectsInvalidCodes() {
        assertEquals(
            ParsedQrPayload.Item("abc_1234"),
            qrUseCase.parseQrPayload("spotit://item/abc_1234")
        )
        assertEquals(ParsedQrPayload.Box("BOX-ABCD1234"), qrUseCase.parseQrPayload("box-abcd1234"))
        assertEquals(ParsedQrPayload.Invalid, qrUseCase.parseQrPayload("https://evil.example.com"))
        assertEquals(ParsedQrPayload.Invalid, qrUseCase.parseQrPayload("spotit://box/!bad!"))
        assertEquals(ParsedQrPayload.Invalid, qrUseCase.parseQrPayload(""))
        assertEquals(ParsedQrPayload.Invalid, qrUseCase.parseQrPayload(null))
    }

    @Test
    fun validateItem_requiresOnlyNameAndCategorySoVoiceNoteOnlyItemsWork() {
        val ok = itemValidator(name = "Spare House Keys", categoryId = "cat_other")
        assertTrue(ok.isValid)
        assertFalse(ok.nameError)
        assertFalse(ok.categoryError)

        val missingName = itemValidator(name = "   ", categoryId = "cat_other")
        assertFalse(missingName.isValid)
        assertTrue(missingName.nameError)

        val missingCategory = itemValidator(name = "Passport", categoryId = null)
        assertFalse(missingCategory.isValid)
        assertTrue(missingCategory.categoryError)
    }

    @Test
    fun parseTags_trimsAndDeduplicatesCaseInsensitively() {
        assertEquals(
            listOf("travel", "important"),
            itemValidator.parseTags(" travel, important , TRAVEL , , ")
        )
    }
}
