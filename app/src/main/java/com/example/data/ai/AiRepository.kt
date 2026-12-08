package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.local.CategoryEntity
import com.example.data.media.ImageProcessor
import com.example.data.model.AiAnalysisResult
import com.example.data.model.DetectedGarmentItem
import com.example.data.model.ExtractedOcrData
import com.example.data.model.GarmentCharacteristics
import com.example.data.model.ImageSubjectType
import com.example.data.model.ParsedSearchQuery
import kotlinx.coroutines.delay

/**
 * Abstraction layer for clothing vision analysis and natural-language search parsing.
 * Swap [PlaceholderAiRepository] with a FirebaseAiLogicRepository once Firebase AI Logic
 * is enabled in AI Studio.
 */
interface AiRepository {
    val isLiveGeminiConnected: Boolean

    suspend fun analyzeClothingImage(
        bitmap: Bitmap,
        fileName: String,
        sourceHint: String?,
        categories: List<CategoryEntity>
    ): AiAnalysisResult

    suspend fun parseNaturalLanguageSearch(
        query: String,
        availableCategories: List<String>
    ): ParsedSearchQuery
}

/**
 * Local fallback analyzer used when Firebase AI Logic is not enabled.
 * Extracts real pixel color palettes from the uploaded bitmap and returns clearly labeled
 * sample garment/design suggestions so users can review, edit, and organize references offline.
 */
