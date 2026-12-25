package com.whiteruby.customboot.data
import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccount(val username: String, val displayName: String, val email: String = "",
    val avatarUri: String = "", val avatarIsVideo: Boolean = false)
data class AuthResult(val account: LocalAccount? = null, val error: String? = null)

class LocalAccountStore(context: Context) {
    private val prefs = context.getSharedPreferences("customboot-local-accounts", Context.MODE_PRIVATE)
    private val termsPrefs = context.getSharedPreferences("customboot-legal", Context.MODE_PRIVATE)
    private fun accounts() = JSONArray(prefs.getString("accounts", "[]") ?: "[]")
    private fun save(array: JSONArray) { prefs.edit().putString("accounts", array.toString()).apply() }
    private fun normalize(value: String) = value.trim().lowercase()
    fun hasAcceptedTerms() = termsPrefs.getString("accepted_version", null) == TERMS_VERSION
    fun acceptTerms() { termsPrefs.edit().putString("accepted_version", TERMS_VERSION).apply() }
    fun current(): LocalAccount? = prefs.getString("current_user", null)?.let { find(it) }

    fun find(identifier: String): LocalAccount? {
        val key = normalize(identifier).removePrefix("@")
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == key || normalize(item.optString("email")) == key ||
                normalize(item.optString("google_email")) == key) return item.toAccount()
        }
        return null
    }

    fun login(identifier: String, password: String): AuthResult {
        if (!hasAcceptedTerms()) return AuthResult(error = "Leia e aceite os termos antes de entrar.")
        if (identifier.isBlank() || password.isEmpty()) return AuthResult(error = "Preencha usuário/Gmail e senha.")
        val key = normalize(identifier).removePrefix("@")
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == key || normalize(item.optString("email")) == key) {
                val salt = decode(item.optString("password_salt"))
                val expected = decode(item.optString("password_hash"))
                if (salt.isEmpty() || expected.isEmpty()) return AuthResult(error = "Esta conta não possui senha local. Use o Google.")
                if (!MessageDigest.isEqual(expected, hashPassword(password, salt)))
                    return AuthResult(error = "Usuário/Gmail ou senha incorretos.")
                val account = item.toAccount()
                prefs.edit().putString("current_user", account.username).apply()
                return AuthResult(account)
            }
        }
        return AuthResult(error = "Usuário/Gmail ou senha incorretos.")
    }

    fun registerAccount(name: String, username: String, email: String, password: String, confirmation: String): AuthResult {
        if (!hasAcceptedTerms()) return AuthResult(error = "Leia e aceite os termos antes de criar uma conta.")
        val cleanName = name.trim()
        val cleanUser = username.trim().removePrefix("@")
        val cleanEmail = normalize(email)
        if (cleanName.isBlank() || cleanName.length > 50) return AuthResult(error = "Informe um nome de exibição válido.")
        if (!cleanUser.matches(Regex("^[a-zA-Z0-9_.]{3,20}$"))) return AuthResult(error = "Use de 3 a 20 caracteres no usuário.")
        if (!cleanEmail.matches(Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) return AuthResult(error = "Informe um e-mail válido.")
        if (password.length < 8) return AuthResult(error = "A senha precisa ter pelo menos 8 caracteres.")
        if (password != confirmation) return AuthResult(error = "As senhas não coincidem.")
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("username")) == normalize(cleanUser)) return AuthResult(error = "Esse nome de usuário já está em uso neste aparelho.")
            if (normalize(item.optString("email")) == cleanEmail || normalize(item.optString("google_email")) == cleanEmail)
                return AuthResult(error = "Esse e-mail já está vinculado a uma conta neste aparelho.")
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val item = JSONObject().put("provider", "password").put("username", cleanUser).put("name", cleanName)
            .put("email", cleanEmail).put("password_salt", encode(salt))
            .put("password_hash", encode(hashPassword(password, salt))).put("avatar", "").put("avatarVideo", false)
        list.put(item); save(list)
        prefs.edit().putString("current_user", cleanUser).apply()
        return AuthResult(LocalAccount(cleanUser, cleanName))
    }

    fun findGoogleAccount(email: String): LocalAccount? {
        val key = normalize(email)
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (key.isNotBlank() && (normalize(item.optString("email")) == key ||
                normalize(item.optString("google_email")) == key)) {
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
        if (!cleanEmail.matches(Regex("^\\S+@\\S+\\.\\S+$"))) return AuthResult(error = "E-mail Google inválido.")
        if (!cleanUser.matches(Regex("^[a-zA-Z0-9_.]{3,20}$"))) return AuthResult(error = "Nome de usuário inválido.")
        val list = accounts()
        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            if (normalize(item.optString("email")) == cleanEmail || normalize(item.optString("google_email")) == cleanEmail)
                return AuthResult(error = "Esse e-mail já está vinculado a uma conta.")
            if (normalize(item.optString("username")) == normalize(cleanUser)) return AuthResult(error = "Esse usuário já está em uso.")
        }
        list.put(JSONObject().put("provider", "google").put("username", cleanUser).put("name", cleanName)
            .put("google_email", cleanEmail).put("avatar", "").put("avatarVideo", false))
        save(list); prefs.edit().putString("current_user", cleanUser).apply()
        return AuthResult(LocalAccount(cleanUser, cleanName))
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
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
    private fun encode(value: ByteArray) = Base64.encodeToString(value, Base64.NO_WRAP)
    private fun decode(value: String): ByteArray = try { Base64.decode(value, Base64.NO_WRAP) } catch (_: Exception) { ByteArray(0) }
    private fun JSONObject.toAccount() = LocalAccount(optString("username"), optString("name"), "",
        optString("avatar"), optBoolean("avatarVideo"))
    companion object { private const val TERMS_VERSION = "2"; private const val PBKDF2_ITERATIONS = 210_000; private const val HASH_BITS = 256 }
}
