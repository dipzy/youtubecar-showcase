package pt.personal.youtubeparado.youtube

object YouTubeEmbedHtml {
    fun forVideo(
        videoId: String,
        initialVolume: Int = 100,
        autoplay: Boolean = false,
    ): String {
        val safeId = videoId.replace("\"", "").replace("'", "")
        val vol = initialVolume.coerceIn(0, 100)
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <style>
                html, body { margin:0; padding:0; background:#000; height:100%; overflow:hidden; }
                #player { width:100%; height:100%; }
              </style>
            </head>
            <body>
              <div id="player"></div>
              <script src="https://www.youtube.com/iframe_api"></script>
              <script>
                var player;
                var volumeLevel = $vol;
                var wantPlay = $autoplay;
                function onYouTubeIframeAPIReady() {
                  player = new YT.Player('player', {
                    videoId: '$safeId',
                    width: '100%',
                    height: '100%',
                    playerVars: {
                      playsinline: 1,
                      controls: 1,
                      rel: 0,
                      modestbranding: 1
                    },
                    events: {
                      onReady: function() {
                        try { player.setVolume(volumeLevel); } catch (e) {}
                        if (wantPlay) { try { player.playVideo(); } catch (e) {} }
                      }
                    }
                  });
                }
                function playVideo() { wantPlay = true; try { player && player.playVideo && player.playVideo(); } catch (e) {} }
                function pauseVideo() { wantPlay = false; try { player && player.pauseVideo && player.pauseVideo(); } catch (e) {} }
                function setVolume(v) {
                  volumeLevel = Math.max(0, Math.min(100, v));
                  try { player && player.setVolume(volumeLevel); } catch (e) {}
                }
                function volumeUp(step) {
                  setVolume(volumeLevel + (step || 10));
                }
                function volumeDown(step) {
                  setVolume(volumeLevel - (step || 10));
                }
              </script>
            </body>
            </html>
        """.trimIndent()
    }
}