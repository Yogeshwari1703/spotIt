package com.example.spotit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.spotit.core.designsystem.SpotItItemCard
import com.example.spotit.core.designsystem.SpotItTheme
import org.junit.Rule
import org.junit.Test

class SpotItComponentsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun itemCardDisplaysNameLocationCategoryAndVoiceNoteCount() {
        composeRule.setContent {
            SpotItTheme {
                SpotItItemCard(
                    name = "Passport",
                    categoryName = "Documents",
                    categoryIcon = "documents",
                    locationPath = "Home → Bedroom → Cupboard → Top Drawer",
                    imagePath = null,
                    voiceNoteCount = 2,
                    onClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Passport").assertIsDisplayed()
        composeRule.onNodeWithText("Documents").assertIsDisplayed()
        composeRule.onNodeWithText("Home → Bedroom → Cupboard → Top Drawer").assertIsDisplayed()
        composeRule.onNodeWithText("2").assertIsDisplayed()
    }
}
