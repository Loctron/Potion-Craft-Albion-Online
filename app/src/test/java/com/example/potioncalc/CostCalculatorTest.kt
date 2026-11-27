package com.example.potioncalc

import com.example.potioncalc.domain.calc.calculate
import com.example.potioncalc.domain.model.CalcInput
import com.example.potioncalc.domain.model.PricedLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import java.math.BigDecimal
import java.math.RoundingMode
import org.junit.Test

/** Контрольные примеры из приложения Б.10 ТЗ. Цены условные: лопух 100, яйца 50, артефакт 2000. */
class CostCalculatorTest {
    private fun d(s: String) = BigDecimal(s)
    private fun assertMoney(expected: String, actual: BigDecimal?) {
        assertNotNull(actual)
        assertEquals(d(expected), actual!!.setScale(2, RoundingMode.HALF_UP))
    }

    private val heal = listOf(
        PricedLine("T4_BURDOCK", 24, d("100"), false),
        PricedLine("T3_EGG", 6, d("50"), false),
    )
    private val tornado = listOf(
        PricedLine("T4_BURDOCK", 16, d("100"), false),
        PricedLine("T5_ALCHEMY_RARE_EAGLE", 1, d("2000"), true),
    )

    @Test fun healWithoutReturn_isSumOfRefundable() {
        val r = calculate(CalcInput(heal, 5, d("0"), null, d("6.5")))
        assertMoney("2700.00", r.batchCost)
    }

    @Test fun healWithReturn() {
        val r = calculate(CalcInput(heal, 5, d("36.7"), null, d("6.5")))
        assertMoney("1709.10", r.batchCost)
        assertMoney("341.82", r.unitCost)
        assertNull(r.profitPerUnit); assertNull(r.profitPerBatch); assertNull(r.marginPercent)
    }

    @Test fun tornado_artifactIsNotReturned() {
        val r = calculate(CalcInput(tornado, 10, d("36.7"), null, d("6.5")))
        assertMoney("3012.80", r.batchCost)
        assertMoney("301.28", r.unitCost)
        val r0 = calculate(CalcInput(tornado, 10, d("99"), null, d("6.5")))
        assertMoney("2016.00", r0.batchCost)   // 1600 × 0.01 + 2000
    }

    @Test fun healProfit() {
        val r = calculate(CalcInput(heal, 5, d("36.7"), d("500"), d("6.5")))
        assertMoney("125.68", r.profitPerUnit)
        assertMoney("628.40", r.profitPerBatch)
        assertMoney("36.77", r.marginPercent)
        assertMoney("365.58", r.breakEvenPrice)   // 341.82 / 0.935
    }

    @Test fun lossIsNegative() {
        val r = calculate(CalcInput(heal, 5, d("0"), d("100"), d("6.5")))
        assertEquals(-1, r.profitPerUnit!!.signum())
    }
}
