package com.grocerypal.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.grocerypal.MainActivity
import com.grocerypal.core.engine.calculator.GroceryCalculationEngine
import com.grocerypal.core.engine.model.Money
import com.grocerypal.core.engine.model.UnitOfMeasure
import com.grocerypal.domain.model.ListItem
import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.ui.home.components.CreateListDialog
import com.grocerypal.ui.listdetail.components.ItemRow
import com.grocerypal.ui.listdetail.components.StickyTotalsBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class GroceryPalComposeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun test1_CreateListDialogInputAndConfirm() {
        var createdList: ShoppingList? = null

        composeTestRule.setContent {
            Surface(modifier = Modifier.fillMaxSize()) {
                CreateListDialog(
                    onDismiss = {},
                    onConfirm = { list ->
                        createdList = list
                    }
                )
            }
        }

        // Verify dialog title is displayed
        composeTestRule.onNodeWithText("New Shopping List", useUnmergedTree = true).assertIsDisplayed()

        // Input list name into first editable text field
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("Farmers Market")

        // Input optional budget
        composeTestRule.onAllNodes(hasSetTextAction())[1].performTextInput("75.00")

        // Input optional tax rate
        composeTestRule.onAllNodes(hasSetTextAction())[2].performTextInput("6.50")

        // Tap Confirm button
        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        // Assert list was emitted with exact properties
        assertNotNull(createdList)
        assertEquals("Farmers Market", createdList!!.name)
        assertEquals(Money.of("75.00"), createdList!!.budget)
        assertEquals(BigDecimal("6.50"), createdList!!.taxSetting.defaultRatePercent)
    }

    @Test
    fun test2_DisplayAndVerifyListItemDetails() {
        val testItem = ListItem(
            id = "test-item-1",
            listId = "list-1",
            name = "Organic Whole Milk",
            quantity = BigDecimal("2"),
            quantityUnit = UnitOfMeasure.LITER,
            pricePerUnit = Money.of("3.25"),
            pricingUnit = UnitOfMeasure.LITER,
            categoryId = "cat_dairy",
            categoryName = "Dairy",
            notes = "Fat free preferred",
            isChecked = false
        )

        val calculation = GroceryCalculationEngine.calculateLineItem(
            item = testItem.toEngineItem(),
            taxSetting = com.grocerypal.core.engine.model.TaxSetting(
                mode = com.grocerypal.core.engine.model.TaxMode.TAX_EXCLUSIVE,
                defaultRatePercent = BigDecimal.ZERO
            )
        )

        composeTestRule.setContent {
            Surface(modifier = Modifier.fillMaxSize()) {
                ItemRow(
                    item = testItem,
                    calculation = calculation,
                    isStoreMode = false,
                    onCheckedChange = {},
                    onClick = {},
                    onDelete = {}
                )
            }
        }

        // Verify item name, quantity, and unit price are displayed
        composeTestRule.onNodeWithText("Organic Whole Milk", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2 L", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("$3.25", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("$6.50", substring = true).assertIsDisplayed() // 2 * 3.25
    }

    @Test
    fun test3_CheckOffListItemTogglesState() {
        val testItem = ListItem(
            id = "test-item-toggle",
            listId = "list-1",
            name = "Fresh Strawberries",
            quantity = BigDecimal("1"),
            quantityUnit = UnitOfMeasure.KILOGRAM,
            pricePerUnit = Money.of("4.50"),
            pricingUnit = UnitOfMeasure.KILOGRAM,
            categoryId = "cat_produce",
            categoryName = "Produce",
            isChecked = false
        )

        var toggledCheckedState: Boolean? = null

        composeTestRule.setContent {
            var itemState by remember { mutableStateOf(testItem) }
            ItemRow(
                item = itemState,
                calculation = null,
                isStoreMode = false,
                onCheckedChange = { isChecked ->
                    toggledCheckedState = isChecked
                    itemState = itemState.copy(isChecked = isChecked)
                },
                onClick = {},
                onDelete = {}
            )
        }

        // Tap the toggleable checkbox
        composeTestRule.onNode(isToggleable()).performClick()
        composeTestRule.waitForIdle()

        // Assert callback was triggered with true
        assertTrue("Checkbox click must toggle state to checked", toggledCheckedState == true)
    }
}
