package com.haider.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.haider.tv.data.Channel
import com.haider.tv.data.M3uParser
import com.haider.tv.data.TvStorage
import com.haider.tv.ui.AccentBlue
import com.haider.tv.ui.HeiderTvApp
import com.haider.tv.ui.HeiderTvChannelUi
import com.haider.tv.ui.LoginScreen
import com.haider.tv.ui.M3uManagerPanel
import com.haider.tv.ui.M3uPasswordDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val storage = TvStorage(applicationContext)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = AccentBlue)) {
                val scope = rememberCoroutineScope()
                val isLoggedIn by storage.isLoggedIn.collectAsState(initial = false)
                val playlists by storage.playlists.collectAsState(initial = emptyList())
                val favorites by storage.favorites.collectAsState(initial = emptySet())
                val history by storage.history.collectAsState(initial = emptyList())

                if (!isLoggedIn) {
                    LoginScreen(
                        onLoginSuccess = {
                            scope.launch { storage.setLoggedIn(true) }
                        }
                    )
                    return@MaterialTheme
                }

                var allChannels by remember { mutableStateOf<List<Channel>>(emptyList()) }
                var currentChannel by remember { mutableStateOf<Channel?>(null) }
                var currentTime by remember { mutableStateOf("") }
                var showM3uPasswordDialog by remember { mutableStateOf(false) }
                var showM3uManager by remember { mutableStateOf(false) }
                var isLoadingChannels by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
                    while (true) {
                        currentTime = formatter.format(Date())
                        delay(15_000L)
                    }
                }

                fun reloadPlaylists() {
                    scope.launch {
                        isLoadingChannels = true
                        val loaded = mutableListOf<Channel>()
                        for (playlist in playlists) {
                            loaded.addAll(M3uParser.fetchChannels(playlist.url))
                        }
                        allChannels = loaded.distinctBy { it.url }
                        if (currentChannel == null && allChannels.isNotEmpty()) {
                            currentChannel = allChannels.first()
                        }
                        isLoadingChannels = false
                    }
                }

                LaunchedEffect(playlists) {
                    if (playlists.isNotEmpty()) {
                        reloadPlaylists()
                    } else {
                        allChannels = emptyList()
                    }
                }

                val exoPlayer = remember {
                    ExoPlayer.Builder(applicationContext).build()
                }

                DisposableEffect(exoPlayer) {
                    onDispose { exoPlayer.release() }
                }

                LaunchedEffect(currentChannel?.url) {
                    val url = currentChannel?.url.orEmpty()
                    if (url.isNotBlank()) {
                        exoPlayer.setMediaItem(MediaItem.fromUri(url))
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }
                }

                val uiChannels = remember(allChannels) {
                    allChannels.mapIndexed { index, ch ->
                        HeiderTvChannelUi(
                            id = ch.url.ifBlank { index.toString() },
                            name = ch.name,
                            streamUrl = ch.url,
                            group = ch.group
                        )
                    }
                }

                val currentUiChannel = remember(currentChannel) {
                    currentChannel?.let { ch ->
                        HeiderTvChannelUi(
                            id = ch.url.ifBlank { ch.name },
                            name = ch.name,
                            streamUrl = ch.url,
                            group = ch.group
                        )
                    }
                }

                val logoById = remember(allChannels) {
                    allChannels.associate { it.url to it.logo }
                }

                if (showM3uPasswordDialog) {
                    M3uPasswordDialog(
                        onDismiss = { showM3uPasswordDialog = false },
                        onUnlocked = {
                            showM3uPasswordDialog = false
                            showM3uManager = true
                        }
                    )
                }

                if (showM3uManager) {
                    Dialog(onDismissRequest = { showM3uManager = false }) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF101318))
                        ) {
                            M3uManagerPanel(
                                playlists = playlists,
                                isLoading = isLoadingChannels,
                                onAddPlaylist = { name, url ->
                                    scope.launch { storage.addPlaylist(name, url) }
                                },
                                onRemovePlaylist = { url ->
                                    scope.launch { storage.removePlaylist(url) }
                                },
                                onReloadAll = { reloadPlaylists() }
                            )
                        }
                    }
                }

                HeiderTvApp(
                    channels = uiChannels,
                    currentChannel = currentUiChannel,
                    clockText = currentTime.ifBlank { "12:00 PM" },
                    isLoadingChannels = isLoadingChannels,
                    favoritesIds = favorites,
                    historyIds = history,
                    playerViewFactory = {
                        PlayerView(this@MainActivity).apply {
                            player = exoPlayer
                            useController = false
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        }
                    },
                    onSelectChannel = { selected ->
                        val match = allChannels.find { it.url == selected.streamUrl }
                            ?: Channel(
                                name = selected.name,
                                url = selected.streamUrl,
                                logo = logoById[selected.streamUrl].orEmpty(),
                                group = selected.group
                            )
                        currentChannel = match
                        if (match.url.isNotBlank()) {
                            scope.launch { storage.addToHistory(match.url) }
                        }
                    },
                    onToggleFavorite = { url ->
                        scope.launch { storage.toggleFavorite(url) }
                    },
                    onRefreshPlaylists = { reloadPlaylists() },
                    onOpenM3uManagerProtected = { showM3uPasswordDialog = true },
                    onClearHistory = { scope.launch { storage.clearHistory() } },
                    onLogout = { scope.launch { storage.setLoggedIn(false) } },
                    logoContent = { mod ->
                        Image(
                            painter = painterResource(id = R.drawable.logo_haider_tv),
                            contentDescription = "HAIDER TV",
                            modifier = mod.clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Fit
                        )
                    },
                    channelLogoContent = { ch, mod ->
                        val logoUrl = logoById[ch.streamUrl].orEmpty()
                        if (logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = logoUrl,
                                contentDescription = ch.name,
                                modifier = mod,
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Box(
                                modifier = mod.background(Color(0xFF1A222D)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_haider_tv),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
