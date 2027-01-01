package com.polymorphicstudio.cubbles

import com.polymorphicstudio.cubbles.ui.GameStyle
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshots at the sizes Google Play asks for, written to app/build/screens as shot-*.png. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class StoreShotsTest : PlayThrough() {
    @Test @Config(qualifiers = "w360dp-h640dp-480dpi")
    fun phone() = walkThrough("shot-phone", GameStyle.WATERCOLOUR, all = true)

    @Test @Config(qualifiers = "w600dp-h960dp-320dpi")
    fun tablet7() = walkThrough("shot-tablet7", GameStyle.NEON)

    @Test @Config(qualifiers = "w1280dp-h800dp-land-320dpi")
    fun tablet10() = walkThrough("shot-tablet10", GameStyle.WOOD)

    @Test @Config(qualifiers = "w960dp-h540dp-land-television-320dpi-nokeys-dpad")
    fun tv() = walkThrough("shot-tv", GameStyle.MIDNIGHT)
}
