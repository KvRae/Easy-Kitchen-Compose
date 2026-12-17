package com.kvrae.easykitchen.presentation.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.kvrae.easykitchen.data.remote.dto.MealDetail
import com.kvrae.easykitchen.domain.util.RecipeShareText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Builds the recipe card image and opens the system share sheet. Falls back to text only. */
object RecipeSharer {

    private const val DIR = "shares"

    suspend fun share(context: Context, meal: MealDetail, facts: List<String>) {
        val text = RecipeShareText.message(meal, facts)
        val uri = runCatching {
            val photo = loadPhoto(context, meal.image)
            withContext(Dispatchers.Default) {
                val card = ShareCardRenderer.render(RecipeShareText.card(meal, facts), photo)
                withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, DIR).apply { mkdirs() }
                    // One file, overwritten each time, so the cache never grows.
                    val file = File(dir, "recipe.png")
                    file.outputStream().use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    card.recycle()
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            }
        }.onFailure { Log.w("RecipeSharer", "Card image failed, sharing text only", it) }.getOrNull()

        val send = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_SUBJECT, meal.name.orEmpty())
            putExtra(Intent.EXTRA_TEXT, text)
            if (uri != null) {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = android.content.ClipData.newRawUri(null, uri)
            } else {
                type = "text/plain"
            }
        }
        context.startActivity(Intent.createChooser(send, "Share recipe").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private suspend fun loadPhoto(context: Context, url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false) // software bitmap so Canvas can draw it
            .size(1080)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return null
        return (result.drawable as? BitmapDrawable)?.bitmap
    }
}
