package com.example.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.DreamAnalysisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a high-resolution (1080x1440) mystical vertical share card PNG
 * using our bundled celestial background and FileProvider (zero storage permissions needed).
 */
object ShareCardGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1440

    suspend fun createAndShareCard(
        context: Context,
        result: DreamAnalysisResult
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderShareCardBitmap(context, result)
            val cacheFolder = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(cacheFolder, "swapnaai_dream_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "✨ Decoded with SwapnaAI (100% Offline)\n${result.mood.emoji} ${result.sentimentLabelHi} · ${result.sentimentLabelEn}\n\n\"${result.dreamText.take(120)}\""
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    context.getString(R.string.share_chooser_title)
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }
    }

    private fun renderShareCardBitmap(context: Context, result: DreamAnalysisResult): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw generated mystical background artwork
        val bgRaw = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_share_card_bg_1798483722686
        )
        if (bgRaw != null) {
            val srcRect = Rect(0, 0, bgRaw.width, bgRaw.height)
            val dstRect = Rect(0, 0, CARD_WIDTH, CARD_HEIGHT)
            canvas.drawBitmap(bgRaw, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
            bgRaw.recycle()
        } else {
            val grad = LinearGradient(
                0f, 0f, 0f, CARD_HEIGHT.toFloat(),
                Color.parseColor("#070B1A"),
                Color.parseColor("#141E40"),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), Paint().apply {
                shader = grad
            })
        }

        // Subtle dark veil for ultra-crisp text contrast
        canvas.drawRect(
            0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
            Paint().apply { color = Color.argb(65, 6, 10, 26) }
        )

        val cinzelTypeface = ResourcesCompat.getFont(context, R.font.cinzel) ?: Typeface.SERIF
        val devanagariTypeface =
            ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.SANS_SERIF

        val gold = Color.parseColor("#F2C96B")
        val softGold = Color.parseColor("#D4A84E")
        val cream = Color.parseColor("#F5EFE0")
        val muted = Color.parseColor("#C2C9E2")

        // Brand title
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            textSize = 62f
            typeface = cinzelTypeface
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText("SWAPNAAI", CARD_WIDTH / 2f, 175f, brandPaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 26f
            typeface = devanagariTypeface
            textAlign = Paint.Align.CENTER
        }
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(result.createdAt))
        canvas.drawText("स्वप्न रहस्य · $dateStr", CARD_WIDTH / 2f, 222f, subPaint)

        // Mood & Aura pill
        val pillText = "${result.mood.emoji}  ${result.mood.labelHi} (${result.mood.labelEn})  •  ${result.sentimentLabelHi}"
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 24, 34, 72)
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 242, 201, 107)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val pillRect = RectF(150f, 260f, CARD_WIDTH - 150f, 330f)
        canvas.drawRoundRect(pillRect, 35f, 35f, pillPaint)
        canvas.drawRoundRect(pillRect, 35f, 35f, pillBorder)
        canvas.drawText(
            pillText,
            CARD_WIDTH / 2f,
            304f,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                textSize = 28f
                typeface = devanagariTypeface
                textAlign = Paint.Align.CENTER
            }
        )

        // Dream quote block
        val dreamExcerpt = "“${result.dreamText.take(180)}${if (result.dreamText.length > 180) "…" else ""}”"
        var cursorY = 385f
        cursorY = drawStaticBlock(
            canvas = canvas,
            text = dreamExcerpt,
            x = 120f,
            y = cursorY,
            width = CARD_WIDTH - 240,
            color = cream,
            textSize = 36f,
            typeface = devanagariTypeface,
            alignment = Layout.Alignment.ALIGN_CENTER,
            maxLines = 4
        ) + 34f

        // Symbols row
        if (result.matchedSymbols.isNotEmpty()) {
            val symbolsLine = result.matchedSymbols.take(3).joinToString("   ·   ") {
                "${it.emoji} ${it.nameHi} / ${it.nameEn}"
            }
            cursorY = drawStaticBlock(
                canvas = canvas,
                text = symbolsLine,
                x = 100f,
                y = cursorY,
                width = CARD_WIDTH - 200,
                color = softGold,
                textSize = 26f,
                typeface = devanagariTypeface,
                alignment = Layout.Alignment.ALIGN_CENTER,
                maxLines = 2
            ) + 34f
        }

        // Glass divider
        canvas.drawLine(
            180f, cursorY, CARD_WIDTH - 180f, cursorY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(110, 242, 201, 107)
                strokeWidth = 2f
            }
        )
        cursorY += 36f

        // 3 structured sections
        cursorY = drawSectionBox(
            canvas = canvas,
            topY = cursorY,
            title = "✦ स्वप्न शास्त्र संकेत · Traditional Meaning",
            bodyHi = result.traditionalHi,
            bodyEn = result.traditionalEn,
            titleColor = gold,
            bodyColor = cream,
            subColor = muted,
            typeface = devanagariTypeface
        ) + 22f

        cursorY = drawSectionBox(
            canvas = canvas,
            topY = cursorY,
            title = "✦ मनोवैज्ञानिक रहस्य · Psychological Meaning",
            bodyHi = result.psychologicalHi,
            bodyEn = result.psychologicalEn,
            titleColor = gold,
            bodyColor = cream,
            subColor = muted,
            typeface = devanagariTypeface
        ) + 22f

        drawSectionBox(
            canvas = canvas,
            topY = cursorY,
            title = "✦ आज का सुझाव · Positive Guidance",
            bodyHi = result.guidanceHi,
            bodyEn = result.guidanceEn,
            titleColor = gold,
            bodyColor = cream,
            subColor = muted,
            typeface = devanagariTypeface
        )

        // Footer watermark
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 242, 201, 107)
            textSize = 25f
            typeface = devanagariTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Decoded Offline on SwapnaAI  •  स्वप्न ज्ञान",
            CARD_WIDTH / 2f,
            CARD_HEIGHT - 110f,
            footerPaint
        )

        return bitmap
    }

    private fun drawSectionBox(
        canvas: Canvas,
        topY: Float,
        title: String,
        bodyHi: String,
        bodyEn: String,
        titleColor: Int,
        bodyColor: Int,
        subColor: Int,
        typeface: Typeface
    ): Float {
        val left = 105f
        val right = CARD_WIDTH - 105f
        val innerWidth = (right - left - 60f).toInt()
        val combinedBody = "$bodyHi\n$bodyEn"

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = 26f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bodyColor
            textSize = 24f
            this.typeface = typeface
        }

        val bodyLayout = StaticLayout.Builder.obtain(
            combinedBody, 0, combinedBody.length, bodyPaint, innerWidth
        )
            .setLineSpacing(6f, 1.15f)
            .setMaxLines(4)
            .build()

        val boxHeight = 68f + bodyLayout.height + 28f
        val rect = RectF(left, topY, right, topY + boxHeight)

        canvas.drawRoundRect(
            rect, 26f, 26f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 18, 27, 59) }
        )
        canvas.drawRoundRect(
            rect, 26f, 26f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(85, 242, 201, 107)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
        )

        canvas.drawText(title, left + 30f, topY + 42f, titlePaint)
        canvas.save()
        canvas.translate(left + 30f, topY + 60f)
        bodyLayout.draw(canvas)
        canvas.restore()

        return topY + boxHeight
    }

    private fun drawStaticBlock(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        color: Int,
        textSize: Float,
        typeface: Typeface,
        alignment: Layout.Alignment,
        maxLines: Int
    ): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setLineSpacing(6f, 1.15f)
            .setMaxLines(maxLines)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }
}
