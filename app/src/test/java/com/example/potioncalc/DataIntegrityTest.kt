package com.example.potioncalc

import com.example.potioncalc.data.asset.IngredientDto
import com.example.potioncalc.data.asset.PotionDto
import com.example.potioncalc.data.asset.SeedDto
import com.example.potioncalc.domain.parseDecimal
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DataIntegrityTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun text(name: String) = File("src/main/assets/$name").readText()

    private val potions = json.decodeFromString<List<PotionDto>>(text("recipes.json"))
    private val ingredients = json.decodeFromString<List<IngredientDto>>(text("ingredients.json"))

    @Test fun everyRecipeLineReferencesKnownIngredient() {
        val ids = ingredients.map { it.itemId }.toSet()
        potions.forEach { p -> p.ingredients.forEach { assertTrue("${p.potionId}: ${it.itemId}", it.itemId in ids) } }
    }

    @Test fun artifactPotionsHaveExactlyOneArtifactAndOutputTen() {
        val artifacts = ingredients.filter { it.isArtifact }.map { it.itemId }.toSet()
        potions.forEach { p ->
            val n = p.ingredients.count { it.itemId in artifacts }
            if (p.type == "artifact") { assertEquals(p.potionId, 1, n); assertEquals(10, p.outputQty) }
            else { assertEquals(p.potionId, 0, n); assertEquals(5, p.outputQty) }
        }
    }

    /** Таблица экстрактов: малые 5/10, обычные 15/30, большие 45/90 (артефактные ×2). Не зависит от уровня .1–.3. */
    @Test fun extractQuantitiesFollowTable() {
        val base = mapOf("small" to 5, "regular" to 15, "large" to 45)
        potions.forEach { p ->
            val expected = base.getValue(p.size) * (if (p.type == "artifact") 2 else 1)
            assertEquals(p.potionId, expected, p.enchantExtractQty)
        }
        assertEquals(15, potions.first { it.potionId == "T4_POTION_HEAL" }.enchantExtractQty)
        assertEquals(10, potions.first { it.potionId == "T4_POTION_TORNADO" }.enchantExtractQty)
        assertEquals(5, potions.first { it.potionId == "T4_POTION_COOLDOWN" }.enchantExtractQty)
        assertEquals(30, potions.first { it.potionId == "T6_POTION_BERSERK" }.enchantExtractQty)
        assertEquals(45, potions.first { it.potionId == "T8_POTION_CLEANSE" }.enchantExtractQty)
        assertEquals(90, potions.first { it.potionId == "T8_POTION_TORNADO" }.enchantExtractQty)
    }

    /** Тир артефакта: T3–T4 → T3, T5–T6 → T5, T7–T8 → T7. */
    @Test fun artifactTierMatchesPotionTier() {
        val artifacts = ingredients.filter { it.isArtifact }.associate { it.itemId to it.tier }
        potions.filter { it.type == "artifact" }.forEach { p ->
            val art = p.ingredients.first { it.itemId in artifacts }
            val expected = when (p.tier) { 3, 4 -> 3; 5, 6 -> 5; else -> 7 }
            assertEquals(p.potionId, expected, artifacts.getValue(art.itemId))
        }
    }

    @Test fun potionIdsAndNamesAreUnique() {
        assertEquals(potions.size, potions.map { it.potionId }.toSet().size)
        assertEquals(potions.size, potions.map { it.name }.toSet().size)
    }

    @Test fun extractsExist() {
        (1..3).forEach { l -> assertTrue(ingredients.any { it.itemId == "T1_ALCHEMY_EXTRACT_LEVEL$l" }) }
        assertTrue(json.decodeFromString<List<SeedDto>>(text("seeds.json")).isNotEmpty())
    }

    @Test fun decimalParsingAcceptsCommaAndDot() {
        assertEquals(parseDecimal("36,7"), parseDecimal("36.7"))
        assertNull(parseDecimal("")); assertNull(parseDecimal("abc")); assertNull(parseDecimal("1.2.3"))
    }
}
