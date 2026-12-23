package io.github.chayanforyou.quickball.domain.models

import android.content.ComponentName
import android.graphics.drawable.Drawable

data class ShortcutApp(
    val packageName: String,
    val appName: String,
    val icon: Drawable,
    val shortcuts: List<AppShortcut>
)

// Either ready to use with an intent, or set up by the user in the creator screen of the app
data class AppShortcut(
    val title: String,
    val icon: Drawable?,
    val intentUri: String? = null,
    val creator: ComponentName? = null
)
