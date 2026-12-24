package com.procrastilearn.app.ui.screens.settings.components

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.procrastilearn.app.R
import com.procrastilearn.app.testing.ComponentActivityRegistrationRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class AddWidgetSettingsItemTest {
    private val composeTestRule = createComposeRule()

    @get:Rule
    val rules: TestRule =
        RuleChain
            .outerRule(ComponentActivityRegistrationRule())
            .around(composeTestRule)

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `explains itself and reports taps`() {
        var clicks = 0
        composeTestRule.setContent { AddWidgetSettingsItem(onClick = { clicks++ }) }

        composeTestRule.onNodeWithText(context.getString(R.string.settings_add_widget_desc)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_add_widget_title)).performClick()

        assertThat(clicks).isEqualTo(1)
    }
}
