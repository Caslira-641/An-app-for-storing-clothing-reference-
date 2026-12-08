package com.example.data.model

import java.util.UUID

enum class ReferenceStatus(val label: String) {
    UPLOADED("Uploaded"),
    WAITING_FOR_ANALYSIS("Waiting for analysis"),
    ANALYSING("Analysing"),
    READY_FOR_REVIEW("Ready for review"),
    SAVED("Saved"),
    FAILED("Failed")
}

enum class ImageSubjectType(val label: String) {
    SINGLE_GARMENT("Single Garment"),
    MULTIPLE_GARMENTS("Multiple Garments"),
    OUTFIT("Full Outfit"),
    FASHION_MODEL("Fashion Model"),
    PRODUCT_PHOTO("Product Photo"),
    CLOTHING_SCREENSHOT("Clothing Screenshot"),
    GRAPHIC_DESIGN("Graphic Design"),
    FABRIC_TEXTURE("Fabric / Texture"),
    ACCESSORY("Accessory"),
    NON_FASHION("Non-Fashion"),
    UNCERTAIN("Uncertain")
}

enum class SyncStatus(val label: String) {
    LOCAL_ONLY("Local Only"),
    PENDING_UPLOAD("Pending Upload"),
    SYNCED("Synced"),
    CONFLICT("Sync Conflict")
}

enum class ProductionStatus(val label: String) {
    CONCEPT("Concept"),
    SAMPLING("Sampling"),
    TECH_PACK("Tech Pack"),
    SOURCING("Sourcing"),
    IN_PRODUCTION("In Production"),
    ARCHIVED("Archived")
}

enum class CategoryGroup(val label: String) {
    TOPWEAR("Topwear"),
    BOTTOMWEAR("Bottomwear"),
    OUTERWEAR("Outerwear"),
    OTHER("Other"),
    DESIGN_LIBRARY("Design Library")
}

data class GarmentCharacteristics(
    val garmentType: String? = null,
    val fitSilhouette: String? = null,
    val neckline: String? = null,
    val collarType: String? = null,
    val sleeveStyle: String? = null,
    val hemShape: String? = null,
    val pocketPlacement: String? = null,
    val closures: String? = null,
    val constructionDetails: String? = null,
    val visiblePatterns: String? = null,
    val mainColor: String? = null,
    val secondaryColors: List<String> = emptyList(),
    val graphicPlacement: String? = null,
    val printStyle: String? = null,
    val embroideryDetails: String? = null,
    val estimatedFabricAppearance: String? = null
)

data class ExtractedOcrData(
    val visibleText: String? = null,
    val productName: String? = null,
    val brandName: String? = null,
    val platformOrWebsite: String? = null,
    val productDescription: String? = null,
    val price: String? = null,
    val sourceClues: String? = null
)

data class DetectedGarmentItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val categoryName: String,
    val subcategoryName: String? = null,
    val fit: String? = null,
    val color: String? = null,
    val description: String = "",
    val cropLeft: Float = 0.1f,
    val cropTop: Float = 0.1f,
    val cropRight: Float = 0.9f,
    val cropBottom: Float = 0.9f
)

data class ManufacturingNotes(
    val fabricSpec: String = "",
    val gsm: String = "",
    val supplier: String = "",
    val estimatedCost: String = "",
    val modificationIdeas: String = "",
    val productionStatus: ProductionStatus = ProductionStatus.CONCEPT,
    val freeformNotes: String = ""
)

data class AiAnalysisResult(
    val suggestedTitle: String,
    val shortDescription: String,
    val imageType: ImageSubjectType,
    val mainGarmentCategory: String?,
    val subcategories: List<String>,
    val designCategories: List<String>,
    val tags: List<String>,
    val colorPaletteHex: List<String>,
    val garmentCharacteristics: GarmentCharacteristics,
    val ocrData: ExtractedOcrData,
    val detectedItems: List<DetectedGarmentItem> = emptyList(),
    val sourcePlatform: String? = null,
    val confidenceScore: Float = 0f,
    val uncertainFields: List<String> = emptyList(),
    val isSampleAnalysis: Boolean = true
)

data class ParsedSearchQuery(
    val keywords: List<String>,
    val garmentTypes: List<String>,
    val colors: List<String>,
    val fits: List<String>,
    val designStyles: List<String>,
    val isSampleParser: Boolean = true
)

data class DuplicateMatch(
    val existingReferenceId: String,
    val existingTitle: String,
    val existingThumbnailPath: String,
    val matchType: DuplicateMatchType,
    val similarityPercent: Int
)

enum class DuplicateMatchType(val label: String) {
    EXACT_FILE("Exact Duplicate"),
    NEAR_IDENTICAL("Near-Identical Image"),
    SIMILAR_ANGLE("Similar Garment / Screenshot")
}

data class ImportQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val sourceUriString: String,
    val referenceId: String? = null,
    val thumbnailPath: String? = null,
    val status: ReferenceStatus = ReferenceStatus.UPLOADED,
    val duplicateMatch: DuplicateMatch? = null,
    val errorMessage: String? = null,
    val isFromInboxShare: Boolean = false
)

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Editorial Light"),
    DARK("Atelier Dark")
}

enum class GalleryLayoutMode(val label: String) {
    MASONRY("Masonry"),
    GRID("Uniform Grid")
}
