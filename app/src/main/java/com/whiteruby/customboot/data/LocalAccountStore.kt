package com.whiteruby.customboot

import com.whiteruby.customboot.model.AuthPage
import com.whiteruby.customboot.model.ExamplePost
import com.whiteruby.customboot.model.Step
import com.whiteruby.customboot.model.Tab
import com.whiteruby.customboot.ui.theme.Brand
import com.whiteruby.customboot.ui.theme.Lavender
import com.whiteruby.customboot.ui.theme.LavenderSoft
import com.whiteruby.customboot.ui.theme.Mint
import com.whiteruby.customboot.ui.theme.Orange
import com.whiteruby.customboot.ui.theme.CanvasLight
import com.whiteruby.customboot.ui.theme.CanvasDark
import com.whiteruby.customboot.ui.theme.SurfaceDark
import com.whiteruby.customboot.ui.theme.LocalReduceMotion

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccount(
    val username: String,
    val displayName: String,
    val email: String,
    val avatarUri: String = "",
    val avatarIsVideo: Boolean = false
)

data class AuthResult(val account: LocalAccount? = null, val error: String? = null)

class LocalAccountStore(context: Context) {
    private val prefs = context.getSharedPreferences("customboot-local-accounts", Context.MODE_PRIVATE)
    private fun accounts(): JSONArray = JSONArray(prefs.getString("accounts", "[]") ?: "[]")
    private fun save(array: JSONArray) { prefs.edit().putString("accounts", array.toString()).apply() }
    private fun normalize(value: String) = value.trim().lowercase()

    fun current(): LocalAccount? {
        val username = prefs.getString("current_user", null) ?: return null
        return find(username)
    }

    fun find(identifier: String): LocalAccount? {
        val key = normalize(identifier)
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == key || normalize(item.optString("email")) == key) {
                return LocalAccount(item.optString("username"), item.optString("name"), item.optString("email"),
                    item.optString("avatar"), item.optBoolean("avatarVideo"))
            }
        }
        return null
    }

    fun register(name: String, username: String, email: String, password: String): AuthResult {
        val cleanName = name.trim()
        val cleanUser = username.trim()
        val cleanEmail = normalize(email)
        if (cleanName.isBlank()) return AuthResult(error = "Informe seu nome.")
        if (!cleanUser.matches(Regex("^[a-zA-Z0-9_.]{3,20}$"))) return AuthResult(error = "Username: use 3 a 20 caracteres (letras, números, ponto ou _).")
        if (!cleanEmail.matches(Regex("^\\S+@\\S+\\.\\S+$"))) return AuthResult(error = "E-mail inválido.")
        if (password.length < 8) return AuthResult(error = "A senha precisa ter pelo menos 8 caracteres.")
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == normalize(cleanUser)) return AuthResult(error = "Esse username já está em uso.")
            if (normalize(item.optString("email")) == cleanEmail) return AuthResult(error = "Já existe uma conta com esse e-mail.")
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPassword(password, salt)
        val item = JSONObject().put("username", cleanUser).put("name", cleanName).put("email", cleanEmail)
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            .put("avatar", "").put("avatarVideo", false)
        list.put(item); save(list); prefs.edit().putString("current_user", cleanUser).apply()
        return AuthResult(LocalAccount(cleanUser, cleanName, cleanEmail))
    }

    fun login(identifier: String, password: String): AuthResult {
        val key = normalize(identifier)
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == key || normalize(item.optString("email")) == key) {
                if (item.optString("provider") == "google-demo" || item.optString("salt").isBlank() || item.optString("hash").isBlank()) {
                    return AuthResult(error = "Esta conta foi criada pelo acesso Google demonstrativo e não possui senha local. Entre pelo fluxo demonstrativo do Google.")
                }
                val salt = Base64.decode(item.optString("salt"), Base64.NO_WRAP)
                val expected = Base64.decode(item.optString("hash"), Base64.NO_WRAP)
                val actual = hashPassword(password, salt)
                if (!java.security.MessageDigest.isEqual(expected, actual)) return AuthResult(error = "Senha incorreta.")
                val account = LocalAccount(item.optString("username"), item.optString("name"), item.optString("email"),
                    item.optString("avatar"), item.optBoolean("avatarVideo"))
                prefs.edit().putString("current_user", account.username).apply()
                return AuthResult(account)
            }
        }
        return AuthResult(error = "Conta não encontrada.")
    }

    fun registerGoogleDemo(name: String, email: String, username: String): AuthResult {
        val cleanEmail = normalize(email)
        val cleanUser = username.trim()
        if (name.isBlank() || !cleanEmail.matches(Regex("^\\S+@\\S+\\.\\S+$"))) return AuthResult(error = "Preencha nome e e-mail válidos.")
        if (!cleanUser.matches(Regex("^[a-zA-Z0-9_.]{3,20}$"))) return AuthResult(error = "Username: use 3 a 20 caracteres.")
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("email")) == cleanEmail && item.optString("provider") == "google-demo") {
                val existing = LocalAccount(item.optString("username"), item.optString("name"), item.optString("email"), item.optString("avatar"), item.optBoolean("avatarVideo"))
                prefs.edit().putString("current_user", existing.username).apply()
                return AuthResult(existing)
            }
            if (normalize(item.optString("username")) == normalize(cleanUser)) return AuthResult(error = "Esse username já está em uso.")
            if (normalize(item.optString("email")) == cleanEmail) return AuthResult(error = "Já existe uma conta com esse e-mail.")
        }
        val item = JSONObject().put("username", cleanUser).put("name", name.trim()).put("email", cleanEmail)
            .put("salt", "").put("hash", "").put("avatar", "").put("avatarVideo", false).put("provider", "google-demo")
        list.put(item); save(list); prefs.edit().putString("current_user", cleanUser).apply()
        return AuthResult(LocalAccount(cleanUser, name.trim(), cleanEmail))
    }

    fun updateAvatar(username: String, uri: String, isVideo: Boolean) {
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == normalize(username)) {
                item.put("avatar", uri).put("avatarVideo", isVideo); save(list); return
            }
        }
    }

    fun logout() { prefs.edit().remove("current_user").apply() }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
}
