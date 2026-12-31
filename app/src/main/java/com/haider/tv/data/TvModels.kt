package com.haider.tv.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val Context.dataStore by preferencesDataStore(name = "haider_tv_prefs")

data class Channel(
    val name: String,
    val url: String,
    val logo: String = "",
    val group: String = "TV en Vivo"
)

data class M3uPlaylist(
    val name: String,
    val url: String
)

enum class MenuSection(val title: String) {
    LIVE_TV("TV EN VIVO"),
    SPORTS("DEPORTES"),
    NEWS("NOTICIAS"),
    FEATURED("DESTACADOS"),
    MOVIES("PELÍCULAS"),
    SERIES("SERIES"),
    KIDS("KIDS"),
    ANIME("ANIME"),
    MY_LIST("MI LISTA"),
    M3U_LISTS("LISTAS M3U"),
    SETTINGS("CONFIGURACIÓN")
}

object M3uParser {
    suspend fun fetchChannels(playlistUrl: String): List<Channel> = withContext(Dispatchers.IO) {
        try {
            val connection = URL(playlistUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; HAIDER TV)")
            connection.connect()

            if (connection.responseCode in 200..299) {
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                parse(text)
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parse(content: String): List<Channel> {
        val channels = mutableListOf<Channel>()
        val lines = content.lines()
        var currentName = ""
        var currentLogo = ""
        var currentGroup = "TV en Vivo"

        val logoRegex = Regex("""tvg-logo="([^"]*)"""")
        val groupRegex = Regex("""group-title="([^"]*)"""")

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                currentLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)?.trim() ?: ""
                currentGroup = groupRegex.find(line)?.groupValues?.getOrNull(1)?.trim()
                    ?.ifEmpty { "TV en Vivo" } ?: "TV en Vivo"
                currentName = line.substringAfterLast(",", "").trim().ifEmpty { "Canal" }
            } else if (!line.startsWith("#")) {
                if (line.startsWith("http://", ignoreCase = true) ||
                    line.startsWith("https://", ignoreCase = true) ||
                    line.startsWith("rtmp://", ignoreCase = true) ||
                    line.startsWith("rtsp://", ignoreCase = true)
                ) {
                    channels.add(
                        Channel(
                            name = currentName.ifEmpty { "Canal ${channels.size + 1}" },
                            url = line,
                            logo = currentLogo,
                            group = currentGroup
                        )
                    )
                    currentName = ""
                    currentLogo = ""
                    currentGroup = "TV en Vivo"
                }
            }
        }
        return channels
    }
}

class TvStorage(private val context: Context) {
    private val keyLoggedIn = booleanPreferencesKey("is_logged_in")
    private val keyPlaylists = stringPreferencesKey("m3u_playlists")
    private val keyFavorites = stringSetPreferencesKey("favorite_urls")
    private val keyHistory = stringPreferencesKey("history_urls")

    val isLoggedIn: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyLoggedIn] ?: false
    }

    val playlists: Flow<List<M3uPlaylist>> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyPlaylists].orEmpty()
        if (raw.isBlank()) {
            emptyList()
        } else {
            raw.lines().mapNotNull { line ->
                val parts = line.split("|||")
                if (parts.size == 2 && parts[1].isNotBlank()) {
                    M3uPlaylist(name = parts[0], url = parts[1])
                } else null
            }
        }
    }

    val favorites: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[keyFavorites] ?: emptySet()
    }

    val history: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyHistory].orEmpty()
        if (raw.isBlank()) emptyList() else raw.lines().filter { it.isNotBlank() }
    }

    suspend fun setLoggedIn(value: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyLoggedIn] = value
        }
    }

    suspend fun addPlaylist(name: String, url: String) {
        val cleanName = name.replace("|||", " ").trim().ifEmpty { "Mi Lista M3U" }
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return

        context.dataStore.edit { prefs ->
            val current = prefs[keyPlaylists].orEmpty()
                .lines()
                .filter { it.isNotBlank() && !it.endsWith("|||$cleanUrl") }
                .toMutableList()
            current.add("$cleanName|||$cleanUrl")
            prefs[keyPlaylists] = current.joinToString("\n")
        }
    }

    suspend fun removePlaylist(url: String) {
        context.dataStore.edit { prefs ->
            val updated = prefs[keyPlaylists].orEmpty()
                .lines()
                .filter { it.isNotBlank() && !it.endsWith("|||$url") }
            prefs[keyPlaylists] = updated.joinToString("\n")
        }
    }

    suspend fun toggleFavorite(channelUrl: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[keyFavorites]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(channelUrl)) {
                current.remove(channelUrl)
            } else {
                current.add(channelUrl)
            }
            prefs[keyFavorites] = current
        }
    }

    suspend fun addToHistory(channelUrl: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[keyHistory].orEmpty()
                .lines()
                .filter { it.isNotBlank() && it != channelUrl }
                .toMutableList()
            current.add(0, channelUrl)
            prefs[keyHistory] = current.take(30).joinToString("\n")
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { prefs ->
            prefs[keyHistory] = ""
        }
    }
}
