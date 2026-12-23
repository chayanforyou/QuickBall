package io.github.chayanforyou.quickball.domain.models

data class ThemeConfig(
    val format: String? = FORMAT,
    val version: Int? = VERSION,
    val ball: Ball? = null,
    val menu: Menu? = null,
    val connector: Connector? = null,
    val pill: Pill? = null,
    val toast: Toast? = null
) {

    data class Border(
        val enabled: Boolean? = null,
        val color: String? = null,
        val width: Float? = null
    )

    data class Ball(
        val color: String? = null,
        val iconColor: String? = null,
        val size: Float? = null,
        val border: Border? = null
    )

    data class Menu(
        val style: String? = null,
        val dialPeek: Boolean? = null,
        val color: String? = null,
        val iconColor: String? = null,
        val size: Float? = null,
        val iconSize: Float? = null,
        val radius: Float? = null,
        val border: Border? = null
    )

    data class Connector(
        val style: String? = null,
        val color: String? = null,
        val width: Float? = null
    )

    data class Pill(
        val color: String? = null,
        val height: Float? = null,
        val thickness: Float? = null,
        val touchWidth: Float? = null
    )

    data class Toast(
        val backgroundColor: String? = null,
        val textColor: String? = null
    )

    fun toJson(): String = ConfigJson.gson.toJson(this)

    companion object {
        const val FORMAT = "quickball-theme"
        const val VERSION = 1

        fun fromJson(json: String): ThemeConfig? {
            return ConfigJson.parse<ThemeConfig>(json)?.takeIf { it.format == FORMAT }
        }

        fun Int.toHex(): String = "#%08X".format(this)

        fun parseColor(hex: String?): Int? {
            val digits = hex?.trim()?.removePrefix("#") ?: return null
            val value = digits.toLongOrNull(16) ?: return null
            return when (digits.length) {
                8 -> value.toInt()
                6 -> (0xFF000000 or value).toInt()
                else -> null
            }
        }
    }
}
