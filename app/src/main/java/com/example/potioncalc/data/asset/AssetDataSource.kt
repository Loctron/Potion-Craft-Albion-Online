package com.example.potioncalc.data.asset

import android.content.Context
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.domain.model.RecipeLine
import com.example.potioncalc.domain.model.Seed
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.math.BigDecimal

@Serializable
data class RecipeLineDto(@SerialName("item_id") val itemId: String, val qty: Int)

@Serializable
data class PotionDto(
    @SerialName("potion_id") val potionId: String,
    val name: String,
    val tier: Int,
    val type: String,
    val size: String = "regular", // small | regular | large — группа названия, определяет кол-во экстракта
    @SerialName("output_qty") val outputQty: Int,
    @SerialName("enchant_extract_qty") val enchantExtractQty: Int,
    val ingredients: List<RecipeLineDto>,
)

@Serializable
data class IngredientDto(
    @SerialName("item_id") val itemId: String,
    val name: String,
    val tier: Int,
    @SerialName("is_artifact") val isArtifact: Boolean,
    @SerialName("default_price") val defaultPrice: Double? = null,
)

@Serializable
data class SeedDto(
    @SerialName("seed_id") val seedId: String,
    val name: String,
    val tier: Int,
    val price: Double,
)

class AssetDataSource(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private inline fun <reified T> read(file: String): T =
        context.assets.open(file).bufferedReader(Charsets.UTF_8).use { json.decodeFromString<T>(it.readText()) }

    fun potions(): List<Potion> = read<List<PotionDto>>("recipes.json").map {
        Potion(
            id = it.potionId, name = it.name, tier = it.tier, isArtifact = it.type == "artifact",
            outputQty = it.outputQty, enchantExtractQty = it.enchantExtractQty,
            lines = it.ingredients.map { l -> RecipeLine(l.itemId, l.qty) },
        )
    }

    fun ingredients(): List<Ingredient> = read<List<IngredientDto>>("ingredients.json").map {
        Ingredient(it.itemId, it.name, it.tier, it.isArtifact, it.defaultPrice?.let { p -> BigDecimal.valueOf(p) })
    }

    fun seeds(): List<Seed> = read<List<SeedDto>>("seeds.json").map {
        Seed(it.seedId, it.name, it.tier, BigDecimal.valueOf(it.price))
    }
}
