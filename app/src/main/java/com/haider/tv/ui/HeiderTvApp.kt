package com.haider.tv.ui

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView

private val AzulVerdeCursorBrush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF00C2FF), Color(0xFF00E676))
)

enum class TvSection(val label: String, val icon: ImageVector) {
    TV("TV", Icons.Outlined.LiveTv),
    FREE("GRATIS", Icons.Outlined.PlayCircle),
    FEATURED("DESTACADOS", Icons.Outlined.LocalFireDepartment),
    MOVIES("PELICULA", Icons.Outlined.Movie),
    SERIES("SERIES", Icons.Outlined.Tv),
    KIDS("KIDS", Icons.Outlined.ChildCare),
    ANIME("ANIME", Icons.Outlined.AutoAwesome)
}

enum class SettingsTab(val label: String, val icon: ImageVector) {
    ACCOUNT("Mi Cuenta", Icons.Outlined.Person),
    ORDERS("Order Historial de pedidos", Icons.Outlined.ReceiptLong),
    MY_LIST("Mi lista", Icons.Outlined.GridView),
    LOCK("Bloqueo", Icons.Outlined.Lock),
    PLAYBACK("Configuración global de reproducción", Icons.Outlined.DisplaySettings),
    ABOUT("Sobre nosotros", Icons.Outlined.Info),
    SETTINGS("Configuración", Icons.Outlined.Settings)
}

data class HeiderTvChannelUi(
    val id: String,
    val name: String,
    val streamUrl: String = "",
    val group: String = "TV"
)

