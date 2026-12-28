package com.pulse.messenger.arena

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ArenaStorage(context: Context) {

    private val prefs = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveMessages(messages: List<ArenaMessage>) {
        val array = JSONArray()

        messages.forEach { message ->
            array.put(
                JSONObject()
                    .put("id", message.id)
                    .put("pid", message.participantId)
                    .put("name", message.authorName)
                    .put("text", message.text)
                    .put("ts", message.timestamp)
                    .put("user", message.fromUser)
            )
        }

        prefs.edit()
            .putString(KEY_MESSAGES, array.toString())
            .apply()
    }

    fun loadMessages(): List<ArenaMessage> {
        val raw = prefs.getString(KEY_MESSAGES, null)
            ?: return emptyList()

        return try {
            val array = JSONArray(raw)

            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index)
                    ?: return@mapNotNull null

                ArenaMessage(
                    id = item.optLong("id", 0L),
                    participantId = item.optString("pid"),
                    authorName = item.optString("name"),
                    text = item.optString("text"),
                    timestamp = item.optLong("ts", 0L),
                    fromUser = item.optBoolean("user", false)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveAutonomy(settings: AutonomySettings) {
        prefs.edit()
            .putBoolean(KEY_AUT_ENABLED, settings.isEnabled)
            .putInt(KEY_AUT_CHAIN, settings.maxChainLength)
            .putLong(KEY_AUT_DELAY, settings.minDelayBetweenRepliesMs)
            .apply()
    }

    fun loadAutonomy(): AutonomySettings {
        return AutonomySettings(
            isEnabled = prefs.getBoolean(KEY_AUT_ENABLED, false),
            maxChainLength = prefs.getInt(KEY_AUT_CHAIN, 2).coerceIn(1, 5),
            minDelayBetweenRepliesMs = prefs.getLong(
                KEY_AUT_DELAY,
                5000L
            ).coerceIn(
                ArenaDefaults.MIN_DELAY_MS,
                ArenaDefaults.MAX_DELAY_MS
            )
        )
    }

    private companion object {
        const val PREFS_NAME = "arena_storage"
        const val KEY_MESSAGES = "messages"
        const val KEY_AUT_ENABLED = "autonomy_enabled"
        const val KEY_AUT_CHAIN = "autonomy_max_chain"
        const val KEY_AUT_DELAY = "autonomy_delay"
    }
}
