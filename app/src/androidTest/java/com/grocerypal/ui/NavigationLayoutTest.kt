package com.grocerypal.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.grocerypal.MainActivity
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationLayoutTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        MainActivity.bypassSplashForTesting = true
    }

    @Test
    fun testBottomNavigation_allFiveTabsPresentOnHome() {
        composeTestRule.waitForIdle()

        // Verify all 5 bottom bar tabs are displayed on Home
        composeTestRule.onNodeWithText("Lists").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pantry").assertIsDisplayed()
        composeTestRule.onNodeWithText("Meals").assertIsDisplayed()
        composeTestRule.onNodeWithText("Insights").assertIsDisplayed()
        composeTestRule.onNodeWithText("More").assertIsDisplayed()
    }

    @Test
    fun testBottomNavigation_switchingTabsPreservesSingleTop() {
        composeTestRule.waitForIdle()

        // 1. Switch to Pantry
        composeTestRule.onNodeWithText("Pantry").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pantry & Inventory").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lists").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pantry").assertIsDisplayed()

        // 2. Switch to Meals
        composeTestRule.onNodeWithText("Meals").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Recipes & Meal Ideas").assertIsDisplayed()
        composeTestRule.onNodeWithText("Weekly Meal Plan").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lists").assertIsDisplayed()
        composeTestRule.onNodeWithText("Meals").assertIsDisplayed()

        // 3. Switch to Insights
        composeTestRule.onNodeWithText("Insights").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Spending & Insights").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lists").assertIsDisplayed()
        composeTestRule.onNodeWithText("Insights").assertIsDisplayed()

        // 4. Switch to More
        composeTestRule.onNodeWithText("More").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("More Options").assertIsDisplayed()
        composeTestRule.onNodeWithText("Settings & Preferences").assertIsDisplayed()
        composeTestRule.onNodeWithText("About GroceryPal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Privacy Statement").assertIsDisplayed()

        // Navigate deeper into About and Privacy from More
        composeTestRule.onNodeWithText("About GroceryPal").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Engineering Guarantees").assertIsDisplayed()
        // On About screen, bottom bar must be hidden
        composeTestRule.onNodeWithText("Lists").assertDoesNotExist()

        // Scroll to and click Privacy Statement button
        composeTestRule.onNodeWithText("Read Plain-Language Privacy Statement").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Our Plain-Language Privacy Pledge").assertIsDisplayed()
        composeTestRule.onNodeWithText("Local-First Architecture & Network Disclosures").assertIsDisplayed()

        // Pop back to About then to More
        composeTestRule.onNodeWithContentDescription("Navigate back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Engineering Guarantees").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Navigate back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("More Options").assertIsDisplayed()

        // 5. Switch back to Lists (Home)
        composeTestRule.onNodeWithText("Lists").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("GroceryPal").assertIsDisplayed()
    }

    @Test
    fun testHomeHeader_onlyLogoTitleAndSearch() {
        composeTestRule.waitForIdle()

        // Home header contains logo and title
        composeTestRule.onNodeWithText("GroceryPal").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("GroceryPal Logo").assertIsDisplayed()

        // Search action button is displayed
        composeTestRule.onNodeWithContentDescription("Search lists").assertIsDisplayed()

        // Gear (Settings) and 3-dot overflow menu MUST NOT exist on Home header
        composeTestRule.onNodeWithContentDescription("Settings").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("More options").assertDoesNotExist()
    }

    @Test
    fun testSettings_reachableViaMoreTab() {
        composeTestRule.waitForIdle()

        // 1. Navigate to More tab from bottom navigation
        composeTestRule.onNodeWithText("More").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("More Options").assertIsDisplayed()

        // 2. Click Settings & Preferences
        composeTestRule.onNodeWithText("Settings & Preferences").performClick()
        composeTestRule.waitForIdle()

        // 3. Verify on Settings screen: title is displayed, bottom bar is hidden
        composeTestRule.onNodeWithText("Default Currency").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lists").assertDoesNotExist()
        composeTestRule.onNodeWithText("More").assertDoesNotExist()

        // 4. Navigate back to More screen
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("More Options").assertIsDisplayed()
        composeTestRule.onNodeWithText("Settings & Preferences").assertIsDisplayed()
    }

    @Test
    fun testLeafScreens_hideBottomBar() {
        composeTestRule.waitForIdle()

        // Create a list to enter ListDetailScreen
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

        val uniqueName = "Leaf Test ${System.currentTimeMillis() % 10000}"
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput(uniqueName)
        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText(uniqueName).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(uniqueName).performClick()
        composeTestRule.waitForIdle()

        // Now on ListDetailScreen: bottom navigation bar must be hidden
        composeTestRule.onNodeWithText("Lists").assertDoesNotExist()
        composeTestRule.onNodeWithText("Pantry").assertDoesNotExist()
        composeTestRule.onNodeWithText("Meals").assertDoesNotExist()
        composeTestRule.onNodeWithText("More").assertDoesNotExist()

        // Verify ListDetail overflow menu
        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Store Mode").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rename List").assertIsDisplayed()

        // Navigate back to Home
        composeTestRule.onNodeWithContentDescription("Navigate back").performClick()
        composeTestRule.waitForIdle()

        // Back on Home: bottom navigation bar is restored
        composeTestRule.onNodeWithText("Lists").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pantry").assertIsDisplayed()
    }
}
