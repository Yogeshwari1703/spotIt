package com.example.spotit.domain.usecase

import javax.inject.Inject

data class ItemValidationResult(
    val isValid: Boolean,
    val nameError: Boolean = false,
    val categoryError: Boolean = false
)

/**
 * Validates item creation/editing input.
 * Note: description, photo, tags, and location are intentionally optional so users
 * can save an item with just a name, category, and an attached voice note.
 */
class ValidateItemUseCase @Inject constructor() {

    operator fun invoke(
        name: String,
        categoryId: String?
    ): ItemValidationResult {
        val nameMissing = name.trim().isEmpty()
        val categoryMissing = categoryId.isNullOrBlank()
        return ItemValidationResult(
            isValid = !nameMissing && !categoryMissing,
            nameError = nameMissing,
            categoryError = categoryMissing
        )
    }

    fun parseTags(rawTags: String): List<String> =
        rawTags.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
}
