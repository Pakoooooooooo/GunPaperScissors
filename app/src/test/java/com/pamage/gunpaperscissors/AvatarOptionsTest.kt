package com.pamage.gunpaperscissors

import com.pamage.gunpaperscissors.domain.availableClothesIndices
import com.pamage.gunpaperscissors.domain.normalizedClothesIndex
import com.pamage.gunpaperscissors.domain.randomClothesIndex
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AvatarOptionsTest {
    @Test
    fun forbiddenClothesAreExcludedForTheirBackgrounds() {
        val forbiddenCombinations = listOf(
            1 to 4,
            0 to 6,
            2 to 5,
            3 to 1,
            3 to 2,
            4 to 6,
            5 to 3,
            6 to 6
        )

        forbiddenCombinations.forEach { (clothesIndex, backgroundIndex) ->
            assertFalse(clothesIndex in availableClothesIndices(backgroundIndex))
            assertTrue(
                normalizedClothesIndex(backgroundIndex, clothesIndex) in
                    availableClothesIndices(backgroundIndex)
            )
        }
    }

    @Test
    fun randomClothesAreAlwaysAllowedForSelectedBackground() {
        (0..6).forEach { backgroundIndex ->
            repeat(100) {
                assertTrue(
                    randomClothesIndex(backgroundIndex) in
                        availableClothesIndices(backgroundIndex)
                )
            }
        }
    }
}
