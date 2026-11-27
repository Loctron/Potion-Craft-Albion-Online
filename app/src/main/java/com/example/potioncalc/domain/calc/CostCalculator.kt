package com.example.potioncalc.domain.calc

import com.example.potioncalc.domain.model.CalcInput
import com.example.potioncalc.domain.model.CalcResult
import java.math.BigDecimal
import java.math.MathContext

private val HUNDRED = BigDecimal(100)
private val MC = MathContext.DECIMAL128

/**
 * Возврат применяется только к возвратным ингредиентам; артефакты — в полном количестве.
 * Предполагается, что у всех строк задана цена (проверяется вызывающей стороной).
 */
fun calculate(input: CalcInput): CalcResult {
    val rr = input.returnRatePercent.divide(HUNDRED, MC)
    val tax = input.taxPercent.divide(HUNDRED, MC)
    val n = BigDecimal(input.outputQty)

    var returnable = BigDecimal.ZERO
    var nonReturnable = BigDecimal.ZERO
    for (line in input.lines) {
        val sum = BigDecimal(line.qty).multiply(line.unitPrice ?: BigDecimal.ZERO)
        if (line.isArtifact) nonReturnable += sum else returnable += sum
    }

    val batchCost = returnable.multiply(BigDecimal.ONE - rr, MC) + nonReturnable
    val unitCost = batchCost.divide(n, MC)
    val oneMinusTax = BigDecimal.ONE - tax
    val breakEven = if (oneMinusTax.signum() > 0) unitCost.divide(oneMinusTax, MC) else null

    val price = input.salePrice
    if (price == null) {
        return CalcResult(batchCost, unitCost, null, null, null, breakEven)
    }
    val revenue = price.multiply(oneMinusTax, MC)
    val profitUnit = revenue - unitCost
    val profitBatch = profitUnit.multiply(n, MC)
    val margin = if (unitCost.signum() > 0) profitUnit.divide(unitCost, MC).multiply(HUNDRED, MC) else null
    return CalcResult(batchCost, unitCost, profitUnit, profitBatch, margin, breakEven)
}
