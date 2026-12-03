package io.github.ctznsniiips.lobby.ui

import android.app.Application
import java.io.File
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.ctznsniiips.lobby.data.HomeItem
import io.github.ctznsniiips.lobby.data.UpdateChecker
import io.github.ctznsniiips.lobby.data.HomeRow
import io.github.ctznsniiips.lobby.data.HomeResponse
import io.github.ctznsniiips.lobby.data.WeatherNow
import io.github.ctznsniiips.lobby.data.LobbyApi
import io.github.ctznsniiips.lobby.data.LobbyApiFactory
import io.github.ctznsniiips.lobby.data.PairedServer
import io.github.ctznsniiips.lobby.data.PlayBody
import io.github.ctznsniiips.lobby.data.Requester
import io.github.ctznsniiips.lobby.data.ServerProbe
import io.github.ctznsniiips.lobby.data.SessionStore
import io.github.ctznsniiips.lobby.data.StartPairingBody
import io.github.ctznsniiips.lobby.data.TitleDetailsResponse
import io.github.ctznsniiips.lobby.data.SaveTvSettingsBody
import io.github.ctznsniiips.lobby.data.SubmitRequestBody
import io.github.ctznsniiips.lobby.data.TvSettingsResponse
import io.github.ctznsniiips.lobby.device.DockApp
import io.github.ctznsniiips.lobby.device.TvInput
import io.github.ctznsniiips.lobby.device.TvDevice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import retrofit2.HttpException

data class ConnectState(
    val busy: Boolean = false,
    val error: String? = null,
    /** Shown once the server has issued a pairing code; the owner approves it in the plugin's admin page. */
    val pairingCode: String? = null,
    val serverName: String? = null,
)

data class SearchState(
    val query: String = "",
    val loading: Boolean = false,
    /** search-library and search-seerr rows, as the server built them. */
    val rows: List<HomeRow> = emptyList(),
    val warnings: List<String> = emptyList(),
    val error: String? = null,
    /** True once a result (possibly empty) has come back for the current query. */
    val searched: Boolean = false,
)

/** Shown when this TV may request as more than one Seerr account (e.g. a couple sharing one TV). */
data class RequestPicker(
    val item: HomeItem,
    val requesters: List<Requester>,
    /** Whoever requested from this TV recently; focused first. */
    val lastRequesterId: Int?,
)

/** The Details screen for a Seerr title; [data] stays null if Seerr has nothing (the screen then shows what the row carried). */
data class DetailsState(
    val item: HomeItem,
    val loading: Boolean = true,
    val data: TitleDetailsResponse? = null,
)

data class LobbyState(
    val paired: PairedServer? = null,
    val connect: ConnectState = ConnectState(),
    /** While disconnected: whether the Connect (pairing) screen is open over the dock, and whether the first-launch
     *  connect banner has been dismissed for this session. */
    val connectOpen: Boolean = false,
    val connectBannerDismissed: Boolean = false,
    val home: HomeResponse? = null,
    val loading: Boolean = false,
    val homeError: String? = null,
    /** The apps shown in the Home dock (all detected apps minus the ones hidden in settings). */
    val apps: List<DockApp> = emptyList(),
    /** The inputs shown on Home (all detected inputs minus the ones hidden in settings). */
    val inputs: List<TvInput> = emptyList(),
    /** Everything detected, for the settings pickers. */
    val allApps: List<DockApp> = emptyList(),
    val allInputs: List<TvInput> = emptyList(),
    /** The full-screen grid of every launchable app on the system, and whether it's open. */
    val appGrid: List<DockApp> = emptyList(),
    val appGridOpen: Boolean = false,
    val hiddenApps: Set<String> = emptySet(),
    val hiddenInputs: Set<String> = emptySet(),
    /** The chosen home font id. */
    val homeFont: String = "manrope",
    /** Background mode (dark, light, photo) and the chosen wallpaper for photo mode. */
    val bgMode: String = "dark",
    val wallpaper: String = "misty",
    /** Focus style ("type" or "glass") and the glass Material ("soft", "frost", "tint"). */
    val focusStyle: String = "glass",
    val material: String = "soft",
    /** App-bar (dock) focus glow: whether it's shown, and its intensity ("low"/"medium"/"high"). */
    val appBarGlow: Boolean = true,
    val appBarGlowLevel: String = "medium",
    val appBarDim: Boolean = false,
    /** Home layout ("list", "dock", "watch") and how apps are shown ("icons", "both", "text"). */
    val homeLayout: String = "watch",
    val appDisplay: String = "both",
    /** When true, Home merges Continue Watching and Next Up into one row (a server TV setting, cached locally). */
    val combineContinueNextUp: Boolean = false,
    /** Current weather shown next to the clock, when the plugin supplies a location. */
    val weather: WeatherNow? = null,
    /** One-line feedback after an action (play queued, requested, failed...). */
    val message: String? = null,
    val lastAddress: String = "",
    /** Non-null while the Search screen is open. */
    val search: SearchState? = null,
    /** Non-null while the "who's requesting?" dialog is open. */
    val requestPicker: RequestPicker? = null,
    /** Non-null while a title's Details screen is open (above Home or Search). */
    val details: DetailsState? = null,
    /** Non-null while the Lobby settings screens are open. */
    val settings: SettingsState? = null,
    /** Idle minutes before the system screen saver is started; 0 is off. */
    val screenSaverMinutes: Int = 0,
    /** Idle minutes before Lobby goes quiet (stops animating/polling) so the box can sleep; 0 is off. */
    val quietOnIdleMinutes: Int = 0,
    /** True while Lobby is quiet: Home stops its hero rotation and background polling. */
    val quiet: Boolean = false,
    /** Update checking against GitHub releases. */
    val checkForUpdates: Boolean = true,
    val currentVersion: String = "",
    val latestVersion: String? = null,
    val updateUrl: String? = null,
    val updateNotes: String? = null,
    val updateApkUrl: String? = null,
    val updateAvailable: Boolean = false,
    val checkingUpdate: Boolean = false,
    val downloadingUpdate: Boolean = false,
    /** Whether the home screen shows a banner when an update is available. */
    val showUpdateNotice: Boolean = true,
    /** The release version whose home-screen banner the user has hidden. */
    val updateDismissedVersion: String? = null,
    /** Whether the remote's Home button opens Lobby. Starts true so the prompt doesn't flash before the first check. */
    val isDefaultHome: Boolean = true,
    val homeOverrideEnabled: Boolean = false,
    /** Whether Lobby can enable its own Home override (holds WRITE_SECURE_SETTINGS, granted once over adb). */
    val canSelfEnableHome: Boolean = false,
    /** Lobby holds the permission and tried to enable the override, but the device reverted it (restricted settings). */
    val overrideBlocked: Boolean = false,
    /** "Not now" was chosen on the Home prompt (the Lobby settings entry stays available). */
    val homePromptDismissed: Boolean = false,
    /** True while the make-Lobby-your-home-screen guide is open. */
    val homeSetup: Boolean = false,
    /** This device's own ADB endpoint, filled in by discovery (host + connect port + pairing host/port). */
    val adbConnectHost: String? = null,
    val adbConnectPort: Int = 0,
    val adbPairingHost: String? = null,
    val adbPairingPort: Int = 0,
    /** The 6-digit pairing code the user is typing, and the pair/connect state + last status line. */
    val adbCode: String = "",
    val adbBusy: Boolean = false,
    val adbPairStatus: String? = null,
    /** True while Lobby is watching in the background for the pairing dialog to appear. */
    val adbPairingActive: Boolean = false,
    /** True when the current pairing session is auto-reading the code via the accessibility service. */
    val adbAutoRead: Boolean = false,
    /** True once Lobby has paired+connected to its own ADB daemon this session (self-install becomes available). */
    val adbConnected: Boolean = false,
    /** True if Lobby has paired with this TV before (identity on disk), so it can reconnect without pairing again. */
    val adbPairedBefore: Boolean = false,
)

class LobbyViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app)
    private val device = TvDevice(app)
    private val wirelessAdb = io.github.ctznsniiips.lobby.device.WirelessAdb(app)
    /** The last code auto-pair attempted, so a failed attempt doesn't retry the same code on every screen update. */
    private var adbLastTriedCode: String? = null

    private val _state = MutableStateFlow(LobbyState(lastAddress = store.lastOrigin().orEmpty(), screenSaverMinutes = store.screenSaverMinutes(), homePromptDismissed = store.homePromptDismissed(), hiddenApps = store.hiddenApps(), hiddenInputs = store.hiddenInputs(), homeFont = store.homeFont(), bgMode = store.bgMode(), wallpaper = store.wallpaper(), focusStyle = store.focusStyle(), material = store.material(), appBarGlow = store.appBarGlow(), appBarGlowLevel = store.appBarGlowLevel(), appBarDim = store.appBarDim(), homeLayout = store.homeLayout(), appDisplay = store.appDisplay(), combineContinueNextUp = store.combineContinueNextUp(), quietOnIdleMinutes = store.quietOnIdleMinutes(), checkForUpdates = store.checkForUpdates(), showUpdateNotice = store.showUpdateNotice(), updateDismissedVersion = store.dismissedUpdateVersion(), currentVersion = device.appVersionName()))
    val state: StateFlow<LobbyState> = _state.asStateFlow()

    // Bumped on every remote key press; the idle watcher restarts its countdown when it changes.
    private val _activity = MutableStateFlow(0)
    val activity: StateFlow<Int> = _activity.asStateFlow()

    private var api: LobbyApi? = null
    private var pairingJob: Job? = null
    private var searchJob: Job? = null
    private var detailsJob: Job? = null

    // Per-TV settings: edits show at once, then are saved after a pause, sending only the fields that changed.
    private val dirty = mutableSetOf<String>()
    private val saveMutex = Mutex()
    private var saveJob: Job? = null
    private var settingsChanged = false
    private val detailsCache = HashMap<String, TitleDetailsResponse>()

    init {
        refreshHomeStatus()
        val restored = store.load()?.also { onPaired(it, save = false) }
        // No server yet (first launch, or after a disconnect): still load the device's apps/inputs so the dock view
        // is usable right away instead of a blank connect screen.
        if (restored == null) _state.update { withDevices(it) }
        maybeCheckForUpdates()
    }

    /** Open the pairing screen over the dock (from the first-launch connect banner or the rail). */
    fun openConnect() = _state.update { it.copy(connectOpen = true) }

    /** Hide the first-launch connect banner for this session; the user can still connect from the rail later. */
    fun dismissConnectBanner() = _state.update { it.copy(connectBannerDismissed = true) }

    // ---- Pairing ------------------------------------------------------------------------------

    fun connect(addressInput: String) {
        pairingJob?.cancel()
        val origin = ServerProbe.normalise(addressInput)
        if (origin == null) {
            setConnect(ConnectState(error = "Enter the server's IP address (e.g. 192.168.1.10) or host name."))
            return
        }
        setConnect(ConnectState(busy = true))
        pairingJob = viewModelScope.launch {
            val probe = withContext(Dispatchers.IO) { ServerProbe.probe(origin) }
            val found = probe.getOrNull()
            if (found == null) {
                setConnect(ConnectState(error = probe.exceptionOrNull()?.message ?: "Couldn't reach that server."))
                return@launch
            }

            val pairingApi = LobbyApiFactory.create(found.address, token = null)
            val started = runCatching {
                pairingApi.startPairing(StartPairingBody(device.deviceName(), device.deviceId().ifBlank { null }))
            }.getOrElse {
                setConnect(ConnectState(error = describe(it, "The Lobby plugin didn't answer. Is it installed on that server?")))
                return@launch
            }

            setConnect(ConnectState(pairingCode = started.code, serverName = found.serverName))
            val deadline = System.currentTimeMillis() + started.expiresInSeconds * 1000L
            while (isActive && System.currentTimeMillis() < deadline) {
                delay(POLL_MS)
                val status = runCatching { pairingApi.pairingStatus(started.pairingId, started.secret) }.getOrNull() ?: continue
                when (status.status) {
                    "approved" -> {
                        val token = status.token
                        if (token.isNullOrBlank()) {
                            setConnect(ConnectState(error = "Approved, but the server sent no token. Start pairing again."))
                        } else {
                            onPaired(PairedServer(found.address, token, status.tvName.orEmpty()), save = true)
                        }
                        return@launch
                    }
                    "rejected" -> { setConnect(ConnectState(error = "Pairing was turned down on the server.")); return@launch }
                    "expired" -> { setConnect(ConnectState(error = "The pairing code expired. Try again.")); return@launch }
                }
            }
            setConnect(ConnectState(error = "The pairing code expired. Try again."))
        }
    }

    fun cancelPairing() {
        pairingJob?.cancel()
        setConnect(ConnectState())
        _state.update { it.copy(connectOpen = false) }
    }

    fun disconnect() {
        pairingJob?.cancel()
        searchJob?.cancel()
        detailsJob?.cancel()
        saveJob?.cancel()
        dirty.clear()
        store.forget()
        api = null
        _state.update { it.copy(paired = null, home = null, connect = ConnectState(), message = null, loading = false, homeError = null, search = null, requestPicker = null, details = null, settings = null, homeSetup = false) }
    }

    private fun onPaired(server: PairedServer, save: Boolean) {
        if (save) store.save(server)
        api = LobbyApiFactory.create(server.address, server.token)
        _state.update { withDevices(it.copy(paired = server, connect = ConnectState(), connectOpen = false, lastAddress = server.address.origin)) }
        refreshHome()
    }

    // ---- Home ---------------------------------------------------------------------------------

    fun refreshHome() {
        val client = api ?: return
        if (_state.value.loading) return
        _state.update { withDevices(it.copy(loading = true, homeError = null)) }
        viewModelScope.launch {
            runCatching { client.home() }
                .onSuccess { home ->
                    _state.update { it.copy(home = home, loading = false) }
                    refreshWeather(home.weather)
                }
                .onFailure { e ->
                    if (e is HttpException && e.code() == 401) {
                        // The server no longer knows this TV: drop the token and pair again.
                        disconnect()
                        setConnect(ConnectState(error = "This TV isn't paired any more. Connect it again."))
                    } else {
                        _state.update { it.copy(loading = false, homeError = describe(e, "Couldn't load Home.")) }
                    }
                }
        }
    }

    /** Re-reads the launchable apps and TV inputs from the device, applying the user's order and hidden sets. */
    private fun withDevices(state: LobbyState): LobbyState {
        val allApps = orderApps(device.dockApps())
        val allInputs = device.tvInputs()
        return state.copy(
            allApps = allApps,
            allInputs = allInputs,
            apps = allApps.filter { it.packageName !in state.hiddenApps },
            inputs = allInputs.filter { it.id !in state.hiddenInputs },
        )
    }

    /** Sorts apps by the user's saved order; anything not in it keeps its detected order, after the ordered ones. */
    private fun orderApps(apps: List<DockApp>): List<DockApp> {
        val order = store.appOrder()
        if (order.isEmpty()) return apps
        val rank = order.withIndex().associate { (i, pkg) -> pkg to i }
        return apps.sortedBy { rank[it.packageName] ?: Int.MAX_VALUE }
    }

    fun setAppHidden(packageName: String, hidden: Boolean) {
        val hiddenApps = _state.value.hiddenApps.toMutableSet().apply { if (hidden) add(packageName) else remove(packageName) }
        store.setHiddenApps(hiddenApps)
        _state.update {
            it.copy(hiddenApps = hiddenApps, apps = it.allApps.filter { app -> app.packageName !in hiddenApps })
        }
    }

    fun setHomeFont(id: String) {
        store.setHomeFont(id)
        _state.update { it.copy(homeFont = id) }
    }

    fun setBgMode(mode: String) {
        store.setBgMode(mode)
        _state.update { it.copy(bgMode = mode) }
    }

    fun setWallpaper(id: String) {
        store.setWallpaper(id)
        _state.update { it.copy(wallpaper = id, bgMode = "photo") }
        store.setBgMode("photo")
    }

    fun setFocusStyle(id: String) {
        store.setFocusStyle(id)
        _state.update { it.copy(focusStyle = id) }
    }

    fun setAppBarGlow(value: Boolean) {
        store.setAppBarGlow(value)
        _state.update { it.copy(appBarGlow = value) }
    }

    fun setAppBarGlowLevel(id: String) {
        store.setAppBarGlowLevel(id)
        _state.update { it.copy(appBarGlowLevel = id) }
    }

    fun setAppBarDim(value: Boolean) {
        store.setAppBarDim(value)
        _state.update { it.copy(appBarDim = value) }
    }

    fun setMaterial(id: String) {
        store.setMaterial(id)
        _state.update { it.copy(material = id) }
    }

    fun setHomeLayout(id: String) {
        store.setHomeLayout(id)
        _state.update { it.copy(homeLayout = id) }
    }

    fun setAppDisplay(id: String) {
        store.setAppDisplay(id)
        _state.update { it.copy(appDisplay = id) }
    }

    fun moveApp(packageName: String, delta: Int) {
        val order = _state.value.allApps.map { it.packageName }.toMutableList()
        val from = order.indexOf(packageName)
        val to = from + delta
        if (from < 0 || to !in order.indices) return
        order.add(to, order.removeAt(from))
        store.setAppOrder(order)
        _state.update {
            val ordered = orderApps(it.allApps)
            it.copy(allApps = ordered, apps = ordered.filter { app -> app.packageName !in it.hiddenApps })
        }
    }

    /**
     * Moves an app one slot within the visible dock order (the Home app bar), skipping hidden apps so a step always
     * lands next to the neighbour the user actually sees, then persists the full order.
     */
    fun moveDockApp(packageName: String, direction: Int) {
        val visible = _state.value.apps.map { it.packageName }
        val from = visible.indexOf(packageName)
        val target = from + direction
        if (from < 0 || target !in visible.indices) return
        val neighbor = visible[target]
        val order = _state.value.allApps.map { it.packageName }.toMutableList()
        order.remove(packageName)
        val neighborIndex = order.indexOf(neighbor)
        order.add(if (direction < 0) neighborIndex else neighborIndex + 1, packageName)
        store.setAppOrder(order)
        _state.update {
            val ordered = orderApps(it.allApps)
            it.copy(allApps = ordered, apps = ordered.filter { app -> app.packageName !in it.hiddenApps })
        }
    }

    fun setInputHidden(inputId: String, hidden: Boolean) {
        val hiddenInputs = _state.value.hiddenInputs.toMutableSet().apply { if (hidden) add(inputId) else remove(inputId) }
        store.setHiddenInputs(hiddenInputs)
        _state.update {
            it.copy(hiddenInputs = hiddenInputs, inputs = it.allInputs.filter { input -> input.id !in hiddenInputs })
        }
    }

    private fun refreshWeather(config: io.github.ctznsniiips.lobby.data.WeatherConfig?) {
        if (config == null || !config.valid) {
            _state.update { it.copy(weather = null) }
            return
        }
        viewModelScope.launch {
            val now = io.github.ctznsniiips.lobby.data.WeatherService.current(config)
            _state.update { it.copy(weather = now) }
        }
    }

    // ---- Actions ------------------------------------------------------------------------------

    fun onItem(item: HomeItem) {
        val client = api ?: return
        val playId = item.playItemId
        // Partly available shows open Details instead, which offers both Play and Request (for the missing seasons).
        val canPlay = !playId.isNullOrBlank() && (item.defaultAction != "request" || item.playAction != null) && item.requestStatus != "partial"
        viewModelScope.launch {
            if (canPlay) {
                val action = item.playAction ?: if (item.defaultAction == "resume") "resume" else "play"
                val result = runCatching { client.play(PlayBody(itemId = playId!!, action = action)) }
                    .getOrElse { say(describe(it, "Couldn't start playback.")); return@launch }
                if (result.status == "failed") {
                    say(result.message ?: "The server couldn't start playback.")
                } else if (!device.launchPlaybackApp()) {
                    say("Install the Jellyfin or Emby app on this device so Lobby can hand playback to it.")
                }
            } else if (item.tmdbId != null && !item.mediaType.isNullOrBlank()) {
                // Seerr titles open Details first, like the request screen on the Tizen app.
                openDetails(item)
            }
        }
    }

    private suspend fun request(client: LobbyApi, item: HomeItem) {
        val who = runCatching { client.requesters() }.getOrElse { say(describe(it, "Couldn't load requesters.")); return }
        if (!who.requestsEnabled) { say("Requests are turned off on this server."); return }
        when (who.requesters.size) {
            0 -> say("This TV's user isn't linked to a Seerr account.")
            // One allowed account (or the server's fallback account): nothing to choose.
            1 -> submitRequest(client, item, who.requesters.first().id)
            else -> _state.update { it.copy(requestPicker = RequestPicker(item, who.requesters, who.lastRequesterId)) }
        }
    }

    private suspend fun submitRequest(client: LobbyApi, item: HomeItem, seerrUserId: Int) {
        val result = runCatching { client.request(SubmitRequestBody(item.tmdbId!!, item.mediaType!!, seerrUserId)) }
            .getOrElse { say(describe(it, "Couldn't send the request.")); return }
        say(result.message ?: if (result.status == "failed") "Request failed." else "Requested.")
        if (result.status != "failed") {
            val newStatus = if (result.status == "approved") "processing" else "requested"
            _state.update { s ->
                val d = s.details
                if (d == null || d.item.tmdbId != item.tmdbId) s
                else s.copy(details = d.copy(item = d.item.copy(requestStatus = newStatus)))
            }
            refreshHome()
            // Searching: show the new "requested" status on the card.
            _state.value.search?.query?.takeIf { it.isNotBlank() }?.let { runSearch(it) }
        }
    }

    fun chooseRequester(seerrUserId: Int) {
        val picker = _state.value.requestPicker ?: return
        val client = api ?: return
        _state.update { it.copy(requestPicker = null) }
        viewModelScope.launch { submitRequest(client, picker.item, seerrUserId) }
    }

    fun dismissRequesterPicker() = _state.update { it.copy(requestPicker = null) }

    // ---- Make Lobby the home screen ------------------------------------------------------------

    /**
     * Re-checks whether Lobby is the home app; called on start-up and whenever the app comes back to the front. If the
     * Home override was on before but is now off (an in-app update drops it) and Lobby can write secure settings, it
     * re-enables itself here — so the override survives updates without the user fighting the restricted toggle.
     */
    fun refreshHomeStatus() {
        var enabled = device.isHomeOverrideEnabled()
        val canWrite = device.canWriteSecureSettings()
        // Holding WRITE_SECURE_SETTINGS is the opt-in. Whenever Lobby can write the setting and the override is off —
        // the first turn-on (which the restricted toggle blocks) or after an in-app update drops it — Lobby switches
        // it on itself. To turn it off, revoke the permission (`adb shell pm revoke ...`).
        var blocked = false
        if (!enabled && canWrite) {
            device.enableHomeOverride()
            enabled = device.isHomeOverrideEnabled()
            // The write didn't stick: the strictest Google TVs revert enabled_accessibility_services for a restricted
            // (sideloaded) app no matter what, so the self-heal genuinely can't work there — flag it for an honest hint.
            blocked = !enabled
        }
        _state.update {
            it.copy(
                isDefaultHome = device.isDefaultHome(),
                homeOverrideEnabled = enabled,
                canSelfEnableHome = canWrite,
                overrideBlocked = blocked,
                adbPairedBefore = hasAdbIdentity(),
            )
        }
    }

    /** True if Lobby has an ADB identity on disk — i.e. it has paired with this TV at least once before. */
    private fun hasAdbIdentity(): Boolean {
        val dir = getApplication<Application>().filesDir
        return java.io.File(dir, "private.key").exists() && java.io.File(dir, "cert.pem").exists()
    }

    /**
     * Reconnect to this TV's already-paired ADB daemon without pairing again. Pairing persists (our key/cert on disk,
     * the daemon's trust of it), so after an update or restart Lobby just needs to re-establish the TLS connection.
     */
    /** The "Connect" button for a TV that paired before: reconnect over the paired Wireless Debugging. */
    fun reconnectAdb() = connectAdb("Reconnecting to this TV's ADB…", "Reconnected — this TV is already paired.")

    /**
     * Connect over classic "Network debugging" (port 5555) for TVs with no pairing step — notably the NVIDIA Shield.
     * The first attempt pops the on-screen "Allow debugging from this computer" prompt; once accepted, tapping again
     * (or Update) authorises and connects.
     */
    fun connectNetworkDebugging() =
        connectAdb("Connecting over Network debugging…", "Connected over Network debugging — Lobby can now install its own updates.")

    private fun connectAdb(progress: String, success: String) {
        if (_state.value.adbBusy || _state.value.adbConnected) return
        _state.update { it.copy(adbBusy = true, adbPairStatus = progress) }
        viewModelScope.launch {
            val app = getApplication<Application>()
            val err = withContext(Dispatchers.IO) {
                try {
                    ensureAdbConnection(io.github.ctznsniiips.lobby.device.LobbyAdbConnectionManager.getInstance(app), app)
                } catch (e: Exception) {
                    "Couldn't connect: ${e.message ?: e.javaClass.simpleName}"
                }
            }
            _state.update { it.copy(adbBusy = false, adbConnected = err == null, adbPairStatus = err ?: success) }
        }
    }

    fun setAdbCode(code: String) {
        _state.update { it.copy(adbCode = code.filter { c -> c.isDigit() }.take(6)) }
    }

    /**
     * Start watching in the background for the Wireless Debugging pairing dialog. The user taps this, then opens
     * "Pair device with pairing code" on the TV, reads the 6-digit code, and presses HOME (not Back) to return to
     * Lobby — Home only pauses the dialog, so its pairing server stays alive and the port Lobby captured stays valid.
     */
    fun startAdbPairing() {
        if (_state.value.adbPairingActive) return
        _state.update {
            it.copy(
                adbPairingActive = true,
                adbPairStatus = "Waiting… turn on Wireless Debugging, then open \"Pair device with pairing code\" on the TV.",
            )
        }
        wirelessAdb.watch { result ->
            val status = when {
                !result.supported -> result.note ?: "Not supported on this device."
                result.pairingPort != 0 ->
                    "Pairing dialog found. Press HOME to come back here, type the 6-digit code, then Pair & connect."
                result.wirelessDebuggingOn ->
                    "Wireless Debugging is on. Now open \"Pair device with pairing code\" on the TV."
                else -> "Waiting… make sure Wireless Debugging is on under Developer options."
            }
            _state.update {
                it.copy(
                    adbConnectHost = result.connectHost ?: it.adbConnectHost,
                    adbConnectPort = if (result.connectPort != 0) result.connectPort else it.adbConnectPort,
                    adbPairingHost = result.pairingHost ?: it.adbPairingHost,
                    adbPairingPort = if (result.pairingPort != 0) result.pairingPort else it.adbPairingPort,
                    // Don't stomp on the live pair/connect status while a pairing attempt is actually running.
                    adbPairStatus = if (it.adbBusy) it.adbPairStatus else status,
                )
            }
        }
    }

    /**
     * Auto-pair: Lobby reads the 6-digit code off the live pairing dialog via its accessibility service and pairs in
     * the background, so the dialog never has to leave the screen (and its server stays alive). Needs Lobby's
     * accessibility service enabled — the same one that drives the Home override.
     */
    fun startAutoPair() {
        if (_state.value.adbPairingActive) return
        if (!device.isHomeOverrideEnabled()) {
            _state.update {
                it.copy(adbPairStatus = "Auto-read needs Lobby's accessibility service. Enable it, then try again — or use \"Start pairing\" to type the code.")
            }
            return
        }
        adbLastTriedCode = null
        _state.update {
            it.copy(
                adbPairingActive = true,
                adbAutoRead = true,
                adbCode = "",
                adbPairStatus = "Open \"Pair device with pairing code\" on the TV and leave it on screen — Lobby will read the code and pair.",
            )
        }
        // Source 1 — the accessibility service: the 6-digit code is what we need from it. Its IP:port is unreliable as
        // the pairing endpoint: the Wireless debugging screen (shown before the dialog) displays the *connect* endpoint,
        // and scraping that would make us pair against the wrong port. So only trust a scraped port we can confirm is
        // NOT the connect port; the authoritative pairing port comes from mDNS (_adb-tls-pairing) below.
        io.github.ctznsniiips.lobby.device.AdbPairingBridge.start { scraped ->
            viewModelScope.launch {
                _state.update {
                    val scrapedIsPairing = scraped.port != 0 && it.adbConnectPort != 0 && scraped.port != it.adbConnectPort
                    applyAutoPairProgress(
                        it,
                        code = scraped.code ?: it.adbCode,
                        pairingHost = if (scrapedIsPairing) (scraped.host ?: it.adbPairingHost) else it.adbPairingHost,
                        pairingPort = if (scrapedIsPairing) scraped.port else it.adbPairingPort,
                    )
                }
                maybeAutoPair()
            }
        }
        // Source 2 — mDNS: the reliable source for the pairing host/port (and the connect endpoint), since many
        // pairing-code dialogs show only the code. Keeps running while Lobby is backgrounded; the process stays up.
        wirelessAdb.watch { result ->
            _state.update {
                applyAutoPairProgress(
                    it.copy(
                        adbConnectHost = result.connectHost ?: it.adbConnectHost,
                        adbConnectPort = if (result.connectPort != 0) result.connectPort else it.adbConnectPort,
                    ),
                    code = it.adbCode,
                    pairingHost = result.pairingHost ?: it.adbPairingHost,
                    pairingPort = if (result.pairingPort != 0) result.pairingPort else it.adbPairingPort,
                )
            }
            viewModelScope.launch { maybeAutoPair() }
        }
    }

    /** Merge newly-learned auto-pair facts into state and set a status that names what's still missing. */
    private fun applyAutoPairProgress(s: LobbyState, code: String, pairingHost: String?, pairingPort: Int): LobbyState {
        val haveEndpoint = pairingHost != null && pairingPort != 0
        val status = when {
            s.adbBusy -> s.adbPairStatus
            // Once we've actually attempted this code, keep the result on screen — don't let the next screen-scrape
            // reset it back to "pairing…" and hide a pair/connect error.
            adbLastTriedCode != null && code == adbLastTriedCode -> s.adbPairStatus
            code.length == 6 && haveEndpoint -> "Read code $code — pairing…"
            code.length == 6 -> "Read code $code — finding this TV's pairing address…"
            haveEndpoint -> "Pairing dialog found. Reading the code…"
            else -> s.adbPairStatus
        }
        return s.copy(adbCode = code, adbPairingHost = pairingHost, adbPairingPort = pairingPort, adbPairStatus = status)
    }

    /** Fire the pair attempt once auto-read has the code and the pairing endpoint (both scraped), nothing in flight. */
    private fun maybeAutoPair() {
        val s = _state.value
        if (s.adbAutoRead && !s.adbBusy && s.adbCode.length == 6 && s.adbPairingPort != 0 &&
            s.adbPairingHost != null && s.adbCode != adbLastTriedCode
        ) {
            pairAndConnect()
        }
    }

    fun stopAdbPairing() {
        wirelessAdb.stop()
        io.github.ctznsniiips.lobby.device.AdbPairingBridge.stop()
        _state.update { it.copy(adbPairingActive = false, adbAutoRead = false) }
    }

    /**
     * Experimental: pair with this device's own ADB daemon using the 6-digit code shown in the Wireless Debugging
     * "Pair device with pairing code" dialog, then connect and run a harmless probe command to prove the channel works.
     * Self-install (streaming the downloaded APK) is deliberately a separate, later step, gated on this succeeding.
     */
    fun pairAndConnect() {
        val s = _state.value
        if (s.adbBusy) return
        val pairHost = s.adbPairingHost ?: s.adbConnectHost
        val pairingPort = s.adbPairingPort
        val connectHost = s.adbConnectHost
        val connectPort = s.adbConnectPort
        val code = s.adbCode
        when {
            code.length != 6 -> {
                _state.update { it.copy(adbPairStatus = "Enter the 6-digit code from the pairing dialog.") }
                return
            }
            pairHost == null || pairingPort == 0 -> {
                _state.update { it.copy(adbPairStatus = "Open \"Pair device with pairing code\" on the TV so Lobby can read its address.") }
                return
            }
        }
        adbLastTriedCode = code
        _state.update { it.copy(adbBusy = true, adbPairStatus = "Pairing…") }
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) {
                val manager = try {
                    io.github.ctznsniiips.lobby.device.LobbyAdbConnectionManager.getInstance(getApplication())
                } catch (e: Exception) {
                    return@withContext "Couldn't start the ADB client: ${e.message ?: e.javaClass.simpleName}"
                }
                // Stage 1: pair against the dialog's own address (read off-screen or scanned). A refusal here means the
                // pairing server is gone — the dialog was dismissed. Keep it on screen and try again.
                val paired = try {
                    manager.pair(pairHost, pairingPort, code)
                } catch (e: Exception) {
                    return@withContext "Couldn't reach the pairing server at $pairHost:$pairingPort (${e.message ?: e.javaClass.simpleName}). " +
                        "Keep the pairing dialog on screen and try again."
                }
                if (!paired) return@withContext "Pairing was refused — re-check the 6-digit code."
                // Stage 2: connect to the (now-paired) daemon. Use the scanned connect endpoint if we have one;
                // otherwise let the library auto-discover it (auto-pair never ran our own mDNS). Then a harmless probe.
                try {
                    if (connectHost != null && connectPort != 0) {
                        manager.connect(connectHost, connectPort)
                    } else {
                        manager.autoConnect(getApplication(), 10_000L)
                    }
                    val probe = manager.openStream("shell:id")
                    val out = probe.openInputStream().bufferedReader().use { it.readText() }.trim()
                    probe.close()
                    "Connected. shell:id → ${out.ifBlank { "(no output)" }}"
                } catch (e: Exception) {
                    "Paired OK, but connecting failed (${e.message ?: e.javaClass.simpleName}). Reopen Lobby and tap Pair again to finish connecting."
                }
            }
            val ok = status.startsWith("Connected")
            if (ok) {
                wirelessAdb.stop()
                io.github.ctznsniiips.lobby.device.AdbPairingBridge.stop()
            }
            _state.update {
                it.copy(
                    adbBusy = false,
                    adbPairStatus = status,
                    adbPairingActive = if (ok) false else it.adbPairingActive,
                    adbAutoRead = if (ok) false else it.adbAutoRead,
                    adbConnected = if (ok) true else it.adbConnected,
                )
            }
        }
    }

    /**
     * Self-install the latest update over the ADB connection: download the APK, then stream it to
     * `cmd package install`. Pairing is one-time and persisted, so this reconnects on its own (autoConnect) without the
     * pairing dance. A trusted-source ADB install also clears the restricted-settings wall, so updates stop re-locking
     * the Home override.
     */
    fun selfInstallOverAdb() {
        if (_state.value.adbBusy) return
        _state.update { it.copy(adbBusy = true, downloadingUpdate = true, adbPairStatus = "Downloading update…") }
        viewModelScope.launch {
            var connected = _state.value.adbConnected
            val status = withContext(Dispatchers.IO) {
                try {
                    val app = getApplication<Application>()
                    val file = File(app.cacheDir, "lobby-update.apk")
                    // Re-fetch the latest release now, so we install the current latest rather than whatever the last
                    // update-check captured (which may be stale). Refresh the UI's update info from it too.
                    val fresh = UpdateChecker.latest()
                    if (fresh != null) {
                        _state.update {
                            it.copy(
                                latestVersion = fresh.version,
                                updateUrl = fresh.url,
                                updateNotes = fresh.notes.ifBlank { null },
                                updateApkUrl = fresh.apkUrl,
                                updateAvailable = UpdateChecker.isNewer(fresh.version, it.currentVersion),
                            )
                        }
                        if (!UpdateChecker.isNewer(fresh.version, _state.value.currentVersion)) {
                            return@withContext "Already on the latest version (${_state.value.currentVersion})."
                        }
                    }
                    val url = fresh?.apkUrl ?: _state.value.updateApkUrl
                    if (url != null) {
                        if (!UpdateChecker.download(url, file)) return@withContext "Couldn't download the update."
                    } else if (!file.exists()) {
                        return@withContext "No update available. Tap \"Check now\" first."
                    }
                    val manager = io.github.ctznsniiips.lobby.device.LobbyAdbConnectionManager.getInstance(app)
                    // Ensure a live connection: an existing stream, paired Wireless Debugging (autoConnect), or classic
                    // Network debugging on 5555 (Shield). A non-null result is the user-facing reason it couldn't.
                    ensureAdbConnection(manager, app)?.let { return@withContext it }
                    connected = true
                    _state.update { it.copy(adbPairStatus = "Installing update over ADB…") }
                    val size = file.length()
                    // Use a package-install session instead of stdin streaming: libadb has no half-close, so a single
                    // `install -S` stream can't signal EOF to commit. install-write takes the bytes (closing the stream
                    // is the EOF), and install-commit is a separate stream whose result we can actually read.
                    // exec: is the raw, binary-safe channel (shell: runs under a PTY and would corrupt the APK). Each
                    // stage is labelled so a failure says exactly where it broke.
                    val create = try {
                        adbRun(manager, "exec:pm install-create -r -S $size")
                    } catch (e: Exception) {
                        return@withContext "Install failed (create session): ${e.message ?: e.javaClass.simpleName}"
                    }
                    val sessionId = Regex("\\[(\\d+)]").find(create)?.groupValues?.get(1)
                        ?: return@withContext "Couldn't create install session: ${create.ifBlank { "(no output)" }}"
                    try {
                        val writeStream = manager.openStream("exec:pm install-write -S $size $sessionId base -")
                        file.inputStream().use { input ->
                            val out = writeStream.openOutputStream()
                            val buf = ByteArray(65_536)
                            var sent = 0L
                            try {
                                while (true) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    sent += n
                                }
                                out.flush()
                            } catch (e: java.io.IOException) {
                                // install-write closes stdin the instant it has all -S bytes; tolerate a close once
                                // every byte is sent, but surface a genuine early failure.
                                if (sent < size) throw e
                            }
                        }
                        runCatching { writeStream.close() } // EOF — the session now holds the APK
                    } catch (e: Exception) {
                        runCatching { adbRun(manager, "exec:pm install-abandon $sessionId") }
                        return@withContext "Install failed (send APK): ${e.message ?: e.javaClass.simpleName}"
                    }
                    // Commit. On success the installer kills and replaces Lobby (our visible success signal), so we may
                    // never read this result; on failure Lobby stays up and the reason comes back here.
                    val commit = try {
                        adbRun(manager, "exec:pm install-commit $sessionId")
                    } catch (e: Exception) {
                        return@withContext "Install failed (commit): ${e.message ?: e.javaClass.simpleName}"
                    }
                    if (commit.contains("Success", ignoreCase = true)) "Update installed over ADB. Lobby will restart."
                    else "Install failed: ${commit.ifBlank { "(no output from installer)" }}"
                } catch (e: Exception) {
                    "Install error: ${e.message ?: e.javaClass.simpleName}"
                }
            }
            val ok = status.startsWith("Update installed")
            _state.update { it.copy(adbBusy = false, downloadingUpdate = false, adbConnected = connected, adbPairStatus = status) }
            // Surface the outcome outside the experimental panel too (e.g. when triggered from the Updates section).
            if (!ok) say(status)
        }
    }

    /** Run an ADB service that takes no stdin (e.g. a shell/exec command) and return its full output. */
    private fun adbRun(manager: io.github.muntashirakon.adb.AbsAdbConnectionManager, service: String): String {
        val stream = manager.openStream(service)
        val sb = StringBuilder()
        try {
            val input = stream.openInputStream()
            val buf = ByteArray(4096)
            while (true) {
                // A short-lived command closes its stream right after printing; libadb can surface that as an
                // IOException ("Stream closed") instead of a clean EOF, so treat a read failure as end-of-output —
                // the command's text has already arrived by then.
                val n = try { input.read(buf) } catch (e: java.io.IOException) { break }
                if (n < 0) break
                sb.append(String(buf, 0, n, Charsets.UTF_8))
            }
        } finally {
            runCatching { stream.close() }
        }
        return sb.toString().trim()
    }

    /**
     * Make sure there's a live ADB connection to this TV, trying in order: an existing stream; paired Wireless
     * Debugging over mDNS (autoConnect — Android 11 pairing flow); and a classic connect to this device's own adbd on
     * port 5555 ("Network debugging", e.g. the NVIDIA Shield, which has no pairing step). The first classic attempt
     * pops the on-screen "Allow debugging" prompt and may not land until it's accepted, so a retry then authorises.
     * Returns null on success, or a user-facing reason it couldn't connect.
     */
    private fun ensureAdbConnection(manager: io.github.muntashirakon.adb.AbsAdbConnectionManager, app: Application): String? {
        // Already connected?
        if (runCatching { manager.openStream("shell:true").close() }.isSuccess) return null
        // Paired Wireless Debugging. autoConnect may throw if a prior attempt half-connected; the probe is the truth.
        runCatching { manager.autoConnect(app, 10_000L) }
        if (runCatching { adbRun(manager, "shell:true") }.isSuccess) return null
        // Classic Network debugging on 5555: connect to our own adbd. 127.0.0.1 first, then any LAN address.
        for (host in listOf("127.0.0.1") + localIpv4s()) {
            runCatching { manager.connect(host, 5555) }
            if (runCatching { adbRun(manager, "shell:true") }.isSuccess) return null
        }
        return "Couldn't reach this TV's ADB. Pair Lobby under Settings → System → Experimental (Wireless Debugging), " +
            "or — on a TV with \"Network debugging\" instead of pairing (e.g. NVIDIA Shield) — turn it on, tap Connect, " +
            "and accept \"Allow debugging\" on screen, then try again."
    }

    /** This device's own non-loopback IPv4 addresses, as classic-ADB connect targets (port 5555). */
    private fun localIpv4s(): List<String> = try {
        java.util.Collections.list(java.net.NetworkInterface.getNetworkInterfaces())
            .asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { java.util.Collections.list(it.inetAddresses).asSequence() }
            .filterIsInstance<java.net.Inet4Address>()
            .mapNotNull { it.hostAddress?.substringBefore('%') }
            .toList()
    } catch (e: Exception) {
        emptyList()
    }

    fun openAccessibilitySettings() {
        if (!device.openAccessibilitySettings()) say("Couldn't open Accessibility settings.")
    }

    fun openDeveloperOptions() {
        if (!device.openDeveloperOptions()) say("Couldn't open Developer options.")
    }

    fun openHomeSetup() = _state.update { it.copy(homeSetup = true) }

    fun closeHomeSetup() = _state.update { it.copy(homeSetup = false) }

    /** "Not now" on the Home prompt. */
    fun dismissHomePrompt() {
        store.setHomePromptDismissed(true)
        _state.update { it.copy(homePromptDismissed = true) }
    }

    fun openHomeSettings() {
        if (!device.openHomeSettings()) say("This TV has no home-app setting. Use the adb command below.")
    }

    /** The system's role prompt came back (or never showed); say what happened so the guide isn't silent. */
    fun onHomeRoleResult() {
        refreshHomeStatus()
        if (_state.value.isDefaultHome) say("Lobby is now your home screen.")
        else say("Your TV didn't switch the home app. Try Android's home-app setting, or the adb command below.")
    }

    fun homeRolePromptUnavailable() =
        say("This TV has no prompt for the home app. Try Android's home-app setting, or the adb command below.")

    // ---- System screen saver ------------------------------------------------------------------

    fun userActivity() {
        _activity.update { it + 1 }
        if (_state.value.quiet) _state.update { it.copy(quiet = false) }
    }

    /** Lobby enters/leaves the quiet state (Home stops animating and polling so the box can sleep on idle). */
    fun setQuiet(quiet: Boolean) {
        if (_state.value.quiet != quiet) _state.update { it.copy(quiet = quiet) }
    }

    /** Starts the screen saver chosen in Android's settings. [automatic] (the idle timer) stays quiet if the device won't allow it. */
    fun startScreenSaver(automatic: Boolean = false) {
        if (device.startSystemScreensaver()) return
        // The idle timer stays silent when the device blocks app-started screen savers.
        if (automatic) return
        // A manual press is a clear intent to start it now, so when the device blocks that (common on Google TV),
        // jump straight to the system Screen saver settings — where "Start now" and the setup live — rather than
        // leaving the user at a dead-end message.
        if (!device.openScreenSaverSettings()) {
            say("This device won't let apps start its screen saver, and its Screen saver settings couldn't be opened.")
        }
    }

    fun openScreenSaverSettings() {
        if (!device.openScreenSaverSettings()) say("Couldn't open Settings.")
    }

    /** Steps the automatic-start delay through [SCREEN_SAVER_OPTIONS] (Off, 2, 5, 10, 15, 30 minutes). */
    fun stepScreenSaver(direction: Int) {
        val current = SCREEN_SAVER_OPTIONS.indexOf(_state.value.screenSaverMinutes).coerceAtLeast(0)
        val next = SCREEN_SAVER_OPTIONS[(current + direction).coerceIn(0, SCREEN_SAVER_OPTIONS.lastIndex)]
        store.setScreenSaverMinutes(next)
        _state.update { it.copy(screenSaverMinutes = next) }
    }

    fun stepQuietOnIdle(direction: Int) {
        val current = SCREEN_SAVER_OPTIONS.indexOf(_state.value.quietOnIdleMinutes).coerceAtLeast(0)
        val next = SCREEN_SAVER_OPTIONS[(current + direction).coerceIn(0, SCREEN_SAVER_OPTIONS.lastIndex)]
        store.setQuietOnIdleMinutes(next)
        _state.update { it.copy(quietOnIdleMinutes = next) }
        if (next == 0) setQuiet(false)
    }

    fun setCheckForUpdates(value: Boolean) {
        store.setCheckForUpdates(value)
        _state.update { it.copy(checkForUpdates = value) }
        if (value) checkForUpdatesNow()
    }

    /** Whether the home screen shows an update banner at all. */
    fun setShowUpdateNotice(value: Boolean) {
        store.setShowUpdateNotice(value)
        _state.update { it.copy(showUpdateNotice = value) }
    }

    /** Hides the home-screen banner for the current release; a newer release brings it back. */
    fun dismissUpdateNotice() {
        val version = _state.value.latestVersion ?: return
        store.setDismissedUpdateVersion(version)
        _state.update { it.copy(updateDismissedVersion = version) }
    }

    /** Asks GitHub for the latest release and flags whether it's newer than the installed build. */
    /**
     * Auto-check, throttled to once per 24h — called at launch and on each resume. Honors the "Check for updates"
     * setting. The manual check and the setting toggle call [checkForUpdatesNow] directly and bypass the throttle.
     */
    fun maybeCheckForUpdates() {
        if (!store.checkForUpdates()) return
        if (System.currentTimeMillis() - store.lastUpdateCheck() < UPDATE_CHECK_INTERVAL_MS) return
        checkForUpdatesNow()
    }

    fun checkForUpdatesNow() {
        if (_state.value.checkingUpdate) return
        _state.update { it.copy(checkingUpdate = true) }
        viewModelScope.launch {
            val rel = UpdateChecker.latest()
            // Only stamp a successful fetch, so a failed check (offline) retries on the next resume rather than
            // suppressing the auto-check for a full day.
            if (rel != null) store.setLastUpdateCheck(System.currentTimeMillis())
            _state.update {
                if (rel == null) it.copy(checkingUpdate = false)
                else it.copy(
                    checkingUpdate = false,
                    latestVersion = rel.version,
                    updateUrl = rel.url,
                    updateNotes = rel.notes.ifBlank { null },
                    updateApkUrl = rel.apkUrl,
                    updateAvailable = UpdateChecker.isNewer(rel.version, it.currentVersion),
                )
            }
        }
    }

    /** Opens the latest release's page (where the APK is attached), if a browser is available. */
    fun openLatestRelease() {
        val url = _state.value.updateUrl ?: return
        if (!device.openUrl(url)) say("Couldn't open the releases page. Find it on GitHub: CtznSniiips/Lobby-androidTV.")
    }

    // ---- Lobby settings (this TV's own rows, limits and teams) ---------------------------------

    fun openSettings(initialCategory: String? = null) {
        val client = api ?: return
        dirty.clear()
        settingsChanged = false
        _state.update { it.copy(settings = SettingsState(initialCategory = initialCategory)) }
        viewModelScope.launch {
            runCatching { client.settings() }
                .onSuccess { data ->
                    updateSettings { it.copy(loading = false, data = data) }
                    // combineContinueNextUp is a client-only setting; don't let the server's echoed value reset it.
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    updateSettings { it.copy(loading = false, error = describe(e, "Couldn't load settings.")) }
                }
        }
    }

    /** Back: closes the team picker first, then the settings; pending edits are saved straight away. */
    fun closeSettings() {
        val current = _state.value.settings ?: return
        if (current.teamsOpen) {
            updateSettings { it.copy(teamsOpen = false) }
            return
        }
        if (_state.value.adbPairingActive) stopAdbPairing()
        saveJob?.cancel()
        val client = api
        _state.update { it.copy(settings = null) }
        viewModelScope.launch {
            if (client != null) withContext(NonCancellable) { performSave(client, current.data) }
            // Row order, visibility and limits change what Home shows.
            if (settingsChanged) refreshHome()
        }
    }

    /** Combine or separate the Continue Watching and Next Up rows (a server TV setting, cached for Home). */
    fun setCombineContinueNextUp(value: Boolean) {
        // Client-only: persisted locally so it survives reopening settings. The plugin doesn't store it, so
        // round-tripping it through the server would echo false and reset the toggle.
        store.setCombineContinueNextUp(value)
        _state.update { it.copy(combineContinueNextUp = value) }
    }

    fun toggleRow(id: String) = editSettings("rows") { d ->
        d.copy(rows = d.rows.map { if (it.id == id) it.copy(visible = !it.visible) else it })
    }

    fun moveRow(id: String, delta: Int) = editSettings("rows") { d ->
        val rows = d.rows.toMutableList()
        val from = rows.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in rows.indices) d else d.copy(rows = rows.apply { add(to, removeAt(from)) })
    }

    fun adjustNumber(setting: NumberSetting, direction: Int) = editSettings(setting.dirtyKey) { d ->
        val range = d.ranges[setting.rangeKey]
        val next = (d.valueOf(setting) + direction * setting.step).coerceIn(range?.min ?: 0, range?.max ?: Int.MAX_VALUE)
        d.withValue(setting, next)
    }

    fun toggleTeam(name: String) {
        editSettings("teams") { d ->
            val chosen = d.sportsTeams.any { it.equals(name, ignoreCase = true) }
            d.copy(sportsTeams = if (chosen) d.sportsTeams.filterNot { it.equals(name, ignoreCase = true) } else d.sportsTeams + name)
        }
        updateSettings { st -> st.copy(teams = st.teams.map { if (it.name == name) it.copy(selected = !it.selected) else it }) }
    }

    fun openTeams() {
        val client = api ?: return
        updateSettings { it.copy(teamsOpen = true, teamsLoading = true, teamsMessage = null) }
        viewModelScope.launch {
            runCatching { client.sportsTeams(TEAM_GUIDE_DAYS) }
                .onSuccess { r -> updateSettings { it.copy(teams = r.teams, teamsMessage = r.message, teamsLoading = false) } }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    updateSettings { it.copy(teamsLoading = false, teamsMessage = describe(e, "Couldn't load teams.")) }
                }
        }
    }

    /** Back to the server's defaults for this TV. */
    fun resetSettings() {
        val client = api ?: return
        saveJob?.cancel()
        dirty.clear()
        viewModelScope.launch {
            runCatching { client.resetSettings() }
                .onSuccess { data ->
                    settingsChanged = true
                    updateSettings { it.copy(data = data) }
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    say(describe(e, "Couldn't reset settings."))
                }
        }
    }

    private fun updateSettings(change: (SettingsState) -> SettingsState) {
        _state.update { s -> s.settings?.let { s.copy(settings = change(it)) } ?: s }
    }

    private fun editSettings(field: String, change: (TvSettingsResponse) -> TvSettingsResponse) {
        val client = api ?: return
        if (_state.value.settings?.data == null) return
        updateSettings { st -> st.data?.let { st.copy(data = change(it).copy(customized = true)) } ?: st }
        dirty.add(field)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SETTINGS_SAVE_MS)
            // Once the request is out it finishes even if a newer edit cancels this job.
            withContext(NonCancellable) { performSave(client, _state.value.settings?.data) }
        }
    }

    private suspend fun performSave(client: LobbyApi, data: TvSettingsResponse?) {
        saveMutex.withLock {
            if (data == null || dirty.isEmpty()) return@withLock
            val fields = dirty.toSet()
            dirty.clear()
            val body = SaveTvSettingsBody(
                rowOrder = if ("rows" in fields) data.rows.map { it.id } else null,
                hiddenRows = if ("rows" in fields) data.rows.filter { !it.visible }.map { it.id } else null,
                rowLimit = if ("limit" in fields) data.rowLimit else null,
                sportsLookaheadHours = if ("lookahead" in fields) data.sportsLookaheadHours else null,
                playDelayMs = if ("delay" in fields) data.playDelayMs else null,
                playTimeoutSeconds = if ("timeout" in fields) data.playTimeoutSeconds else null,
                sportsTeams = if ("teams" in fields) data.sportsTeams else null,
            )
            runCatching { client.saveSettings(body) }
                .onSuccess { saved ->
                    settingsChanged = true
                    // Take the server's clamped values, unless the user has already changed something else since.
                    if (dirty.isEmpty()) updateSettings { it.copy(data = saved) }
                }
                .onFailure { e ->
                    dirty.addAll(fields)
                    say(describe(e, "Couldn't save settings."))
                }
        }
    }

    // ---- Details ------------------------------------------------------------------------------

    fun openDetails(item: HomeItem) {
        val client = api ?: return
        val mediaType = item.mediaType ?: return
        val tmdb = item.tmdbId ?: return
        val key = "$mediaType:$tmdb"
        val cached = detailsCache[key]
        detailsJob?.cancel()
        _state.update { it.copy(details = DetailsState(item, loading = cached == null, data = cached)) }
        if (cached != null) return
        detailsJob = viewModelScope.launch {
            val data = runCatching { client.details(mediaType, tmdb) }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
            if (data != null) detailsCache[key] = data
            _state.update { s ->
                val d = s.details
                if (d == null || d.item.tmdbId != tmdb) s else s.copy(details = d.copy(loading = false, data = data))
            }
        }
    }

    fun closeDetails() {
        detailsJob?.cancel()
        _state.update { it.copy(details = null) }
    }

    /** The Request button on the Details screen; asks who is requesting when the TV has several accounts. */
    fun requestFromDetails() {
        val client = api ?: return
        val item = _state.value.details?.item ?: return
        viewModelScope.launch { request(client, item) }
    }

    /** Play/Resume from Details, for a title that is also in the library. */
    fun playFromDetails() {
        val item = _state.value.details?.item ?: return
        closeDetails()
        onItem(item)
    }

    // ---- Search -------------------------------------------------------------------------------

    fun openSearch() = _state.update { it.copy(search = SearchState()) }

    fun closeSearch() {
        searchJob?.cancel()
        _state.update { it.copy(search = null) }
    }

    /** Typing searches after a short pause (the server also queries Seerr/TMDB); [immediate] skips the pause. */
    fun onSearchQuery(query: String, immediate: Boolean = false) {
        searchJob?.cancel()
        _state.update { s -> s.copy(search = (s.search ?: SearchState()).copy(query = query)) }
        if (query.isBlank()) {
            _state.update { s ->
                s.copy(search = s.search?.copy(rows = emptyList(), warnings = emptyList(), loading = false, searched = false, error = null))
            }
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(SEARCH_DEBOUNCE_MS)
            runSearch(query)
        }
    }

    private suspend fun runSearch(query: String) {
        val client = api ?: return
        val term = query.trim()
        _state.update { s -> s.copy(search = s.search?.copy(loading = true, error = null)) }
        runCatching { client.search(term) }
            .onSuccess { result ->
                _state.update { s ->
                    // Ignore an answer for a query the user has already typed past.
                    if (s.search == null || s.search.query.trim() != term) s
                    else s.copy(
                        search = s.search.copy(
                            rows = result.rows.filter { it.items.isNotEmpty() },
                            warnings = result.warnings,
                            loading = false,
                            searched = true,
                        ),
                    )
                }
            }
            .onFailure { e ->
                if (e is CancellationException) throw e
                _state.update { s -> s.copy(search = s.search?.copy(loading = false, error = describe(e, "Search failed."))) }
            }
    }

    fun launchInput(input: TvInput) {
        if (!device.launchTvInput(input.id)) say("Couldn't switch to ${input.label}.")
    }

    fun launchApp(app: DockApp) {
        if (!device.launchApp(app.packageName)) say("Couldn't open ${app.label}.")
    }

    /** Opens the full-screen grid of every launchable app on the system. */
    fun openAppGrid() {
        _state.update { it.copy(appGrid = device.allLaunchableApps(), appGridOpen = true) }
    }

    fun closeAppGrid() {
        _state.update { it.copy(appGridOpen = false) }
    }

    /** Launches an app from the grid, then closes the grid so returning lands back on Home. */
    fun launchAppFromGrid(app: DockApp) {
        launchApp(app)
        closeAppGrid()
    }

    fun openSystemSettings() {
        if (!device.openSystemSettings()) say("Couldn't open Settings.")
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    // ---- Helpers ------------------------------------------------------------------------------

    private fun say(text: String) = _state.update { it.copy(message = text) }

    private fun setConnect(c: ConnectState) = _state.update { it.copy(connect = c) }

    private fun describe(e: Throwable, fallback: String): String = when {
        e is HttpException && e.code() == 401 -> "This TV isn't paired any more."
        e is HttpException && e.code() == 404 -> "The server answered, but the Lobby plugin isn't installed there."
        e is HttpException -> "$fallback (HTTP ${e.code()})"
        else -> fallback
    }

    private companion object {
        const val POLL_MS = 3000L
        const val SEARCH_DEBOUNCE_MS = 500L
        const val SETTINGS_SAVE_MS = 600L
        const val TEAM_GUIDE_DAYS = 7
        const val UPDATE_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000 // auto update-check throttle
    }
}
