package com.example

import com.example.data.remote.EmbyUrlBuilder
import com.example.data.remote.MediaSourceDto
import com.example.data.remote.MediaStreamDto
import com.example.domain.model.extractVideoBadges
import com.example.domain.model.formatBitrate
import com.example.domain.model.formatDurationShort
import com.example.domain.model.formatFileSize
import com.example.domain.model.formatTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `formatTimestamp renders minutes and hours cleanly`() {
        assertEquals("02:05", formatTimestamp(125_000L))
        assertEquals("1:01:05", formatTimestamp(3_665_000L))
    }

    @Test
    fun `formatDurationShort and file metrics render cleanly`() {
        assertEquals("2h 15m", formatDurationShort(135 * 60_000L))
        assertEquals("2.00 GB", formatFileSize(2L * 1024L * 1024L * 1024L))
        assertEquals("24.5 Mbps", formatBitrate(24_500_000L))
    }

    @Test
    fun `EmbyUrlBuilder joins endpoints cleanly`() {
        assertEquals(
            "https://emby.example.com/System/Info/Public",
            EmbyUrlBuilder.endpoint("https://emby.example.com/", "/System/Info/Public")
        )
    }

    @Test
    fun `extractVideoBadges identifies 4K HDR HEVC 10-bit streams`() {
        val source = MediaSourceDto(
            id = "src1",
            container = "mkv",
            mediaStreams = listOf(
                MediaStreamDto(
                    index = 0,
                    type = "Video",
                    codec = "hevc",
                    width = 3840,
                    height = 2160,
                    bitDepth = 10,
                    videoRangeType = "HDR10"
                ),
                MediaStreamDto(
                    index = 1,
                    type = "Audio",
                    codec = "eac3",
                    channels = 6,
                    channelLayout = "5.1",
                    isDefault = true
                )
            )
        )
        val badges = extractVideoBadges(source)
        assertTrue(badges.contains("4K UHD"))
        assertTrue(badges.contains("HDR10"))
        assertTrue(badges.contains("HEVC"))
        assertTrue(badges.contains("10-bit"))
        assertTrue(badges.contains("EAC3 5.1"))
    }
}
