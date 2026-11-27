package com.example.potioncalc.domain.usecase

import com.example.potioncalc.domain.repo.CatalogRepository
import com.example.potioncalc.domain.repo.PriceRepository
import java.math.BigDecimal

/** В user_prices хранятся только изменённые цены: цена, равная значению по умолчанию, удаляется. */
class SetUserPrice(private val catalog: CatalogRepository, private val prices: PriceRepository) {
    suspend operator fun invoke(itemId: String, price: BigDecimal) {
        val default = catalog.ingredients().firstOrNull { it.id == itemId }?.defaultPrice
        if (default != null && default.compareTo(price) == 0) prices.resetPrice(itemId)
        else prices.setPrice(itemId, price)
    }
}
