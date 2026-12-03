package io.github.ctznsniiips.lobby.data

import android.content.Context

/** A saved pairing: where the server is and the token it issued to this TV. */
data class PairedServer(val address: ServerAddress, val token: String, val tvName: String)

/** Persists the pairing. A TV launcher has no user account to protect it, so plain private prefs are used. */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("lobby", Context.MODE_PRIVATE)

    fun load(): PairedServer? {
        val origin = prefs.getString(KEY_ORIGIN, null) ?: return null
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        if (token.length < 16) return null
        return PairedServer(
            ServerAddress(origin, prefs.getString(KEY_PREFIX, "") ?: ""),
            token,
            prefs.getString(KEY_NAME, "") ?: "",
        )
    }

    fun save(server: PairedServer) {
        prefs.edit()
            .putString(KEY_ORIGIN, server.address.origin)
            .putString(KEY_PREFIX, server.address.prefix)
            .putString(KEY_TOKEN, server.token)
            .putString(KEY_NAME, server.tvName)
            .apply()
    }

    /** Idle minutes before Lobby starts the system screen saver; 0 (the default) is off. This is a per-device choice, kept locally. */
    fun screenSaverMinutes(): Int = prefs.getInt(KEY_SCREEN_SAVER, 0)

    fun setScreenSaverMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_SCREEN_SAVER, minutes).apply()
    }

    /** Idle minutes before Lobby stops animating and polling so the box can sleep on its own; 0 (default) is off. */
    fun quietOnIdleMinutes(): Int = prefs.getInt(KEY_QUIET_IDLE, 0)

    fun setQuietOnIdleMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_QUIET_IDLE, minutes).apply()
    }

    /** Whether Lobby periodically checks GitHub for a newer release. On by default. */
    fun checkForUpdates(): Boolean = prefs.getBoolean(KEY_CHECK_UPDATES, true)

    fun setCheckForUpdates(value: Boolean) {
        prefs.edit().putBoolean(KEY_CHECK_UPDATES, value).apply()
    }

    /** Whether the home screen shows a banner when an update is available. On by default. */
    fun showUpdateNotice(): Boolean = prefs.getBoolean(KEY_SHOW_UPDATE_NOTICE, true)

    fun setShowUpdateNotice(value: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_UPDATE_NOTICE, value).apply()
    }

    /** The release version whose home-screen banner the user has hidden; a newer version shows the banner again. */
    fun lastUpdateCheck(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)

    fun setLastUpdateCheck(ts: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, ts).apply()
    }

    fun dismissedUpdateVersion(): String? = prefs.getString(KEY_DISMISSED_UPDATE, null)

    fun setDismissedUpdateVersion(version: String) {
        prefs.edit().putString(KEY_DISMISSED_UPDATE, version).apply()
    }

    /** True once the user has said "Not now" to the make-Lobby-your-home-screen prompt on Home. */
    fun homePromptDismissed(): Boolean = prefs.getBoolean(KEY_HOME_PROMPT_DISMISSED, false)

    fun setHomePromptDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_HOME_PROMPT_DISMISSED, dismissed).apply()
    }

    /** Packages the user has hidden from the Home app dock. */
    fun hiddenApps(): Set<String> = prefs.getStringSet(KEY_HIDDEN_APPS, emptySet())?.toSet() ?: emptySet()

    fun setHiddenApps(values: Set<String>) {
        prefs.edit().putStringSet(KEY_HIDDEN_APPS, values).apply()
    }

    /** The chosen home font id (manrope, geist, newsreader). */
    fun homeFont(): String = prefs.getString(KEY_HOME_FONT, "manrope") ?: "manrope"

    fun setHomeFont(id: String) {
        prefs.edit().putString(KEY_HOME_FONT, id).apply()
    }

    /** The Background mode: dark, light or photo. */
    fun bgMode(): String = prefs.getString(KEY_BG_MODE, "dark") ?: "dark"

    fun setBgMode(mode: String) {
        prefs.edit().putString(KEY_BG_MODE, mode).apply()
    }

    /** The chosen wallpaper id for Photo mode. */
    fun wallpaper(): String = prefs.getString(KEY_WALLPAPER, "misty") ?: "misty"

    fun setWallpaper(id: String) {
        prefs.edit().putString(KEY_WALLPAPER, id).apply()
    }

    /** Cached copy of the server's "combine Continue Watching + Next Up" TV setting, so Home can apply it at launch. */
    fun combineContinueNextUp(): Boolean = prefs.getBoolean(KEY_COMBINE_CONTINUE, false)

    fun setCombineContinueNextUp(value: Boolean) {
        prefs.edit().putBoolean(KEY_COMBINE_CONTINUE, value).apply()
    }

    /** The Focus style: "type" (solid fill) or "glass" (translucent plate). */
    fun focusStyle(): String = prefs.getString(KEY_FOCUS_STYLE, "glass") ?: "glass"

    fun setFocusStyle(id: String) {
        prefs.edit().putString(KEY_FOCUS_STYLE, id).apply()
    }

    /** Whether the app-bar (dock) focus glow is shown, and how intense ("low"/"medium"/"high"). */
    fun appBarGlow(): Boolean = prefs.getBoolean(KEY_APP_BAR_GLOW, true)

    fun setAppBarGlow(value: Boolean) {
        prefs.edit().putBoolean(KEY_APP_BAR_GLOW, value).apply()
    }

    fun appBarGlowLevel(): String = prefs.getString(KEY_APP_BAR_GLOW_LEVEL, "medium") ?: "medium"

    fun setAppBarGlowLevel(id: String) {
        prefs.edit().putString(KEY_APP_BAR_GLOW_LEVEL, id).apply()
    }

    fun appBarDim(): Boolean = prefs.getBoolean(KEY_APP_BAR_DIM, false)

    fun setAppBarDim(value: Boolean) {
        prefs.edit().putBoolean(KEY_APP_BAR_DIM, value).apply()
    }

    /** The glass Material (tunes the app bar's glass look on any background): "soft", "frost" or "tint". */
    fun material(): String = prefs.getString(KEY_MATERIAL, "soft") ?: "soft"

    fun setMaterial(id: String) {
        prefs.edit().putString(KEY_MATERIAL, id).apply()
    }

    /** The Home layout: "watch" (hero + rows + dock, the default), "dock" (no hero, open top) or "list" (left app list). */
    fun homeLayout(): String = prefs.getString(KEY_HOME_LAYOUT, "watch") ?: "watch"

    fun setHomeLayout(id: String) {
        prefs.edit().putString(KEY_HOME_LAYOUT, id).apply()
    }

    /** How apps are shown in the dock/list: "icons", "both" (icon and name) or "text". */
    fun appDisplay(): String = prefs.getString(KEY_APP_DISPLAY, "both") ?: "both"

    fun setAppDisplay(id: String) {
        prefs.edit().putString(KEY_APP_DISPLAY, id).apply()
    }

    /** The user's preferred order of dock apps, by package name. Apps not listed keep their detected order after these. */
    fun appOrder(): List<String> = prefs.getString(KEY_APP_ORDER, null)?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()

    fun setAppOrder(order: List<String>) {
        prefs.edit().putString(KEY_APP_ORDER, order.joinToString("\n")).apply()
    }

    /** TV input ids the user has hidden from the Home inputs row. */
    fun hiddenInputs(): Set<String> = prefs.getStringSet(KEY_HIDDEN_INPUTS, emptySet())?.toSet() ?: emptySet()

    fun setHiddenInputs(values: Set<String>) {
        prefs.edit().putStringSet(KEY_HIDDEN_INPUTS, values).apply()
    }

    fun lastOrigin(): String? = prefs.getString(KEY_ORIGIN, null)

    fun forget() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_NAME).apply()
    }

    private companion object {
        const val KEY_ORIGIN = "origin"
        const val KEY_PREFIX = "prefix"
        const val KEY_TOKEN = "token"
        const val KEY_NAME = "tvName"
        const val KEY_SCREEN_SAVER = "screenSaverMinutes"
        const val KEY_QUIET_IDLE = "quietOnIdleMinutes"
        const val KEY_CHECK_UPDATES = "checkForUpdates"
        const val KEY_SHOW_UPDATE_NOTICE = "showUpdateNotice"
        const val KEY_DISMISSED_UPDATE = "dismissedUpdateVersion"
        const val KEY_LAST_UPDATE_CHECK = "lastUpdateCheck"
        const val KEY_HOME_PROMPT_DISMISSED = "homePromptDismissed"
        const val KEY_HIDDEN_APPS = "hiddenApps"
        const val KEY_HIDDEN_INPUTS = "hiddenInputs"
        const val KEY_APP_ORDER = "appOrder"
        const val KEY_HOME_FONT = "homeFont"
        const val KEY_BG_MODE = "bgMode"
        const val KEY_WALLPAPER = "wallpaper"
        const val KEY_FOCUS_STYLE = "focusStyle"
        const val KEY_APP_BAR_GLOW = "appBarGlow"
        const val KEY_APP_BAR_GLOW_LEVEL = "appBarGlowLevel"
        const val KEY_APP_BAR_DIM = "appBarDim"
        const val KEY_MATERIAL = "material"
        const val KEY_HOME_LAYOUT = "homeLayout"
        const val KEY_APP_DISPLAY = "appDisplay"
        const val KEY_COMBINE_CONTINUE = "combineContinueNextUp"
    }
}
