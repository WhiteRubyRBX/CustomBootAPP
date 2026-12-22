package com.whiteruby.customboot
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaInfoTest {
 @Test fun folderCountUses52FramesPerPart() {
  assertEquals(1, MediaInfo(1000, 1, 1, 30.0, false, (0L until 52L).toList()).folderCount)
  assertEquals(2, MediaInfo(2000, 1, 1, 30.0, false, (0L until 53L).toList()).folderCount)
  assertEquals(6, MediaInfo(10000, 1, 1, 30.0, false, (0L until 300L).toList()).folderCount)
 }
 @Test fun fpsNeverExceedsThirty() {
  assertEquals(24, MediaInfo(1000, 1, 1, 24.0, false, listOf(0L)).outputFps)
  assertEquals(30, MediaInfo(1000, 1, 1, 60.0, false, listOf(0L)).outputFps)
 }
}
