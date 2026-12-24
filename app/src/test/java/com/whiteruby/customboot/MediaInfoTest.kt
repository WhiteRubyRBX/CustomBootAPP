package com.whiteruby.customboot

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaInfoTest {
    @Test
    fun folderCountUses52FramesPerPartAfterLoopExpansion() {
        // A 1-second source is repeated 14 times to reach the 14-second minimum.
        assertEquals(
            14,
            MediaInfo(1_000, 1, 1, 30.0, false, (0L until 52L).toList()).folderCount
        )
        assertEquals(
            15,
            MediaInfo(1_000, 1, 1, 30.0, false, (0L until 53L).toList()).folderCount
        )
        assertEquals(
            81,
            MediaInfo(1_000, 1, 1, 30.0, false, (0L until 300L).toList()).folderCount
        )
    }

    @Test
    fun mediaLongerThanSevenAndAHalfSecondsIsNotLooped() {
        val media = MediaInfo(8_000, 1, 1, 30.0, false, (0L until 52L).toList())
        assertEquals(1, media.loopCount)
        assertEquals(1, media.folderCount)
    }

    @Test
    fun fpsNeverExceedsThirty() {
        assertEquals(24, MediaInfo(1_000, 1, 1, 24.0, false, listOf(0L)).outputFps)
        assertEquals(30, MediaInfo(1_000, 1, 1, 60.0, false, listOf(0L)).outputFps)
    }
}
