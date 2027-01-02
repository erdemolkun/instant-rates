package com.dynoapps.currencies

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dynoapps.currencies.data.CurrencySource
import com.dynoapps.currencies.data.SourceColor
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.ui.compose.RatesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun source(id: Int, name: String, website: String?) =
        CurrencySource(name, SourceType(id), SourceColor(0, 0), isEnabled = false, listOf(RateType.USD), website = website)

    @Test
    fun aSourceShowsItsSiteAndOpensIt_ifTheServerSentOne() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            RatesTheme {
                AboutScreen(
                    sources = listOf(source(1, "Source A", "https://www.a.example/"), source(2, "Source B", website = null)),
                    onOpenWebsite = { opened += it },
                    onBack = {},
                    appName = "App",
                    version = "0.7",
                )
            }
        }

        composeRule.onNodeWithText("a.example").assertIsDisplayed()
        composeRule.onNodeWithText("Source A").performClick()
        composeRule.onNodeWithText("Source B").assertIsDisplayed().assertHasNoClickAction()

        assertEquals(listOf("https://www.a.example/"), opened)
    }
}
