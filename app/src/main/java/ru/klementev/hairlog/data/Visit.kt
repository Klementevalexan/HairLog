package ru.klementev.hairlog.data

/**
 * Один поход к парикмахеру.
 * price и tip в рублях, reminderMillis — когда напомнить.
 * withChild — поход вместе с сыном.
 */
data class Visit(
    val id: Long = 0L,
    val dateMillis: Long,
    val salon: String = "",
    val address: String = "",
    val service: String = "",
    val price: Int = 0,
    val tip: Int = 0,
    val reminderMillis: Long? = null,
    val withChild: Boolean = false
) {
    val total: Int get() = price + tip
}

/** Поход в будущем считается запланированным, остальные — состоявшимися. */
fun Visit.isPlanned(now: Long = System.currentTimeMillis()): Boolean = dateMillis > now
