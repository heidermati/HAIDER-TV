package com.haider.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.haider.tv.data.Channel
import com.haider.tv.data.M3uParser
import com.haider.tv.data.MenuSection
import com.haider.tv.data.TvStorage
import com.haider.tv.ui.*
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
                HaiderTvApp(storage = storage)
            }
        }
    }
}

@Composable
fun HaiderTvApp(storage: TvStorage) {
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
        return
    }

    var selectedSection by remember { mutableStateOf(MenuSection.LIVE_TV) }
    var allChannels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var currentChannel by remember { mutableStateOf<Channel?>(null) }
    var isLoadingChannels by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showM3uPasswordDialog by remember { mutableStateOf(false) }
    var myListTab by remember { mutableStateOf("Favoritos") }
    var currentTime by remember { mutableStateOf("") }

    // Paleta moderna oscura
    val bgBlack = Color(0xFF0C0E12)
    val pillGray = Color(0xFF22262F)
    val cardDark = Color(0xFF171A21)
    val activeBlue = Color(0xFF2196F3)
    val activeGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFF3D5AFE))
    )

    // Reloj en tiempo real
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
        while (true) {
            currentTime = formatter.format(Date())
            delay(15000)
        }
    }

    // Cargar canales desde todas las listas M3U guardadas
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

    // Botón atrás en pantalla completa
    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    // Filtrado de canales según sección y buscador
    val filteredChannels = remember(allChannels, selectedSection, searchQuery, favorites, history, myListTab) {
        val bySection = when (selectedSection) {
            MenuSection.LIVE_TV -> allChannels
            MenuSection.SPORTS -> allChannels.filter {
                it.group.contains("deport", true) || it.group.contains("sport", true) ||
                    it.name.contains("espn", true) || it.name.contains("fox", true) || it.name.contains("win", true)
            }
            MenuSection.NEWS -> allChannels.filter {
                it.group.contains("notic", true) || it.group.contains("news", true) || it.name.contains("cnn", true)
            }
            MenuSection.FEATURED -> allChannels.filter { favorites.contains(it.url) }.ifEmpty { allChannels.take(25) }
            MenuSection.MOVIES -> allChannels.filter {
                it.group.contains("pel", true) || it.group.contains("cine", true) || it.group.contains("movie", true)
            }
            MenuSection.SERIES -> allChannels.filter {
                it.group.contains("serie", true)
            }
            MenuSection.KIDS -> allChannels.filter {
                it.group.contains("kid", true) || it.group.contains("infantil", true) || it.group.contains("niñ", true)
            }
            MenuSection.ANIME -> allChannels.filter {
                it.group.contains("anime", true)
            }
            MenuSection.MY_LIST -> {
                if (myListTab == "Favoritos") {
                    allChannels.filter { favorites.contains(it.url) }
                } else {
                    history.mapNotNull { url -> allChannels.find { it.url == url } }
                }
            }
            else -> allChannels
        }

        if (searchQuery.isBlank()) {
            bySection
        } else {
            bySection.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.group.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    if (showM3uPasswordDialog) {
        M3uPasswordDialog(
            onDismiss = { showM3uPasswordDialog = false },
            onUnlocked = {
                showM3uPasswordDialog = false
                selectedSection = MenuSection.M3U_LISTS
            }
        )
    }

    // MODO PANTALLA COMPLETA
    if (isFullscreen) {
        VideoPlayerBox(
            channel = currentChannel,
            isFullscreen = true,
            onToggleFullscreen = { isFullscreen = false },
            onBackClick = { isFullscreen = false },
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    // MODO PRINCIPAL (3 COLUMNAS MODERNAS)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBlack)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. BARRA SUPERIOR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Logo + Nombre
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.logo_haider_tv),
                    contentDescription = "HAIDER TV",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "HAIDER",
                    color = Color(0xFF00E5FF),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "TV",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Píldora central
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillGray)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "HAIDER TV • UNLIMITED",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Íconos derechos + Reloj
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { showSearchBar = !showSearchBar }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Search, contentDescription = "Buscar", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = {
                        myListTab = "Favoritos"
                        selectedSection = MenuSection.MY_LIST
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Star, contentDescription = "Favoritos", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = {
                        myListTab = "Historial"
                        selectedSection = MenuSection.MY_LIST
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.History, contentDescription = "Historial", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { reloadPlaylists() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { selectedSection = MenuSection.SETTINGS }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "Configuración", tint = Color.White, modifier = Modifier.size(20.dp))
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(16.dp)
                        .background(Color.Gray.copy(alpha = 0.5f))
                )

                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = currentTime,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // BUSCADOR DESPLEGABLE
        if (showSearchBar) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar canal, película o categoría...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = activeBlue) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = Color.LightGray)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = activeBlue,
                    unfocusedBorderColor = Color.Gray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. CUERPO PRINCIPAL DE 3 COLUMNAS
        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // COLUMNA 1: BARRA LATERAL DELGADA (SOLO ÍCONOS)
            LazyColumn(
                modifier = Modifier
                    .width(50.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MenuSection.entries) { section ->
                    var isFocused by remember { mutableStateOf(false) }
                    val isSelected = selectedSection == section

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isFocused -> Color.White.copy(alpha = 0.16f)
                                    isSelected -> activeBlue.copy(alpha = 0.18f)
                                    else -> Color.Transparent
                                }
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .focusable()
                            .clickable {
                                if (section == MenuSection.M3U_LISTS) {
                                    showM3uPasswordDialog = true
                                } else {
                                    selectedSection = section
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sectionIcon(section),
                            contentDescription = section.title,
                            tint = if (isSelected || isFocused) activeBlue else Color(0xFFB0B7C3),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // COLUMNA 2: PANEL CENTRAL AMPLIO (REPRODUCTOR, PELÍCULAS, M3U O AJUSTES)
            Column(
                modifier = Modifier
                    .weight(1.75f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black)
                ) {
                    when (selectedSection) {
                        MenuSection.M3U_LISTS -> {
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

                        MenuSection.SETTINGS -> {
                            SettingsPanel(
                                playlistCount = playlists.size,
                                channelCount = allChannels.size,
                                onClearHistory = {
                                    scope.launch { storage.clearHistory() }
                                },
                                onLogout = {
                                    scope.launch { storage.setLoggedIn(false) }
                                }
                            )
                        }

                        MenuSection.MOVIES -> {
                            FreeMoviesCatalogPanel(
                                searchQuery = searchQuery,
                                onPlayMovie = { title, mp4Url, posterUrl, folderName ->
                                    currentChannel = Channel(
                                        name = title,
                                        url = mp4Url,
                                        logo = posterUrl,
                                        group = folderName
                                    )
                                    isFullscreen = true
                                    scope.launch { storage.addToHistory(mp4Url) }
                                }
                            )
                        }

                        else -> {
                            VideoPlayerBox(
                                channel = currentChannel,
                                isFullscreen = false,
                                onToggleFullscreen = { isFullscreen = true },
                                onBackClick = { currentChannel = null },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Barra inferior rápida debajo del reproductor
                if (selectedSection != MenuSection.M3U_LISTS && selectedSection != MenuSection.SETTINGS && selectedSection != MenuSection.MOVIES) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(top = 8.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlaylistPlay,
                            contentDescription = "Listas M3U",
                            tint = Color.White,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { showM3uPasswordDialog = true }
                        )
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favoritos",
                            tint = Color.White,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    myListTab = "Favoritos"
                                    selectedSection = MenuSection.MY_LIST
                                }
                        )
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = Color.White,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { showSearchBar = !showSearchBar }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (currentChannel != null) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Pantalla completa",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier
                                    .size(26.dp)
                                    .clickable { isFullscreen = true }
                            )
                        }
                    }
                }
            }

            // COLUMNA 3: LISTA DERECHA DE CANALES CON DEGRADADO ACTIVO
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedSection.title.uppercase()} (${filteredChannels.size})",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isLoadingChannels) {
                        CircularProgressIndicator(
                            color = activeBlue,
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }

                if (selectedSection == MenuSection.MY_LIST) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = myListTab == "Favoritos",
                            onClick = { myListTab = "Favoritos" },
                            label = { Text("Favoritos", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = myListTab == "Historial",
                            onClick = { myListTab = "Historial" },
                            label = { Text("Historial", fontSize = 11.sp) }
                        )
                    }
                }

                if (filteredChannels.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (playlists.isEmpty()) {
                                "Agrega una lista en LISTAS M3U para ver canales"
                            } else {
                                "Sin canales en esta sección"
                            },
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredChannels, key = { it.url }) { channel ->
                            var isFocused by remember { mutableStateOf(false) }
                            val isPlayingNow = currentChannel?.url == channel.url
                            val isActive = isPlayingNow || isFocused
                            val isFav = favorites.contains(channel.url)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (isActive) Modifier.background(activeGradient)
                                        else Modifier.background(cardDark)
                                    )
                                    .border(
                                        width = if (isFocused) 1.5.dp else 0.dp,
                                        color = if (isFocused) Color.White else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .focusable()
                                    .clickable {
                                        currentChannel = channel
                                        if (selectedSection == MenuSection.M3U_LISTS || selectedSection == MenuSection.SETTINGS) {
                                            selectedSection = MenuSection.LIVE_TV
                                        }
                                        scope.launch { storage.addToHistory(channel.url) }
                                    }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 46.dp, height = 38.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.4f))
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (channel.logo.isNotBlank()) {
                                        AsyncImage(
                                            model = channel.logo,
                                            contentDescription = channel.name,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Tv,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }

                                Text(
                                    text = channel.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = { scope.launch { storage.toggleFavorite(channel.url) } },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Favorito",
                                        tint = if (isFav) Color(0xFFFFD700) else Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsPanel(
    playlistCount: Int,
    channelCount: Int,
    onClearHistory: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "CONFIGURACIÓN",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(GlassPanel)
                .padding(14.dp)
        ) {
            Text("HAIDER TV - Versión 1.0", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Listas M3U guardadas: $playlistCount", color = Color.LightGray, fontSize = 13.sp)
            Text("Canales cargados: $channelCount", color = Color.LightGray, fontSize = 13.sp)
            Text("Usuario activo: Heidertv", color = AccentBlue, fontSize = 13.sp)
        }

        Button(
            onClick = onClearHistory,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = GlassPanel),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Borrar historial de reproducción", color = Color.White)
        }

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cerrar sesión", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

private fun sectionIcon(section: MenuSection): ImageVector = when (section) {
    MenuSection.LIVE_TV -> Icons.Default.LiveTv
    MenuSection.SPORTS -> Icons.Default.SportsSoccer
    MenuSection.NEWS -> Icons.Default.Newspaper
    MenuSection.FEATURED -> Icons.Default.Star
    MenuSection.MOVIES -> Icons.Default.Movie
    MenuSection.SERIES -> Icons.Default.Tv
    MenuSection.KIDS -> Icons.Default.ChildCare
    MenuSection.ANIME -> Icons.Default.AutoAwesome
    MenuSection.MY_LIST -> Icons.Default.Bookmark
    MenuSection.M3U_LISTS -> Icons.Default.PlaylistPlay
    MenuSection.SETTINGS -> Icons.Default.Settings
}
