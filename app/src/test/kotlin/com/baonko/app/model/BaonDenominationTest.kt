package com.baonko.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BaonDenominationTest {

    @Test
    fun calculatePhpBreakdown_returnsEmptyForZeroNegativeAndNonFinite() {
        assertTrue(calculatePhpBreakdown(0.0).isEmpty)
        assertTrue(calculatePhpBreakdown(-0.0).isEmpty)
        assertTrue(calculatePhpBreakdown(-50.0).isEmpty)
        assertTrue(calculatePhpBreakdown(Double.NaN).isEmpty)
        assertTrue(calculatePhpBreakdown(Double.POSITIVE_INFINITY).isEmpty)
        assertTrue(calculatePhpBreakdown(0.1 + 0.2 - 0.3).isEmpty)
    }

    @Test
    fun calculatePhpBreakdown_for400Pesos_usesTwo200Bills() {
        val breakdown = calculatePhpBreakdown(400.0)
        assertEquals(
            listOf(DenominationCount(PhpDenomination.BILL_200, 2)),
            breakdown.bills
        )
        assertTrue(breakdown.coins.isEmpty())
    }

    @Test
    fun calculatePhpBreakdown_for175Pesos_respectsTwentyCoinVsBillPreference() {
        val withTwentyCoin = calculatePhpBreakdown(175.0, preferTwentyCoin = true)
        assertEquals(
            listOf(
                DenominationCount(PhpDenomination.BILL_100, 1),
                DenominationCount(PhpDenomination.BILL_50, 1)
            ),
            withTwentyCoin.bills
        )
        assertEquals(
            listOf(
                DenominationCount(PhpDenomination.COIN_20, 1),
                DenominationCount(PhpDenomination.COIN_5, 1)
            ),
            withTwentyCoin.coins
        )

        val withTwentyBill = calculatePhpBreakdown(175.0, preferTwentyCoin = false)
        assertEquals(
            listOf(
                DenominationCount(PhpDenomination.BILL_100, 1),
                DenominationCount(PhpDenomination.BILL_50, 1),
                DenominationCount(PhpDenomination.BILL_20, 1)
            ),
            withTwentyBill.bills
        )
        assertEquals(
            listOf(DenominationCount(PhpDenomination.COIN_5, 1)),
            withTwentyBill.coins
        )
    }

    @Test
    fun calculatePhpBreakdown_for1686Pesos_coversAllDenominations() {
        val breakdown = calculatePhpBreakdown(1686.0, preferTwentyCoin = true)
        assertEquals(
            listOf(
                DenominationCount(PhpDenomination.BILL_1000, 1),
                DenominationCount(PhpDenomination.BILL_500, 1),
                DenominationCount(PhpDenomination.BILL_100, 1),
                DenominationCount(PhpDenomination.BILL_50, 1)
            ),
            breakdown.bills
        )
        assertEquals(
            listOf(
                DenominationCount(PhpDenomination.COIN_20, 1),
                DenominationCount(PhpDenomination.COIN_10, 1),
                DenominationCount(PhpDenomination.COIN_5, 1),
                DenominationCount(PhpDenomination.COIN_1, 1)
            ),
            breakdown.coins
        )
    }

    @Test
    fun calculatePhpBreakdown_forPositiveSubPesoCentavos_showsSingleOnePesoCoin() {
        val breakdown = calculatePhpBreakdown(0.50)
        assertTrue(breakdown.bills.isEmpty())
        assertEquals(
            listOf(DenominationCount(PhpDenomination.COIN_1, 1)),
            breakdown.coins
        )
    }

    @Test
    fun buildMoneyDisplayPlan_capsLargeBalancesAndComputesOverflow() {
        val plan = buildMoneyDisplayPlan(calculatePhpBreakdown(15_525.0, preferTwentyCoin = true))
        assertEquals(
            listOf(
                PhpDenomination.BILL_1000,
                PhpDenomination.BILL_1000,
                PhpDenomination.BILL_1000,
                PhpDenomination.BILL_1000
            ),
            plan.visibleBills
        )
        assertEquals(12, plan.overflowBillCount)
        assertEquals(listOf(PhpDenomination.COIN_20, PhpDenomination.COIN_5), plan.visibleCoins)
        assertEquals(0, plan.overflowCoinCount)
        assertEquals("+12", formatOverflowBadge(plan.overflowBillCount))
    }

    @Test
    fun buildMoneyDisplayPlan_capsOverflowingCoinsAtFive() {
        val plan = buildMoneyDisplayPlan(calculatePhpBreakdown(39.0, preferTwentyCoin = true))
        assertTrue(plan.visibleBills.isEmpty())
        assertEquals(
            listOf(
                PhpDenomination.COIN_20,
                PhpDenomination.COIN_10,
                PhpDenomination.COIN_5,
                PhpDenomination.COIN_1,
                PhpDenomination.COIN_1
            ),
            plan.visibleCoins
        )
        assertEquals(2, plan.overflowCoinCount)
    }

    @Test
    fun buildMoneyDisplayPlan_handlesMaxBaonAmountWithoutOverflowError() {
        val plan = buildMoneyDisplayPlan(calculatePhpBreakdown(MAX_BAON_AMOUNT, preferTwentyCoin = true))
        assertEquals(MAX_VISIBLE_BILLS, plan.visibleBills.size)
        // 999,999,999 -> 999,999 x 1000 + 1 x 500 + 2 x 200 + 1 x 50 = 1,000,003 bills; minus 4 visible = 999,999
        assertEquals(999_999, plan.overflowBillCount)
        assertEquals("+999K", formatOverflowBadge(plan.overflowBillCount))
        assertEquals(MAX_VISIBLE_COINS, plan.visibleCoins.size)
        assertEquals(2, plan.overflowCoinCount)
    }

    @Test
    fun isPhpCurrency_identifiesPhpVariantsVsForeignCurrencies() {
        assertTrue(isPhpCurrency(""))
        assertTrue(isPhpCurrency("Pesos"))
        assertTrue(isPhpCurrency("peso"))
        assertTrue(isPhpCurrency("PHP"))
        assertTrue(isPhpCurrency("₱"))
        assertFalse(isPhpCurrency("USD"))
        assertFalse(isPhpCurrency("Dollars"))
        assertFalse(isPhpCurrency("EUR"))
        assertFalse(isPhpCurrency("JPY"))
    }

    @Test
    fun formatOverflowBadge_handlesBoundariesAndMillions() {
        assertEquals("+0", formatOverflowBadge(-1))
        assertEquals("+0", formatOverflowBadge(0))
        assertEquals("+999", formatOverflowBadge(999))
        assertEquals("+1K", formatOverflowBadge(1_000))
        assertEquals("+999K", formatOverflowBadge(999_999))
        assertEquals("+1M", formatOverflowBadge(1_000_000))
        assertEquals("+2M", formatOverflowBadge(2_500_000))
    }

    @Test
    fun calculatePhpBreakdown_handlesSubCentRoundingNegativeInfinityAndMultiEntryTotals() {
        assertTrue(calculatePhpBreakdown(0.004).isEmpty)
        assertTrue(calculatePhpBreakdown(Double.NEGATIVE_INFINITY).isEmpty)

        val largeAccumulatedBalance = 2_000_000_000.0
        val breakdown = calculatePhpBreakdown(largeAccumulatedBalance, preferTwentyCoin = true)
        assertEquals(
            listOf(DenominationCount(PhpDenomination.BILL_1000, 2_000_000)),
            breakdown.bills
        )
        assertTrue(breakdown.coins.isEmpty())

        val plan = buildMoneyDisplayPlan(breakdown)
        assertEquals(MAX_VISIBLE_BILLS, plan.visibleBills.size)
        assertEquals(1_999_996, plan.overflowBillCount)
        assertEquals("+1M", formatOverflowBadge(plan.overflowBillCount))
    }
}
