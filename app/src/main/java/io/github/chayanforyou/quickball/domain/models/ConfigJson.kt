package io.github.chayanforyou.quickball.domain.models

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException

/**
 * JSON reading and writing shared by the theme and backup files.
 */
internal object ConfigJson {
    val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    /**
     * Returns null if the JSON is damaged or does not fit [T].
     */
    inline fun <reified T> parse(json: String): T? {
        return try {
            gson.fromJson(json, T::class.java)
        } catch (_: JsonParseException) {
            null
        }
    }
}