class PlaceholderAiRepository(
    private val imageProcessor: ImageProcessor
) : AiRepository {

    override val isLiveGeminiConnected: Boolean = false

    override suspend fun analyzeClothingImage(
        bitmap: Bitmap,
        fileName: String,
        sourceHint: String?,
        categories: List<CategoryEntity>
    ): AiAnalysisResult {
        delay(350) // Brief non-blocking processing feel for batch queue observability
        val palette = imageProcessor.extractDominantHexColors(bitmap, 5)
        val primaryColorName = describeHexColor(palette.firstOrNull() ?: "#1E1E1E")
        val secondaryColorNames = palette.drop(1).take(2).map { describeHexColor(it) }

        val lowerName = fileName.lowercase()
        val isScreenshot = lowerName.contains("screenshot") ||
            sourceHint != null ||
            (bitmap.height.toFloat() / bitmap.width.coerceAtLeast(1) > 1.75f)

        val matchedCategory = inferSampleCategory(lowerName, categories)
        val isGraphic = lowerName.contains("graphic") || lowerName.contains("print") ||
            lowerName.contains("typo") || lowerName.contains("logo")
        val isOutfit = lowerName.contains("outfit") || lowerName.contains("look") ||
            lowerName.contains("fit")

        val subjectType = when {
            isGraphic -> ImageSubjectType.GRAPHIC_DESIGN
            isOutfit -> ImageSubjectType.OUTFIT
            isScreenshot -> ImageSubjectType.CLOTHING_SCREENSHOT
            else -> ImageSubjectType.SINGLE_GARMENT
        }

        val designCats = buildList {
            if (isGraphic || matchedCategory.contains("Graphic", true)) add("Graphic Prints")
            if (lowerName.contains("back")) add("Back Prints")
            if (lowerName.contains("chest") || lowerName.contains("front")) add("Front Chest Prints")
            if (lowerName.contains("typo") || lowerName.contains("text")) add("Typography")
            if (lowerName.contains("embroider")) add("Embroidery")
            if (lowerName.contains("label")) add("Neck Labels")
            if (isEmpty() && palette.size >= 2) add("Color Combinations")
        }

        val subcategories = buildList {
            if (matchedCategory == "T-shirts" && lowerName.contains("oversized")) add("Oversized T-shirts")
            if (matchedCategory == "T-shirts" && lowerName.contains("boxy")) add("Boxy Fit T-shirts")
            if (matchedCategory == "T-shirts" && isGraphic) add("Graphic T-shirts")
            if (matchedCategory == "Jeans" && lowerName.contains("baggy")) add("Baggy Jeans")
            if (matchedCategory == "Polo Neck T-shirts" && lowerName.contains("knit")) add("Knitted Polos")
        }

        val detectedItems = if (subjectType == ImageSubjectType.OUTFIT || isScreenshot) {
            listOf(
                DetectedGarmentItem(
                    label = "Upper Garment ($primaryColorName)",
                    categoryName = if (matchedCategory in listOf("Jeans", "Cargo Pants", "Formal Trousers")) "T-shirts" else matchedCategory,
                    subcategoryName = subcategories.firstOrNull(),
                    fit = "Relaxed / Oversized",
                    color = primaryColorName,
                    description = "Sample detected upper silhouette region — adjust crop frame before splitting.",
                    cropLeft = 0.15f,
                    cropTop = 0.12f,
                    cropRight = 0.85f,
                    cropBottom = 0.54f
                ),
                DetectedGarmentItem(
                    label = "Lower Garment (${secondaryColorNames.firstOrNull() ?: "Neutral"})",
                    categoryName = "Wide Leg Pants",
                    fit = "Relaxed",
                    color = secondaryColorNames.firstOrNull() ?: "Neutral",
                    description = "Sample detected lower silhouette region — adjust crop frame before splitting.",
                    cropLeft = 0.18f,
                    cropTop = 0.50f,
                    cropRight = 0.82f,
                    cropBottom = 0.92f
                )
            )
        } else emptyList()

        val suggestedTitle = "[Sample] $primaryColorName ${matchedCategory.removeSuffix("s")} Reference"

        return AiAnalysisResult(
            suggestedTitle = suggestedTitle,
            shortDescription = "Sample analysis generated locally from pixel color extraction ($primaryColorName). Connect Firebase AI Logic for full Gemini Vision garment & OCR understanding.",
            imageType = subjectType,
            mainGarmentCategory = matchedCategory,
            subcategories = subcategories,
            designCategories = designCats,
            tags = (listOf(primaryColorName, matchedCategory) + designCats + secondaryColorNames)
                .distinct()
                .take(7),
            colorPaletteHex = palette,
            garmentCharacteristics = GarmentCharacteristics(
                garmentType = matchedCategory,
                fitSilhouette = if (lowerName.contains("oversized")) "Oversized" else null,
                mainColor = primaryColorName,
                secondaryColors = secondaryColorNames,
                graphicPlacement = if (lowerName.contains("back")) "Back" else null,
                estimatedFabricAppearance = "Enable Gemini Vision to assess texture appearance"
            ),
            ocrData = ExtractedOcrData(
                platformOrWebsite = sourceHint,
                sourceClues = if (isScreenshot) "Detected vertical screenshot aspect ratio" else null
            ),
            detectedItems = detectedItems,
            sourcePlatform = sourceHint,
            confidenceScore = 0.42f,
            uncertainFields = listOf(
                "Garment Fit & Silhouette",
                "Neckline & Collar Construction",
                "Screenshot OCR Text",
                "Print / Embroidery Technique"
            ),
            isSampleAnalysis = true
        )
    }

    override suspend fun parseNaturalLanguageSearch(
        query: String,
        availableCategories: List<String>
    ): ParsedSearchQuery {
        val tokens = query.lowercase()
            .split(Regex("[\\s,;]+"))
            .filter { it.length >= 2 }
        val colorLexicon = listOf(
            "black", "washed", "white", "ivory", "cream", "beige", "sand",
            "grey", "charcoal", "navy", "blue", "olive", "green", "brown", "terracotta", "red"
        )
        val fitLexicon = listOf("oversized", "boxy", "relaxed", "baggy", "straight", "slim", "bootcut", "cropped")
        val designLexicon = listOf("graphic", "back", "chest", "typography", "embroidery", "checkered", "vintage", "minimal", "contrast", "collar")

        val matchedCats = availableCategories.filter { cat ->
            tokens.any { t -> cat.lowercase().contains(t) }
        }

        return ParsedSearchQuery(
            keywords = tokens,
            garmentTypes = matchedCats,
            colors = tokens.filter { t -> colorLexicon.any { it.contains(t) || t.contains(it) } },
            fits = tokens.filter { t -> fitLexicon.any { it.contains(t) || t.contains(it) } },
            designStyles = tokens.filter { t -> designLexicon.any { it.contains(t) || t.contains(it) } },
            isSampleParser = true
        )
    }

    private fun inferSampleCategory(lowerName: String, categories: List<CategoryEntity>): String {
        val keywordMap = listOf(
            "hoodie" to "Hoodies",
            "sweat" to "Sweatshirts",
            "crew" to "Crewnecks",
            "polo" to "Polo Neck T-shirts",
            "shirt" to "Casual Shirts",
            "jacket" to "Jackets",
            "denim" to "Denim Jackets",
            "bomber" to "Bomber Jackets",
            "varsity" to "Varsity Jackets",
            "cargo" to "Cargo Pants",
            "jean" to "Jeans",
            "trouser" to "Formal Trousers",
            "pant" to "Wide Leg Pants",
            "pajama" to "Pajamas",
            "short" to "Shorts",
            "sneaker" to "Sneakers",
            "cap" to "Caps",
            "bag" to "Bags"
        )
        for ((kw, cat) in keywordMap) {
            if (lowerName.contains(kw)) return cat
        }
        return categories.firstOrNull { it.name == "T-shirts" }?.name ?: "T-shirts"
    }

    private fun describeHexColor(hex: String): String {
        val color = try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            return "Neutral"
        }
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val valB = hsv[2]

        if (valB < 0.18f) return "Charcoal Black"
        if (valB > 0.88f && sat < 0.14f) return "Warm Ivory"
        if (sat < 0.15f) return if (valB < 0.45f) "Slate Grey" else "Stone Grey"

        return when {
            hue < 18f || hue >= 340f -> if (valB < 0.55f) "Burgundy" else "Terracotta"
            hue < 45f -> if (sat < 0.4f) "Warm Sand" else "Ochre"
            hue < 75f -> "Olive Gold"
            hue < 165f -> if (valB < 0.45f) "Forest Olive" else "Sage"
            hue < 215f -> "Slate Blue"
            hue < 255f -> if (valB < 0.4f) "Deep Navy" else "Indigo"
            else -> "Plum"
        }
    }
}
