package io.github.chayanforyou.quickball.domain.models

import androidx.annotation.Keep
import androidx.annotation.StringRes
import com.google.gson.annotations.SerializedName
import io.github.chayanforyou.quickball.R

@Keep
enum class MenuStyle(
    @field:StringRes val titleRes: Int,
    val hasConnectors: Boolean = true
) {
    // Round items
    @SerializedName("BRANCH")
    BRANCH(R.string.menu_style_branch),
    @SerializedName("DIAL")
    DIAL(R.string.menu_style_dial),
    @SerializedName("BLOB")
    BLOB(R.string.menu_style_blob, hasConnectors = false),

    // Items that enclose the ball
    @SerializedName("PIE")
    PIE(R.string.menu_style_pie, hasConnectors = false),
    @SerializedName("HONEYCOMB")
    HONEYCOMB(R.string.menu_style_honeycomb, hasConnectors = false),
    @SerializedName("CYBER")
    CYBER(R.string.menu_style_cyber, hasConnectors = false),

    // One panel beside the ball
    @SerializedName("RETRO")
    RETRO(R.string.menu_style_retro, hasConnectors = false),
    @SerializedName("DOCK")
    DOCK(R.string.menu_style_dock, hasConnectors = false),
    @SerializedName("LIST")
    LIST(R.string.menu_style_list, hasConnectors = false)
}
