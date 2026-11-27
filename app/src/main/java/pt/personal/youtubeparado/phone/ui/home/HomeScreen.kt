package pt.personal.youtubeparado.phone.ui.home

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import pt.personal.youtubeparado.phone.ui.components.EmptyState
import pt.personal.youtubeparado.phone.ui.components.FeatureCard
import pt.personal.youtubeparado.phone.ui.components.NoticeBanner
import pt.personal.youtubeparado.phone.ui.components.QueueHeroCard
import pt.personal.youtubeparado.phone.ui.components.SectionTitle
import pt.personal.youtubeparado.phone.ui.components.QueueEditableRow
import pt.personal.youtubeparado.phone.ui.components.VideoCard

private fun openYouTubeApp(context: Context) {
    val pm = context.packageManager
    val launch = pm.getLaunchIntentForPackage("com.google.android.youtube")
    if (launch != null) {
        context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } else {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")))
    }
}

private fun readClipboardYouTube(context: Context): String? {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).text?.toString()
}

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSearch: () -> Unit = {},
    onOpenSources: () -> Unit = {},
) {
    val context = LocalContext.current
    val playback by viewModel.playback.collectAsState()
    val carLabel by viewModel.carQueueLabel.collectAsState()
    val recent by viewModel.recent.collectAsState()
    val userMessage by viewModel.userMessage.collectAsState()
    val apiOk = viewModel.apiConfigured
    val hasYouTubeApp =
        remember {
            runCatching {
                context.packageManager.getPackageInfo("com.google.android.youtube", 0)
                true
            }.getOrDefault(false)
        }
    var url by rememberSaveable { mutableStateOf("") }
    var showPaste by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(userMessage) {
        if (userMessage?.contains("na fila") == true) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        userMessage?.let { msg ->
            item {
                NoticeBanner(message = msg, onDismiss = viewModel::clearUserMessage)
            }
        }

        item {
            QueueHeroCard(
                carLabel = carLabel,
                queueSize = playback.queue.size,
            )
        }

        item {
            FeatureCard(
                title = "Opção A · Partilhar",
                body =
                    "Abre o YouTube, escolhe o vídeo, Partilhar → Parado. " +
                        "É o modo mais simples.",
                action = {
                    Button(
                        onClick = { openYouTubeApp(context) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.padding(end = 8.dp))
                        Text(if (hasYouTubeApp) "Abrir YouTube" else "Abrir no browser")
                    }
                },
            )
        }

        item {
            SectionTitle(
                title = "Opção B · Colar ligação",
                subtitle = "Alternativa se o partilhar não aparecer",
            )
            if (!showPaste) {
                FilledTonalButton(
                    onClick = { showPaste = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.ContentPaste, null, Modifier.padding(end = 8.dp))
                    Text("Mostrar colar ligação")
                }
            } else {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ligação (YouTube, Twitch ou stream)") },
                    placeholder = { Text("https://…") },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 3,
                    shape = MaterialTheme.shapes.large,
                )
                Button(
                    onClick = { viewModel.submitUrlForCar(url) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Icon(Icons.Default.Share, null, Modifier.padding(end = 8.dp))
                    Text("Enviar para o carro")
                }
                OutlinedButton(
                    onClick = {
                        val clip = readClipboardYouTube(context).orEmpty()
                        if (clip.isNotBlank()) url = clip
                        viewModel.submitUrlForCar(clip)
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    Text("Usar ligação copiada")
                }
            }
        }

        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SectionTitle(
                title = "Opção C · Pesquisa",
                subtitle = if (apiOk) "Procura e manda para o carro" else "Requer APK com chave API",
            )
            if (apiOk) {
                FilledTonalButton(onClick = onOpenSearch, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Search, null, Modifier.padding(end = 8.dp))
                    Text("Abrir pesquisa")
                }
            } else {
                Text(
                    "Nesta instalação usa a opção A. Biblioteca = playlists (avançado).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            FeatureCard(
                title = "Opção D · Outras fontes",
                body = "Twitch, streams .m3u8/.mp4, listas IPTV e vídeos do telemóvel.",
                action = {
                    FilledTonalButton(onClick = onOpenSources, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.LiveTv, null, Modifier.padding(end = 8.dp))
                        Text("Abrir Fontes")
                    }
                },
            )
        }

        playback.current?.let { current ->
            item {
                SectionTitle("Continuar a ver", current.title)
            }
            item {
                VideoCard(video = current, onClick = viewModel::playOnPhone)
            }
            item {
                Text(
                    "Usa a barra de controlos em baixo (play, volume). Botões físicos do telemóvel ajustam o som do sistema.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (recent.isNotEmpty()) {
            item { SectionTitle("Vistos recentemente") }
            items(recent.size, key = { "recent-${recent[it].videoId}" }) { index ->
                VideoCard(video = recent[index], onClick = { viewModel.sendToCar(recent[index]) })
            }
        }

        item {
            SectionTitle("Fila no carro", "${playback.queue.size} na fila")
        }
        if (playback.queue.isEmpty()) {
            item {
                EmptyState("Ainda vazia — partilha um vídeo ou abre Fontes.")
            }
        } else {
            items(playback.queue.size, key = { "queue-${playback.queue[it].videoId}" }) { index ->
                QueueEditableRow(
                    video = playback.queue[index],
                    index = index,
                    queueSize = playback.queue.size,
                    isCurrent = index == playback.currentIndex,
                    onPlay = { viewModel.playQueueIndex(index) },
                    onRemove = { viewModel.removeFromQueue(playback.queue[index].videoId) },
                    onMoveUp = { viewModel.moveQueueItem(index, -1) },
                    onMoveDown = { viewModel.moveQueueItem(index, 1) },
                )
            }
        }
    }
}