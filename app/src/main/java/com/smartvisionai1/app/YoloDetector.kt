package com.smartvisionai1.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel

/**
 * Exécute YOLO26n (LiteRT) sur une image.
 * IMPORTANT : à utiliser depuis un seul thread (l'executor de l'analyseur).
 */
class YoloDetector(context: Context) : AutoCloseable {

    companion object {
        private const val MODEL_NAME = "yolo26n_w8a32.tflite"
        const val INPUT_SIZE = 640
        private const val PLANE = INPUT_SIZE * INPUT_SIZE
        private const val INPUT_ELEMENTS = 3 * PLANE
        private const val OUTPUT_ELEMENTS = 84 * 8400
    }

    private val model = CompiledModel.create(
        context.assets,
        MODEL_NAME,
        CompiledModel.Options(Accelerator.CPU)
    )

    private val inputBuffers = model.createInputBuffers()
    private val outputBuffers = model.createOutputBuffers()

    // Objets réutilisés à chaque image (évite les allocations)
    private val inputBitmap = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(inputBitmap)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val matrix = Matrix()
    private val pixels = IntArray(PLANE)
    private val input = FloatArray(INPUT_ELEMENTS)

    init {
        require(inputBuffers.size == 1) { "Nombre d'entrées inattendu" }
        require(outputBuffers.size == 1) { "Nombre de sorties inattendu" }
    }

    /**
     * @param source image de la caméra (non tournée)
     * @param rotationDegrees rotation à appliquer pour la remettre à l'endroit
     * @return les 84 x 8400 valeurs brutes
     */
    fun detect(source: Bitmap, rotationDegrees: Int): FloatArray {
        val sw = source.width.toFloat()
        val sh = source.height.toFloat()
        val swapped = rotationDegrees % 180 != 0
        val rw = if (swapped) sh else sw
        val rh = if (swapped) sw else sh

        // Rotation autour du centre, puis mise à l'échelle 640 x 640
        matrix.reset()
        matrix.postTranslate(-sw / 2f, -sh / 2f)
        matrix.postRotate(rotationDegrees.toFloat())
        matrix.postTranslate(rw / 2f, rh / 2f)
        matrix.postScale(INPUT_SIZE / rw, INPUT_SIZE / rh)

        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(source, matrix, paint)

        inputBitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        // RGB, normalisation /255, organisation NCHW
        for (i in 0 until PLANE) {
            val p = pixels[i]
            input[i] = ((p shr 16) and 0xFF) / 255f
            input[PLANE + i] = ((p shr 8) and 0xFF) / 255f
            input[2 * PLANE + i] = (p and 0xFF) / 255f
        }

        inputBuffers[0].writeFloat(input)
        model.run(inputBuffers, outputBuffers)

        val output = outputBuffers[0].readFloat()
        check(output.size == OUTPUT_ELEMENTS) {
            "Taille de sortie inattendue : ${output.size}"
        }
        return output
    }

    override fun close() {
        inputBuffers.forEach { it.close() }
        outputBuffers.forEach { it.close() }
        model.close()
        inputBitmap.recycle()
    }
}