package io.github.abusayed0206.ratelet

import org.junit.Assert.*
import org.junit.Test

class IconLayoutTest {
    @Test fun clockHeightIsIndependentOfDigitCount() {
        for (width in listOf(50, 90, 140)) for (suffix in listOf(false, true)) {
            assertEquals(27.5f, IconLayout.clock(width, 96, suffix).height, .001f)
        }
    }
    @Test fun shorterRunsRetainClockHeight() {
        assertEquals(29f, IconLayout.fit(70, 96, true).height, .001f)
    }
    @Test fun threeDigitsScaleUniformlyWithAndWithoutUnits() {
        for (suffix in listOf(false, true)) {
            val two = IconLayout.fit(140, 96, suffix)
            val three = IconLayout.fit(210, 96, suffix)
            assertTrue(three.height < two.height)
            assertEquals(210f / 96, 210 * three.scale / three.height, .001f)
        }
        assertTrue(IconLayout.fit(210,96,false).height > IconLayout.fit(210,96,true).height)
    }
    @Test fun noClippingAcrossFontWidths() {
        for (w in 20..400) for (suffix in listOf(false,true)) {
            val layout = IconLayout.fit(w, 96, suffix)
            assertTrue(layout.centerX - w * layout.scale / 2 >= .99f)
            assertTrue(layout.centerX + w * layout.scale / 2 <= if (suffix) 28.01f else 38.01f)
            assertTrue(layout.height <= 29.01f)
        }
    }
}
