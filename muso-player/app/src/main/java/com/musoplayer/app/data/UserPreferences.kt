package com.musoplayer.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.musoplayer.app.animation.ANIMATION_STYLE_NAMES
import com.musoplayer.app.audio.EqualizerSettings
import com.musoplayer.app.audio.UserPreset
import com.musoplayer.app.ui.theme.UiSettings
import com.musoplayer.app.animation.AnimationColor
import com.musoplayer.app.animation.AnimationSettings
import com.musoplayer.app.model.SongMetadata
import android.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.musoDataStore: DataStore<Preferences> by preferencesDataStore(name = "muso_prefs")

data class PlaybackPrefs(
    val lastSongId: Long?,
    val lastPositionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val equalizerPreset: String,
)

/** Small settings and resume-state values, stored with DataStore. */
class UserPreferences(context: Context) {

    private val store = context.applicationContext.musoDataStore

    private object Keys {
        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
        val EQ_PRESET = stringPreferencesKey("equalizer_preset")
        val ANIM_ENABLED = booleanPreferencesKey("anim_enabled")
        val ANIM_STYLE = intPreferencesKey("anim_style")
        val ANIM_SPEED = floatPreferencesKey("anim_speed")
        val ANIM_SIZE = floatPreferencesKey("anim_size")
        val ANIM_INTENSITY = floatPreferencesKey("anim_intensity")
        val ANIM_GLOW = floatPreferencesKey("anim_glow")
        val ANIM_TRANSPARENCY = floatPreferencesKey("anim_transparency")
        val ANIM_COLOR = stringPreferencesKey("anim_color")
        val ANIM_NOW_PLAYING = booleanPreferencesKey("anim_now_playing")
        val ANIM_MINI_PLAYER = booleanPreferencesKey("anim_mini_player")
        val ANIM_BEAT_SYNC = booleanPreferencesKey("anim_beat_sync")
        val ANIM_BEAT_SENSITIVITY = floatPreferencesKey("anim_beat_sensitivity")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_NAME = stringPreferencesKey("eq_name")
        val EQ_CUSTOM = stringPreferencesKey("eq_custom")
        val EQ_BASS = intPreferencesKey("eq_bass")
        val EQ_VIRTUALIZER = intPreferencesKey("eq_virtualizer")
        val EQ_REVERB = intPreferencesKey("eq_reverb")
        val EQ_USER_PRESETS = stringPreferencesKey("eq_user_presets")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val UI_DARK = booleanPreferencesKey("ui_dark")
        val UI_SHADOW = floatPreferencesKey("ui_shadow")
        val UI_CORNER = floatPreferencesKey("ui_corner")
        val UI_COMPACT = booleanPreferencesKey("ui_compact")
        val SONG_METADATA = stringPreferencesKey("song_metadata_overrides")
        val HIDDEN_HOME_SONGS = stringPreferencesKey("hidden_home_song_ids")
    }

    val hiddenHomeSongIds: Flow<Set<Long>> = store.data.map { prefs ->
        prefs[Keys.HIDDEN_HOME_SONGS].orEmpty().split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }

    suspend fun setHomeSongHidden(songId: Long, hidden: Boolean) {
        store.edit { prefs ->
            val ids = prefs[Keys.HIDDEN_HOME_SONGS].orEmpty().split(",").mapNotNull { it.toLongOrNull() }.toMutableSet()
            if (hidden) ids += songId else ids -= songId
            prefs[Keys.HIDDEN_HOME_SONGS] = ids.joinToString(",")
        }
    }

    suspend fun restoreAllHomeSongs() {
        store.edit { it.remove(Keys.HIDDEN_HOME_SONGS) }
    }

