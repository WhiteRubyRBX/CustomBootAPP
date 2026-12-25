package com.whiteruby.customboot.data

import android.content.Context

class LocalAccountStore(context: Context) {
    private val termsPrefs = context.getSharedPreferences("customboot-legal", Context.MODE_PRIVATE)

    fun hasAcceptedTerms(): Boolean =
        termsPrefs.getString("accepted_version", null) == TERMS_VERSION

    fun acceptTerms() {
        termsPrefs.edit().putString("accepted_version", TERMS_VERSION).apply()
    }

    companion object {
        private const val TERMS_VERSION = "2"
    }
}
