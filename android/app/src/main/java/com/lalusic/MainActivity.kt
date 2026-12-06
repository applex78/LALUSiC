package com.lalusic

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lalusic.data.db.Song
import com.lalusic.ui.MusicViewModel
import com.lalusic.ui.components.Artwork
import com.lalusic.ui.components.BottomBar
import com.lalusic.ui.components.MainTab
import com.lalusic.ui.components.MiniPlayer
import com.lalusic.ui.screens.FavoritesScreen
import com.lalusic.ui.screens.HomeScreen
import com.lalusic.ui.screens.LibraryScreen
import com.lalusic.ui.screens.NowPlayingScreen
import com.lalusic.ui.screens.OnboardingScreen
import com.lalusic.ui.screens.PlaylistDetailScreen
import com.lalusic.ui.screens.PlaylistsScreen
import com.lalusic.ui.screens.NameDialog
import com.lalusic.ui.screens.SettingsScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MusicViewModel = viewModel()
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            com.lalusic.ui.theme.LALUSiCTheme(accentHex = prefs.accentColor) {
                LALUSiCRoot(vm)
            }
        }
    }
}

sealed interface Screen {
    data object Home : Screen
    data object Library : Screen
    data object Playlists : Screen
    data object Favorites : Screen
    data object Settings : Screen
    data class PlaylistDetail(val id: Long) : Screen
}

@Composable
private fun LALUSiCRoot(vm: MusicViewModel) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var showPlayer by remember { mutableStateOf(false) }
    var splashVisible by remember { mutableStateOf(true) }
    var showOnboarding by remember { mutableStateOf(false) }
    var pendingPlaylistSong by remember { mutableStateOf<Song?>(null) }
    var createPlaylistFor by remember { mutableStateOf<Song?>(null) }

    val onboarded by vm.onboarded.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) vm.scanMusic()
    }

    fun requiredPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.POST_NOTIFICATIONS
        )
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    fun requestPermissionAndScan() {
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) vm.scanMusic() else permissionLauncher.launch(missing.toTypedArray())
    }

    LaunchedEffect(Unit) {
        delay(1400)
        splashVisible = false
        if (!onboarded) showOnboarding = true
    }

    val currentTab = when (screen) {
        Screen.Home -> MainTab.HOME
        Screen.Library -> MainTab.LIBRARY
        Screen.Playlists -> MainTab.PLAYLISTS
        Screen.Favorites -> MainTab.FAVORITES
        Screen.Settings -> MainTab.SETTINGS
        is Screen.PlaylistDetail -> MainTab.PLAYLISTS
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column {
                    MiniPlayer(
                        state = playerState,
                        isFavorite = playerState.currentSongId?.let { id -> favorites.any { it.id == id } } == true,
                        onToggleFavorite = {
                            val id = playerState.currentSongId ?: return@MiniPlayer
                            val song = vm.allSongs.value.firstOrNull { it.id == id } ?: return@MiniPlayer
                            vm.toggleFavorite(song)
                        },
                        onPlayPause = { vm.player.togglePlayPause() },
                        onNext = { vm.player.next() },
                        onPrevious = { vm.player.previous() },
                        onExpand = { showPlayer = true }
                    )
                    if (screen !is Screen.PlaylistDetail) {
                        BottomBar(currentTab) {
                            screen = when (it) {
                                MainTab.HOME -> Screen.Home
                                MainTab.LIBRARY -> Screen.Library
                                MainTab.PLAYLISTS -> Screen.Playlists
                                MainTab.FAVORITES -> Screen.Favorites
                                MainTab.SETTINGS -> Screen.Settings
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                when (val current = screen) {
                    Screen.Home -> HomeScreen(
                        vm = vm,
                        onAddToPlaylist = { pendingPlaylistSong = it },
                        onOpenPlayer = { showPlayer = true },
                        onOpenLibrary = { screen = Screen.Library },
                        onOpenPlaylist = { screen = Screen.PlaylistDetail(it) }
                    )

                    Screen.Library -> LibraryScreen(
                        vm = vm,
                        onAddToPlaylist = { pendingPlaylistSong = it },
                        onOpenPlayer = { showPlayer = true }
                    )

                    Screen.Playlists -> PlaylistsScreen(vm = vm, onOpenPlaylist = { screen = Screen.PlaylistDetail(it) })

                    Screen.Favorites -> FavoritesScreen(
                        vm = vm,
                        onAddToPlaylist = { pendingPlaylistSong = it },
                        onOpenPlayer = { showPlayer = true }
                    )

                    Screen.Settings -> SettingsScreen(vm = vm)

                    is Screen.PlaylistDetail -> PlaylistDetailScreen(
                        vm = vm,
                        playlistId = current.id,
                        onBack = { screen = Screen.Playlists },
                        onAddToPlaylist = { pendingPlaylistSong = it },
                        onOpenPlayer = { showPlayer = true }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                NowPlayingScreen(
                    vm = vm,
                    onClose = { showPlayer = false },
                    onAddToPlaylist = { pendingPlaylistSong = it }
                )
            }
        }

        AnimatedVisibility(
            visible = showOnboarding,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            OnboardingScreen(
                onFinish = {
                    showOnboarding = false
                    vm.setOnboarded(true)
                    requestPermissionAndScan()
                },
                onRequestPermission = { requestPermissionAndScan() }
            )
        }

        AnimatedVisibility(
            visible = splashVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SplashScreen()
        }
    }

    pendingPlaylistSong?.let { song ->
        AddToPlaylistDialog(
            song = song,
            playlists = playlists.map { it.id to it.name },
            onDismiss = { pendingPlaylistSong = null },
            onSelect = { playlistId ->
                vm.addToPlaylist(playlistId, listOf(song.id))
                pendingPlaylistSong = null
            },
            onCreateNew = {
                createPlaylistFor = song
                pendingPlaylistSong = null
            }
        )
    }

    createPlaylistFor?.let { song ->
        var name by remember { mutableStateOf("") }
        NameDialog(
            title = "New playlist",
            value = name,
            onValueChange = { name = it },
            onConfirm = {
                if (name.isNotBlank()) vm.createPlaylistWithSong(name, song.id)
                createPlaylistFor = null
            },
            onDismiss = { createPlaylistFor = null }
        )
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Artwork(null, size = 96.dp, corner = 26.dp, showGlow = true)
            Spacer(Modifier.height(18.dp))
            Text(
                "LALUSiC",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Your Music. Your Control. Anytime. Anywhere.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AddToPlaylistDialog(
    song: Song,
    playlists: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
    onCreateNew: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            Column {
                if (playlists.isEmpty()) {
                    Text(
                        "You have no playlists yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(playlists) { (id, name) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(id) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Transparent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCreateNew) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("New playlist", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
