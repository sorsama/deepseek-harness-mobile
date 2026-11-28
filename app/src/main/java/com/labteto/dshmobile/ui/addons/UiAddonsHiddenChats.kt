package com.labteto.dshmobile.ui.addons

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/**
 * The chats the reader hid add-ons in, kept on the device ([uiAddonsChatKey]: one host's session).
 *
 * Hiding is the way out when an add-on sits on something in the chat the reader needs: the hold
 * menu on the add-on, or the switch in the chat's Details. It is remembered, so a chat where the pet
 * keeps getting in the way stays clear, and it is per chat, so the other chats keep their add-ons.
 * At most [UI_ADDONS_HIDDEN_CAP] chats are kept, the oldest marks going first.
 *
 * One per process ([of]), so every activity's layer and the Details panel see the same marks at once.
 */
internal class UiAddonsHiddenChats private constructor(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val _keys = MutableStateFlow(read())

    /** The hidden chats' keys, oldest first. */
    val keys: StateFlow<List<String>> = _keys.asStateFlow()

    fun isHidden(hostKey: String, sessionId: String): Boolean = uiAddonsChatKey(hostKey, sessionId) in _keys.value

    fun setHidden(hostKey: String, sessionId: String, hidden: Boolean) {
        val next = uiAddonsHiddenAfter(_keys.value, uiAddonsChatKey(hostKey, sessionId), hidden)
        if (next == _keys.value) return
        _keys.value = next
        prefs.edit { putString(KEY, JSONArray(next).toString()) }
    }

    private fun read(): List<String> = runCatching {
        val array = JSONArray(prefs.getString(KEY, null) ?: return emptyList())
        (0 until array.length()).mapNotNull { array.optString(it).takeIf { key -> key.isNotEmpty() } }
    }.getOrDefault(emptyList())

    companion object {
        private const val FILE = "ui-addons-hidden"
        private const val KEY = "chats"

        @Volatile private var instance: UiAddonsHiddenChats? = null

        fun of(context: Context): UiAddonsHiddenChats =
            instance ?: synchronized(this) { instance ?: UiAddonsHiddenChats(context).also { instance = it } }
    }
}
