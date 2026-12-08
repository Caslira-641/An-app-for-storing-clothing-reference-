package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.JsonCodec
import com.example.data.local.ReferenceEntity
import com.example.data.model.DuplicateMatch
import com.example.data.model.DuplicateMatchType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ProcessedImageMetadata(
    val id: String,
    val originalFileName: String,
    val imagePath: String,
    val thumbnailPath: String,
    val sha256Hash: String,
    val perceptualDHash: String,
    val colorHistogram: List<Float>,
    val dominantColorsHex: List<String>,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long
)

class ImageProcessor(private val context: Context) {

    val referencesDir: File by lazy {
        File(context.filesDir, "references").apply { mkdirs() }
    }

    val thumbnailsDir: File by lazy {
        File(context.filesDir, "thumbnails").apply { mkdirs() }
    }

    suspend fun importFromUri(uri: Uri): ProcessedImageMetadata = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val displayName = resolveDisplayName(uri) ?: "reference_${id.take(8)}.jpg"
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val ext = when {
            mime.contains("png") || displayName.endsWith(".png", true) -> "png"
            mime.contains("webp") || displayName.endsWith(".webp", true) -> "webp"
            else -> "jpg"
        }
        val destFile = File(referencesDir, "$id.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to open image stream")

        processLocalFile(id = id, file = destFile, originalFileName = displayName)
    }

    suspend fun importFromBitmap(bitmap: Bitmap, nameHint: String = "clipboard_paste.png"): ProcessedImageMetadata =
        withContext(Dispatchers.IO) {
            val id = UUID.randomUUID().toString()
            val destFile = File(referencesDir, "$id.png")
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            processLocalFile(id = id, file = destFile, originalFileName = nameHint)
        }

    suspend fun cropFromExisting(
        sourceImagePath: String,
        leftNorm: Float,
        topNorm: Float,
        rightNorm: Float,
        bottomNorm: Float,
        labelHint: String
    ): ProcessedImageMetadata = withContext(Dispatchers.IO) {
        val fullBitmap = BitmapFactory.decodeFile(sourceImagePath)
            ?: error("Original image missing on disk")
        try {
            val l = (leftNorm.coerceIn(0f, 0.95f) * fullBitmap.width).toInt()
            val t = (topNorm.coerceIn(0f, 0.95f) * fullBitmap.height).toInt()
            val r = (rightNorm.coerceIn(leftNorm + 0.05f, 1f) * fullBitmap.width).toInt()
            val b = (bottomNorm.coerceIn(topNorm + 0.05f, 1f) * fullBitmap.height).toInt()
            val w = max(16, r - l)
            val h = max(16, b - t)
            val cropped = Bitmap.createBitmap(fullBitmap, l, t, w, h)
            try {
                val id = UUID.randomUUID().toString()
                val destFile = File(referencesDir, "$id.jpg")
                FileOutputStream(destFile).use { out ->
                    cropped.compress(Bitmap.CompressFormat.JPEG, 94, out)
                }
                val cleanName = labelHint.lowercase().replace(Regex("[^a-z0-9]+"), "_") + ".jpg"
                processLocalFile(id = id, file = destFile, originalFileName = cleanName)
            } finally {
                cropped.recycle()
            }
        } finally {
            fullBitmap.recycle()
        }
    }

    fun processLocalFile(
        id: String,
        file: File,
        originalFileName: String
    ): ProcessedImageMetadata {
        val bytes = file.readBytes()
        val sha256 = sha256Hex(bytes)

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        val width = max(1, boundsOpts.outWidth)
        val height = max(1, boundsOpts.outHeight)

        val sampleSize = calculateInSampleSize(width, height, 512, 512)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val sampledBitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            ?: error("Unsupported or corrupted image format")

        return try {
            val thumbFile = File(thumbnailsDir, "$id.jpg")
            val thumbBitmap = scaleDownBitmap(sampledBitmap, 480)
            try {
                FileOutputStream(thumbFile).use { out ->
                    thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                val dHash = computeDHash(thumbBitmap)
                val histogram = computeColorHistogram(thumbBitmap)
                val palette = extractDominantHexColors(thumbBitmap, 5)

                ProcessedImageMetadata(
                    id = id,
                    originalFileName = originalFileName,
                    imagePath = file.absolutePath,
                    thumbnailPath = thumbFile.absolutePath,
                    sha256Hash = sha256,
                    perceptualDHash = dHash,
                    colorHistogram = histogram,
                    dominantColorsHex = palette,
                    width = width,
                    height = height,
                    fileSizeBytes = file.length()
                )
            } finally {
                if (thumbBitmap !== sampledBitmap) thumbBitmap.recycle()
            }
        } finally {
            sampledBitmap.recycle()
        }
    }

    fun decodeForAnalysis(imagePath: String, maxDim: Int = 1024): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(imagePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
        }
        return BitmapFactory.decodeFile(imagePath, opts)
    }

    fun findBestDuplicate(
        sha256: String,
        dHash: String,
        histogram: List<Float>,
        existing: List<ReferenceEntity>,
        thresholdPercent: Int
    ): DuplicateMatch? {
        var best: DuplicateMatch? = null
        for (ref in existing) {
            if (ref.sha256Hash == sha256) {
                return DuplicateMatch(
                    existingReferenceId = ref.id,
                    existingTitle = ref.title,
                    existingThumbnailPath = ref.thumbnailPath,
                    matchType = DuplicateMatchType.EXACT_FILE,
                    similarityPercent = 100
                )
            }
            val dHashSim = dHashSimilarityPercent(dHash, ref.perceptualDHash)
            val histSim = cosineSimilarityPercent(histogram, JsonCodec.decodeFloatList(ref.colorHistogramJson))
            val combined = (dHashSim * 0.7f + histSim * 0.3f).roundToInt()

            val matchType = when {
                dHashSim >= 90 -> DuplicateMatchType.NEAR_IDENTICAL
                combined >= thresholdPercent -> DuplicateMatchType.SIMILAR_ANGLE
                else -> null
            }
            if (matchType != null && (best == null || combined > best.similarityPercent)) {
                best = DuplicateMatch(
                    existingReferenceId = ref.id,
                    existingTitle = ref.title,
                    existingThumbnailPath = ref.thumbnailPath,
                    matchType = matchType,
                    similarityPercent = combined.coerceIn(1, 99)
                )
            }
        }
        return best
    }

    fun visualSimilarityScore(a: ReferenceEntity, b: ReferenceEntity): Float {
        if (a.id == b.id) return 0f
        val dSim = dHashSimilarityPercent(a.perceptualDHash, b.perceptualDHash) / 100f
        val hSim = cosineSimilarityPercent(
            JsonCodec.decodeFloatList(a.colorHistogramJson),
            JsonCodec.decodeFloatList(b.colorHistogramJson)
        ) / 100f
        return (dSim * 0.45f + hSim * 0.55f).coerceIn(0f, 1f)
    }

    fun computeStorageStats(): Pair<Long, Int> {
        val refFiles = referencesDir.listFiles()?.toList().orEmpty()
        val thumbFiles = thumbnailsDir.listFiles()?.toList().orEmpty()
        val totalBytes = refFiles.sumOf { it.length() } + thumbFiles.sumOf { it.length() }
        return totalBytes to refFiles.size
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun computeDHash(bitmap: Bitmap): String {
        val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = luminance(scaled.getPixel(x, y))
                val right = luminance(scaled.getPixel(x + 1, y))
                if (left > right) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        scaled.recycle()
        return java.lang.Long.toHexString(hash).padStart(16, '0')
    }

    private fun dHashSimilarityPercent(a: String, b: String): Int {
        if (a.length != 16 || b.length != 16) return 0
        return try {
            val ha = java.lang.Long.parseUnsignedLong(a, 16)
            val hb = java.lang.Long.parseUnsignedLong(b, 16)
            val diff = java.lang.Long.bitCount(ha xor hb)
            (((64 - diff) / 64f) * 100f).roundToInt()
        } catch (_: Exception) {
            0
        }
    }

    private fun computeColorHistogram(bitmap: Bitmap): List<Float> {
        // 24 bins: 8 luminance + 8 hue + 8 saturation
        val bins = FloatArray(24)
        val w = bitmap.width
        val h = bitmap.height
        val stepX = max(1, w / 32)
        val stepY = max(1, h / 32)
        var count = 0
        val hsv = FloatArray(3)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val pixel = bitmap.getPixel(x, y)
                Color.colorToHSV(pixel, hsv)
                val lum = luminance(pixel) / 256f
                val lBin = (lum * 8).toInt().coerceIn(0, 7)
                val hBin = ((hsv[0] / 360f) * 8).toInt().coerceIn(0, 7)
                val sBin = (hsv[1] * 8).toInt().coerceIn(0, 7)
                bins[lBin] += 1f
                bins[8 + hBin] += 1f
                bins[16 + sBin] += 1f
                count++
                x += stepX
            }
            y += stepY
        }
        if (count > 0) {
            for (i in bins.indices) bins[i] /= count.toFloat()
        }
        return bins.toList()
    }

    private fun cosineSimilarityPercent(a: List<Float>, b: List<Float>): Int {
        if (a.size != b.size || a.isEmpty()) return 0
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA) * sqrt(normB)
        if (denom <= 0.0001f) return 0
        return ((dot / denom) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun extractDominantHexColors(bitmap: Bitmap, maxColors: Int = 5): List<String> {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val bucketCounts = mutableMapOf<Int, Int>()
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val p = scaled.getPixel(x, y)
                val r = (Color.red(p) / 32) * 32 + 16
                val g = (Color.green(p) / 32) * 32 + 16
                val b = (Color.blue(p) / 32) * 32 + 16
                val key = Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
                bucketCounts[key] = (bucketCounts[key] ?: 0) + 1
            }
        }
        scaled.recycle()

        val sorted = bucketCounts.entries.sortedByDescending { it.value }.map { it.key }
        val distinct = mutableListOf<Int>()
        for (c in sorted) {
            val tooClose = distinct.any { existing ->
                abs(Color.red(existing) - Color.red(c)) +
                    abs(Color.green(existing) - Color.green(c)) +
                    abs(Color.blue(existing) - Color.blue(c)) < 68
            }
            if (!tooClose) {
                distinct += c
                if (distinct.size >= maxColors) break
            }
        }
        return distinct.map { c -> String.format("#%06X", 0xFFFFFF and c) }
    }

    private fun luminance(pixel: Int): Float =
        0.299f * Color.red(pixel) + 0.587f * Color.green(pixel) + 0.114f * Color.blue(pixel)

    private fun scaleDownBitmap(src: Bitmap, maxEdge: Int): Bitmap {
        val ratio = min(maxEdge.toFloat() / src.width, maxEdge.toFloat() / src.height)
        if (ratio >= 1f) return src
        val w = max(1, (src.width * ratio).roundToInt())
        val h = max(1, (src.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
