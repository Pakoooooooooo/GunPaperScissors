package com.pamage.gunpaperscissors.domain

// Runtime state for a player in a game
data class PlayerState(
    val id: String,
    val name: String,
    val backgroundIndex: Int = 0,
    val skinIndex: Int = 0,
    val clothesIndex: Int = 0,
    val lives: Int = 3,
    val bullets: Int = 2,
    val protectedLastTurn: Boolean = false,
    val usedDoubleShoot: Boolean = false,
    val usedSuperProtection: Boolean = false,
    val usedBomb: Boolean = false,
    val usedBlock: Boolean = false,
    val eliminatedAtTurn: Long? = null
)

fun availableClothesIndices(backgroundIndex: Int): List<Int> =
    (0..6).filterNot { clothesIndex ->
        when (clothesIndex to backgroundIndex) {
            1 to 4,
            0 to 6,
            2 to 5,
            3 to 1,
            3 to 2,
            4 to 6,
            5 to 3,
            6 to 6 -> true
            else -> false
        }
    }

fun normalizedClothesIndex(backgroundIndex: Int, clothesIndex: Int): Int =
    clothesIndex.takeIf { it in availableClothesIndices(backgroundIndex) }
        ?: availableClothesIndices(backgroundIndex).first()

fun randomClothesIndex(backgroundIndex: Int): Int =
    availableClothesIndices(backgroundIndex).random()
