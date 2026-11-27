package pt.personal.youtubeparado.phone.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import pt.personal.youtubeparado.phone.ui.auth.AuthViewModel
import pt.personal.youtubeparado.phone.ui.components.ErrorState
import pt.personal.youtubeparado.phone.ui.components.LoadingOverlay
import pt.personal.youtubeparado.phone.ui.components.LoadingSkeleton
import pt.personal.youtubeparado.phone.ui.components.VideoList

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsState()
    val tabs = LibraryTab.entries
    val signedIn by authViewModel.signedIn.collectAsState(false)
    val signInError by authViewModel.signInError.collectAsState()
    val oauthOk = viewModel.oauthConfigured

    val loginLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            authViewModel.onSignInResult(result.data)
        }

    val startGoogleSignIn = {
        authViewModel.launchSignIn { loginLauncher.launch(it) }
    }

    LaunchedEffect(Unit) { viewModel.selectTab(LibraryTab.Playlists) }

    LaunchedEffect(signedIn) {
        if (signedIn) {
            viewModel.reloadCurrentTab()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Playlists e subscrições (opcional)")
            when {
                signedIn ->
                    OutlinedButton(onClick = { authViewModel.signOut() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Terminar sessão Google")
                    }
                oauthOk ->
                    Button(onClick = startGoogleSignIn, modifier = Modifier.fillMaxWidth()) {
                        Text("Iniciar sessão Google")
                    }
            }
        }

        if (!signedIn && (ui.needsGoogleSignIn || !oauthOk)) {
            LibrarySignInFullScreen(
                oauthAvailable = oauthOk,
                signInError = signInError,
                onSignIn = startGoogleSignIn,
            )
            return@Column
        }

        ScrollableTabRow(selectedTabIndex = tabs.indexOf(ui.tab)) {
            tabs.forEach { tab ->
                Tab(
                    selected = ui.tab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = {
                        Text(
                            when (tab) {
                                LibraryTab.Playlists -> "Playlists"
                                LibraryTab.Subscriptions -> "Subscrições"
                                LibraryTab.WatchLater -> "Ver mais tarde"
                            },
                        )
                    },
                )
            }
        }

        when {
            ui.needsGoogleSignIn && !signedIn ->
                LibrarySignInFullScreen(
                    oauthAvailable = oauthOk,
                    signInError = signInError,
                    onSignIn = startGoogleSignIn,
                )
            ui.loading && isEmptyForTab(ui) -> LoadingSkeleton()
            ui.error != null && isEmptyForTab(ui) -> ErrorState(ui.error!!)
            else ->
                when (ui.tab) {
                    LibraryTab.Playlists -> PlaylistsTab(ui, viewModel)
                    LibraryTab.Subscriptions -> SubscriptionsTab(ui, viewModel)
                    LibraryTab.WatchLater -> WatchLaterTab(ui, viewModel)
                }
        }
        LoadingOverlay(ui.loading && !isEmptyForTab(ui))
    }
}

private fun isEmptyForTab(ui: LibraryUiState): Boolean =
    when (ui.tab) {
        LibraryTab.Playlists -> ui.playlists.isEmpty()
        LibraryTab.Subscriptions -> ui.subscriptions.isEmpty()
        LibraryTab.WatchLater -> ui.watchLater.isEmpty()
    }

@Composable
private fun PlaylistsTab(ui: LibraryUiState, viewModel: LibraryViewModel) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
            items(ui.playlists, key = { it.id }) { pl ->
                Card(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable { viewModel.openPlaylist(pl.id) },
                ) {
                    Text(pl.snippet.title, modifier = Modifier.padding(16.dp))
                }
            }
        }
        if (ui.playlistVideos.isNotEmpty()) {
            Button(onClick = viewModel::sendPlaylistToCar, modifier = Modifier.fillMaxWidth()) {
                Text("Enviar playlist para o carro")
            }
            VideoList(
                videos = ui.playlistVideos,
                modifier = Modifier.weight(1f, fill = false),
                onClick = viewModel::addToCar,
            )
        }
    }
}

@Composable
private fun SubscriptionsTab(ui: LibraryUiState, viewModel: LibraryViewModel) {
    Column(Modifier.padding(16.dp)) {
        LazyColumn {
            items(ui.subscriptions, key = { it.channelId }) { sub ->
                Card(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable { viewModel.openChannel(sub.channelId, sub.title) },
                ) {
                    androidx.compose.foundation.layout.Row(Modifier.padding(12.dp)) {
                        AsyncImage(
                            model = sub.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                        Text(sub.title)
                    }
                }
            }
        }
        if (ui.channelVideos.isNotEmpty()) {
            Text(ui.selectedChannelTitle.orEmpty(), modifier = Modifier.padding(vertical = 8.dp))
            Button(onClick = viewModel::sendChannelFeedToCar, modifier = Modifier.fillMaxWidth()) {
                Text("Enviar vídeos recentes para o carro")
            }
            VideoList(videos = ui.channelVideos, onClick = viewModel::addToCar)
        }
    }
}

@Composable
private fun WatchLaterTab(ui: LibraryUiState, viewModel: LibraryViewModel) {
    Column(Modifier.padding(16.dp)) {
        if (ui.watchLater.isNotEmpty()) {
            Button(onClick = viewModel::sendWatchLaterToCar, modifier = Modifier.fillMaxWidth()) {
                Text("Enviar \"Ver mais tarde\" para o carro")
            }
        }
        VideoList(videos = ui.watchLater, onClick = viewModel::addToCar)
    }
}