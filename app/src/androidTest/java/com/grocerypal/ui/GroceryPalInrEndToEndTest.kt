package com.grocerypal.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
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
import androidx.test.platform.app.InstrumentationRegistry
import com.grocerypal.MainActivity
import com.grocerypal.data.preferences.UserPreferencesRepository
import com.grocerypal.data.preferences.UserPreferencesRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GroceryPalInrEndToEndTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var preferencesRepo: UserPreferencesRepository

    @Before
    fun setUp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        preferencesRepo = UserPreferencesRepositoryImpl(context)
        // Set default currency to INR before launching navigation flow
        preferencesRepo.updateDefaultCurrency("INR")
    }

    @After
    fun tearDown() = runBlocking {
        // Reset to USD after test
        preferencesRepo.updateDefaultCurrency("USD")
    }

    @Test
    fun testInrCurrencyWithIndianGroupingAbove99999() {
        composeTestRule.waitForIdle()

        // 1. Home: Tap "New List"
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
        val uniqueListName = "INR Mart ${System.currentTimeMillis() % 10000}"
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
        // Item Name -> "Bulk Rice Bag"
        composeTestRule.onNodeWithText("Item Name *").performTextInput("Bulk Rice Bag")

        // Quantity -> "1" (default)

        // Price per unit -> "125000.00" (1 Lakh 25 Thousand Rupees)
        composeTestRule.onNodeWithText("Price per unit").performTextInput("125000.00")

        // Save item to list
        composeTestRule.onNodeWithText("Add to List").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 6. Back in ListDetailScreen:
        // Calculation: 1 * ₹125,000.00 = ₹1,25,000.00 exactly (Indian numbering system grouping: 1,25,000.00)
        // Verify sticky bar displays estimated total with Rupee symbol and Indian grouping
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText("Cart: ₹0.00 / Est: ₹1,25,000.00").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Cart: ₹0.00 / Est: ₹1,25,000.00").assertIsDisplayed()

        // Grand total ₹1,25,000.00 is displayed in the UI
        assertTrue(
            "Grand total ₹1,25,000.00 must be displayed",
            composeTestRule.onAllNodesWithText("₹1,25,000.00").fetchSemanticsNodes().isNotEmpty()
        )

        // 7. Check the item off
        composeTestRule.onNode(isToggleable()).performClick()
        composeTestRule.waitForIdle()

        // 8. Verify StickyTotalsBar updates to Cart: ₹1,25,000.00 / Est: ₹1,25,000.00
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText("Cart: ₹1,25,000.00 / Est: ₹1,25,000.00").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Cart: ₹1,25,000.00 / Est: ₹1,25,000.00").assertIsDisplayed()
    }
}
