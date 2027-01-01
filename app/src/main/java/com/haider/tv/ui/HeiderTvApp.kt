package com.haider.tv.ui

import android.view.KeyEvent
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
private val AccentBlue = Color(0xFF00C2FF)
private val AccentGreen = Color(0xFF00E676)
private val GlassPanel = Color(0xFF151922)
private val LiveRed = Color(0xFFE53935)

private val AccentBlue = Color(0xFF00C2FF)
private val AccentGreen = Color(0xFF00E676)
private val GlassPanel = Color(0xFF151922)
private val HaiderCursorBrush = Brush.horizontalGradient(listOf(AccentBlue, AccentGreen))


private val TvAccentBlue = Color(0xFF00C2FF)
private val TvAccentGreen = Color(0xFF00E676)
private val TvGlassPanel = Color(0xFF151922)
private val HaiderCursorBrush = Brush.horizontalGradient(listOf(AccentBlue, AccentGreen))


private val HaiderBg = Color(0xFF0A0D12)
private val HaiderSurface = Color(0xFF12161F)
private val HaiderBorder = Color(0xFF232936)
private val HaiderCursorBrush = Brush.horizontalGradient(listOf(AccentBlue, AccentGreen))

data class HeiderTvChannelUi(
    val id: String,
    val name: String,
    val streamUrl: String,
    val group: String = ""
)

enum class TvSection(val label: String) {
    TV("TV"),
    GRATIS("GRATIS"),
    DESTACADOS("DESTACADOS"),
    PELICULA("PELICULA"),
    SERIES("SERIES"),
    KIDS("KIDS"),
    ANIME("ANIME")
}

enum class SettingsTab(val label: String) {
    MY_ACCOUNT("Mi Cuenta"),
    ORDER_HISTORY("Order Historial de pedidos"),
    MY_LIST("Mi lista"),
    LOCK("Bloqueo"),
    GLOBAL_PLAYBACK("Configuración global de reproducción"),
    ABOUT("Sobre nosotros"),
    SETTINGS("Configuración")
}

private fun Modifier.haiderFocusCursor(
    focused: Boolean,
    active: Boolean = false,
    radiusDp: Int = 8
): Modifier {
    val shape = RoundedCornerShape(radiusDp.dp)
    return this
        .clip(shape)
        .then(
            when {
                focused -> Modifier
                    .background(HaiderCursorBrush.let { Brush.horizontalGradient(listOf(AccentBlue.copy(alpha = 0.16f), AccentGreen.copy(alpha = 0.16f))) })
                    .border(width = 1.5.dp, brush = HaiderCursorBrush, shape = shape)
                active -> Modifier
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(width = 1.dp, color = AccentBlue.copy(alpha = 0.65f), shape = shape)
                else -> Modifier
            }
        )
}
@OptIn(ExperimentalFoundationApi::class)

