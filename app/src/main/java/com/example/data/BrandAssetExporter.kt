package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class BrandAssetVariant(
    val id: String,
    val title: String,
    val subtitle: String,
    val dimensionsLabel: String,
    val fileName: String,
    val badge: String,
) {
    MAIN_LOGO(
        id = "main_logo",
        title = "1. Main AR Monogram Logo",
        subtitle = "Primary dark navy-black presentation with AR orbital emblem, AnrivonTechX wordmark & Innovate • Build • Grow tagline.",
        dimensionsLabel = "1920 × 1080 PNG",
        fileName = "AnrivonTechX_Main_Logo.png",
        badge = "PRIMARY"
    ),
    APP_ICON(
        id = "app_icon",
        title = "2. App Icon (AR Symbol Only)",
        subtitle = "Standalone AR monogram launcher mark with orbital cyan swoosh on solid #040A18 dark navy.",
        dimensionsLabel = "1024 × 1024 PNG",
        fileName = "AnrivonTechX_App_Icon.png",
        badge = "APP ICON"
    ),
    SPLASH_SCREEN(
        id = "splash_screen",
        title = "3. Mobile App Splash Screen",
        subtitle = "9:16 vertical futuristic launch screen featuring glowing AR emblem, AnrivonTechX typography & tagline.",
        dimensionsLabel = "1080 × 1920 PNG",
        fileName = "AnrivonTechX_Splash_Screen.png",
        badge = "9:16 SPLASH"
    ),
    TRANSPARENT_LOGO(
        id = "transparent_logo",
        title = "4. Transparent-Background Logo",
        subtitle = "True alpha-channel RGBA AR monogram vector rendered with zero background for decks, headers & merch.",
        dimensionsLabel = "1024 × 1024 RGBA PNG",
        fileName = "AnrivonTechX_AR_Transparent.png",
        badge = "TRANSPARENT"
    ),
    SOCIAL_PROFILE(
        id = "social_profile",
        title = "5. Social Media Profile Logo",
        subtitle = "Circular-crop-safe 1:1 high-contrast AR orbital emblem for Instagram, X, LinkedIn, YouTube, Facebook & WhatsApp.",
        dimensionsLabel = "1024 × 1024 PNG",
        fileName = "AnrivonTechX_Social_Profile.png",
        badge = "SOCIAL 1:1"
    )
}

/**
 * Generates high-resolution PNG files (including genuine alpha-channel RGBA transparent PNG)
 * for all five AnrivonTechX brand identity assets and shares them via FileProvider.
 */
object BrandAssetExporter {

    suspend fun exportAndShare(
        context: Context,
        variant: BrandAssetVariant
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderVariantBitmap(context, variant)
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, variant.fileName)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "AnrivonTechX Brand Asset — ${variant.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export ${variant.fileName}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            "Ready to save or share ${variant.fileName} (${variant.dimensionsLabel})"
        }
    }

    private fun renderVariantBitmap(context: Context, variant: BrandAssetVariant): Bitmap {
        return when (variant) {
            BrandAssetVariant.MAIN_LOGO -> {
                decodeScaledDrawable(context, R.drawable.img_ar_main_logo_1796495856439, 1920, 1080)
            }
            BrandAssetVariant.APP_ICON -> {
                decodeScaledDrawable(context, R.drawable.img_ar_app_icon_clean, 1024, 1024)
            }
            BrandAssetVariant.SOCIAL_PROFILE -> {
                decodeScaledDrawable(context, R.drawable.img_ar_social_profile_1796495858302, 1024, 1024)
            }
            BrandAssetVariant.TRANSPARENT_LOGO -> {
                val bmp = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.TRANSPARENT)
                val canvas = Canvas(bmp)
                val drawable = ContextCompat.getDrawable(context, R.drawable.ic_anrivon_ar_transparent)
                    ?: error("Transparent AR vector drawable missing.")
                drawable.setBounds(48, 48, 976, 976)
                drawable.draw(canvas)
                bmp
            }
            BrandAssetVariant.SPLASH_SCREEN -> {
                val width = 1080
                val height = 1920
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val bgSrc = BitmapFactory.decodeResource(context.resources, R.drawable.img_ar_splash_bg_1796495858600)
                if (bgSrc != null) {
                    canvas.drawBitmap(bgSrc, null, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
                    bgSrc.recycle()
                } else {
                    canvas.drawColor(Color.parseColor("#040A18"))
                }

                val wordmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 92f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.04f
                    shader = LinearGradient(
                        width * 0.2f, 1280f, width * 0.8f, 1360f,
                        intArrayOf(Color.WHITE, Color.parseColor("#E0F2FE"), Color.parseColor("#38BDF8")),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawText("AnrivonTechX", width / 2f, 1340f, wordmarkPaint)

                val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 36f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.24f
                    color = Color.parseColor("#00F0FF")
                }
                canvas.drawText("INNOVATE  •  BUILD  •  GROW", width / 2f, 1425f, taglinePaint)

                val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeWidth = 4f
                    shader = LinearGradient(
                        width * 0.34f, 1470f, width * 0.66f, 1470f,
                        intArrayOf(Color.TRANSPARENT, Color.parseColor("#2563EB"), Color.parseColor("#00F0FF"), Color.TRANSPARENT),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawLine(width * 0.34f, 1475f, width * 0.66f, 1475f, accentLinePaint)
                bmp
            }
        }
    }

    private fun decodeScaledDrawable(
        context: Context,
        drawableRes: Int,
        targetWidth: Int,
        targetHeight: Int
    ): Bitmap {
        val raw = BitmapFactory.decodeResource(context.resources, drawableRes)
            ?: error("Unable to load brand drawable resource.")
        val scaled = Bitmap.createScaledBitmap(raw, targetWidth, targetHeight, true)
        if (scaled !== raw) raw.recycle()
        return scaled
    }
}
