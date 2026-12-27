package com.kvrae.easykitchen.utils

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.presentation.miscellaneous.kit.AppSnackbar

fun openYoutube(
    uri: String,
    context: Context,
    snackbar: AppSnackbar,
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.setPackage("com.google.android.youtube")
        context.startActivity(intent)
    } catch (_: Exception) {
        // No YouTube app: fall back to the browser.
        openUrl(uri, context, snackbar)
    }
}


fun openUrl(
    uri: String,
    context: Context,
    snackbar: AppSnackbar,
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        snackbar.show(context.getString(R.string.shell_browser_missing))
    }
}

