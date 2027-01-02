package com.quran.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.fetchSemanticsNodes
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuranAppSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun firstRunReachesHomeAndSettingsNavigationWorks() {
        enterHome()

        composeRule.onNodeWithText("الإعدادات").performClick()
        composeRule.onNodeWithText("الرواية المفضلة").performClick()
        composeRule.onNodeWithText("الرواية المفضلة").assertIsDisplayed()
    }

    @Test
    fun phoneLibraryShowsOnlyRealCompletedContentAndManagerTabs() {
        enterHome()

        composeRule.onNodeWithText("من الهاتف").performClick()
        composeRule.onNodeWithText(
            "لا توجد سور مكتملة التنزيل على الهاتف حتى الآن."
        ).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("مدير التنزيلات").performClick()
        composeRule.onNodeWithText("مدير التنزيلات").assertIsDisplayed()
        composeRule.onNodeWithText("المكتمل").assertIsDisplayed()
        composeRule.onNodeWithText("قيد التنزيل").assertIsDisplayed()
        composeRule.onNodeWithText("غير المنزّل").assertIsDisplayed()
    }

    private fun enterHome() {
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithText("من الإنترنت")
                .fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("المتابعة دون تفعيلها")
                    .fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithText("المتابعة دون تفعيلها")
                .fetchSemanticsNodes().isNotEmpty()
        ) {
            composeRule.onNodeWithText("المتابعة دون تفعيلها").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("من الإنترنت")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("من الإنترنت").assertIsDisplayed()
        composeRule.onNodeWithText("من الهاتف").assertIsDisplayed()
    }
}
