package com.woodimension.app.data.preferences

/**
 * Where each registered product sits on the virtual display shelf. Slots are numbered left to
 * right, top to bottom. Saved on the phone only.
 */
object ShelfArrangement {

    /** Products per shelf plank. */
    const val SlotsPerRow = 4

    /** How many slots to show: every product plus a free row, at least two rows. */
    fun slotCount(productCount: Int): Int {
        val needed = productCount + SlotsPerRow
        val rows = ((needed + SlotsPerRow - 1) / SlotsPerRow).coerceAtLeast(2)
        return rows * SlotsPerRow
    }

    /**
     * The arrangement to show: saved places for products that still exist (if the slot is in
     * range and not taken), then any new products in the first free slots, in the given order.
     */
    fun arrange(productIds: List<Long>, saved: Map<Long, Int>, slotCount: Int = slotCount(productIds.size)): Map<Long, Int> {
        val result = linkedMapOf<Long, Int>()
        val taken = mutableSetOf<Int>()
        productIds.forEach { id ->
            val slot = saved[id]
            if (slot != null && slot in 0 until slotCount && taken.add(slot)) result[id] = slot
        }
        var next = 0
        productIds.filter { it !in result }.forEach { id ->
            while (next in taken) next++
            if (next < slotCount) {
                result[id] = next
                taken += next
            }
        }
        return result
    }

    /** Moves a product to [slot]; whatever was there swaps into the product's old place. */
    fun move(arrangement: Map<Long, Int>, productId: Long, slot: Int): Map<Long, Int> {
        val from = arrangement[productId] ?: return arrangement
        if (from == slot) return arrangement
        val occupant = arrangement.entries.firstOrNull { it.value == slot }?.key
        return arrangement.toMutableMap().apply {
            this[productId] = slot
            if (occupant != null) this[occupant] = from
        }
    }

    fun encode(slots: Map<Long, Int>): Set<String> = slots.map { (id, slot) -> "$id:$slot" }.toSet()

    fun decode(raw: Set<String>): Map<Long, Int> = raw.mapNotNull { entry ->
        val parts = entry.split(':')
        val id = parts.getOrNull(0)?.toLongOrNull()
        val slot = parts.getOrNull(1)?.toIntOrNull()
        if (id != null && slot != null && slot >= 0) id to slot else null
    }.toMap()
}
