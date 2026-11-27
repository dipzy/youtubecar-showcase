package pt.personal.youtubeparado.player

import java.net.URLEncoder
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.youtube.YouTubeEmbedHtml

/** Página HTML pronta a carregar numa WebView: `loadDataWithBaseURL(baseUrl, html, …)`. */
data class PlayerPage(
    val baseUrl: String,
    val html: String,
)

/**
 * Gera as páginas do leitor para cada fonte. Todas expõem a mesma API JS:
 * `playVideo()`, `pauseVideo()`, `setVolume(0..100)`, `volumeUp(step)`, `volumeDown(step)`.
 * Assim o carro e o telemóvel controlam qualquer fonte da mesma forma.
 */
object PlayerHtml {
    /** Origem "falsa" servida pelo [PlayerWebClient] (ficheiros locais e miniaturas). */
    const val LOCAL_HOST = "parado.local"
    const val LOCAL_BASE = "https://$LOCAL_HOST/"
    private const val TWITCH_BASE = "https://localhost/"

    /** [autoplay]: estado inicial (os comandos JS só funcionam depois de a página carregar). */
    fun forItem(
        item: VideoItem,
        volume: Int,
        autoplay: Boolean = true,
    ): PlayerPage {
        val vol = volume.coerceIn(0, 100)
        return when (item.source) {
            MediaSource.YOUTUBE -> PlayerPage("https://www.youtube.com", YouTubeEmbedHtml.forVideo(item.videoId, vol, autoplay))
            MediaSource.TWITCH -> PlayerPage(TWITCH_BASE, twitch(item.mediaUrl, vol, autoplay))
            MediaSource.STREAM -> PlayerPage(LOCAL_BASE, html5Video(item.mediaUrl, vol, autoplay))
            MediaSource.LOCAL -> PlayerPage(LOCAL_BASE, html5Video(localMediaUrl(item.mediaUrl), vol, autoplay))
        }
    }

    fun localMediaUrl(contentUri: String): String = LOCAL_BASE + "media?u=" + enc(contentUri)

    fun localThumbUrl(contentUri: String): String = LOCAL_BASE + "thumb?u=" + enc(contentUri)

    private fun twitch(
        mediaUrl: String,
        vol: Int,
        autoplay: Boolean,
    ): String {
        val isVideo = mediaUrl.startsWith("video:")
        val id = mediaUrl.substringAfter(':')
        val target = if (isVideo) "video: ${js("v$id")}" else "channel: ${js(id)}"
        return """
            <!DOCTYPE html>
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <style>html,body{margin:0;padding:0;background:#000;height:100%;overflow:hidden}#p,#p iframe{width:100%;height:100%;border:0}</style>
            </head><body>
            <div id="p"></div>
            <script src="https://player.twitch.tv/js/embed/v1.js"></script>
            <script>
              var volumeLevel = $vol;
              var player = null;
              try {
                player = new Twitch.Player('p', {
                  $target, width: '100%', height: '100%',
                  parent: ['localhost'], autoplay: $autoplay, muted: false
                });
                player.addEventListener(Twitch.Player.READY, function() { setVolume(volumeLevel); });
              } catch (e) {}
              function playVideo() { try { player && player.play(); } catch (e) {} }
              function pauseVideo() { try { player && player.pause(); } catch (e) {} }
              function setVolume(v) {
                volumeLevel = Math.max(0, Math.min(100, v));
                try { player && player.setMuted(false); player && player.setVolume(volumeLevel / 100); } catch (e) {}
              }
              function volumeUp(step) { setVolume(volumeLevel + (step || 10)); }
              function volumeDown(step) { setVolume(volumeLevel - (step || 10)); }
            </script>
            </body></html>
        """.trimIndent()
    }

