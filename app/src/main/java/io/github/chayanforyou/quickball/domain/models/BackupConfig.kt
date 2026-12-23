package io.github.chayanforyou.quickball.domain.models

data class BackupConfig(
    val format: String?,
    val version: Int?,
    val language: String? = null,
    val theme: ThemeConfig? = null,
    val shortcuts: List<Shortcut?>? = null,
    val gestures: Gestures? = null,
    val haptics: Haptics? = null,
    val behavior: Behavior? = null,
    val position: Position? = null
) {

    data class Shortcut(
        val action: String? = null,
        val packageName: String? = null,
        val appTitle: String? = null,
        val intent: String? = null,
        val icon: String? = null
    )

    data class Gestures(
        val enabled: Boolean? = null,
        val singleTap: String? = null,
        val doubleTap: String? = null,
        val tripleTap: String? = null,
        val longPress: String? = null,
        val swipeUp: String? = null,
        val swipeDown: String? = null
    )

    data class Haptics(
        val enabled: Boolean? = null,
        val intensity: String? = null
    )

    data class Behavior(
        val stickToEdge: Boolean? = null,
        val lockBallPosition: Boolean? = null,
        val showOnLockScreen: Boolean? = null,
        val hideOnLandscape: Boolean? = null,
        val autoHideApps: List<String?>? = null
    )

    data class Position(
        val portrait: Edge? = null,
        val landscape: Edge? = null
    )

    data class Edge(
        val onRight: Boolean? = null,
        val yFraction: Float? = null
    )

    fun toJson(): String = ConfigJson.gson.toJson(this)

    /**
     * Shortcuts this app version knows, in their saved order. Null if the backup has none.
     */
    fun menuItems(): List<QuickBallMenuItem>? {
        return shortcuts?.mapNotNull { shortcut ->
            if (shortcut?.packageName != null) {
                QuickBallMenuItem.createAppMenuItem(
                    appName = shortcut.appTitle ?: shortcut.packageName,
                    packageName = shortcut.packageName,
                    shortcutIntent = shortcut.intent,
                    shortcutIcon = shortcut.icon
                )
            } else {
                MenuAction.fromName(shortcut?.action)?.let { QuickBallMenuItem.getMenuItemByAction(it) }
            }
        }
    }

    companion object {
        const val FORMAT = "quickball-backup"
        const val VERSION = 1

        /**
         * Returns null for damaged files, other file types and backups from a newer format version.
         */
        fun fromJson(json: String): BackupConfig? {
            return ConfigJson.parse<BackupConfig>(json)?.takeIf { it.format == FORMAT && it.version in 1..VERSION }
        }
    }
}
