package com.haider.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class FreeMovie(
    val identifier: String,
    val title: String,
    val year: String,
    val posterUrl: String
)

data class MovieFolder(
    val name: String,
    val query: String
)

object FreeMovieCatalogApi {
    val folders = listOf(
        MovieFolder(
            name = "Bíblicas / Fe",
            query = "(jesus OR biblia OR evangelio OR moises OR dios OR cristiano) AND mediatype:movies AND format:MPEG4"
        ),
        MovieFolder(
            name = "Cine en Español",
            query = "(language:spa OR language:Spanish OR \"en español\" OR \"espanol\") AND mediatype:movies AND collection:(feature_films OR opensource_movies) AND format:MPEG4"
        ),
        MovieFolder(
            name = "Acción",
            query = "(subject:action OR subject:adventure OR aventura) AND mediatype:movies AND collection:feature_films AND format:MPEG4"
        ),
        MovieFolder(
            name = "Comedia",
            query = "(subject:comedy OR comedia) AND mediatype:movies AND collection:feature_films AND format:MPEG4"
        ),
        MovieFolder(
            name = "Terror",
            query = "(subject:horror OR subject:thriller OR terror) AND mediatype:movies AND collection:feature_films AND format:MPEG4"
        ),
        MovieFolder(
            name = "Ciencia Ficción",
            query = "(subject:\"sci-fi\" OR subject:\"science fiction\") AND mediatype:movies AND collection:feature_films AND format:MPEG4"
        ),
        MovieFolder(
            name = "Animación",
            query = "(subject:animation OR subject:cartoon OR infantil) AND mediatype:movies AND format:MPEG4"
        )
    )

    private fun readTextValue(obj: JSONObject, key: String): String {
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            is JSONArray -> if (raw.length() > 0) raw.optString(0, "") else ""
            else -> raw.toString()
        }.trim()
    }

    suspend fun fetchMovies(folderQuery: String, search: String = ""): List<FreeMovie> = withContext(Dispatchers.IO) {
        try {
            val fullQuery = if (search.isBlank()) {
                folderQuery
            } else {
                "(${search.trim()}) AND mediatype:movies AND format:MPEG4"
            }
            val encoded = URLEncoder.encode(fullQuery, "UTF-8")
            val apiUrl = "https://archive.org/advancedsearch.php?q=$encoded&fl[]=identifier&fl[]=title&fl[]=year&sort[]=downloads+desc&rows=36&page=1&output=json"

            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("User-Agent", "HaiderTV/1.0")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val docs = JSONObject(body)
                .optJSONObject("response")
                ?.optJSONArray("docs") ?: return@withContext emptyList()

            val result = mutableListOf<FreeMovie>()
            for (i in 0 until docs.length()) {
                val doc = docs.optJSONObject(i) ?: continue
                val id = doc.optString("identifier", "").trim()
                if (id.isEmpty()) continue
                val title = readTextValue(doc, "title").ifEmpty { id }
                val year = readTextValue(doc, "year")
                result.add(
                    FreeMovie(
                        identifier = id,
                        title = title,
                        year = year,
                        posterUrl = "https://archive.org/services/img/$id"
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun resolveMp4Url(identifier: String): String? = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "https://archive.org/metadata/$identifier/files"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("User-Agent", "HaiderTV/1.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val files = JSONObject(body).optJSONArray("result") ?: return@withContext null
            var bestMp4: String? = null
            var fallbackMp4: String? = null

            for (i in 0 until files.length()) {
                val file = files.optJSONObject(i) ?: continue
                val name = file.optString("name", "")
                if (!name.endsWith(".mp4", ignoreCase = true)) continue

                val lower = name.lowercase()
                if (!lower.contains("_512kb") && bestMp4 == null) {
                    bestMp4 = name
                }
                if (fallbackMp4 == null) {
                    fallbackMp4 = name
                }
            }

            val chosen = bestMp4 ?: fallbackMp4 ?: return@withContext null
            val encodedPath = chosen.split("/").joinToString("/") { segment ->
                URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
            }
            "https://archive.org/download/$identifier/$encodedPath"
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun FreeMoviesCatalogPanel(
    searchQuery: String,
    onPlayMovie: (title: String, mp4Url: String, posterUrl: String, folderName: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedFolder by remember { mutableStateOf(FreeMovieCatalogApi.folders.first()) }
    var movies by remember { mutableStateOf<List<FreeMovie>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadingMovieId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun loadCurrentFolder() {
        scope.launch {
            isLoading = true
            statusMessage = null
            movies = FreeMovieCatalogApi.fetchMovies(selectedFolder.query, searchQuery)
            if (movies.isEmpty()) {
                statusMessage = "No se encontraron películas en esta carpeta. Toca actualizar."
            }
            isLoading = false
        }
    }

    LaunchedEffect(selectedFolder, searchQuery) {
        loadCurrentFolder()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        // ENCABEZADO Y BOTÓN ACTUALIZAR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PELÍCULAS GRATIS · ${selectedFolder.name.uppercase()}",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            IconButton(
                onClick = { loadCurrentFolder() },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar catálogo",
                    tint = AccentBlue
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // CARPETAS POR GÉNERO (ESTILO NETFLIX / XUPER)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(FreeMovieCatalogApi.folders) { folder ->
                val isSelected = folder.name == selectedFolder.name
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) AccentBlue else DarkBgEnd)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) AccentBlue else Color.Gray.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { selectedFolder = folder }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = folder.name,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (statusMessage != null && !isLoading) {
            Text(
                text = statusMessage!!,
                color = Color(0xFFFFB74D),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // CUADRÍCULA DE CARÁTULAS
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AccentBlue)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Cargando películas...", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 115.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(movies, key = { it.identifier }) { movie ->
                    val isOpening = loadingMovieId == movie.identifier
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkBgEnd)
                            .border(
                                width = 1.dp,
                                color = if (isOpening) AccentBlue else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = loadingMovieId == null) {
                                scope.launch {
                                    loadingMovieId = movie.identifier
                                    statusMessage = null
                                    val mp4Url = FreeMovieCatalogApi.resolveMp4Url(movie.identifier)
                                    loadingMovieId = null
                                    if (mp4Url != null) {
                                        onPlayMovie(movie.title, mp4Url, movie.posterUrl, selectedFolder.name)
                                    } else {
                                        statusMessage = "Esta película no tiene MP4 disponible. Prueba otra."
                                    }
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .background(Color(0xFF141824))
                        ) {
                            AsyncImage(
                                model = movie.posterUrl,
                                contentDescription = movie.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                        )
                                    )
                            )

                            if (movie.year.isNotEmpty()) {
                                Text(
                                    text = movie.year,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(AccentBlue.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isOpening) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Reproducir",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = movie.title,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
