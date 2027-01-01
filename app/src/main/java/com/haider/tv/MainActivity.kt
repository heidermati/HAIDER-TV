package com.heider.tv.ui

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

data class TvChannelItem(
    val id: String,
    val name: String,
    val url: String,
    val category: String = "En Vivo"
)

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun XuperTvInterface(
    exoPlayer: ExoPlayer,
    channels: List<TvChannelItem>,
    selectedChannelIndex: Int,
    onSelectChannel: (Int) -> Unit,
    selectedMenuIndex: Int,
    onSelectMenu: (Int) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    currentTime: String = "07:10 PM"
) {
    var isFullScreen by remember { mutableStateOf(false) }

    // Paleta exacta estilo Xuper TV
    val bgBlack = Color(0xFF0C0E12)
    val pillGray = Color(0xFF22262F)
    val cardDark = Color(0xFF171A21)
    val activeBlue = Color(0xFF2196F3)
    val xuperGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFF3D5AFE))
    )

    val leftMenuItems: List<Pair<String, ImageVector>> = listOf(
        "TV en Vivo" to Icons.Default.LiveTv,
        "Destacados" to Icons.Default.ThumbUp,
        "Películas" to Icons.Default.Movie,
        "Series" to Icons.Default.Theaters,
        "Deportes" to Icons.Default.SportsSoccer,
        "Kids" to Icons.Default.ChildCare,
        "Ajustes" to Icons.Default.Settings
    )

    val currentChannel = channels.getOrNull(selectedChannelIndex)

    // --- MODO PANTALLA COMPLETA ---
    if (isFullScreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Botón flotante para salir de pantalla completa
            IconButton(
                onClick = { isFullScreen = false },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.FullscreenExit,
                    contentDescription = "Salir",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        return
    }

    // --- MODO PRINCIPAL (3 COLUMNAS ESTILO XUPER TV) ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBlack)
            .padding(horizontal = 24.dp, vertical = 16.dp) // Margen seguro para evitar cortes en TV
    ) {
        // 1. BARRA SUPERIOR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Logo izquierdo
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "HAIDER",
                    color = Color(0xFF00E5FF),
                    fontSize = 22.sp,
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

            // Píldora central estilo VIP
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillGray)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "HAIDER TV • UNLIMITED",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Íconos derechos + Reloj
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TopIcon(Icons.Default.Search, "Buscar", onOpenSearch)
                TopIcon(Icons.Default.FilterList, "Filtro", onOpenCategories)
                TopIcon(Icons.Default.GridView, "Menú", onOpenCategories)
                TopIcon(Icons.Default.Person, "Perfil", onOpenSettings)
                TopIcon(Icons.Default.Notifications, "Alertas", {})

                // Separador vertical
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(16.dp)
                        .background(Color.Gray.copy(alpha = 0.5f))
                )

                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = currentTime,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. CUERPO DE 3 COLUMNAS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // COLUMNA 1: BARRA LATERAL DELGADA (SOLO ÍCONOS FLOTANTES)
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                leftMenuItems.forEachIndexed { index, (label, icon) ->
                    var isFocused by remember { mutableStateOf(false) }
                    val isSelected = index == selectedMenuIndex

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isFocused -> Color.White.copy(alpha = 0.15f)
                                    else -> Color.Transparent
                                }
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .focusable()
                            .clickable {
                                if (index == leftMenuItems.lastIndex) onOpenSettings()
                                else onSelectMenu(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (isSelected || isFocused) activeBlue else Color(0xFFB0B7C3),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // COLUMNA 2: REPRODUCTOR CENTRAL GRANDE + 3 ÍCONOS INFERIORES
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Caja del reproductor 16:9
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Pie del video: Nombre del canal + botón pantalla completa
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = currentChannel?.name ?: "Selecciona un canal",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(12.dp))

                        var fsFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (fsFocused) activeBlue else Color.Transparent)
                                .onFocusChanged { fsFocused = it.isFocused }
                                .focusable()
                                .clickable { isFullScreen = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Pantalla completa",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // 3 Íconos inferiores debajo del reproductor (igual a Xuper TV)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(top = 12.dp, start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp)
                ) {
                    BottomActionIcon(Icons.Default.ListAlt, "Categorías", onOpenCategories)
                    BottomActionIcon(Icons.Default.Star, "Favoritos", onOpenFavorites)
                    BottomActionIcon(Icons.Default.Search, "Buscar", onOpenSearch)
                }
            }

            // COLUMNA 3: LISTA DERECHA DE CANALES CON FLECHAS ▲ ▼
            Column(
                modifier = Modifier
                    .width(265.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDropUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(channels) { index, channel ->
                        var isFocused by remember { mutableStateOf(false) }
                        val isActive = index == selectedChannelIndex || isFocused

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (isActive) Modifier.background(xuperGradient)
                                    else Modifier.background(cardDark)
                                )
                                .border(
                                    width = if (isFocused) 1.5.dp else 0.dp,
                                    color = if (isFocused) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .onFocusChanged { isFocused = it.isFocused }
                                .focusable()
                                .clickable { onSelectChannel(index) }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Recuadro del logo del canal
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 42.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Triángulo ▶ solo cuando está seleccionado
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
                                fontSize = 14.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun TopIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Icon(
        imageVector = icon,
        contentDescription = desc,
        tint = if (focused) Color(0xFF00E5FF) else Color(0xFFD0D5DD),
        modifier = Modifier
            .size(20.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
    )
}

@Composable
private fun BottomActionIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Icon(
        imageVector = icon,
        contentDescription = desc,
        tint = if (focused) Color(0xFF00E5FF) else Color.White,
        modifier = Modifier
            .size(26.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
    )
}
