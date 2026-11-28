package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BrowserBookmark
import com.example.model.DesktopPreferencesState
import com.example.model.OrientationPreference
import com.example.model.TrackpadSide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.deskDroidDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "deskdroid_os_prefs"
)

class DesktopPreferencesRepository(private val context: Context) {

    private object Keys {
        val PINNED_PACKAGES = stringSetPreferencesKey("pinned_packages")
        val BOOKMARKS_SERIALIZED = stringPreferencesKey("bookmarks_serialized")
        val NOTEPAD_TEXT = stringPreferencesKey("notepad_text")
        val NOTEPAD_PATH = stringPreferencesKey("notepad_path")
        val TRACKPAD_SIDE = stringPreferencesKey("trackpad_side")
        val TRACKPAD_SENSITIVITY = floatPreferencesKey("trackpad_sensitivity")
        val ORIENTATION_PREF = stringPreferencesKey("orientation_pref")
        val WALLPAPER_VARIANT = intPreferencesKey("wallpaper_variant")
        val STRICT_LOCK_ON_START = booleanPreferencesKey("strict_lock_on_start")
        val SHUTDOWN_PIN = stringPreferencesKey("shutdown_pin")
    }

    val preferencesFlow: Flow<DesktopPreferencesState> = context.deskDroidDataStore.data.map { prefs ->
        val defaultState = DesktopPreferencesState()
        val bookmarksRaw = prefs[Keys.BOOKMARKS_SERIALIZED]
        val bookmarks = if (bookmarksRaw.isNullOrBlank()) {
            defaultState.bookmarks
        } else {
            bookmarksRaw.split("\n").mapNotNull { line ->
                val parts = line.split("||", limit = 2)
                if (parts.size == 2) BrowserBookmark(parts[0], parts[1]) else null
            }.ifEmpty { defaultState.bookmarks }
        }

        val trackpadSide = runCatching {
            TrackpadSide.valueOf(prefs[Keys.TRACKPAD_SIDE] ?: TrackpadSide.RIGHT.name)
        }.getOrDefault(TrackpadSide.RIGHT)

        val orientation = runCatching {
            OrientationPreference.valueOf(
                prefs[Keys.ORIENTATION_PREF] ?: OrientationPreference.AUTO.name
            )
        }.getOrDefault(OrientationPreference.AUTO)

        DesktopPreferencesState(
            pinnedPackages = prefs[Keys.PINNED_PACKAGES] ?: emptySet(),
            bookmarks = bookmarks,
            notepadText = prefs[Keys.NOTEPAD_TEXT] ?: defaultState.notepadText,
            notepadPath = prefs[Keys.NOTEPAD_PATH] ?: "",
            trackpadSide = trackpadSide,
            trackpadSensitivity = prefs[Keys.TRACKPAD_SENSITIVITY] ?: 1.65f,
            orientationPreference = orientation,
            wallpaperVariant = prefs[Keys.WALLPAPER_VARIANT] ?: 0,
            strictLockOnStart = prefs[Keys.STRICT_LOCK_ON_START] ?: true,
            shutdownPin = prefs[Keys.SHUTDOWN_PIN] ?: ""
        )
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.deskDroidDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES] ?: emptySet()
            prefs[Keys.PINNED_PACKAGES] = if (packageName in current) {
                current - packageName
            } else {
                current + packageName
            }
        }
    }

    suspend fun addBookmark(bookmark: BrowserBookmark) {
        context.deskDroidDataStore.edit { prefs ->
            val existing = prefs[Keys.BOOKMARKS_SERIALIZED]
            val currentList = if (existing.isNullOrBlank()) {
                DesktopPreferencesState().bookmarks
            } else {
                existing.split("\n").mapNotNull { line ->
                    val parts = line.split("||", limit = 2)
                    if (parts.size == 2) BrowserBookmark(parts[0], parts[1]) else null
                }
            }.filterNot { it.url == bookmark.url }
            val updated = (listOf(bookmark) + currentList).take(12)
            prefs[Keys.BOOKMARKS_SERIALIZED] = updated.joinToString("\n") { "${it.title}||${it.url}" }
        }
    }

    suspend fun saveNotepad(text: String, path: String) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.NOTEPAD_TEXT] = text
            prefs[Keys.NOTEPAD_PATH] = path
        }
    }

    suspend fun setTrackpadSide(side: TrackpadSide) {
        context.deskDroidDataStore.edit { it[Keys.TRACKPAD_SIDE] = side.name }
    }

    suspend fun setTrackpadSensitivity(value: Float) {
        context.deskDroidDataStore.edit { it[Keys.TRACKPAD_SENSITIVITY] = value.coerceIn(0.8f, 3.2f) }
    }

    suspend fun setOrientationPreference(pref: OrientationPreference) {
        context.deskDroidDataStore.edit { it[Keys.ORIENTATION_PREF] = pref.name }
    }

    suspend fun setWallpaperVariant(variant: Int) {
        context.deskDroidDataStore.edit { it[Keys.WALLPAPER_VARIANT] = variant }
    }

    suspend fun setStrictLockOnStart(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.STRICT_LOCK_ON_START] = enabled }
    }

    suspend fun setShutdownPin(pin: String) {
        context.deskDroidDataStore.edit { it[Keys.SHUTDOWN_PIN] = pin.trim() }
    }
}
