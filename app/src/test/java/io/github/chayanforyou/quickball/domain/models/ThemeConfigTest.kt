package io.github.chayanforyou.quickball.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeConfigTest {

    private val border = ThemeConfig.Border(enabled = true, color = "#66FFFFFF", width = 3.5f)
    private val theme = ThemeConfig(
        ball = ThemeConfig.Ball(color = "#FFFF0000", iconColor = "#FFFFFFFF", size = 58f, border = border),
        menu = ThemeConfig.Menu(
            dialPeek = false,
            color = "#BF2C2C2C", iconColor = "#FFFFFFFF", size = 48f, iconSize = 24f, radius = 115f, border = border
        ),
        connector = ThemeConfig.Connector(style = "DOTTED", color = "#802C2C2C", width = 2f),
        pill = ThemeConfig.Pill(color = "#CC777777", height = 70f, thickness = 3f, touchWidth = 25f),
        toast = ThemeConfig.Toast(backgroundColor = "#FF0000FF", textColor = "#FFFFFFFF")
    )

    @Test
    fun roundTripKeepsEverything() {
        assertEquals(theme, ThemeConfig.fromJson(theme.toJson()))
    }

    @Test
    fun filesFromOlderAppVersionsStillLoad() {
        val json = """
            {
              "format": "quickball-theme",
              "version": 1,
              "ball": {
                "color": "#FFFF0000",
                "iconColor": "#FFFFFFFF",
                "size": 58.0,
                "border": { "enabled": true, "color": "#66FFFFFF", "width": 3.5 }
              }
            }
        """.trimIndent()

        assertEquals(ThemeConfig(ball = theme.ball), ThemeConfig.fromJson(json))
    }

    @Test
    fun otherFormatsAreRejected() {
        assertNull(ThemeConfig.fromJson(theme.copy(format = "quickball-backup").toJson()))
    }
}