@Composable
fun HeiderTvApp(
    channels: List<HeiderTvChannelUi>,
    currentChannel: HeiderTvChannelUi?,
    clockText: String,
    playerViewFactory: () -> PlayerView,
    onSelectChannel: (HeiderTvChannelUi) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenSettingsDrawer: () -> Unit = {},
    logoContent: @Composable (Modifier) -> Unit = { mod ->
        Text(
            text = "HAIDER TV",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = mod
        )
    },
    channelLogoContent: @Composable (HeiderTvChannelUi, Modifier) -> Unit = { _, mod ->
        Box(
            modifier = mod.background(Color(0xFF1A222D)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.LiveTv,
                contentDescription = null,
                tint = Color(0xFF9AA6B2),
                modifier = Modifier.size(13.dp)
            )
        }
    }
) {
    var selectedSection by remember { mutableStateOf(TvSection.TV) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var lastOkClickMs by remember { mutableLongStateOf(0L) }

    val canToggleFullscreenOnDouble = !showSettingsMenu && selectedSection == TvSection.TV

    val triggerDoubleActionFullscreen: () -> Unit = {
        if (canToggleFullscreenOnDouble) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastOkClickMs in 1..420) {
                isFullscreen = !isFullscreen
                lastOkClickMs = 0L
            } else {
                lastOkClickMs = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C10))
    ) {
        if (showSettingsMenu) {
            SettingsScreen(onClose = { showSettingsMenu = false })
        } else if (isFullscreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .focusable()
                    .onKeyEvent { event ->
                        if (event.type == KeyEventType.KeyUp &&
                            (event.key == androidx.compose.ui.input.key.Key.Enter ||
                                event.key == androidx.compose.ui.input.key.Key.DirectionCenter)
                        ) {
                            triggerDoubleActionFullscreen()
                            true
                        } else if (event.type == KeyEventType.KeyUp &&
                            event.key == androidx.compose.ui.input.key.Key.Back
                        ) {
                            isFullscreen = false
                            true
                        } else {
                            false
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        triggerDoubleActionFullscreen()
                    }
            ) {
                AndroidView(
                    factory = { playerViewFactory() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                TopCompactBar(
                    clockText = clockText,
                    logoContent = logoContent,
                    onSearch = onOpenSearch,
                    onHistory = onOpenHistory,
                    onSettings = {
                        onOpenSettingsDrawer()
                        showSettingsMenu = true
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LeftSectionRail(
                        selected = selectedSection,
                        onSelect = {
                            selectedSection = it
                            if (it != TvSection.TV) isFullscreen = false
                        },
                        modifier = Modifier
                            .weight(0.18f)
                            .fillMaxHeight()
                    )

                    CenterPlayerPane(
                        currentChannel = currentChannel,
                        canDoubleFullscreen = canToggleFullscreenOnDouble,
                        onDoubleFullscreen = { isFullscreen = !isFullscreen },
                        onExpandClick = { isFullscreen = true },
                        playerViewFactory = playerViewFactory,
                        modifier = Modifier
                            .weight(0.60f)
                            .fillMaxHeight()
                    )

                    RightChannelList(
                        channels = channels,
                        currentChannel = currentChannel,
                        onChannelClick = { item ->
                            onSelectChannel(item)
                            triggerDoubleActionFullscreen()
                        },
                        channelLogoContent = channelLogoContent,
                        modifier = Modifier
                            .weight(0.22f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun TopCompactBar(
    clockText: String,
    logoContent: @Composable (Modifier) -> Unit,
    onSearch: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        logoContent(Modifier.height(22.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactTopIconButton(Icons.Outlined.Search, "Buscar", onSearch)
            CompactTopIconButton(Icons.Outlined.History, "Historial", onHistory)
            CompactTopIconButton(Icons.Outlined.Settings, "Ajustes", onSettings)
            Text(
                text = clockText,
                color = Color(0xFFE6ECF2),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactTopIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (focused) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (focused) 1.5.dp else 0.dp,
                brush = if (focused) AzulVerdeCursorBrush else Brush.linearGradient(
                    listOf(Color.Transparent, Color.Transparent)
                ),
                shape = RoundedCornerShape(6.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFFE6ECF2),
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun LeftSectionRail(
    selected: TvSection,
    onSelect: (TvSection) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(TvSection.entries) { section ->
            var focused by remember { mutableStateOf(false) }
            val isSelected = section == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        when {
                            focused -> Color(0xFF00C2FF).copy(alpha = 0.16f)
                            isSelected -> Color.White.copy(alpha = 0.10f)
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = if (focused) 1.5.dp else 0.dp,
                        brush = if (focused) AzulVerdeCursorBrush else Brush.linearGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        ),
                        shape = RoundedCornerShape(7.dp)
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
                    .clickable { onSelect(section) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = section.icon,
                    contentDescription = section.label,
                    tint = if (isSelected || focused) Color.White else Color(0xFF9AA6B2),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = section.label,
                    color = if (isSelected || focused) Color.White else Color(0xFFB6C2CE),
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CenterPlayerPane(
    currentChannel: HeiderTvChannelUi?,
    canDoubleFullscreen: Boolean,
    onDoubleFullscreen: () -> Unit,
    onExpandClick: () -> Unit,
    playerViewFactory: () -> PlayerView,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    var expandFocused by remember { mutableStateOf(false) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black)
            .border(
                width = if (focused) 1.5.dp else 0.dp,
                brush = if (focused) AzulVerdeCursorBrush else Brush.linearGradient(
                    listOf(Color.Transparent, Color.Transparent)
                ),
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (canDoubleFullscreen &&
                    event.type == KeyEventType.KeyUp &&
                    (event.key == androidx.compose.ui.input.key.Key.Enter ||
                        event.key == androidx.compose.ui.input.key.Key.DirectionCenter)
                ) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastTapMs in 1..420) {
                        onDoubleFullscreen()
                        lastTapMs = 0L
                    } else {
                        lastTapMs = now
                    }
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (canDoubleFullscreen) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastTapMs in 1..420) {
                        onDoubleFullscreen()
                        lastTapMs = 0L
                    } else {
                        lastTapMs = now
                    }
                }
            }
    ) {
        AndroidView(
            factory = { playerViewFactory() },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .border(
                    width = if (expandFocused) 1.5.dp else 0.dp,
                    brush = if (expandFocused) AzulVerdeCursorBrush else Brush.linearGradient(
                        listOf(Color.Transparent, Color.Transparent)
                    ),
                    shape = RoundedCornerShape(6.dp)
                )
                .onFocusChanged { expandFocused = it.isFocused }
                .focusable()
                .clickable(onClick = onExpandClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.OpenInFull,
                contentDescription = currentChannel?.name ?: "Expandir",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun RightChannelList(
    channels: List<HeiderTvChannelUi>,
    currentChannel: HeiderTvChannelUi?,
    onChannelClick: (HeiderTvChannelUi) -> Unit,
    channelLogoContent: @Composable (HeiderTvChannelUi, Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(channels, key = { it.id }) { channel ->
            var focused by remember { mutableStateOf(false) }
            val active = channel.id == currentChannel?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        when {
                            focused -> Color(0xFF00E676).copy(alpha = 0.14f)
                            active -> Color.White.copy(alpha = 0.10f)
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = if (focused) 1.5.dp else 0.dp,
                        brush = if (focused) AzulVerdeCursorBrush else Brush.linearGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        ),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
                    .clickable { onChannelClick(channel) }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                channelLogoContent(
                    channel,
                    Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = channel.name,
                    color = if (active || focused) Color.White else Color(0xFFD0D7DE),
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (active) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(onClose: () -> Unit) {
    var selectedTab by remember { mutableStateOf(SettingsTab.ACCOUNT) }
    var adultLockEnabled by remember { mutableStateOf(true) }
    var aspectRatio by remember { mutableStateOf("Pantalla completa") }
    var audioLang by remember { mutableStateOf("Español") }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var cacheMessage by remember { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C10))
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    event.key == androidx.compose.ui.input.key.Key.Back
                ) {
                    onClose()
                    true
                } else {
                    false
                }
            }
    ) {
        LazyColumn(
            modifier = Modifier
                .width(245.dp)
                .fillMaxHeight()
                .background(Color(0xFF101318))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(SettingsTab.entries) { tab ->
                var focused by remember { mutableStateOf(false) }
                val active = tab == selectedTab
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            when {
                                focused -> Color(0xFF00C2FF).copy(alpha = 0.16f)
                                active -> Color(0xFF2B6EF3)
                                else -> Color.Transparent
                            }
                        )
                        .border(
                            width = if (focused) 1.5.dp else 0.dp,
                            brush = if (focused) AzulVerdeCursorBrush else Brush.linearGradient(
                                listOf(Color.Transparent, Color.Transparent)
                            ),
                            shape = RoundedCornerShape(7.dp)
                        )
                        .onFocusChanged { focused = it.isFocused }
                        .focusable()
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tab.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = selectedTab.label,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            when (selectedTab) {
                SettingsTab.ACCOUNT -> {
                    Text("Cuenta activa en HAIDER TV", color = Color(0xFFB6C2CE), fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { cacheMessage = "Estado actualizado" }) {
                            Text("Actualizar", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = onClose,
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Text("Volver a TV", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }

                SettingsTab.ORDERS -> {
                    Text("No tienes records de compras.", color = Color(0xFFB6C2CE), fontSize = 12.sp)
                }

                SettingsTab.MY_LIST -> {
                    Text(
                        "Historia  ·  Mi favoritos  ·  Mi suscripción  ·  Adulto",
                        color = Color(0xFFB6C2CE),
                        fontSize = 12.sp
                    )
                }

                SettingsTab.LOCK -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Contenido adulto", color = Color.White, fontSize = 13.sp)
                        Switch(
                            checked = adultLockEnabled,
                            onCheckedChange = { adultLockEnabled = it }
                        )
                    }
                }

                SettingsTab.PLAYBACK -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Pantalla completa", "Normal", "16:9", "4:3").forEach { mode ->
                            OutlinedButton(
                                onClick = { aspectRatio = mode },
                                border = BorderStroke(
                                    1.dp,
                                    if (aspectRatio == mode) Color(0xFF00E676) else Color(0xFF334155)
                                )
                            ) {
                                Text(mode, color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Español", "Portugués", "Inglés").forEach { lang ->
                            OutlinedButton(
                                onClick = { audioLang = lang },
                                border = BorderStroke(
                                    1.dp,
                                    if (audioLang == lang) Color(0xFF00C2FF) else Color(0xFF334155)
                                )
                            ) {
                                Text(lang, color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Subtítulos", color = Color.White, fontSize = 12.sp)
                        Switch(
                            checked = subtitlesEnabled,
                            onCheckedChange = { subtitlesEnabled = it }
                        )
                    }
                }

                SettingsTab.ABOUT -> {
                    Text(
                        "HAIDER TV reúne canales en vivo y catálogo multimedia con interfaz optimizada para control remoto y pantalla táctil.",
                        color = Color(0xFFB6C2CE),
                        fontSize = 12.sp
                    )
                }

                SettingsTab.SETTINGS -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { cacheMessage = "Historia limpiada" },
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Text("Limpiar historia", color = Color.White, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { cacheMessage = "Caché de fotos limpiada" },
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Text("Limpiar caché de foto", color = Color.White, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { cacheMessage = "Todo limpiado" },
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Text("Limpiar todos", color = Color.White, fontSize = 11.sp)
                        }
                    }
                    Text("Versión actual de HAIDER TV", color = Color(0xFF9AA6B2), fontSize = 11.sp)
                }
            }

            if (cacheMessage.isNotEmpty()) {
                Text(cacheMessage, color = Color(0xFF00E676), fontSize = 11.sp)
            }
        }
    }
}
