package com.whiteruby.customboot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GifTimingTest {
    private fun gif(vararg delaysMs: Int): ByteArray {
        fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }
        var output = "GIF89a".toByteArray() + bytes(1, 0, 1, 0, 0, 0, 0)
        for (delay in delaysMs) {
            val centiseconds = delay / 10
            output += bytes(0x21, 0xF9, 4, 0, centiseconds and 0xFF, centiseconds shr 8, 0, 0)
            output += bytes(0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 0x44, 1, 0)
        }
        return output + bytes(0x3B)
    }

    @Test fun gifReadsEveryFrame() {
        assertEquals(listOf(100, 200, 500), GifTiming.frameDelays(gif(100, 200, 500)))
    }

    @Test fun gifReadsFiveFrameSequence() {
        assertEquals(listOf(100, 200, 100, 500, 100), GifTiming.frameDelays(gif(100, 200, 100, 500, 100)))
    }

    @Test fun malformedGifDoesNotInventFrameDelays() {
        assertTrue(GifTiming.frameDelays("GIF89a".toByteArray()).isEmpty())
    }
}