@Composable
fun HeiderTvApp(
    channels: List<HeiderTvChannelUi>,
    currentChannel: HeiderTvChannelUi?,
    clockText: String,
    isLoadingChannels: Boolean = false,
    favoritesIds: Set<String> = emptySet(),
    historyIds: List<String> = emptyList(),
    playerViewFactory: () -> View,
    onSelectChannel: (HeiderTvChannelUi) -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    onRefreshPlaylists: () -> Unit = {},
    onOpenM3uManagerProtected: () -> Unit = {},
    onClearHistory: () -> Unit = {},
    onLogout: () -> Unit = {},
    logoContent: @Composable (Modifier) -> Unit,
    channelLogoContent: @Composable (HeiderTvChannelUi, Modifier) -> Unit
) {
    var selectedSection by remember { mutableStateOf(TvSection.TV) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedSettingsTab by remember { mutableStateOf(SettingsTab.MY_ACCOUNT) }

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var listFilterMode by remember { mutableStateOf("Todos") }

    var lastPlayerOkTime by remember { mutableLongStateOf(0L) }
    var lastChannelClickId by remember { mutableStateOf("") }
    var lastChannelClickTime by remember { mutableLongStateOf(0L) }

    fun toggleFullscreen() {
        isFullscreen = !isFullscreen
    }

    fun triggerChannelDoubleOk(channel: HeiderTvChannelUi) {
        val now = System.currentTimeMillis()
        val isDouble = lastChannelClickId == channel.id && (now - lastChannelClickTime) < 420L
        lastChannelClickId = channel.id
        lastChannelClickTime = now
        onSelectChannel(channel)
        if (isDouble) {
            isFullscreen = true
        }
    }

    BackHandler(enabled = isFullscreen || showSettings) {
        when {
            isFullscreen -> isFullscreen = false
            showSettings -> showSettings = false
        }
    }

    val filteredChannels = remember(channels, selectedSection, searchQuery, listFilterMode, favoritesIds, historyIds) {
        val bySection = when (selectedSection) {
            TvSection.TV -> channels
            TvSection.GRATIS -> channels.filter {
                it.group.contains("free", true) || it.group.contains("gratis", true) || it.name.contains("hd", true)
            }.ifEmpty { channels }
            TvSection.DESTACADOS -> channels.filter { favoritesIds.contains(it.id) }.ifEmpty { channels.take(30) }
            TvSection.PELICULA -> channels.filter {
                it.group.contains("pel", true) || it.group.contains("cine", true) || it.group.contains("movie", true)
            }
            TvSection.SERIES -> channels.filter { it.group.contains("serie", true) }
            TvSection.KIDS -> channels.filter {
                it.group.contains("kid", true) || it.group.contains("infantil", true)
            }
            TvSection.ANIME -> channels.filter { it.group.contains("anime", true) }
        }

        val byMode = when (listFilterMode) {
            "Favoritos" -> bySection.filter { favoritesIds.contains(it.id) }
            "Historial" -> historyIds.mapNotNull { id -> bySection.find { it.id == id } }
            else -> bySection
        }

        if (searchQuery.isBlank()) byMode
        else byMode.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.group.contains(searchQuery, ignoreCase = true)
        }
    }

    if (isFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyUp &&
                        (ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                            ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER)
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastPlayerOkTime < 420L) {
                            isFullscreen = false
                        }
                        lastPlayerOkTime = now
                        true
                    } else false
                }
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = { isFullscreen = false }
                )
        ) {
            AndroidView(
                factory = { playerViewFactory() },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { isFullscreen = false },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Default.CloseFullscreen,
                    contentDescription = "Salir de pantalla completa",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        return
    }

    if (showSettings) {
        HaiderSettingsView(
            selectedTab = selectedSettingsTab,
            onSelectTab = { selectedSettingsTab = it },
            onClose = { showSettings = false },
            channelCount = channels.size,
            historyCount = historyIds.size,
            onOpenM3uManagerProtected = onOpenM3uManagerProtected,
            onClearHistory = onClearHistory,
            onLogout = onLogout
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HaiderBg)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Barra superior compacta: solo logo a la izquierda + íconos y reloj a la derecha
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            logoContent(
                Modifier
                    .height(24.dp)
                    .width(68.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TopCompactAction(
                    icon = Icons.Default.Search,
                    contentDescription = "Buscar",
                    onClick = { showSearch = !showSearch }
                )
                TopCompactAction(
                    icon = Icons.Default.Star,
                    contentDescription = "Favoritos",
                    onClick = {
                        listFilterMode = if (listFilterMode == "Favoritos") "Todos" else "Favoritos"
                    }
                )
                TopCompactAction(
                    icon = Icons.Default.History,
                    contentDescription = "Historial",
                    onClick = {
                        listFilterMode = if (listFilterMode == "Historial") "Todos" else "Historial"
                    }
                )
                TopCompactAction(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Actualizar listas",
                    onClick = onRefreshPlaylists
                )
                TopCompactAction(
                    icon = Icons.Default.Settings,
                    contentDescription = "Ajustes",
                    onClick = { showSettings = true }
                )

                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = clockText,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("Buscar canal...", fontSize = 12.sp) },
                trailingIcon = {
                    IconButton(onClick = {
                        searchQuery = ""
                        showSearch = false
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentBlue,
                    unfocusedBorderColor = HaiderBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Columna 1: Menú lateral compacto
            LazyColumn(
                modifier = Modifier
                    .width(126.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(TvSection.entries) { section ->
                    var focused by remember { mutableStateOf(false) }
                    val selected = selectedSection == section
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .haiderFocusCursor(focused = focused, active = selected, radiusDp = 7)
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { selectedSection = section }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = tvSectionIcon(section),
                            contentDescription = section.label,
                            tint = if (focused || selected) AccentBlue else Color(0xFFB4BCCB),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = section.label,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (focused || selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Columna 2: Reproductor central dominante (~60%)
            var playerFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .weight(1.55f)
                    .fillMaxHeight()
                    .haiderFocusCursor(focused = playerFocused, active = false, radiusDp = 10)
                    .background(Color.Black)
                    .onFocusChanged { playerFocused = it.isFocused }
                    .focusable()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp &&
                            (ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                                ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER)
                        ) {
                            val now = System.currentTimeMillis()
                            if (now - lastPlayerOkTime < 420L) {
                                toggleFullscreen()
                            }
                            lastPlayerOkTime = now
                            true
                        } else false
                    }
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = { toggleFullscreen() }
                    )
            ) {
                AndroidView(
                    factory = { playerViewFactory() },
                    modifier = Modifier.fillMaxSize()
                )

                if (currentChannel == null) {
                    Text(
                        text = if (isLoadingChannels) "Cargando lista..." else "Sin transmisión activa",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                IconButton(
                    onClick = { toggleFullscreen() },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(32.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Expandir",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Columna 3: Lista derecha de canales siempre visible
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedSection.label} (${filteredChannels.size})",
                        color = Color(0xFFB4BCCB),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isLoadingChannels) {
                        CircularProgressIndicator(
                            color = AccentBlue,
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }

                if (listFilterMode != "Todos") {
                    Row(
                        modifier = Modifier.padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = true,
                            onClick = { listFilterMode = "Todos" },
                            label = { Text(listFilterMode, fontSize = 10.sp) }
                        )
                    }
                }

                if (filteredChannels.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(HaiderSurface)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLoadingChannels) "Cargando canales..." else "Sin canales en esta sección",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredChannels, key = { it.id }) { channel ->
                            var focused by remember { mutableStateOf(false) }
                            val isPlaying = currentChannel?.streamUrl == channel.streamUrl && channel.streamUrl.isNotBlank()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .haiderFocusCursor(focused = focused, active = isPlaying, radiusDp = 7)
                                    .background(if (focused || isPlaying) Color.Transparent else HaiderSurface)
                                    .onFocusChanged { focused = it.isFocused }
                                    .focusable()
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyUp &&
                                            (ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                                                ev.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER)
                                        ) {
                                            triggerChannelDoubleOk(channel)
                                            true
                                        } else false
                                    }
                                    .combinedClickable(
                                        onClick = { triggerChannelDoubleOk(channel) },
                                        onDoubleClick = {
                                            onSelectChannel(channel)
                                            isFullscreen = true
                                        }
                                    )
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                channelLogoContent(
                                    channel,
                                    Modifier
                                        .size(width = 34.dp, height = 26.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                if (isPlaying) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = AccentGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                }
                                Text(
                                    text = channel.name,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (isPlaying || focused) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopCompactAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(30.dp)
            .haiderFocusCursor(focused = focused, radiusDp = 6)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) AccentBlue else Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun HaiderSettingsView(
    selectedTab: SettingsTab,
    onSelectTab: (SettingsTab) -> Unit,
    onClose: () -> Unit,
    channelCount: Int,
    historyCount: Int,
    onOpenM3uManagerProtected: () -> Unit,
    onClearHistory: () -> Unit,
    onLogout: () -> Unit
) {
    var screenFormat by remember { mutableStateOf("Normal") }
    var audioLang by remember { mutableStateOf("Español") }
    var subtitlesOn by remember { mutableStateOf(true) }
    var subLang by remember { mutableStateOf("Español") }
    var subSize by remember { mutableStateOf("Normal") }
    var subStyle by remember { mutableStateOf("Aa") }
    var lockEnabled by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(HaiderBg)
            .statusBarsPadding()
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Menú izquierdo: 7 opciones exactas
        Column(
            modifier = Modifier
                .width(240.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("HAIDER TV", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Volver", tint = Color.White)
                }
            }

            SettingsTab.entries.forEach { tab ->
                var focused by remember { mutableStateOf(false) }
                val active = selectedTab == tab
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .haiderFocusCursor(focused = focused, active = active, radiusDp = 8)
                        .background(if (active) Color(0xFF1D6FE8) else Color.Transparent)
                        .onFocusChanged { focused = it.isFocused }
                        .focusable()
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = settingsTabIcon(tab),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tab.label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (active || focused) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Panel derecho de ajustes
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(GlassPanel)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                SettingsTab.MY_ACCOUNT -> {
                    Text("Mi Cuenta", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(54.dp))
                        Column {
                            Text("HAIDER TV", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Canales cargados: $channelCount", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = LiveRed)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salir")
                    }
                }

                SettingsTab.ORDER_HISTORY -> {
                    Text("Order Historial de pedidos", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Registros en historial: $historyCount", color = Color.LightGray, fontSize = 14.sp)
                    Button(
                        onClick = onClearHistory,
                        colors = ButtonDefaults.buttonColors(containerColor = HaiderSurface)
                    ) {
                        Text("Borrar historial", color = Color.White)
                    }
                }

                SettingsTab.MY_LIST -> {
                    Text("Mi lista", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Gestiona tus favoritos y reproducción reciente desde la pantalla principal.", color = Color.LightGray, fontSize = 13.sp)
                }

                SettingsTab.LOCK -> {
                    Text("Bloqueo", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Bloqueo de controles", color = Color.White)
                        Switch(
                            checked = lockEnabled,
                            onCheckedChange = { lockEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentBlue)
                        )
                    }
                }

                SettingsTab.GLOBAL_PLAYBACK -> {
                    Text("Configuración global de reproducción", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    OptionRow("Formato de pantalla", listOf("Pantalla completa", "Normal", "16:9", "4:3"), screenFormat) { screenFormat = it }
                    OptionRow("Audio", listOf("Español", "Portugués", "Inglés"), audioLang) { audioLang = it }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Subtítulos", color = Color.White, fontSize = 14.sp)
                        Switch(checked = subtitlesOn, onCheckedChange = { subtitlesOn = it })
                    }
                    OptionRow("Idioma", listOf("Español", "Portugués", "Inglés"), subLang) { subLang = it }
                    OptionRow("Tamaño", listOf("Normal", "Grande", "Pequeño"), subSize) { subSize = it }
                    OptionRow("Estilo", listOf("Aa", "Aa+", "Aa-"), subStyle) { subStyle = it }
                }

                SettingsTab.ABOUT -> {
                    Text("Sobre nosotros", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("HAIDER TV — Aplicación de reproducción multimedia.", color = Color.LightGray, fontSize = 14.sp)
                }

                SettingsTab.SETTINGS -> {
                    Text("Configuración", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Administra las listas M3U con contraseña.", color = Color.LightGray, fontSize = 13.sp)
                    Button(
                        onClick = onOpenM3uManagerProtected,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Listas M3U (URL)", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, color = Color.LightGray, fontSize = 13.sp, modifier = Modifier.width(120.dp))
        options.forEach { opt ->
            val isSel = opt == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSel) AccentBlue.copy(alpha = 0.25f) else HaiderSurface)
                    .border(1.dp, if (isSel) AccentGreen else HaiderBorder, RoundedCornerShape(8.dp))
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(opt, color = Color.White, fontSize = 12.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

private fun tvSectionIcon(section: TvSection): ImageVector = when (section) {
    TvSection.TV -> Icons.Default.LiveTv
    TvSection.GRATIS -> Icons.Default.Tv
    TvSection.DESTACADOS -> Icons.Default.Star
    TvSection.PELICULA -> Icons.Default.Movie
    TvSection.SERIES -> Icons.Default.SportsSoccer
    TvSection.KIDS -> Icons.Default.ChildCare
    TvSection.ANIME -> Icons.Default.AutoAwesome
}

private fun settingsTabIcon(tab: SettingsTab): ImageVector = when (tab) {
    SettingsTab.MY_ACCOUNT -> Icons.Default.AccountCircle
    SettingsTab.ORDER_HISTORY -> Icons.Default.ReceiptLong
    SettingsTab.MY_LIST -> Icons.AutoMirrored.Filled.ListAlt
    SettingsTab.LOCK -> Icons.Default.Lock
    SettingsTab.GLOBAL_PLAYBACK -> Icons.Default.Tune
    SettingsTab.ABOUT -> Icons.Default.Info
    SettingsTab.SETTINGS -> Icons.Default.Settings
}
