package com.whiteruby.customboot.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class LocalAccount(
    val username: String,
    val displayName: String,
    // Intentionally blank in the UI model. The Google email remains private in local storage.
    val email: String = "",
    val avatarUri: String = "",
    val avatarIsVideo: Boolean = false
)

data class AuthResult(val account: LocalAccount? = null, val error: String? = null)

class LocalAccountStore(context: Context) {
    private val prefs = context.getSharedPreferences("customboot-local-accounts", Context.MODE_PRIVATE)
    private val termsPrefs = context.getSharedPreferences("customboot-legal", Context.MODE_PRIVATE)

    private fun accounts(): JSONArray = JSONArray(prefs.getString("accounts", "[]") ?: "[]")
    private fun save(array: JSONArray) { prefs.edit().putString("accounts", array.toString()).apply() }
    private fun normalize(value: String) = value.trim().lowercase()

    fun hasAcceptedTerms(): Boolean = termsPrefs.getString("accepted_version", null) == TERMS_VERSION
    fun acceptTerms() { termsPrefs.edit().putString("accepted_version", TERMS_VERSION).apply() }

    fun current(): LocalAccount? {
        val username = prefs.getString("current_user", null) ?: return null
        return find(username)
    }

    fun find(identifier: String): LocalAccount? {
        val key = normalize(identifier)
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (item.optString("provider") == "google" &&
                normalize(item.optString("username")) == key) {
                return item.toAccount()
            }
        }
        return null
    }

    fun findGoogleAccount(email: String): LocalAccount? {
        val key = normalize(email)
        if (key.isBlank()) return null
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (item.optString("provider") == "google" &&
                normalize(item.optString("google_email")) == key) {
                val account = item.toAccount()
                prefs.edit().putString("current_user", account.username).apply()
                return account
            }
        }
        return null
    }

    fun registerGoogleAccount(name: String, email: String, username: String): AuthResult {
        val cleanName = name.trim().ifBlank { "Usuário Google" }
        val cleanEmail = normalize(email)
        val cleanUser = username.trim().removePrefix("@")
        if (!cleanEmail.matches(Regex("^\\S+@\\S+\\.\\S+$"))) {
            return AuthResult(error = "O Google não retornou um endereço de e-mail válido.")
        }
        if (!cleanUser.matches(Regex("^[a-zA-Z0-9_.]{3,20}$"))) {
            return AuthResult(error = "Use de 3 a 20 caracteres: letras, números, ponto ou _.")
        }

        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (item.optString("provider") == "google" &&
                normalize(item.optString("google_email")) == cleanEmail) {
                return AuthResult(error = "Esta conta Google já possui um perfil local. Entre novamente com ela.")
            }
            if (normalize(item.optString("username")) == normalize(cleanUser)) {
                return AuthResult(error = "Esse @username já está em uso neste aparelho.")
            }
        }

        val item = JSONObject()
            .put("provider", "google")
            .put("username", cleanUser)
            .put("name", cleanName)
            .put("google_email", cleanEmail)
            .put("avatar", "")
            .put("avatarVideo", false)
        list.put(item)
        save(list)
        prefs.edit().putString("current_user", cleanUser).apply()
        return AuthResult(LocalAccount(cleanUser, cleanName))
    }

    fun updateAvatar(username: String, uri: String, isVideo: Boolean) {
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == normalize(username) &&
                item.optString("provider") == "google") {
                item.put("avatar", uri).put("avatarVideo", isVideo)
                save(list)
                return
            }
        }
    }

    fun logout() { prefs.edit().remove("current_user").apply() }

    private fun JSONObject.toAccount() = LocalAccount(
        username = optString("username"),
        displayName = optString("name"),
        email = "",
        avatarUri = optString("avatar"),
        avatarIsVideo = optBoolean("avatarVideo")
    )

    companion object { private const val TERMS_VERSION = "1" }
}