    /** `<video>` HTML5; HLS (.m3u8) via hls.js quando a WebView não o suporta nativamente. */
    private fun html5Video(
        src: String,
        vol: Int,
        autoplay: Boolean,
    ): String =
        """
        <!DOCTYPE html>
        <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
        <style>
          html,body{margin:0;padding:0;background:#000;height:100%;overflow:hidden}
          video{width:100%;height:100%;object-fit:contain;background:#000}
          #err{position:fixed;inset:0;display:none;align-items:center;justify-content:center;color:#fff;
               font:500 22px Roboto,system-ui,sans-serif;text-align:center;padding:24px}
        </style>
        </head><body>
        <video id="v" playsinline controls></video>
        <div id="err">Não foi possível abrir este vídeo.</div>
        <script src="https://cdn.jsdelivr.net/npm/hls.js@1/dist/hls.min.js"></script>
        <script>
          var src = ${js(src)};
          var volumeLevel = $vol;
          var v = document.getElementById('v');
          v.volume = volumeLevel / 100;
          function showError() { document.getElementById('err').style.display = 'flex'; }
          var isHls = /\.m3u8(\?|$)/i.test(src);
          if (isHls && !v.canPlayType('application/vnd.apple.mpegurl') && window.Hls && Hls.isSupported()) {
            var hls = new Hls({ lowLatencyMode: true });
            hls.on(Hls.Events.ERROR, function(_, d) { if (d && d.fatal) showError(); });
            hls.loadSource(src);
            hls.attachMedia(v);
          } else {
            v.src = src;
          }
          v.addEventListener('error', showError);
          function playVideo() { try { var p = v.play(); if (p && p.catch) p.catch(function(){}); } catch (e) {} }
          function pauseVideo() { try { v.pause(); } catch (e) {} }
          function setVolume(x) { volumeLevel = Math.max(0, Math.min(100, x)); v.volume = volumeLevel / 100; }
          function volumeUp(step) { setVolume(volumeLevel + (step || 10)); }
          function volumeDown(step) { setVolume(volumeLevel - (step || 10)); }
          if ($autoplay) playVideo();
        </script>
        </body></html>
        """.trimIndent()

