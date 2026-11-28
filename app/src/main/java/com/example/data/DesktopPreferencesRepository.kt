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
import com.example.model.DesktopIconSize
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
        val FLOATING_MOUSE_SCALE = floatPreferencesKey("floating_mouse_scale")
        val FLOATING_MOUSE_POS_X = floatPreferencesKey("floating_mouse_pos_x")
        val FLOATING_MOUSE_POS_Y = floatPreferencesKey("floating_mouse_pos_y")
        val FLOATING_MOUSE_LOCKED = booleanPreferencesKey("floating_mouse_locked")
        val FLOATING_MOUSE_VISIBLE = booleanPreferencesKey("floating_mouse_visible")
        val ORIENTATION_PREF = stringPreferencesKey("orientation_pref")
        val WALLPAPER_VARIANT = intPreferencesKey("wallpaper_variant")
        val STRICT_LOCK_ON_START = booleanPreferencesKey("strict_lock_on_start")
        val INSIDE_ONLY_MODE = booleanPreferencesKey("inside_only_mode")
        val REQUIRE_MANDATORY_LOCK_GATE = booleanPreferencesKey("require_mandatory_lock_gate")
        val NIGHT_LIGHT_ENABLED = booleanPreferencesKey("night_light_enabled")
        val ICON_SIZE = stringPreferencesKey("desktop_icon_size")
        val PC_USER_NAME = stringPreferencesKey("pc_user_name")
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
                prefs[Keys.ORIENTATION_PREF] ?: OrientationPreference.LANDSCAPE.name
            )
        }.getOrDefault(OrientationPreference.LANDSCAPE)

        val iconSize = runCatching {
            DesktopIconSize.valueOf(prefs[Keys.ICON_SIZE] ?: DesktopIconSize.MEDIUM.name)
        }.getOrDefault(DesktopIconSize.MEDIUM)

        DesktopPreferencesState(
            pinnedPackages = prefs[Keys.PINNED_PACKAGES] ?: emptySet(),
            bookmarks = bookmarks,
            notepadText = prefs[Keys.NOTEPAD_TEXT] ?: defaultState.notepadText,
            notepadPath = prefs[Keys.NOTEPAD_PATH] ?: "",
            trackpadSide = trackpadSide,
            trackpadSensitivity = prefs[Keys.TRACKPAD_SENSITIVITY] ?: 1.75f,
            floatingMouseScale = (prefs[Keys.FLOATING_MOUSE_SCALE] ?: 1.0f).coerceIn(0.65f, 1.65f),
            floatingMouseXFraction = (prefs[Keys.FLOATING_MOUSE_POS_X] ?: 0.96f).coerceIn(0f, 1f),
            floatingMouseYFraction = (prefs[Keys.FLOATING_MOUSE_POS_Y] ?: 0.92f).coerceIn(0f, 1f),
            isFloatingMouseLocked = prefs[Keys.FLOATING_MOUSE_LOCKED] ?: false,
            isFloatingMouseVisible = prefs[Keys.FLOATING_MOUSE_VISIBLE] ?: true,
            orientationPreference = orientation,
            wallpaperVariant = prefs[Keys.WALLPAPER_VARIANT] ?: 0,
            strictLockOnStart = prefs[Keys.STRICT_LOCK_ON_START] ?: true,
            insideOnlyMode = prefs[Keys.INSIDE_ONLY_MODE] ?: true,
            requireMandatoryLockGate = prefs[Keys.REQUIRE_MANDATORY_LOCK_GATE] ?: true,
            nightLightEnabled = prefs[Keys.NIGHT_LIGHT_ENABLED] ?: false,
            iconSize = iconSize,
            pcUserName = prefs[Keys.PC_USER_NAME] ?: "Admin PC",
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

    suspend fun setFloatingMouseScale(scale: Float) {
        context.deskDroidDataStore.edit { it[Keys.FLOATING_MOUSE_SCALE] = scale.coerceIn(0.65f, 1.65f) }
    }

    suspend fun setFloatingMousePosition(xFraction: Float, yFraction: Float) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.FLOATING_MOUSE_POS_X] = xFraction.coerceIn(0f, 1f)
            prefs[Keys.FLOATING_MOUSE_POS_Y] = yFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun setFloatingMouseLocked(locked: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.FLOATING_MOUSE_LOCKED] = locked }
    }

    suspend fun setFloatingMouseVisible(visible: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.FLOATING_MOUSE_VISIBLE] = visible }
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

    suspend fun setInsideOnlyMode(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.INSIDE_ONLY_MODE] = enabled }
    }

    suspend fun setRequireMandatoryLockGate(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.REQUIRE_MANDATORY_LOCK_GATE] = enabled }
    }

    suspend fun setNightLightEnabled(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.NIGHT_LIGHT_ENABLED] = enabled }
    }

    suspend fun setIconSize(size: DesktopIconSize) {
        context.deskDroidDataStore.edit { it[Keys.ICON_SIZE] = size.name }
    }

    suspend fun setPcUserName(name: String) {
        context.deskDroidDataStore.edit { it[Keys.PC_USER_NAME] = name.ifBlank { "Admin PC" } }
    }

    suspend fun setShutdownPin(pin: String) {
        context.deskDroidDataStore.edit { it[Keys.SHUTDOWN_PIN] = pin.trim() }
    }
}
