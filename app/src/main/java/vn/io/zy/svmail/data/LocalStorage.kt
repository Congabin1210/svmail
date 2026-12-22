package vn.io.zy.svmail.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import vn.io.zy.svmail.model.ActiveMail

class LocalStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "svmail_prefs"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_BASE_URL = "base_url"
        const val DEFAULT_BASE_URL = SvMailApi.PUBLIC_BASE_URL
        private const val KEY_ACTIVE_MAIL = "active_mail"
        private const val KEY_HISTORY = "mail_history"
        private const val MAX_HISTORY = 20
    }

    fun getApiKey(): String = prefs.getString(KEY_API_KEY, "").orEmpty()

    fun getBaseUrl(): String =
        prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL).orEmpty().ifBlank { DEFAULT_BASE_URL }

    fun saveBaseUrl(baseUrl: String) {
        prefs.edit().putString(KEY_BASE_URL, baseUrl.trim().trimEnd('/')).apply()
    }


    fun saveApiKey(apiKey: String) {
        prefs.edit().putString(KEY_API_KEY, apiKey.trim()).apply()
    }

    fun getActiveMail(): ActiveMail? {
        val raw = prefs.getString(KEY_ACTIVE_MAIL, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            ActiveMail(
                email = obj.optString("email"),
                name = obj.optString("name"),
                token = obj.optString("token"),
                domain = obj.optString("domain"),
                rentedAt = obj.optLong("rentedAt", 0L)
            ).takeIf { it.email.isNotBlank() && it.token.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun saveActiveMail(mail: ActiveMail?) {
        val editor = prefs.edit()
        if (mail == null) {
            editor.remove(KEY_ACTIVE_MAIL)
        } else {
            val obj = JSONObject().apply {
                put("email", mail.email)
                put("name", mail.name)
                put("token", mail.token)
                put("domain", mail.domain)
                put("rentedAt", mail.rentedAt)
            }
            editor.putString(KEY_ACTIVE_MAIL, obj.toString())
        }
        editor.apply()

        if (mail != null) {
            addToHistory(mail)
        }
    }

    fun getHistory(): List<ActiveMail> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<ActiveMail>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    ActiveMail(
                        email = obj.optString("email"),
                        name = obj.optString("name"),
                        token = obj.optString("token"),
                        domain = obj.optString("domain"),
                        rentedAt = obj.optLong("rentedAt", 0L)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun addToHistory(mail: ActiveMail) {
        val current = getHistory().filterNot { it.token == mail.token }.toMutableList()
        current.add(0, mail)
        val trimmed = current.take(MAX_HISTORY)
        val array = JSONArray()
        trimmed.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("email", item.email)
                    put("name", item.name)
                    put("token", item.token)
                    put("domain", item.domain)
                    put("rentedAt", item.rentedAt)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }
}
