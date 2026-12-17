package com.kvrae.easykitchen.utils

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.kvrae.easykitchen.R

fun openYoutube(
    uri: String,
    context: Context,
    errorText: String? = null
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.setPackage("com.google.android.youtube")
        context.startActivity(intent)
    } catch (_: Exception) {
        // No YouTube app: fall back to the browser.
        openUrl(uri, context, errorText)
    }
}


fun openUrl(
    uri: String,
    context: Context,
    errorText: String? = null
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            errorText ?: context.getString(R.string.shell_browser_missing),
            Toast.LENGTH_SHORT
        ).show()
    }
}

