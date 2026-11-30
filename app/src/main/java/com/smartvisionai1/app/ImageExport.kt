package com.smartvisionai1.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Export de l'image annotée (rectangles + étiquettes dessinés dans l'image).
 */
object ImageExport {

    /** Dessine les détections sur une copie de l'image. */
    fun renderAnnotated(source: Bitmap, detections: List<Detection>): Bitmap {

        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)

        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val longSide = max(w, h)

        val stroke = max(3f, longSide / 250f)
        val textSize = max(24f, longSide / 38f)
        val padding = textSize * 0.3f
        val radius = stroke * 3f

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            this.textSize = textSize
            typeface = Typeface.DEFAULT_BOLD
        }

        for (d in detections) {

            val hue = (d.classId * 47 % 360).toFloat()
            val color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.85f, 1f))

            val left = d.x1 * w
            val top = d.y1 * h
            val right = d.x2 * w
            val bottom = d.y2 * h

            boxPaint.color = color
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, boxPaint)

            val label = "${d.label} ${(d.confidence * 100).roundToInt()}%"
            val labelWidth = textPaint.measureText(label) + 2 * padding
            val labelHeight = textSize + padding
            val labelTop = max(0f, top - labelHeight)

            fillPaint.color = color
            canvas.drawRoundRect(
                left, labelTop,
                left + labelWidth, labelTop + labelHeight,
                radius, radius, fillPaint
            )
            canvas.drawText(label, left + padding, labelTop + textSize * 0.95f, textPaint)
        }

        return out
    }

    /** Enregistre l'image annotée dans la galerie (Pictures/SmartVisionAI). Android 10+. */
    @RequiresApi(Build.VERSION_CODES.Q)
    fun saveToGallery(context: Context, source: Bitmap, detections: List<Detection>): Uri {

        val annotated = renderAnnotated(source, detections)

        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "SmartVision_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/SmartVisionAI"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Impossible de créer le fichier")

            try {
                resolver.openOutputStream(uri)?.use {
                    annotated.compress(Bitmap.CompressFormat.JPEG, 92, it)
                } ?: error("Impossible d'écrire le fichier")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }

            return uri
        } finally {
            annotated.recycle()
        }
    }

    /** Écrit l'image annotée dans le cache et renvoie un Uri partageable. */
    fun createShareUri(context: Context, source: Bitmap, detections: List<Detection>): Uri {

        val annotated = renderAnnotated(source, detections)

        try {
            val dir = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(dir, "share_${System.currentTimeMillis()}.jpg")

            file.outputStream().use {
                annotated.compress(Bitmap.CompressFormat.JPEG, 92, it)
            }

            return FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } finally {
            annotated.recycle()
        }
    }

    /** Ouvre le menu de partage d'Android. */
    fun share(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Partager l'image analysée"))
    }
}