    /** Per-song metadata overrides. These are applied globally to every library screen and playback item. */
    val songMetadataOverrides: Flow<Map<Long, SongMetadata>> = store.data.map { prefs ->
        val raw = prefs[Keys.SONG_METADATA].orEmpty()
        raw.lineSequence().mapNotNull { line ->
            val parts = line.split("~")
            if (parts.size != 9) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            fun decode(index: Int): String = runCatching {
                String(Base64.decode(parts[index], Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
            }.getOrDefault("")
            id to SongMetadata(decode(1), decode(2), decode(3), decode(4), decode(5), decode(6), decode(7), decode(8))
        }.toMap()
    }

    suspend fun saveSongMetadata(songId: Long, metadata: SongMetadata) {
        fun encode(value: String): String = Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
        store.edit { prefs ->
            val current = prefs[Keys.SONG_METADATA].orEmpty().lineSequence().filter { it.isNotBlank() && it.substringBefore("~").toLongOrNull() != songId }.toMutableList()
            current += listOf(songId.toString(), metadata.title, metadata.artist, metadata.album, metadata.albumArtist, metadata.genre, metadata.year, metadata.track, metadata.composer).mapIndexed { index, value -> if (index == 0) value else encode(value) }.joinToString("~")
            prefs[Keys.SONG_METADATA] = current.joinToString("\n")
        }
    }

    suspend fun clearSongMetadata(songId: Long) {
        store.edit { prefs ->
            prefs[Keys.SONG_METADATA] = prefs[Keys.SONG_METADATA].orEmpty().lineSequence()
                .filter { it.isNotBlank() && it.substringBefore("~").toLongOrNull() != songId }.joinToString("\n")
        }
    }

    /** Animation Studio settings. Missing values fall back to the defaults. */
    val animationSettings: Flow<AnimationSettings> = store.data.map { p ->
        val defaults = AnimationSettings()
        AnimationSettings(
            enabled = p[Keys.ANIM_ENABLED] ?: defaults.enabled,
            style = (p[Keys.ANIM_STYLE] ?: defaults.style).coerceIn(0, ANIMATION_STYLE_NAMES.lastIndex),
            speed = p[Keys.ANIM_SPEED] ?: defaults.speed,
            size = p[Keys.ANIM_SIZE] ?: defaults.size,
            intensity = p[Keys.ANIM_INTENSITY] ?: defaults.intensity,
            glow = p[Keys.ANIM_GLOW] ?: defaults.glow,
            transparency = p[Keys.ANIM_TRANSPARENCY] ?: defaults.transparency,
            color = AnimationColor.entries.firstOrNull { it.name == p[Keys.ANIM_COLOR] } ?: defaults.color,
            applyNowPlaying = p[Keys.ANIM_NOW_PLAYING] ?: defaults.applyNowPlaying,
            applyMiniPlayer = p[Keys.ANIM_MINI_PLAYER] ?: defaults.applyMiniPlayer,
            beatSync = p[Keys.ANIM_BEAT_SYNC] ?: defaults.beatSync,
            beatSensitivity = p[Keys.ANIM_BEAT_SENSITIVITY] ?: defaults.beatSensitivity,
        )
    }

    /** Equalizer settings. Band values are stored as comma-separated dB numbers. */
    val equalizerSettings: Flow<EqualizerSettings> = store.data.map { p ->
        val d = EqualizerSettings()
        EqualizerSettings(
            enabled = p[Keys.EQ_ENABLED] ?: d.enabled,
            preset = p[Keys.EQ_NAME] ?: d.preset,
            custom = p[Keys.EQ_CUSTOM]?.split(",")?.mapNotNull { it.toFloatOrNull() }
                ?.takeIf { it.size == 10 } ?: d.custom,
            bassBoost = p[Keys.EQ_BASS] ?: d.bassBoost,
            virtualizer = p[Keys.EQ_VIRTUALIZER] ?: d.virtualizer,
            reverb = p[Keys.EQ_REVERB] ?: d.reverb,
            userPresets = decodeUserPresets(p[Keys.EQ_USER_PRESETS]),
        )
    }

    /** Appearance settings: theme, shadow depth, corner radius and layout density. */
    val uiSettings: Flow<UiSettings> = store.data.map { p ->
        val d = UiSettings()
        UiSettings(
            dark = p[Keys.UI_DARK] ?: d.dark,
            shadowScale = p[Keys.UI_SHADOW] ?: d.shadowScale,
            cornerScale = p[Keys.UI_CORNER] ?: d.cornerScale,
            compact = p[Keys.UI_COMPACT] ?: d.compact,
        )
    }

    suspend fun saveUiSettings(s: UiSettings) {
        store.edit {
            it[Keys.UI_DARK] = s.dark
            it[Keys.UI_SHADOW] = s.shadowScale
            it[Keys.UI_CORNER] = s.cornerScale
            it[Keys.UI_COMPACT] = s.compact
        }
    }

    /** Recent searches, newest first, at most 8 and without repeats. */
    val searchHistory: Flow<List<String>> = store.data.map { p ->
        p[Keys.SEARCH_HISTORY]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
    }

    suspend fun addSearch(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        store.edit { prefs ->
            val current = prefs[Keys.SEARCH_HISTORY]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(q) + current.filterNot { it.equals(q, ignoreCase = true) }).take(8)
            prefs[Keys.SEARCH_HISTORY] = updated.joinToString("\n")
        }
    }

    suspend fun clearSearchHistory() {
        store.edit { it.remove(Keys.SEARCH_HISTORY) }
    }

    suspend fun saveEqualizerSettings(s: EqualizerSettings) {
        store.edit {
            it[Keys.EQ_ENABLED] = s.enabled
            it[Keys.EQ_NAME] = s.preset
            it[Keys.EQ_CUSTOM] = s.custom.joinToString(",")
            it[Keys.EQ_BASS] = s.bassBoost
            it[Keys.EQ_VIRTUALIZER] = s.virtualizer
            it[Keys.EQ_REVERB] = s.reverb
            it[Keys.EQ_USER_PRESETS] = encodeUserPresets(s.userPresets)
        }
    }

    suspend fun saveAnimationSettings(s: AnimationSettings) {
        store.edit {
            it[Keys.ANIM_ENABLED] = s.enabled
            it[Keys.ANIM_STYLE] = s.style
            it[Keys.ANIM_SPEED] = s.speed
            it[Keys.ANIM_SIZE] = s.size
            it[Keys.ANIM_INTENSITY] = s.intensity
            it[Keys.ANIM_GLOW] = s.glow
            it[Keys.ANIM_TRANSPARENCY] = s.transparency
            it[Keys.ANIM_COLOR] = s.color.name
            it[Keys.ANIM_NOW_PLAYING] = s.applyNowPlaying
            it[Keys.ANIM_MINI_PLAYER] = s.applyMiniPlayer
            it[Keys.ANIM_BEAT_SYNC] = s.beatSync
            it[Keys.ANIM_BEAT_SENSITIVITY] = s.beatSensitivity
        }
    }

    val playbackPrefs: Flow<PlaybackPrefs> = store.data.map { p ->
        PlaybackPrefs(
            lastSongId = p[Keys.LAST_SONG_ID],
            lastPositionMs = p[Keys.LAST_POSITION_MS] ?: 0L,
            shuffleEnabled = p[Keys.SHUFFLE] ?: false,
            repeatMode = p[Keys.REPEAT_MODE] ?: 0,
            equalizerPreset = p[Keys.EQ_PRESET] ?: "Normal",
        )
    }

    suspend fun saveResumePoint(songId: Long, positionMs: Long) {
        store.edit {
            it[Keys.LAST_SONG_ID] = songId
            it[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun setShuffle(enabled: Boolean) {
        store.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun setRepeatMode(mode: Int) {
        store.edit { it[Keys.REPEAT_MODE] = mode }
    }

    suspend fun setEqualizerPreset(name: String) {
        store.edit { it[Keys.EQ_PRESET] = name }
    }

    /** Format: name=g1,g2,...,g10 entries separated by '|'. Names cannot contain the separators. */
    private fun encodeUserPresets(presets: List<UserPreset>): String =
        presets.joinToString("|") { preset ->
            "${cleanName(preset.name)}=${preset.gains.joinToString(",")}"
        }

    private fun decodeUserPresets(raw: String?): List<UserPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("|").mapNotNull { entry ->
            val split = entry.indexOf('=')
            if (split <= 0) return@mapNotNull null
            val name = entry.substring(0, split)
            val gains = entry.substring(split + 1).split(",").mapNotNull { it.toFloatOrNull() }
            if (gains.size == 10) UserPreset(name, gains) else null
        }
    }

    private fun cleanName(name: String): String =
        name.replace(Regex("[|=,]"), " ").trim()
}
