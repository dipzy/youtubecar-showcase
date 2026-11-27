package pt.personal.youtubeparado.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.personal.youtubeparado.domain.model.MediaSource

class M3uParserTest {
    private val sample =
        """
        #EXTM3U
        #EXTINF:-1 tvg-id="um" tvg-logo="https://logo/um.png" group-title="Notícias",Canal Um
        https://cdn.example.com/um/index.m3u8
        #EXTVLCOPT:http-user-agent=Foo
        #EXTINF:-1,Canal Dois
        http://cdn.example.com/dois.ts
        # comentário
        rtmp://ignorado/stream
        https://cdn.example.com/tres.m3u8
        """.trimIndent()

    @Test
    fun `parses extinf titles logos and groups`() {
        assertTrue(M3uParser.looksLikeM3u(sample))
        val items = M3uParser.parse(sample)
        assertEquals(3, items.size)

        assertEquals("Canal Um", items[0].title)
        assertEquals("https://logo/um.png", items[0].thumbnailUrl)
        assertEquals("Notícias", items[0].channelTitle)
        assertEquals(MediaSource.STREAM, items[0].source)

        assertEquals("Canal Dois", items[1].title)
        assertEquals("cdn.example.com", items[1].channelTitle)

        assertEquals("tres", items[2].title)
    }

    @Test
    fun `respects the limit`() {
        assertEquals(1, M3uParser.parse(sample, limit = 1).size)
    }
}
