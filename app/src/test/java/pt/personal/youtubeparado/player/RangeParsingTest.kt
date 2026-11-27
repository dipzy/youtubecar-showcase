package pt.personal.youtubeparado.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RangeParsingTest {
    private fun range(h: String?, size: Long = 1000) = HttpRange.parse(h, size)

    @Test
    fun `open and closed ranges`() {
        assertEquals(0L to 999L, range("bytes=0-"))
        assertEquals(100L to 199L, range("bytes=100-199"))
        assertEquals(500L to 999L, range("bytes=500-5000"))
    }

    @Test
    fun `suffix range`() {
        assertEquals(900L to 999L, range("bytes=-100"))
    }

    @Test
    fun `invalid ranges`() {
        assertNull(range(null))
        assertNull(range("bytes=2000-"))
        assertNull(range("bytes=abc"))
        assertNull(range("bytes=0-", size = -1))
    }
}

class PlayerHtmlEscapingTest {
    @Test
    fun `js strings cannot break out of the script`() {
        assertEquals("\"a\\\"b\\u003c/script\\u003e\"", PlayerHtml.js("a\"b</script>"))
    }

    @Test
    fun `html text is escaped`() {
        assertEquals("&lt;b&gt;Tom &amp; Jerry&#39;s&lt;/b&gt;", PlayerHtml.esc("<b>Tom & Jerry's</b>"))
    }
}
