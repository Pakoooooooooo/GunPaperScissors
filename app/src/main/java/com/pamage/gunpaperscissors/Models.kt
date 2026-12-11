package com.pamage.gunpaperscissors.domain

// Runtime state for a player in a game
data class PlayerState(
    val id: String,
    val name: String,
    val backgroundIndex: Int = 0,
    val lives: Int = 3,
    val bullets: Int = 2,
    val protectedLastTurn: Boolean = false,
    val usedDoubleShoot: Boolean = false,
    val usedSuperProtection: Boolean = false,
    val usedBomb: Boolean = false,
    val usedBlock: Boolean = false,
    val eliminatedAtTurn: Long? = null
)
