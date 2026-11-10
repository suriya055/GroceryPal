package com.grocerypal.ui

import android.app.UiAutomation
import android.graphics.Bitmap
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.grocerypal.MainActivity
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.grocerypal.test.ScreenshotTest
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
@ScreenshotTest
class ScreenshotAutomationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var uiAutomation: UiAutomation
    private val screenshotDir = "/sdcard/Download/grocerypal_screenshots"

    @Before
    fun setup() {
        MainActivity.bypassSplashForTesting = true
        uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        runShell("mkdir -p $screenshotDir")
    }

    private fun runShell(cmd: String) {
        try {
            val pfd = uiAutomation.executeShellCommand(cmd)
            java.io.FileInputStream(pfd.fileDescriptor).use { it.readBytes() }
            pfd.close()
        } catch (_: Exception) {}
    }

    @After
    fun tearDown() {
        runShell("settings put system font_scale 1.0")
        runShell("cmd uimode night no")
        runShell("settings put system user_rotation 0")
        runShell("settings put system accelerometer_rotation 1")
    }

    private fun takeDeviceScreenshot(filename: String) {
        composeTestRule.waitForIdle()
        Thread.sleep(800)
        runShell("screencap -p $screenshotDir/$filename")
    }

    @Test
    fun captureAllConfigurations() {
        // --- 0. PREPARATION: Create list with budget and an item ---
        composeTestRule.waitForIdle()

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

        val listName = "Weekly Groceries"
        val textFields = composeTestRule.onAllNodes(hasSetTextAction())
        textFields[0].performTextInput(listName)
        if (textFields.fetchSemanticsNodes().size > 1) {
            textFields[1].performTextInput("50.00") // Budget
        }
        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        // Open the created list
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText(listName).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(listName).performClick()
        composeTestRule.waitForIdle()

        // Add an item so the budget progress bar has a non-zero value
        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodes(hasContentDescription("Add new grocery item")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithContentDescription("Add new grocery item").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(10000) {
            composeTestRule.onAllNodesWithText("Item Name *").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Item Name *").performTextInput("Organic Milk")
        composeTestRule.onNodeWithText("Price per unit").performTextInput("25.00")
        composeTestRule.onNodeWithText("Add to List").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // --- 1. NORMAL CONFIGURATION ---
        runShell("settings put system font_scale 1.0")
        runShell("cmd uimode night no")
        runShell("settings put system accelerometer_rotation 0")
        runShell("settings put system user_rotation 0")
        composeTestRule.waitForIdle()

        // Currently on List Detail screen with budget progress bar
        takeDeviceScreenshot("normal_02_list_detail_budget.png")

        // Back to Home
        composeTestRule.onNodeWithContentDescription("Navigate back").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("normal_01_home.png")

        // Pantry
        composeTestRule.onNodeWithText("Pantry").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("normal_03_pantry.png")

        // More
        composeTestRule.onNodeWithText("More").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("normal_04_more.png")

        // Back to Lists
        composeTestRule.onNodeWithText("Lists").performClick()
        composeTestRule.waitForIdle()

        // --- 2. 200% FONT SCALE CONFIGURATION ---
        runShell("settings put system font_scale 2.0")
        composeTestRule.waitForIdle()
        Thread.sleep(1000)

        // Home font200
        takeDeviceScreenshot("font200_01_home.png")

        // List detail font200
        composeTestRule.onNodeWithText(listName).performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("font200_02_list_detail_budget.png")

        composeTestRule.onNodeWithContentDescription("Navigate back").performClick()
        composeTestRule.waitForIdle()

        // Pantry font200
        composeTestRule.onNodeWithText("Pantry").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("font200_03_pantry.png")

        // More font200
        composeTestRule.onNodeWithText("More").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("font200_04_more.png")

        composeTestRule.onNodeWithText("Lists").performClick()
        composeTestRule.waitForIdle()

        // Restore font scale before dark mode
        runShell("settings put system font_scale 1.0")
        composeTestRule.waitForIdle()

        // --- 3. DARK MODE CONFIGURATION ---
        runShell("cmd uimode night yes")
        composeTestRule.waitForIdle()
        Thread.sleep(1000)

        // Home dark
        takeDeviceScreenshot("dark_01_home.png")

        // List detail dark
        composeTestRule.onNodeWithText(listName).performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("dark_02_list_detail_budget.png")

        composeTestRule.onNodeWithContentDescription("Navigate back").performClick()
        composeTestRule.waitForIdle()

        // Pantry dark
        composeTestRule.onNodeWithText("Pantry").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("dark_03_pantry.png")

        // More dark
        composeTestRule.onNodeWithText("More").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("dark_04_more.png")

        composeTestRule.onNodeWithText("Lists").performClick()
        composeTestRule.waitForIdle()

        // Restore dark mode
        runShell("cmd uimode night no")
        composeTestRule.waitForIdle()

        // --- 4. LANDSCAPE CONFIGURATION ---
        runShell("settings put system user_rotation 1")
        composeTestRule.waitForIdle()
        Thread.sleep(1200)

        // Home landscape
        takeDeviceScreenshot("landscape_01_home.png")

        // List detail landscape
        composeTestRule.onNodeWithText(listName).performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("landscape_02_list_detail_budget.png")

        composeTestRule.onNodeWithContentDescription("Navigate back").performClick()
        composeTestRule.waitForIdle()

        // Pantry landscape
        composeTestRule.onNodeWithText("Pantry").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("landscape_03_pantry.png")

        // More landscape
        composeTestRule.onNodeWithText("More").performClick()
        composeTestRule.waitForIdle()
        takeDeviceScreenshot("landscape_04_more.png")

        // Restore rotation
        runShell("settings put system user_rotation 0")
        composeTestRule.waitForIdle()
    }

    @Test
    fun captureOverflowMenuAtFont200AndDarkMode() {
        // Set up 200% font scale and dark mode
        runShell("settings put system font_scale 2.0")
        runShell("cmd uimode night yes")
        composeTestRule.waitForIdle()
        Thread.sleep(1200)

        val listName = "Weekly Groceries"
        val existingListNodes = composeTestRule.onAllNodesWithText(listName).fetchSemanticsNodes()
        if (existingListNodes.isEmpty()) {
            val newListNode = try {
                composeTestRule.onNodeWithContentDescription("New List").assertExists()
                composeTestRule.onNodeWithContentDescription("New List")
            } catch (_: Throwable) {
                composeTestRule.onNodeWithText("New List")
            }
            newListNode.performClick()
            composeTestRule.waitForIdle()
            val textFields = composeTestRule.onAllNodes(hasSetTextAction())
            textFields[0].performTextInput(listName)
            composeTestRule.onNodeWithText("Create").performClick()
            composeTestRule.waitForIdle()
        }

        composeTestRule.onNodeWithText(listName).performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(800)

        // Open overflow menu
        composeTestRule.onNodeWithContentDescription("More options").performClick()
        composeTestRule.waitForIdle()
        Thread.sleep(1200)

        // Capture screenshot
        takeDeviceScreenshot("overflow_font200_dark.png")

        // Reset settings
        runShell("settings put system font_scale 1.0")
        runShell("cmd uimode night no")
        composeTestRule.waitForIdle()
    }
}
