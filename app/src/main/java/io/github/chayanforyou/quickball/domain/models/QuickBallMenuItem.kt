package io.github.chayanforyou.quickball.domain.models

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.google.gson.annotations.SerializedName

@Keep
data class QuickBallMenuItem(
    @SerializedName("action")
    val action: MenuAction = MenuAction.LAUNCH_APP,
    @SerializedName("isSelected")
    val isSelected: Boolean = false,
    @SerializedName("packageName")
    val packageName: String? = null,
    @SerializedName("appTitle")
    val appTitle: String? = null,
    // Set for a shortcut of the app, which opens this instead of the app itself
    @SerializedName("shortcutIntent")
    val shortcutIntent: String? = null,
    // PNG in Base64, null to use the app icon
    @SerializedName("shortcutIcon")
    val shortcutIcon: String? = null
) {
    // The menu shows each item only once
    val key: String
        get() = shortcutIntent ?: packageName ?: action.name

    val iconRes: Int
        @DrawableRes get() = action.iconRes

    val titleRes: Int
        @StringRes get() = action.titleRes

    companion object {
        private val NOT_IN_MENU = setOf(MenuAction.LAUNCH_APP, MenuAction.OPEN_MENU, MenuAction.NONE)

        fun getAllMenuItems(): List<QuickBallMenuItem> {
            return MenuAction.entries
                .filter { it !in NOT_IN_MENU }
                .map { QuickBallMenuItem(action = it) }
        }

        fun getMenuItemByAction(action: MenuAction): QuickBallMenuItem? {
            if (action in NOT_IN_MENU) return null
            return QuickBallMenuItem(action = action)
        }

        fun createAppMenuItem(
            appName: String,
            packageName: String,
            shortcutIntent: String? = null,
            shortcutIcon: String? = null
        ): QuickBallMenuItem {
            return QuickBallMenuItem(
                action = MenuAction.LAUNCH_APP,
                packageName = packageName,
                appTitle = appName,
                shortcutIntent = shortcutIntent,
                shortcutIcon = shortcutIcon
            )
        }
    }

    fun getTitle(context: Context): String {
        return appTitle ?: if (titleRes != 0) {
            try {
                context.getString(titleRes)
            } catch (_: Exception) {
                ""
            }
        } else ""
    }
}

