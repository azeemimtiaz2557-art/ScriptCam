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

/** Teleprompter speed and font size choices, shared by Settings and the recording screen. */
val SPEED_STEPS = listOf(0.5f, 1f, 1.5f, 2f, 3f, 4f)
val FONT_STEPS = listOf(16, 20, 26, 32)
val TEXT_COLOR_NAMES = listOf("Default", "Yellow", "Light Blue", "Green")

/** Video quality choices. Index matches VIDEO_QUALITY_NAMES. */
val VIDEO_QUALITY_NAMES = listOf("HD 720p", "Full HD 1080p (default)", "4K (if supported)")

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

/** Keys for saved settings. */
object PrefKeys {
    const val THEME = "theme_choice"
    const val FRONT = "default_front_camera"
    const val MIC = "default_mic_on"
    const val MIRROR = "default_mirror"
    const val SPEED = "default_speed_index"
    const val FONT = "default_font_index"
    const val FHD = "video_full_hd"
    const val QUALITY = "video_quality_index"
    const val TEXT_COLOR = "default_text_color"
    const val ONBOARDED = "onboarding_done"
}

/** Saved settings that stay between app launches. */
object AppPrefs {
    private const val NAME = "scriptcam_prefs"

    private fun prefs(context: Context) = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun bool(context: Context, key: String, default: Boolean): Boolean =
        prefs(context).getBoolean(key, default)

    fun setBool(context: Context, key: String, value: Boolean) {
        prefs(context).edit().putBoolean(key, value).apply()
    }

    fun int(context: Context, key: String, default: Int): Int =
        prefs(context).getInt(key, default)

    fun setInt(context: Context, key: String, value: Int) {
        prefs(context).edit().putInt(key, value).apply()
    }

    fun string(context: Context, key: String, default: String): String =
        prefs(context).getString(key, default) ?: default

    fun setString(context: Context, key: String, value: String) {
        prefs(context).edit().putString(key, value).apply()
    }
}
