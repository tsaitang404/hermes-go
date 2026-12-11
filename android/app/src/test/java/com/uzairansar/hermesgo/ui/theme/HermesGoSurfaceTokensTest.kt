package com.uzairansar.hermesgo.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HermesGoSurfaceTokensTest {
    @Test
    fun darkBackdropMatchesIosBlack() {
        assertEquals(Color.Black, DarkHermesGoSurfaceTokens.background)
    }

    @Test
    fun darkGlassTintIsNeutralAndTranslucent() {
        val tint = DarkHermesGoSurfaceTokens.glassTint

        assertEquals(tint.red, tint.green, 0.0001f)
        assertEquals(tint.green, tint.blue, 0.0001f)
        assertTrue(tint.alpha in 0.05f..0.12f)
    }
}
