package com.gt8d.launcher.settings

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.style.TextDecoration
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.ui.layout.textLayout
import com.gt8d.launcher.ui.theme.LauncherTheme
import com.gt8d.launcher.ui.theme.Palette
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w600dp-h800dp")
class WeatherScreenTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Test fun masksSavesAndClearsIdAndLinksTheExactCredit() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = app.getSharedPreferences("weather_secrets", Context.MODE_PRIVATE)
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            shadowOf(app).denyPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
            controller.get().setContent { LauncherTheme { WeatherScreen() } }
            controller.visible()
            val field = rule.onNodeWithTag("weather_client_id")
            field.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
            field.performTextReplacement("example-test-id")
            rule.onNodeWithTag("weather_save").performClick()
            assertEquals(listOf("example-test-id"), prefs.all.values.toList())
            rule.onNodeWithTag("weather_save").assertIsNotEnabled()
            rule.onNodeWithTag("weather_clear").performClick()
            assertTrue(prefs.all.isEmpty())
            assertEquals("", field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
            val denied = rule.onNodeWithText("位置情報は許可されていません").assertIsDisplayed()
            assertEquals(Palette.Muted, denied.textLayout().layoutInput.style.color)
            rule.onNodeWithTag("weather_permission").assertIsEnabled()
            controller.pause().stop()
            shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
            controller.restart().start().resume()
            val granted = rule.onNodeWithText("位置情報は許可されています").assertIsDisplayed()
            assertEquals(Palette.Muted, granted.textLayout().layoutInput.style.color)
            rule.onNodeWithTag("weather_permission").assertIsNotEnabled()
            val credit = rule.onNodeWithText("Web Services by Yahoo! JAPAN").assertIsDisplayed()
                .fetchSemanticsNode().config[SemanticsProperties.Text].single()
            val link = credit.getLinkAnnotations(0, credit.length).single()
            assertEquals(0, link.start)
            assertEquals(credit.length, link.end)
            assertEquals("https://developer.yahoo.co.jp/sitemap/", (link.item as LinkAnnotation.Url).url)
            assertEquals(Palette.Muted, link.item.styles?.style?.color)
            assertEquals(TextDecoration.Underline, link.item.styles?.style?.textDecoration)
        } finally { controller.pause().stop().destroy() }
    }
}
