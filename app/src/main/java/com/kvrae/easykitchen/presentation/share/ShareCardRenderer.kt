package com.kvrae.easykitchen.presentation.share

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.kvrae.easykitchen.domain.util.ShareCardContent
import com.kvrae.easykitchen.domain.util.ShareLabels

/** Draws a 1080×1350 (4:5, feed-friendly) recipe card with plain Canvas calls; no view on screen needed. */
object ShareCardRenderer {

    const val WIDTH = 1080
    const val HEIGHT = 1350
    private const val PHOTO_HEIGHT = 620f
    private const val PAD = 72f

    private const val TOMATO = 0xFFE4572E.toInt()
    private const val CREAM = 0xFFFFF4E0.toInt()
    private const val INK = 0xFF2B1A12.toInt()
    private const val MUTED = 0xFF7A6455.toInt()
    private const val SAFFRON = 0xFFF2A541.toInt()

    fun render(content: ShareCardContent, photo: Bitmap?, labels: ShareLabels = ShareLabels()): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(CREAM)

        drawPhoto(c, photo)

        var y = PHOTO_HEIGHT + 56f
        val textWidth = (WIDTH - 2 * PAD).toInt()

        content.subtitle?.let {
            val p = text(30f, TOMATO, bold = true).apply { letterSpacing = 0.08f }
            c.drawText(TextUtils.ellipsize(it.uppercase(), p, textWidth.toFloat(), TextUtils.TruncateAt.END).toString(), PAD, y + 30f, p)
            y += 56f
        }

        val title = StaticLayout.Builder.obtain(content.title, 0, content.title.length, text(64f, INK, bold = true), textWidth)
            .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).setLineSpacing(0f, 1.05f).build()
        c.save(); c.translate(PAD, y); title.draw(c); c.restore()
        y += title.height + 28f

        if (content.facts.isNotEmpty()) {
            var x = PAD
            val p = text(30f, INK, bold = true)
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAFFRON }
            content.facts.forEach { fact ->
                val w = p.measureText(fact) + 48f
                if (x + w > WIDTH - PAD) return@forEach
                c.drawRoundRect(RectF(x, y, x + w, y + 58f), 29f, 29f, bg)
                c.drawText(fact, x + 24f, y + 40f, p)
                x += w + 16f
            }
            y += 58f + 32f
        }

        val footerTop = HEIGHT - 110f
        if (content.ingredients.isNotEmpty()) {
            val p = text(32f, INK)
            val lineH = 46f
            val colW = (WIDTH - 2 * PAD - 32f) / 2f
            val lines = content.ingredients + if (content.moreIngredients > 0) listOf(labels.more.format(content.moreIngredients)) else emptyList()
            val perCol = ((lines.size + 1) / 2).coerceAtLeast(1)
            val rowsThatFit = ((footerTop - 24f - y) / lineH).toInt().coerceAtLeast(0)
            lines.forEachIndexed { i, line ->
                val col = i / perCol
                val row = i % perCol
                if (row >= rowsThatFit) return@forEachIndexed
                val x = PAD + col * (colW + 32f)
                val label = TextUtils.ellipsize("• $line", p, colW, TextUtils.TruncateAt.END).toString()
                c.drawText(label, x, y + row * lineH + 32f, p.apply { color = if (i >= content.ingredients.size) MUTED else INK })
            }
        }

        // Footer band
        c.drawRect(0f, footerTop, WIDTH.toFloat(), HEIGHT.toFloat(), Paint().apply { color = TOMATO })
        val brand = text(40f, 0xFFFFFFFF.toInt(), bold = true)
        c.drawText("Easy Kitchen", PAD, footerTop + 68f, brand)
        val tag = text(28f, 0xFFFFFFFF.toInt()).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(labels.tagline, WIDTH - PAD, footerTop + 66f, tag)
        return bmp
    }

    private fun drawPhoto(c: Canvas, photo: Bitmap?) {
        val rect = RectF(0f, 0f, WIDTH.toFloat(), PHOTO_HEIGHT)
        if (photo == null) {
            c.drawRect(rect, Paint().apply {
                shader = LinearGradient(0f, 0f, WIDTH.toFloat(), PHOTO_HEIGHT, TOMATO, SAFFRON, Shader.TileMode.CLAMP)
            })
            // A simple plate outline instead of an emoji, which renders differently per device.
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 14f
                color = 0x55FFFFFF
            }
            c.drawCircle(WIDTH / 2f, PHOTO_HEIGHT / 2f, 150f, ring)
            c.drawCircle(WIDTH / 2f, PHOTO_HEIGHT / 2f, 95f, ring)
            return
        }
        // Center-crop the photo into the header.
        val scale = maxOf(WIDTH / photo.width.toFloat(), PHOTO_HEIGHT / photo.height.toFloat())
        val dx = (WIDTH - photo.width * scale) / 2f
        val dy = (PHOTO_HEIGHT - photo.height * scale) / 2f
        val shader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(scale, scale); postTranslate(dx, dy) })
        }
        c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader })
        // Soft fade into the cream background.
        c.drawRect(0f, PHOTO_HEIGHT - 160f, WIDTH.toFloat(), PHOTO_HEIGHT, Paint().apply {
            this.shader = LinearGradient(0f, PHOTO_HEIGHT - 160f, 0f, PHOTO_HEIGHT, 0x00FFF4E0, CREAM, Shader.TileMode.CLAMP)
        })
    }

    private fun text(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        textAlign = Paint.Align.LEFT
    }

}
