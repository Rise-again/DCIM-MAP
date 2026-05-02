package com.mapphotoapp.data

import android.content.Context

class PhotoImportConsentStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "map_photo_import_consent",
        Context.MODE_PRIVATE
    )

    fun hasImportConsent(ownerUserId: String): Boolean {
        return preferences.getBoolean(key(ownerUserId), false)
    }

    fun markImportConsented(ownerUserId: String) {
        preferences.edit().putBoolean(key(ownerUserId), true).apply()
    }

    fun clearImportConsent(ownerUserId: String) {
        preferences.edit().remove(key(ownerUserId)).apply()
    }

    private fun key(ownerUserId: String): String {
        return "import_consent_$ownerUserId"
    }
}
