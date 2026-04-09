package com.appyte.medicine.ui.pharmacist

import android.content.Context

object PharmacistModeManager {
    const val MODE_SERVICE = "SERVICE"
    const val MODE_BHYT = "BHYT"

    private const val PREF_NAME = "pharmacist_mode_pref"
    private const val KEY_MODE = "selected_mode"

    fun saveMode(context: Context, mode: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, mode)
            .apply()
    }

    fun getMode(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MODE, MODE_SERVICE)
            .orEmpty()
            .ifBlank { MODE_SERVICE }
    }

    fun hasModeSelected(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).contains(KEY_MODE)
    }

    fun isBHYT(context: Context): Boolean = getMode(context) == MODE_BHYT
}

