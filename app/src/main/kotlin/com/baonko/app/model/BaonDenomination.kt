package com.baonko.app.model

import kotlin.math.round

const val MAX_VISIBLE_BILLS = 4
const val MAX_VISIBLE_COINS = 5

/**
 * Supported Philippine Peso paper bills and coins matching the sliced drawable assets.
 */
enum class PhpDenomination(
    val pesoValue: Int,
    val isBill: Boolean
) {
    BILL_1000(1000, true),
    BILL_500(500, true),
    BILL_200(200, true),
    BILL_100(100, true),
    BILL_50(50, true),
    BILL_20(20, true),
    COIN_20(20, false),
    COIN_10(10, false),
    COIN_5(5, false),
    COIN_1(1, false)
}

data class DenominationCount(
    val denomination: PhpDenomination,
    val count: Int
)

data class BaonBreakdown(
    val bills: List<DenominationCount>,
    val coins: List<DenominationCount>
) {
    val isEmpty: Boolean
        get() = bills.isEmpty() && coins.isEmpty()
}

data class MoneyDisplayPlan(
    val visibleBills: List<PhpDenomination>,
    val overflowBillCount: Int,
    val visibleCoins: List<PhpDenomination>,
    val overflowCoinCount: Int
) {
    val isEmpty: Boolean
        get() = visibleBills.isEmpty() && visibleCoins.isEmpty()
}

private val BASE_BILL_DENOMINATIONS = listOf(
    PhpDenomination.BILL_1000,
    PhpDenomination.BILL_500,
    PhpDenomination.BILL_200,
    PhpDenomination.BILL_100,
    PhpDenomination.BILL_50
)

private val BASE_COIN_DENOMINATIONS = listOf(
    PhpDenomination.COIN_10,
    PhpDenomination.COIN_5,
    PhpDenomination.COIN_1
)

/**
 * Breaks a daily baon balance into Philippine Peso bills and coins using integer cents
 * so floating-point precision drift never affects the visual representation.
 */
fun calculatePhpBreakdown(
    balance: Double,
    preferTwentyCoin: Boolean = true
): BaonBreakdown {
    if (!balance.isFinite()) return BaonBreakdown(emptyList(), emptyList())
    val normalized = normalizeAmount(balance)
    if (normalized <= 0.0) return BaonBreakdown(emptyList(), emptyList())

    val totalCents = round(normalized * 100.0).toLong()
    var remainingPesos = totalCents / 100L
    val centavos = totalCents % 100L

    if (remainingPesos == 0L && centavos > 0L) {
        return BaonBreakdown(
            bills = emptyList(),
            coins = listOf(DenominationCount(PhpDenomination.COIN_1, 1))
        )
    }

    val billDenominations = if (preferTwentyCoin) {
        BASE_BILL_DENOMINATIONS
    } else {
        BASE_BILL_DENOMINATIONS + PhpDenomination.BILL_20
    }
    val coinDenominations = if (preferTwentyCoin) {
        listOf(PhpDenomination.COIN_20) + BASE_COIN_DENOMINATIONS
    } else {
        BASE_COIN_DENOMINATIONS
    }

    val bills = mutableListOf<DenominationCount>()
    for (denomination in billDenominations) {
        val value = denomination.pesoValue.toLong()
        val count = remainingPesos / value
        if (count > 0L) {
            bills += DenominationCount(
                denomination = denomination,
                count = count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            )
            remainingPesos %= value
        }
    }

    val coins = mutableListOf<DenominationCount>()
    for (denomination in coinDenominations) {
        val value = denomination.pesoValue.toLong()
        val count = remainingPesos / value
        if (count > 0L) {
            coins += DenominationCount(
                denomination = denomination,
                count = count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            )
            remainingPesos %= value
        }
    }

    return BaonBreakdown(bills = bills, coins = coins)
}

/**
 * Caps visible bill and coin icons to prevent UI overflow on large balances
 * without allocating huge intermediate lists.
 */
fun buildMoneyDisplayPlan(
    breakdown: BaonBreakdown,
    maxVisibleBills: Int = MAX_VISIBLE_BILLS,
    maxVisibleCoins: Int = MAX_VISIBLE_COINS
): MoneyDisplayPlan {
    val (visibleBills, overflowBills) = capDenominationItems(breakdown.bills, maxVisibleBills)
    val (visibleCoins, overflowCoins) = capDenominationItems(breakdown.coins, maxVisibleCoins)
    return MoneyDisplayPlan(
        visibleBills = visibleBills,
        overflowBillCount = overflowBills,
        visibleCoins = visibleCoins,
        overflowCoinCount = overflowCoins
    )
}

private fun capDenominationItems(
    counts: List<DenominationCount>,
    maxVisible: Int
): Pair<List<PhpDenomination>, Int> {
    val limit = maxVisible.coerceAtLeast(0)
    val visible = ArrayList<PhpDenomination>(limit)
    var totalLong = 0L

    for (entry in counts) {
        if (entry.count <= 0) continue
        totalLong += entry.count.toLong()
        val remainingSlots = limit - visible.size
        if (remainingSlots > 0) {
            val takeCount = minOf(entry.count, remainingSlots)
            repeat(takeCount) {
                visible += entry.denomination
            }
        }
    }

    val overflow = (totalLong - visible.size)
        .coerceAtLeast(0L)
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()
    return visible to overflow
}

/**
 * Formats overflow badge text compactly (e.g., "+12", "+999K", "+1M").
 */
fun formatOverflowBadge(overflowCount: Int): String {
    val safe = overflowCount.coerceAtLeast(0)
    return when {
        safe < 1_000 -> "+$safe"
        safe < 1_000_000 -> "+${safe / 1_000}K"
        else -> "+${safe / 1_000_000}M"
    }
}
