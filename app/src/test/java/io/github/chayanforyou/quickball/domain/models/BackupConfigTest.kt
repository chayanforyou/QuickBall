package io.github.chayanforyou.quickball.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BackupConfigTest {

    private val backup = BackupConfig(
        format = BackupConfig.FORMAT,
        version = BackupConfig.VERSION,
        language = "de",
        theme = ThemeConfig(
            ball = ThemeConfig.Ball(color = "#BF2C2C2C", size = 52f),
            pill = ThemeConfig.Pill(height = 60f)
        ),
        shortcuts = listOf(
            BackupConfig.Shortcut(action = "VOLUME_UP"),
            BackupConfig.Shortcut(action = "LAUNCH_APP", packageName = "com.whatsapp", appTitle = "WhatsApp"),
            BackupConfig.Shortcut(action = "LOCK_SCREEN")
        ),
        gestures = BackupConfig.Gestures(enabled = true, doubleTap = "SCREENSHOT"),
        haptics = BackupConfig.Haptics(enabled = false, intensity = "STRONG"),
        behavior = BackupConfig.Behavior(stickToEdge = false, autoHideApps = listOf("com.example.calculator")),
        position = BackupConfig.Position(portrait = BackupConfig.Edge(onRight = false, yFraction = 0.25f))
    )

    @Test
    fun roundTripKeepsEverything() {
        assertEquals(backup, BackupConfig.fromJson(backup.toJson()))
    }

    @Test
    fun damagedFilesAreRejected() {
        val json = backup.toJson()
        assertNull(BackupConfig.fromJson(""))
        assertNull(BackupConfig.fromJson("not a backup"))
        assertNull(BackupConfig.fromJson("[]"))
        assertNull(BackupConfig.fromJson("{}"))
        assertNull(BackupConfig.fromJson(json.take(json.length / 2)))
        assertNull(BackupConfig.fromJson(json.replace("\"stickToEdge\": false", "\"stickToEdge\": {}")))
    }

    @Test
    fun themeFilesAreRejected() {
        assertNull(BackupConfig.fromJson(ThemeConfig().toJson()))
    }

    @Test
    fun onlySupportedVersionsAreAccepted() {
        assertNotNull(BackupConfig.fromJson(backup.toJson()))
        assertNull(BackupConfig.fromJson(backup.copy(version = BackupConfig.VERSION + 1).toJson()))
        assertNull(BackupConfig.fromJson(backup.copy(version = null).toJson()))
    }

    @Test
    fun menuItemsKeepOrderAndSkipUnknownActions() {
        val config = backup.copy(
            shortcuts = backup.shortcuts!! + BackupConfig.Shortcut(action = "FROM_THE_FUTURE") + listOf(null)
        )
        val items = config.menuItems()!!

        assertEquals(
            listOf(MenuAction.VOLUME_UP, MenuAction.LAUNCH_APP, MenuAction.LOCK_SCREEN),
            items.map { it.action }
        )
        assertEquals("com.whatsapp", items[1].packageName)
        assertEquals("WhatsApp", items[1].appTitle)
    }

    @Test
    fun appShortcutKeepsItsIntentAndIcon() {
        val shortcut = BackupConfig.Shortcut("LAUNCH_APP", "com.maps", "Home", "intent:#Intent;end", "aWNvbg==")
        val config = BackupConfig(BackupConfig.FORMAT, BackupConfig.VERSION, shortcuts = listOf(shortcut))
        val item = BackupConfig.fromJson(config.toJson())!!.menuItems()!!.single()

        assertEquals("intent:#Intent;end", item.shortcutIntent)
        assertEquals("aWNvbg==", item.shortcutIcon)
        assertEquals("Home", item.appTitle)
    }

    @Test
    fun appAndItsShortcutsHaveDifferentKeys() {
        val app = QuickBallMenuItem.createAppMenuItem("Maps", "com.maps")
        val shortcut = QuickBallMenuItem.createAppMenuItem("Home", "com.maps", shortcutIntent = "intent:#Intent;end")

        assertEquals("com.maps", app.key)
        assertEquals("intent:#Intent;end", shortcut.key)
        assertEquals("HOME", QuickBallMenuItem(MenuAction.HOME).key)
    }
}
