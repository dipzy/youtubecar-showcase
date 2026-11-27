package pt.personal.youtubeparado.phone.ui.sources

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.phone.ui.components.EmptyState
import pt.personal.youtubeparado.phone.ui.components.NoticeBanner
import pt.personal.youtubeparado.phone.ui.components.SectionTitle

fun MediaSource.color(): Color = Color(accent.toInt())

fun MediaSource.icon(): ImageVector =
    when (this) {
        MediaSource.YOUTUBE -> Icons.Default.PlayArrow
        MediaSource.TWITCH, MediaSource.STREAM -> Icons.Default.LiveTv
        MediaSource.LOCAL -> Icons.Default.PhoneAndroid
    }

@Composable
fun SourcesScreen(viewModel: SourcesViewModel) {
    val saved by viewModel.saved.collectAsState()
    val message by viewModel.message.collectAsState()
    val busy by viewModel.busy.collectAsState()

    var link by rememberSaveable { mutableStateOf("") }
    var linkTitle by rememberSaveable { mutableStateOf("") }
    var twitch by rememberSaveable { mutableStateOf("") }
    var m3u by rememberSaveable { mutableStateOf("") }

    val pickVideos =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            viewModel.addLocalVideos(uris)
        }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        message?.let { msg ->
            item { NoticeBanner(message = msg, onDismiss = viewModel::clearMessage) }
        }

        item { SourcesHero() }

        item {
            SourceSection(
                icon = Icons.Default.Link,
                accent = MediaSource.STREAM.color(),
                title = "Ligação",
                subtitle = "YouTube, Twitch, .m3u8, .mp4 ou outro stream direto",
            ) {
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ligação") },
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                )
                OutlinedTextField(
                    value = linkTitle,
                    onValueChange = { linkTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nome (opcional)") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            if (viewModel.addLink(link, linkTitle, sendToCar = false)) {
                                link = ""
                                linkTitle = ""
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Guardar") }
                    Button(
                        onClick = {
                            if (viewModel.addLink(link, linkTitle, sendToCar = true)) {
                                link = ""
                                linkTitle = ""
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.PlayArrow, null, Modifier.padding(end = 6.dp))
                        Text("Ver no carro")
                    }
                }
            }
        }

        item {
            SourceSection(
                icon = Icons.Default.LiveTv,
                accent = MediaSource.TWITCH.color(),
                title = "Canal Twitch",
                subtitle = "Em direto, com o player oficial",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = twitch,
                        onValueChange = { twitch = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Nome do canal") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                    )
                    FilledTonalButton(onClick = {
                        viewModel.addTwitchChannel(twitch)
                        twitch = ""
                    }) { Icon(Icons.Default.Add, contentDescription = "Adicionar") }
                }
            }
        }

        item {
            SourceSection(
                icon = Icons.Default.VideoLibrary,
                accent = MediaSource.STREAM.color(),
                title = "Lista IPTV (M3U)",
                subtitle = "Importa todos os canais de uma lista para o carro",
            ) {
                OutlinedTextField(
                    value = m3u,
                    onValueChange = { m3u = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("URL da lista") },
                    placeholder = { Text("https://…/lista.m3u") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                )
                if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                FilledTonalButton(
                    onClick = { viewModel.importM3u(m3u) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Importar canais") }
            }
        }

        item {
            SourceSection(
                icon = Icons.Default.PhoneAndroid,
                accent = MediaSource.LOCAL.color(),
                title = "Vídeos do telemóvel",
                subtitle = "Funcionam sem rede — ótimo para viagens",
            ) {
                Button(
                    onClick = { pickVideos.launch(arrayOf("video/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Add, null, Modifier.padding(end = 6.dp))
                    Text("Escolher vídeos")
                }
            }
        }

        item { SectionTitle("Guardados", if (saved.isEmpty()) null else "${saved.size} no total · aparecem no carro") }

        if (saved.isEmpty()) {
            item { EmptyState("Ainda nada guardado.") }
        } else {
            val groups = saved.groupBy { it.source }
            MediaSource.entries.filter { it in groups }.forEach { source ->
                item(key = "header-${source.name}") { SourceHeader(source, groups.getValue(source).size) }
                items(groups.getValue(source), key = { it.videoId }) { media ->
                    SavedMediaCard(
                        item = media,
                        onPlay = { viewModel.play(media) },
                        onQueue = { viewModel.queue(media) },
                        onDelete = { viewModel.delete(media) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SourcesHero() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MediaSource.TWITCH.color().copy(alpha = 0.85f),
                            MediaSource.YOUTUBE.color().copy(alpha = 0.85f),
                            MediaSource.LOCAL.color().copy(alpha = 0.85f),
                        ),
                    ),
                ).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Mais do que YouTube", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(
                "Guarda canais Twitch, streams, listas IPTV e vídeos do telemóvel. Aparecem no carro em «Canais e streams» e «No telemóvel».",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
private fun SourceSection(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, tint = accent) }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

@Composable
private fun SourceHeader(
    source: MediaSource,
    count: Int,
) {
    Row(
        Modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(source.color()),
        )
        Text(source.label, style = MaterialTheme.typography.titleSmall)
        Text("$count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SavedMediaCard(
    item: VideoItem,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MediaArtwork(item, Modifier.width(96.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    item.channelTitle.ifBlank { item.source.label },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onQueue) { Icon(Icons.Default.Add, contentDescription = "Pôr na fila") }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Apagar", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Miniatura 16:9; sem imagem mostra um fundo na cor da fonte com o ícone respetivo. */
@Composable
fun MediaArtwork(
    item: VideoItem,
    modifier: Modifier = Modifier,
) {
    val accent = item.source.color()
    Box(
        modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.18f)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(item.source.icon(), null, tint = Color.White.copy(alpha = 0.9f))
        if (item.artworkUrl.isNotBlank()) {
            AsyncImage(
                model = item.artworkUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
