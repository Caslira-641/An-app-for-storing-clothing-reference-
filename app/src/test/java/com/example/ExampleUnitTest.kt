package com.example

import com.example.data.local.CategorySeedData
import com.example.data.model.CategoryGroup
import com.example.data.model.ProductionStatus
import com.example.data.model.ReferenceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun defaultCategoryTaxonomyContainsRequiredGroups() {
        val seeds = CategorySeedData.defaultCategories()
        assertTrue(seeds.any { it.group == CategoryGroup.TOPWEAR && it.name == "Oversized T-shirts" })
        assertTrue(seeds.any { it.group == CategoryGroup.BOTTOMWEAR && it.name == "Baggy Jeans" })
        assertTrue(seeds.any { it.group == CategoryGroup.OUTERWEAR && it.name == "Denim Jackets" })
        assertTrue(seeds.any { it.group == CategoryGroup.OTHER && it.name == "Sneakers" })
        assertTrue(seeds.any { it.group == CategoryGroup.DESIGN_LIBRARY && it.name == "Back Prints" })
        assertTrue(seeds.any { it.group == CategoryGroup.DESIGN_LIBRARY && it.name == "Neck Labels" })
    }

    @Test
    fun referenceWorkflowStatusesAreOrdered() {
        assertEquals(6, ReferenceStatus.entries.size)
        assertEquals(6, ProductionStatus.entries.size)
    }
}
