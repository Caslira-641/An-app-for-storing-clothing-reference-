package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.CategorySeedData
import com.example.data.local.JsonCodec
import com.example.data.media.ImageProcessor
import com.example.data.model.ManufacturingNotes
import com.example.data.model.ProductionStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches ThreadVault`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ThreadVault", context.getString(R.string.app_name))
    }

    @Test
    fun `default category taxonomy seeds topwear bottomwear outerwear other and design library`() {
        val seeds = CategorySeedData.defaultCategories()
        assertTrue(seeds.any { it.name == "Oversized T-shirts" })
        assertTrue(seeds.any { it.name == "Baggy Jeans" })
        assertTrue(seeds.any { it.name == "Denim Jackets" })
        assertTrue(seeds.any { it.name == "Back Prints" })
        assertTrue(seeds.any { it.name == "Neck Labels" })
    }

    @Test
    fun `manufacturing notes json codec round trip`() {
        val notes = ManufacturingNotes(
            fabricSpec = "100% Combed Ring-Spun Cotton",
            gsm = "240 GSM",
            supplier = "Atelier Knit Mill",
            estimatedCost = "$11.50",
            modificationIdeas = "Increase collar rib to 2.5cm",
            productionStatus = ProductionStatus.SAMPLING,
            freeformNotes = "Try washed black enzyme finish"
        )
        val encoded = JsonCodec.encodeManufacturingNotes(notes)
        val decoded = JsonCodec.decodeManufacturingNotes(encoded)
        assertEquals(notes, decoded)
    }

    @Test
    fun `image processor and placeholder ai extract palette and sample metadata`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val processor = ImageProcessor(context)
        val ai = PlaceholderAiRepository(processor)

        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(24, 24, 24))

        val meta = processor.importFromBitmap(bmp, "oversized_black_back_graphic.png")
        assertTrue(meta.sha256Hash.isNotBlank())
        assertEquals(16, meta.perceptualDHash.length)
        assertTrue(meta.dominantColorsHex.isNotEmpty())

        val result = ai.analyzeClothingImage(
            bitmap = bmp,
            fileName = "oversized_black_back_graphic.png",
            sourceHint = null,
            categories = CategorySeedData.defaultCategories()
        )
        assertTrue(result.isSampleAnalysis)
        assertFalse(ai.isLiveGeminiConnected)
        assertTrue(result.designCategories.contains("Back Prints"))
    }
}
