package com.cinetv.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoSelectorTest {

    private fun file(
        name: String,
        format: String = "h.264",
        mb: Long = 200,
        seconds: Double = 900.0,
        height: Int = 720,
        isPrivate: Boolean = false
    ) = ArchiveFile(name, format, mb * 1_000_000, seconds, height, isPrivate)

    @Test fun ignoresNonMp4AndPrivateFiles() {
        val result = VideoSelector.rank(
            listOf(file("a.ogv"), file("b.mp4", isPrivate = true), file("c.mp4"))
        )
        assertEquals(listOf("c.mp4"), result.map { it.name })
    }

    @Test fun dropsTrailers() {
        val result = VideoSelector.rank(
            listOf(file("trailer.mp4", seconds = 60.0), file("movie.mp4"))
        )
        assertEquals(listOf("movie.mp4"), result.map { it.name })
    }

    @Test fun putsHeavyFilesLast() {
        val result = VideoSelector.rank(
            listOf(file("4k.mp4", height = 2160), file("huge.mp4", mb = 5000), file("ok.mp4"))
        )
        assertEquals("ok.mp4", result.first().name)
    }

    @Test fun prefersStreamingDerivativeOverLowQuality() {
        val result = VideoSelector.rank(
            listOf(file("low.mp4", "512Kb MPEG4"), file("good.mp4", "h.264 IA"))
        )
        assertEquals("good.mp4", result.first().name)
    }

    @Test fun parsesBothDurationFormats() {
        assertEquals(888.5, VideoSelector.parseSeconds("888.5"), 0.001)
        assertEquals(888.0, VideoSelector.parseSeconds("14:48"), 0.001)
        assertEquals(4732.0, VideoSelector.parseSeconds("1:18:52"), 0.001)
        assertEquals(0.0, VideoSelector.parseSeconds("abc"), 0.001)
    }

    @Test fun resumeRules() {
        assertEquals(0L, VideoSelector.resumePosition(5_000, 100_000))
        assertEquals(50_000L, VideoSelector.resumePosition(50_000, 100_000))
        assertEquals(0L, VideoSelector.resumePosition(99_000, 100_000))
    }
}
