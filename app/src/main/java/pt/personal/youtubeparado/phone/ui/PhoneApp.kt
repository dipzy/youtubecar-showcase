package pt.personal.youtubeparado.phone.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pt.personal.youtubeparado.phone.ui.components.DrivingStatusChip
import pt.personal.youtubeparado.phone.ui.components.MiniPlayerBar
import pt.personal.youtubeparado.phone.ui.components.PhoneTopBar
import pt.personal.youtubeparado.phone.ui.help.HelpScreen
import pt.personal.youtubeparado.phone.ui.home.HomeScreen
import pt.personal.youtubeparado.phone.ui.library.LibraryScreen
import pt.personal.youtubeparado.phone.ui.onboarding.OnboardingScreen
import pt.personal.youtubeparado.phone.ui.search.SearchScreen
import pt.personal.youtubeparado.phone.ui.sources.SourcesScreen

sealed class PhoneRoute(val route: String, val label: String) {
    data object Home : PhoneRoute("home", "Início")

    data object Search : PhoneRoute("search", "Pesquisa")

    data object Library : PhoneRoute("library", "Biblioteca")

    data object Sources : PhoneRoute("sources", "Fontes")

    data object Help : PhoneRoute("help", "Ajuda")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneApp(shellViewModel: ShellViewModel = hiltViewModel()) {
    val onboardingDone by shellViewModel.onboardingComplete.collectAsState()

    if (!onboardingDone) {
        OnboardingScreen(onFinished = shellViewModel::completeOnboarding)
        return
    }

    val nav = rememberNavController()
    val items = listOf(PhoneRoute.Home, PhoneRoute.Search, PhoneRoute.Library, PhoneRoute.Sources, PhoneRoute.Help)
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val playback by shellViewModel.playback.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                PhoneTopBar()
                DrivingStatusChip(
                    mode = playback.drivingMode,
                    carSessionActive = playback.carSessionActive,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        },
        bottomBar = {
            Column {
                if (playback.current != null) {
                    MiniPlayerBar(
                        playback = playback,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        onPlayPause = shellViewModel::togglePlayPause,
                        onPrevious = shellViewModel::playPrevious,
                        onNext = shellViewModel::playNext,
                        onVolumeUp = shellViewModel::volumeUp,
                        onVolumeDown = shellViewModel::volumeDown,
                        onVolumeSet = shellViewModel::setVolume,
                    )
                }
                NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
            ) {
                items.forEach { item ->
                    val selected = destination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { nav.navigate(item.route) { launchSingleTop = true } },
                        colors =
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        icon = {
                            Icon(
                                imageVector =
                                    when (item) {
                                        PhoneRoute.Home -> Icons.Default.Home
                                        PhoneRoute.Search -> Icons.Default.Search
                                        PhoneRoute.Library -> Icons.AutoMirrored.Filled.List
                                        PhoneRoute.Sources -> Icons.Default.LiveTv
                                        PhoneRoute.Help -> Icons.Default.Help
                                        else -> Icons.Default.Home
                                    },
                                contentDescription = item.label,
                            )
                        },
                        label = { Text(item.label) },
                    )
                }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = PhoneRoute.Home.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(PhoneRoute.Home.route) {
                HomeScreen(
                    viewModel = hiltViewModel(),
                    onOpenSearch = { nav.navigate(PhoneRoute.Search.route) { launchSingleTop = true } },
                    onOpenSources = { nav.navigate(PhoneRoute.Sources.route) { launchSingleTop = true } },
                )
            }
            composable(PhoneRoute.Search.route) { SearchScreen(hiltViewModel()) }
            composable(PhoneRoute.Library.route) { LibraryScreen(hiltViewModel()) }
            composable(PhoneRoute.Sources.route) { SourcesScreen(hiltViewModel()) }
            composable(PhoneRoute.Help.route) { HelpScreen() }
        }
    }
}