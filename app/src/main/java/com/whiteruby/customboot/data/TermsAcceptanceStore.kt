package com.whiteruby.customboot.data

import android.content.Context

class TermsAcceptanceStore(context: Context) {
    private val preferences = context.getSharedPreferences("customboot-legal", Context.MODE_PRIVATE)

    fun hasAcceptedTerms(): Boolean =
        preferences.getString("accepted_version", null) == TERMS_VERSION

    fun acceptTerms() {
        preferences.edit().putString("accepted_version", TERMS_VERSION).apply()
    }

    companion object {
        private const val TERMS_VERSION = "2"
    }
}
