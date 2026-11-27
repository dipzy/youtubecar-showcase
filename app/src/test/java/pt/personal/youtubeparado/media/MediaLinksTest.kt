package pt.personal.youtubeparado.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.personal.youtubeparado.domain.model.MediaSource

class MediaLinksTest {
    @Test
    fun `youtube links keep the video id as key`() {
        val item = MediaLinks.parse("vê isto https://youtu.be/dQw4w9WgXcQ?si=abc")!!
        assertEquals(MediaSource.YOUTUBE, item.source)
        assertEquals("dQw4w9WgXcQ", item.videoId)
    }

    @Test
    fun `bare youtube id is accepted`() {
        assertEquals("dQw4w9WgXcQ", MediaLinks.parse("dQw4w9WgXcQ")!!.videoId)
    }

    @Test
    fun `twitch channel and vod`() {
        val channel = MediaLinks.parse("https://www.twitch.tv/SomeStreamer")!!
        assertEquals(MediaSource.TWITCH, channel.source)
        assertEquals("channel:somestreamer", channel.mediaUrl)

        val vod = MediaLinks.parse("https://www.twitch.tv/videos/123456789")!!
        assertEquals("video:123456789", vod.mediaUrl)
    }

    @Test
    fun `other http links become streams with a stable key`() {
        val a = MediaLinks.parse("https://cdn.example.com/live/canal_um.m3u8")!!
        val b = MediaLinks.parse("https://cdn.example.com/live/canal_um.m3u8")!!
        assertEquals(MediaSource.STREAM, a.source)
        assertEquals(a.videoId, b.videoId)
        assertEquals("canal um", a.title)
        assertEquals("cdn.example.com", a.channelTitle)
        assertNotEquals(a.videoId, MediaLinks.parse("https://cdn.example.com/live/outro.m3u8")!!.videoId)
    }

    @Test
    fun `strict parsing ignores web pages but keeps video files`() {
        assertNull(MediaLinks.parseStrict("https://news.example.com/artigo"))
        assertEquals(MediaSource.STREAM, MediaLinks.parseStrict("https://x.pt/v.mp4?token=1")!!.source)
        assertEquals(MediaSource.TWITCH, MediaLinks.parseStrict("twitch.tv/abc https://twitch.tv/abc_def")!!.source)
    }

    @Test
    fun `garbage is rejected`() {
        assertNull(MediaLinks.parse("   "))
        assertNull(MediaLinks.parse("olá"))
    }
}
