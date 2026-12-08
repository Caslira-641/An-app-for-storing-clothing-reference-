package com.example.data.local

import com.example.data.model.CategoryGroup
import com.example.data.model.DetectedGarmentItem
import com.example.data.model.ExtractedOcrData
import com.example.data.model.GarmentCharacteristics
import com.example.data.model.ManufacturingNotes
import com.example.data.model.ProductionStatus
import org.json.JSONArray
import org.json.JSONObject

object JsonCodec {

    fun encodeStringList(items: List<String>): String {
        val array = JSONArray()
        items.forEach { array.put(it) }
        return array.toString()
    }

    fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { idx ->
                array.optString(idx).takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeFloatList(items: List<Float>): String {
        val array = JSONArray()
        items.forEach { array.put(it.toDouble()) }
        return array.toString()
    }

    fun decodeFloatList(json: String?): List<Float> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { idx -> array.optDouble(idx, 0.0).toFloat() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeGarmentCharacteristics(c: GarmentCharacteristics): String =
        JSONObject().apply {
            putOpt("garmentType", c.garmentType)
            putOpt("fitSilhouette", c.fitSilhouette)
            putOpt("neckline", c.neckline)
            putOpt("collarType", c.collarType)
            putOpt("sleeveStyle", c.sleeveStyle)
            putOpt("hemShape", c.hemShape)
            putOpt("pocketPlacement", c.pocketPlacement)
            putOpt("closures", c.closures)
            putOpt("constructionDetails", c.constructionDetails)
            putOpt("visiblePatterns", c.visiblePatterns)
            putOpt("mainColor", c.mainColor)
            put("secondaryColors", JSONArray(c.secondaryColors))
            putOpt("graphicPlacement", c.graphicPlacement)
            putOpt("printStyle", c.printStyle)
            putOpt("embroideryDetails", c.embroideryDetails)
            putOpt("estimatedFabricAppearance", c.estimatedFabricAppearance)
        }.toString()

    fun decodeGarmentCharacteristics(json: String?): GarmentCharacteristics {
        if (json.isNullOrBlank()) return GarmentCharacteristics()
        return try {
            val obj = JSONObject(json)
            GarmentCharacteristics(
                garmentType = obj.optStringOrNull("garmentType"),
                fitSilhouette = obj.optStringOrNull("fitSilhouette"),
                neckline = obj.optStringOrNull("neckline"),
                collarType = obj.optStringOrNull("collarType"),
                sleeveStyle = obj.optStringOrNull("sleeveStyle"),
                hemShape = obj.optStringOrNull("hemShape"),
                pocketPlacement = obj.optStringOrNull("pocketPlacement"),
                closures = obj.optStringOrNull("closures"),
                constructionDetails = obj.optStringOrNull("constructionDetails"),
                visiblePatterns = obj.optStringOrNull("visiblePatterns"),
                mainColor = obj.optStringOrNull("mainColor"),
                secondaryColors = obj.optJSONArray("secondaryColors")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                } ?: emptyList(),
                graphicPlacement = obj.optStringOrNull("graphicPlacement"),
                printStyle = obj.optStringOrNull("printStyle"),
                embroideryDetails = obj.optStringOrNull("embroideryDetails"),
                estimatedFabricAppearance = obj.optStringOrNull("estimatedFabricAppearance")
            )
        } catch (_: Exception) {
            GarmentCharacteristics()
        }
    }

    fun encodeOcrData(o: ExtractedOcrData): String =
        JSONObject().apply {
            putOpt("visibleText", o.visibleText)
            putOpt("productName", o.productName)
            putOpt("brandName", o.brandName)
            putOpt("platformOrWebsite", o.platformOrWebsite)
            putOpt("productDescription", o.productDescription)
            putOpt("price", o.price)
            putOpt("sourceClues", o.sourceClues)
        }.toString()

    fun decodeOcrData(json: String?): ExtractedOcrData {
        if (json.isNullOrBlank()) return ExtractedOcrData()
        return try {
            val obj = JSONObject(json)
            ExtractedOcrData(
                visibleText = obj.optStringOrNull("visibleText"),
                productName = obj.optStringOrNull("productName"),
                brandName = obj.optStringOrNull("brandName"),
                platformOrWebsite = obj.optStringOrNull("platformOrWebsite"),
                productDescription = obj.optStringOrNull("productDescription"),
                price = obj.optStringOrNull("price"),
                sourceClues = obj.optStringOrNull("sourceClues")
            )
        } catch (_: Exception) {
            ExtractedOcrData()
        }
    }

    fun encodeDetectedItems(items: List<DetectedGarmentItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("label", item.label)
                put("categoryName", item.categoryName)
                putOpt("subcategoryName", item.subcategoryName)
                putOpt("fit", item.fit)
                putOpt("color", item.color)
                put("description", item.description)
                put("cropLeft", item.cropLeft.toDouble())
                put("cropTop", item.cropTop.toDouble())
                put("cropRight", item.cropRight.toDouble())
                put("cropBottom", item.cropBottom.toDouble())
            })
        }
        return array.toString()
    }

    fun decodeDetectedItems(json: String?): List<DetectedGarmentItem> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { idx ->
                val obj = array.optJSONObject(idx) ?: return@mapNotNull null
                DetectedGarmentItem(
                    id = obj.optString("id"),
                    label = obj.optString("label"),
                    categoryName = obj.optString("categoryName"),
                    subcategoryName = obj.optStringOrNull("subcategoryName"),
                    fit = obj.optStringOrNull("fit"),
                    color = obj.optStringOrNull("color"),
                    description = obj.optString("description"),
                    cropLeft = obj.optDouble("cropLeft", 0.1).toFloat(),
                    cropTop = obj.optDouble("cropTop", 0.1).toFloat(),
                    cropRight = obj.optDouble("cropRight", 0.9).toFloat(),
                    cropBottom = obj.optDouble("cropBottom", 0.9).toFloat()
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeManufacturingNotes(notes: ManufacturingNotes): String =
        JSONObject().apply {
            put("fabricSpec", notes.fabricSpec)
            put("gsm", notes.gsm)
            put("supplier", notes.supplier)
            put("estimatedCost", notes.estimatedCost)
            put("modificationIdeas", notes.modificationIdeas)
            put("productionStatus", notes.productionStatus.name)
            put("freeformNotes", notes.freeformNotes)
        }.toString()

    fun decodeManufacturingNotes(json: String?): ManufacturingNotes {
        if (json.isNullOrBlank()) return ManufacturingNotes()
        return try {
            val obj = JSONObject(json)
            val statusStr = obj.optString("productionStatus", ProductionStatus.CONCEPT.name)
            val status = ProductionStatus.entries.firstOrNull { it.name == statusStr }
                ?: ProductionStatus.CONCEPT
            ManufacturingNotes(
                fabricSpec = obj.optString("fabricSpec"),
                gsm = obj.optString("gsm"),
                supplier = obj.optString("supplier"),
                estimatedCost = obj.optString("estimatedCost"),
                modificationIdeas = obj.optString("modificationIdeas"),
                productionStatus = status,
                freeformNotes = obj.optString("freeformNotes")
            )
        } catch (_: Exception) {
            ManufacturingNotes()
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = optString(key)
        return v.takeIf { it.isNotBlank() && it != "null" }
    }
}

object CategorySeedData {
    fun defaultCategories(): List<CategoryEntity> {
        val list = mutableListOf<CategoryEntity>()
        var order = 0

        fun add(group: CategoryGroup, names: List<String>, parentId: String? = null) {
            names.forEach { name ->
                list += CategoryEntity(
                    id = "seed_${group.name.lowercase()}_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                    name = name,
                    group = group,
                    parentId = parentId,
                    sortOrder = order++,
                    isCustom = false
                )
            }
        }

        val topwear = listOf(
            "T-shirts", "Oversized T-shirts", "Regular Fit T-shirts", "Boxy Fit T-shirts",
            "Ringer T-shirts", "Graphic T-shirts", "Plain T-shirts", "Polo Neck T-shirts",
            "Knitted Polos", "Zipper Polos", "Shirts", "Casual Shirts", "Formal Shirts",
            "Cuban Collar Shirts", "Hoodies", "Sweatshirts", "Crewnecks", "Jerseys", "Tank Tops"
        )
        add(CategoryGroup.TOPWEAR, topwear)

        val bottomwear = listOf(
            "Jeans", "Baggy Jeans", "Straight Fit Jeans", "Slim Fit Jeans",
            "Bootcut Jeans", "Distressed Jeans", "Cargo Pants", "Wide Leg Pants",
            "Straight Fit Pants", "Formal Trousers", "Joggers", "Pajamas",
            "Lounge Pants", "Shorts"
        )
        add(CategoryGroup.BOTTOMWEAR, bottomwear)

        val outerwear = listOf(
            "Jackets", "Denim Jackets", "Bomber Jackets", "Varsity Jackets", "Windbreakers", "Coats"
        )
        add(CategoryGroup.OUTERWEAR, outerwear)

        val other = listOf(
            "Footwear", "Sneakers", "Caps", "Bags", "Belts", "Accessories"
        )
        add(CategoryGroup.OTHER, other)

        val designLibrary = listOf(
            "Typography", "Graphic Prints", "Illustrations", "Logos", "Embroidery",
            "Patterns", "Textures", "Abstract Graphics", "Placement Designs",
            "Front Chest Prints", "Back Prints", "Sleeve Graphics", "Neck Labels",
            "Brand Labels", "Color Combinations", "Fabric References"
        )
        add(CategoryGroup.DESIGN_LIBRARY, designLibrary)

        return list
    }
}
