package com.haider.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBgStart, DarkBgEnd)))
            .statusBarsPadding()
            .padding(10.dp)
    ) {
        // BARRA SUPERIOR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.logo_haider_tv),
                    contentDescription = "HAIDER TV",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "HAIDER TV",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSearchBar = !showSearchBar }) {
                    Icon(Icons.Default.Search, contentDescription = "Buscar", tint = Color.White)
                }
                IconButton(onClick = {
                    myListTab = "Favoritos"
                    selectedSection = MenuSection.MY_LIST
                }) {
                    Icon(Icons.Default.Star, contentDescription = "Favoritos", tint = Color.White)
                }
                IconButton(onClick = {
                    myListTab = "Historial"
                    selectedSection = MenuSection.MY_LIST
                }) {
                    Icon(Icons.Default.History, contentDescription = "Historial", tint = Color.White)
                }
                IconButton(onClick = { reloadPlaylists() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = Color.White)
                }
                IconButton(onClick = { selectedSection = MenuSection.SETTINGS }) {
                    Icon(Icons.Default.Settings, contentDescription = "Configuración", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = currentTime,
                    color = Color.LightGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // BUSCADOR DESPLEGABLE
        if (showSearchBar) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar canal, película o categoría...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AccentBlue) },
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
                    focusedBorderColor = AccentBlue,
                    unfocusedBorderColor = Color.Gray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // DISEÑO PRINCIPAL DE 3 COLUMNAS
        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // COLUMNA 1: MENÚ IZQUIERDO
            LazyColumn(
                modifier = Modifier
                    .width(175.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassPanel)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(MenuSection.entries) { section ->
                    val isSelected = selectedSection == section
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) AccentBlue.copy(alpha = 0.22f) else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) AccentBlue else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (section == MenuSection.M3U_LISTS) {
                                    showM3uPasswordDialog = true
                                } else {
                                    selectedSection = section
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = sectionIcon(section),
                            contentDescription = null,
                            tint = if (isSelected) AccentBlue else Color.LightGray,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = section.title,
                            color = if (isSelected) Color.White else Color.LightGray,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // COLUMNA 2: PANEL CENTRAL (REPRODUCTOR, PELÍCULAS, LISTAS M3U O CONFIGURACIÓN)
            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassPanel.copy(alpha = 0.6f))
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

            // COLUMNA 3: LISTA DE CANALES A LA DERECHA
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassPanel)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CANALES (${filteredChannels.size})",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isLoadingChannels) {
                        CircularProgressIndicator(
                            color = AccentBlue,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }

                if (selectedSection == MenuSection.MY_LIST) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

                Spacer(modifier = Modifier.height(8.dp))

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
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredChannels, key = { it.url }) { channel ->
                            val isPlayingNow = currentChannel?.url == channel.url
                            val isFav = favorites.contains(channel.url)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isPlayingNow) AccentBlue.copy(alpha = 0.2f) else DarkBgEnd)
                                    .border(
                                        width = if (isPlayingNow) 1.dp else 0.dp,
                                        color = if (isPlayingNow) AccentBlue else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        currentChannel = channel
                                        if (selectedSection == MenuSection.M3U_LISTS || selectedSection == MenuSection.SETTINGS) {
                                            selectedSection = MenuSection.LIVE_TV
                                        }
                                        scope.launch { storage.addToHistory(channel.url) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (channel.logo.isNotBlank()) {
                                    AsyncImage(
                                        model = channel.logo,
                                        contentDescription = channel.name,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(AccentBlue.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Tv,
                                            contentDescription = null,
                                            tint = AccentBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = channel.name,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = channel.group,
                                        color = Color.Gray,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { scope.launch { storage.toggleFavorite(channel.url) } },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Favorito",
                                        tint = if (isFav) Color(0xFFFFD700) else Color.Gray,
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
