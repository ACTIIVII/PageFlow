package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DocumentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "oqib_ber_prefs")

data class StoredPreferences(
    val userName: String = "Mehmon",
    val goalMinutes: Int = 30,
    val readMinutes: Int = 25,
    val restMinutes: Int = 5,
    val sceneIndex: Int = 0,
    val themePreference: Int = 0,
    val languageCode: String = "uz",
    val speechRate: Float = 1.0f,
    val daysSeconds: Map<String, Int> = emptyMap(),
)

data class StoredLibrary(
    val documents: List<DocumentItem> = emptyList(),
    val activeDocumentId: String? = null,
    val activeSentenceIndex: Int = 0,
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val GOAL_MIN = intPreferencesKey("goal_minutes")
        val READ_MIN = intPreferencesKey("read_minutes")
        val REST_MIN = intPreferencesKey("rest_minutes")
        val SCENE_INDEX = intPreferencesKey("scene_index")
        val THEME_PREF = intPreferencesKey("theme_preference")
        val LANG_CODE = stringPreferencesKey("language_code")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val DAYS_JSON = stringPreferencesKey("days_json")
    }

    val preferencesFlow: Flow<StoredPreferences> = context.dataStore.data.map { prefs ->
        StoredPreferences(
            userName = prefs[Keys.USER_NAME] ?: "Mehmon",
            goalMinutes = (prefs[Keys.GOAL_MIN] ?: 30).coerceIn(5, 600),
            readMinutes = (prefs[Keys.READ_MIN] ?: 25).coerceIn(1, 120),
            restMinutes = (prefs[Keys.REST_MIN] ?: 5).coerceIn(1, 60),
            sceneIndex = (prefs[Keys.SCENE_INDEX] ?: 0).coerceIn(0, 2),
            themePreference = (prefs[Keys.THEME_PREF] ?: 0).coerceIn(0, 2),
            languageCode = prefs[Keys.LANG_CODE] ?: "uz",
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            daysSeconds = parseDaysJson(prefs[Keys.DAYS_JSON]),
        )
    }

    suspend fun updateUserName(name: String) {
        val cleaned = name.trim().take(24).ifEmpty { "Mehmon" }
        context.dataStore.edit { it[Keys.USER_NAME] = cleaned }
    }

    suspend fun updateTimerSettings(readMin: Int, restMin: Int, goalMin: Int, themePref: Int) {
        context.dataStore.edit {
            it[Keys.READ_MIN] = readMin.coerceIn(1, 120)
            it[Keys.REST_MIN] = restMin.coerceIn(1, 60)
            it[Keys.GOAL_MIN] = goalMin.coerceIn(5, 600)
            it[Keys.THEME_PREF] = themePref.coerceIn(0, 2)
        }
    }

    suspend fun updateScene(sceneIndex: Int) {
        context.dataStore.edit { it[Keys.SCENE_INDEX] = sceneIndex.coerceIn(0, 2) }
    }

    suspend fun updateLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANG_CODE] = code }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate }
    }

    suspend fun saveDaysSeconds(days: Map<String, Int>) {
        val json = JSONObject().apply {
            days.forEach { (k, v) -> put(k, v) }
        }.toString()
        context.dataStore.edit { it[Keys.DAYS_JSON] = json }
    }

    suspend fun loadLibrary(): StoredLibrary = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, "library.json")
            if (!file.exists()) return@runCatching StoredLibrary()
            val root = JSONObject(file.readText())
            val docsArray = root.optJSONArray("documents") ?: JSONArray()
            val docs = buildList {
                for (i in 0 until docsArray.length()) {
                    val item = docsArray.getJSONObject(i)
                    val id = item.optString("id")
                    val name = item.optString("name")
                    val text = item.optString("text")
                    if (id.isNotBlank() && name.isNotBlank() && text.isNotBlank()) {
                        add(
                            DocumentItem(
                                id = id,
                                name = name,
                                text = text,
                                sentences = DocumentExtractor.splitSentences(text),
                            )
                        )
                    }
                }
            }
            val activeId = root.optString("activeId").takeIf { it.isNotBlank() }
            val activeIdx = root.optInt("activeIndex", 0)
            StoredLibrary(docs, activeId, activeIdx)
        }.getOrDefault(StoredLibrary())
    }

    suspend fun saveLibrary(
        documents: List<DocumentItem>,
        activeDocumentId: String?,
        activeSentenceIndex: Int,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val docsArray = JSONArray()
            documents.forEach { doc ->
                docsArray.put(
                    JSONObject().apply {
                        put("id", doc.id)
                        put("name", doc.name)
                        put("text", doc.text)
                    }
                )
            }
            val root = JSONObject().apply {
                put("documents", docsArray)
                put("activeId", activeDocumentId ?: "")
                put("activeIndex", activeSentenceIndex)
            }
            File(context.filesDir, "library.json").writeText(root.toString())
        }
    }

    private fun parseDaysJson(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optInt(key, 0))
                }
            }
        }.getOrDefault(emptyMap())
    }
}
