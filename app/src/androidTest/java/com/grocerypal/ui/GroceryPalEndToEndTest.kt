package com.grocerypal.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GroceryPalEndToEndTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testEndToEnd_RealNavHost_Taps_CreateList_AddItem_VerifyTotals_CheckItemOff() {
        composeTestRule.waitForIdle()

        // 1. Home: Tap "New List" ExtendedFloatingActionButton (or "Create Shopping List" in empty state)
        val newListNode = try {
            composeTestRule.onNodeWithContentDescription("New List").assertExists()
            composeTestRule.onNodeWithContentDescription("New List")
        } catch (_: Throwable) {
            try {
                composeTestRule.onNodeWithText("New List").assertExists()
                composeTestRule.onNodeWithText("New List")
            } catch (_: Throwable) {
                composeTestRule.onNodeWithText("Create Shopping List")
            }
        }
        newListNode.performClick()
        composeTestRule.waitForIdle()

        // 2. Dialog appears: Type unique list name into first text field
        val uniqueListName = "E2E Market ${System.currentTimeMillis() % 10000}"
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput(uniqueListName)
        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        // 3. Find and tap the newly created list card on Home
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText(uniqueListName).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(uniqueListName).performClick()
        composeTestRule.waitForIdle()

        // 4. In ListDetailScreen: Tap FAB "Add new grocery item"
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodes(hasContentDescription("Add new grocery item")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithContentDescription("Add new grocery item").performClick()
        composeTestRule.waitForIdle()

        // 5. In AddEditItemScreen: Fill item details
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText("Item Name *").fetchSemanticsNodes().isNotEmpty()
        }
        // Item Name -> "Apples"
        composeTestRule.onNodeWithText("Item Name *").performTextInput("Apples")

        // Quantity -> "1.375" (clear default "1" and set "1.375")
        composeTestRule.onNodeWithText("Quantity").performTextReplacement("1.375")

        // Unit selector -> Change to Kilogram
        composeTestRule.onNodeWithText("Unit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Kilogram (kg)").performClick()
        composeTestRule.waitForIdle()

        // Price per unit -> "4.80"
        composeTestRule.onNodeWithText("Price per unit").performTextInput("4.80")

        // Save item to list
        composeTestRule.onNodeWithText("Add to List").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 6. Back in ListDetailScreen:
        // Wait for asynchronous Room database Flow emission and sticky bar calculation
        // Calculation: 1.375 kg * $4.80/kg = $6.60 exactly.
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText("Cart: $0.00 / Est: $6.60").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Cart: $0.00 / Est: $6.60").assertIsDisplayed()

        // Grand total $6.60 is present in the UI
        assertTrue(
            "Grand total $6.60 must be displayed",
            composeTestRule.onAllNodesWithText("$6.60").fetchSemanticsNodes().isNotEmpty()
        )

        // 7. Check the item off
        composeTestRule.onNode(isToggleable()).performClick()
        composeTestRule.waitForIdle()

        // 8. Verify StickyTotalsBar updates to Cart: $6.60 / Est: $6.60
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText("Cart: $6.60 / Est: $6.60").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Cart: $6.60 / Est: $6.60").assertIsDisplayed()
    }
}
