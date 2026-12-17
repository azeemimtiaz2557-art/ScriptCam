package com.scriptcam.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Script(
    val id: Long,
    val title: String,
    val body: String,
    val updated: Long,
)

const val DEFAULT_SCRIPT_TEXT =
    "Dream bigger. Create better. With ScriptCam, your words come to life. Speak clearly and look at the lens."

/** Scripts are kept as a JSON file in the app's private storage. */
object ScriptStore {
    private const val FILE_NAME = "scripts.json"

    fun load(context: Context): List<Script> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                Script(
                    id = item.getLong("id"),
                    title = item.getString("title"),
                    body = item.getString("body"),
                    updated = item.getLong("updated"),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, scripts: List<Script>) {
        val array = JSONArray()
        scripts.forEach { script ->
            array.put(
                JSONObject()
                    .put("id", script.id)
                    .put("title", script.title)
                    .put("body", script.body)
                    .put("updated", script.updated),
            )
        }
        File(context.filesDir, FILE_NAME).writeText(array.toString())
    }
}

/** Small saved settings (theme choice), kept between app launches. */
object AppPrefs {
    private const val NAME = "scriptcam_prefs"
    private const val KEY_THEME = "theme_choice"

    fun themeChoice(context: Context): String =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getString(KEY_THEME, "SYSTEM") ?: "SYSTEM"

    fun saveThemeChoice(context: Context, value: String) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putString(KEY_THEME, value).apply()
    }
}
