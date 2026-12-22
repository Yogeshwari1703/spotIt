package com.example.spotit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.spotit.core.designsystem.SpotItEmptyState
import com.example.spotit.core.designsystem.SpotItTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SpotItNavigationAndEmptyStateUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyStateDisplaysTitleDescriptionAndTriggersAction() {
        var clicked = false
        composeRule.setContent {
            SpotItTheme {
                SpotItEmptyState(
                    icon = Icons.Outlined.Inventory2,
                    title = "No items found",
                    description = "Try another filter or add a new item.",
                    actionLabel = "Add Item",
                    onActionClick = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithText("No items found").assertIsDisplayed()
        composeRule.onNodeWithText("Try another filter or add a new item.").assertIsDisplayed()
        composeRule.onNodeWithText("Add Item").performClick()
        assertTrue(clicked)
    }
}
