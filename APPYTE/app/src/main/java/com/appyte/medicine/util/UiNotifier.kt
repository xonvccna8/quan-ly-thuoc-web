package com.appyte.medicine.util

import android.view.View
import androidx.core.content.ContextCompat
import com.appyte.medicine.R
import com.google.android.material.snackbar.Snackbar

object UiNotifier {

    fun info(anchor: View, message: String) {
        show(anchor, message, ContextCompat.getColor(anchor.context, R.color.primary_variant))
    }

    fun success(anchor: View, message: String) {
        show(anchor, message, ContextCompat.getColor(anchor.context, R.color.status_valid))
    }

    fun error(anchor: View, message: String) {
        show(anchor, message, ContextCompat.getColor(anchor.context, R.color.status_expired))
    }

    private fun show(anchor: View, message: String, bgColor: Int) {
        Snackbar.make(anchor, message, Snackbar.LENGTH_LONG).apply {
            setBackgroundTint(bgColor)
            setTextColor(ContextCompat.getColor(anchor.context, R.color.white))
        }.show()
    }
}

