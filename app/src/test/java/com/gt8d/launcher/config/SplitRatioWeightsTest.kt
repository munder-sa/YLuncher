package com.gt8d.launcher.config

import org.junit.Assert.assertEquals
import org.junit.Test

class SplitRatioWeightsTest {
    @Test
    fun displayWeightsMatchAllFiveRatios() {
        val expected = mapOf(
            SplitRatio.R3_7 to (3f to 7f),
            SplitRatio.R4_6 to (4f to 6f),
            SplitRatio.R5_5 to (5f to 5f),
            SplitRatio.R6_4 to (6f to 4f),
            SplitRatio.R7_3 to (7f to 3f),
        )
        assertEquals(expected, SplitRatio.entries.associateWith { it.displayWeights() })
    }
}
