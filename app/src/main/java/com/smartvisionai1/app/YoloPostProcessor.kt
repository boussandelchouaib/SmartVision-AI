package com.smartvisionai1.app

import kotlin.math.max
import kotlin.math.min

/** Coordonnées NORMALISÉES (0..1) par rapport à l'image redressée. */
data class Detection(
    val classId: Int,
    val label: String,
    val confidence: Float,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float
)

object YoloPostProcessor {

    private const val INPUT_SIZE = 640f
    private const val NUM_CLASSES = 80
    private const val NUM_CANDIDATES = 8400
    private const val MAX_CANDIDATES = 300

    private const val CONFIDENCE_THRESHOLD = 0.35f
    private const val IOU_THRESHOLD = 0.45f

    private val labels = listOf(
        "person", "bicycle", "car", "motorcycle", "airplane",
        "bus", "train", "truck", "boat", "traffic light",
        "fire hydrant", "stop sign", "parking meter", "bench",
        "bird", "cat", "dog", "horse", "sheep", "cow",
        "elephant", "bear", "zebra", "giraffe", "backpack",
        "umbrella", "handbag", "tie", "suitcase", "frisbee",
        "skis", "snowboard", "sports ball", "kite",
        "baseball bat", "baseball glove", "skateboard",
        "surfboard", "tennis racket", "bottle", "wine glass",
        "cup", "fork", "knife", "spoon", "bowl", "banana",
        "apple", "sandwich", "orange", "broccoli", "carrot",
        "hot dog", "pizza", "donut", "cake", "chair",
        "couch", "potted plant", "bed", "dining table",
        "toilet", "tv", "laptop", "mouse", "remote",
        "keyboard", "cell phone", "microwave", "oven",
        "toaster", "sink", "refrigerator", "book", "clock",
        "vase", "scissors", "teddy bear", "hair drier",
        "toothbrush"
    )

    fun process(
        output: FloatArray,
        confidenceThreshold: Float = CONFIDENCE_THRESHOLD
    ): List<Detection> {

        require(output.size == (4 + NUM_CLASSES) * NUM_CANDIDATES) {
            "Taille de sortie incorrecte : ${output.size}"
        }

        // Détection automatique de l'échelle des coordonnées :
        // valeurs <= 2  -> déjà normalisées (0..1)
        // valeurs > 2   -> en pixels (0..640), on divise par 640
        var maxCoord = 0f
        for (i in 0 until 4 * NUM_CANDIDATES) {
            if (output[i] > maxCoord) maxCoord = output[i]
        }
        val scale = if (maxCoord > 2f) 1f / INPUT_SIZE else 1f

        val candidates = ArrayList<Detection>()

        for (i in 0 until NUM_CANDIDATES) {

            var bestClass = -1
            var bestScore = 0f

            for (c in 0 until NUM_CLASSES) {
                val score = output[(4 + c) * NUM_CANDIDATES + i]
                if (score > bestScore) {
                    bestScore = score
                    bestClass = c
                }
            }

            if (bestClass < 0 || bestScore < confidenceThreshold) continue

            val cx = output[i] * scale
            val cy = output[NUM_CANDIDATES + i] * scale
            val w = output[2 * NUM_CANDIDATES + i] * scale
            val h = output[3 * NUM_CANDIDATES + i] * scale

            val x1 = (cx - w / 2f).coerceIn(0f, 1f)
            val y1 = (cy - h / 2f).coerceIn(0f, 1f)
            val x2 = (cx + w / 2f).coerceIn(0f, 1f)
            val y2 = (cy + h / 2f).coerceIn(0f, 1f)

            if (x2 <= x1 || y2 <= y1) continue

            candidates.add(
                Detection(bestClass, labels[bestClass], bestScore, x1, y1, x2, y2)
            )
        }

        // On garde les meilleurs candidats seulement (rapidité)
        val top = candidates
            .sortedByDescending { it.confidence }
            .take(MAX_CANDIDATES)

        return applyNms(top)
    }

    private fun applyNms(detections: List<Detection>): List<Detection> {

        val selected = ArrayList<Detection>()

        for ((_, group) in detections.groupBy { it.classId }) {

            val remaining = group.sortedByDescending { it.confidence }.toMutableList()

            while (remaining.isNotEmpty()) {
                val best = remaining.removeAt(0)
                selected.add(best)
                remaining.removeAll { iou(best, it) > IOU_THRESHOLD }
            }
        }

        return selected.sortedByDescending { it.confidence }
    }

    private fun iou(a: Detection, b: Detection): Float {
        val ix1 = max(a.x1, b.x1)
        val iy1 = max(a.y1, b.y1)
        val ix2 = min(a.x2, b.x2)
        val iy2 = min(a.y2, b.y2)

        val inter = max(0f, ix2 - ix1) * max(0f, iy2 - iy1)
        val areaA = (a.x2 - a.x1) * (a.y2 - a.y1)
        val areaB = (b.x2 - b.x1) * (b.y2 - b.y1)
        val union = areaA + areaB - inter

        return if (union > 0f) inter / union else 0f
    }
}