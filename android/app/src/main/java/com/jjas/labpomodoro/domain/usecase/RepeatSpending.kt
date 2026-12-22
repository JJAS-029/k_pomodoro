package com.jjas.labpomodoro.domain.usecase

/**
 * Qué repetidos se gastan al pagar [amount]: siempre del elemento con más sobrantes (en empate, el
 * de número atómico menor), para no dejar a nadie en cero. La usan la compra y el diálogo que la
 * anuncia, así lo que se dice es lo que se descuenta.
 */
object RepeatSpending {

    /** [spare]: número atómico → repetidos (cantidad − 1). null si no alcanza. */
    fun plan(spare: Map<Int, Int>, amount: Int): Map<Int, Int>? {
        val left = spare.filterValues { it > 0 }.toSortedMap()
        if (left.values.sum() < amount) return null
        val plan = sortedMapOf<Int, Int>()
        repeat(amount) {
            val z = left.maxBy { it.value }.key
            left[z] = left.getValue(z) - 1
            plan[z] = (plan[z] ?: 0) + 1
        }
        return plan
    }
}
