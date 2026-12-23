package io.github.chayanforyou.quickball.doki

import android.content.Context
import androidx.core.content.edit

enum class DokiHint(val key: String) {
    BUTTON("button_seen"),
    AUTO_START("auto_start_seen"),
    BATTERY("battery_seen")
}

object DokiPreference {
    private const val PREF_NAME = "quickball_doki"

    fun isSeen(context: Context, hint: DokiHint): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getBoolean(hint.key, false)
    }

    fun setSeen(context: Context, hint: DokiHint) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(hint.key, true)
        }
    }
}