    /**
     * Cartão "A tocar" desenhado na superfície do carro quando está em andamento:
     * capa, título, canal e fonte — sem vídeo. Estático (sem animações) para não distrair.
     */
    fun nowPlaying(
        item: VideoItem,
        isPlaying: Boolean,
        position: Int,
        total: Int,
    ): PlayerPage {
        val art =
            when {
                item.source == MediaSource.LOCAL && item.thumbnailUrl.isBlank() -> localThumbUrl(item.mediaUrl)
                else -> item.artworkUrl
            }
        val accent = hex(item.source.accent)
        val accentSoft = rgba(item.source.accent, 0.16)
        val artCss = if (art.isBlank()) "" else "background-image:url('${cssUrl(art)}')"
        val stateText = if (isPlaying) "A tocar no telemóvel" else "Em pausa"
        val queue = if (total > 1) "<span class=\"pill\">${position + 1} de $total</span>" else ""
        val glyph =
            when (item.source) {
                MediaSource.YOUTUBE, MediaSource.TWITCH, MediaSource.STREAM -> "▶"
                MediaSource.LOCAL -> "▣"
            }
        val html =
            """
            <!DOCTYPE html>
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
              *{box-sizing:border-box;margin:0;padding:0}
              html,body{width:100%;height:100%;overflow:hidden;background:#07080c;color:#fff;
                font-family:'Google Sans',Roboto,system-ui,sans-serif;-webkit-font-smoothing:antialiased}
              .bg{position:fixed;inset:-12%;background:#07080c center/cover no-repeat;filter:blur(48px) saturate(1.5);opacity:.55}
              .shade{position:fixed;inset:0;background:
                radial-gradient(120% 100% at 22% 35%, rgba(7,8,12,.10), rgba(7,8,12,.94) 72%),
                linear-gradient(90deg, rgba(7,8,12,.15), rgba(7,8,12,.88))}
              .wrap{position:relative;height:100%;display:flex;align-items:center;gap:4.5vw;padding:8vh 15vw 10vh 6vw}
              .art{flex:0 0 40vw;aspect-ratio:16/9;border-radius:2vw;background:#1b1d26 center/cover no-repeat;
                box-shadow:0 2.4vw 6vw rgba(0,0,0,.65), inset 0 0 0 1px rgba(255,255,255,.08);
                display:flex;align-items:center;justify-content:center;font-size:8vw;color:rgba(255,255,255,.18)}
              .meta{flex:1;min-width:0;display:flex;flex-direction:column;gap:1.8vh}
              .badge{align-self:flex-start;display:inline-flex;align-items:center;gap:.8vw;padding:.9vh 1.5vw;
                border-radius:999px;background:$accentSoft;color:$accent;font-weight:600;
                font-size:clamp(12px,1.6vw,22px);letter-spacing:.03em;text-transform:uppercase}
              .dot{width:.9vw;height:.9vw;min-width:8px;min-height:8px;border-radius:50%;background:$accent;box-shadow:0 0 1.4vw $accent}
              h1{font-size:clamp(20px,3.5vw,48px);line-height:1.15;font-weight:700;letter-spacing:-.01em;
                display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
              .sub{font-size:clamp(14px,2vw,26px);color:rgba(255,255,255,.68);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
              .state{margin-top:1.4vh;display:flex;align-items:center;gap:1.2vw;font-size:clamp(13px,1.7vw,22px);color:rgba(255,255,255,.88)}
              .eq{display:flex;gap:.4vw;align-items:flex-end;height:2.4vw;min-height:18px}
              .eq i{display:block;width:.55vw;min-width:4px;background:$accent;border-radius:.3vw}
              .eq i:nth-child(1){height:45%}.eq i:nth-child(2){height:100%}.eq i:nth-child(3){height:65%}.eq i:nth-child(4){height:85%}
              .paused .eq i{height:30% !important;opacity:.5}
              .pill{padding:.6vh 1.2vw;border-radius:999px;background:rgba(255,255,255,.09);
                font-size:clamp(11px,1.4vw,18px);color:rgba(255,255,255,.72)}
              .note{position:fixed;left:6vw;bottom:4.5vh;font-size:clamp(11px,1.35vw,18px);color:rgba(255,255,255,.5)}
            </style>
            </head><body>
              <div class="bg" style="$artCss"></div><div class="shade"></div>
              <div class="wrap ${if (isPlaying) "" else "paused"}">
                <div class="art" style="$artCss">${if (art.isBlank()) glyph else ""}</div>
                <div class="meta">
                  <span class="badge"><span class="dot"></span>${esc(item.source.label)}</span>
                  <h1>${esc(item.title)}</h1>
                  <div class="sub">${esc(item.channelTitle.ifBlank { item.source.label })}</div>
                  <div class="state"><div class="eq"><i></i><i></i><i></i><i></i></div><span>$stateText</span>$queue</div>
                </div>
              </div>
              <div class="note">Vídeo escondido em andamento · o áudio continua no telemóvel</div>
            </body></html>
            """.trimIndent()
        return PlayerPage(LOCAL_BASE, html)
    }

    // ---- helpers ----

    private fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8.name())

    internal fun js(s: String): String =
        buildString {
            append('"')
            s.forEach { c ->
                when (c) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '<' -> append("\\u003c")
                    '>' -> append("\\u003e")
                    ' ' -> append("\\u2028")
                    ' ' -> append("\\u2029")
                    else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
                }
            }
            append('"')
        }

    internal fun esc(s: String): String =
        s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun cssUrl(s: String): String =
        s.replace("'", "%27").replace("\"", "%22").replace("(", "%28").replace(")", "%29").replace(" ", "%20")

    private fun hex(argb: Long): String = "#%06X".format(argb and 0xFFFFFF)

    private fun rgba(argb: Long, alpha: Double): String {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return "rgba($r,$g,$b,$alpha)"
    }
}
