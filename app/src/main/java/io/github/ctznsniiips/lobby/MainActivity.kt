package io.github.ctznsniiips.lobby

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ctznsniiips.lobby.ui.AppsScreen
import io.github.ctznsniiips.lobby.data.ServerAddress
import io.github.ctznsniiips.lobby.ui.ConnectScreen
import io.github.ctznsniiips.lobby.ui.DetailsScreen
import io.github.ctznsniiips.lobby.ui.HomeScreen
import io.github.ctznsniiips.lobby.ui.HomeSetupScreen
import io.github.ctznsniiips.lobby.ui.IdleWatcher
import io.github.ctznsniiips.lobby.ui.LobbyTheme
import io.github.ctznsniiips.lobby.ui.LobbyViewModel
import io.github.ctznsniiips.lobby.ui.RequesterDialog
import io.github.ctznsniiips.lobby.ui.SettingsActions
import io.github.ctznsniiips.lobby.ui.SettingsScreen
import io.github.ctznsniiips.lobby.ui.SearchScreen

class MainActivity : ComponentActivity() {
    private val viewModel: LobbyViewModel by viewModels()

    private val settingsActions by lazy {
        SettingsActions(
            toggleRow = viewModel::toggleRow,
            moveRow = viewModel::moveRow,
            adjust = viewModel::adjustNumber,
            openTeams = viewModel::openTeams,
            toggleTeam = viewModel::toggleTeam,
            reset = viewModel::resetSettings,
            stepScreenSaver = viewModel::stepScreenSaver,
            openScreenSaverSettings = viewModel::openScreenSaverSettings,
            stepQuietOnIdle = viewModel::stepQuietOnIdle,
            setCheckForUpdates = viewModel::setCheckForUpdates,
            setShowUpdateNotice = viewModel::setShowUpdateNotice,
            checkForUpdatesNow = viewModel::checkForUpdatesNow,
            openLatestRelease = viewModel::openLatestRelease,
            openHomeSetup = viewModel::openHomeSetup,
            setAppHidden = viewModel::setAppHidden,
            moveApp = viewModel::moveApp,
            setInputHidden = viewModel::setInputHidden,
            openSystemSettings = viewModel::openSystemSettings,
            openAccessibilitySettings = viewModel::openAccessibilitySettings,
            setHomeFont = viewModel::setHomeFont,
            setBgMode = viewModel::setBgMode,
            setWallpaper = viewModel::setWallpaper,
            setFocusStyle = viewModel::setFocusStyle,
            setAppBarGlow = viewModel::setAppBarGlow,
            setAppBarGlowLevel = viewModel::setAppBarGlowLevel,
            setAppBarDim = viewModel::setAppBarDim,
            setMaterial = viewModel::setMaterial,
            setHomeLayout = viewModel::setHomeLayout,
            setAppDisplay = viewModel::setAppDisplay,
            setCombineContinueNextUp = viewModel::setCombineContinueNextUp,
            startAdbPairing = viewModel::startAdbPairing,
            startAutoPair = viewModel::startAutoPair,
            stopAdbPairing = viewModel::stopAdbPairing,
            reconnectAdb = viewModel::reconnectAdb,
            connectNetworkDebugging = viewModel::connectNetworkDebugging,
            selfInstallOverAdb = viewModel::selfInstallOverAdb,
            openDeveloperOptions = viewModel::openDeveloperOptions,
            setAdbCode = viewModel::setAdbCode,
            pairAdb = viewModel::pairAndConnect,
            refreshRows = viewModel::refreshHome,
            disconnect = viewModel::disconnect,
            back = viewModel::closeSettings,
        )
    }

    // Android's "set default home app" prompt (Android 10+). Whatever it returns, re-check and tell the user.
    private val homeRoleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onHomeRoleResult()
    }

    private fun requestHomeRole() {
        if (Build.VERSION.SDK_INT >= 29) {
            val roles = getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                if (roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                    viewModel.onHomeRoleResult()
                    return
                }
                try {
                    homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                } catch (_: ActivityNotFoundException) {
                    // This TV has no role prompt; fall through to the message.
                }
            }
        }
        viewModel.homeRolePromptUnavailable()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            // Before the server is connected, the dock view uses the Misty-coast photo background.
            val effectiveBgMode = if (state.paired == null) "photo" else state.bgMode
            LobbyTheme(font = state.homeFont, bgMode = effectiveBgMode, focusStyle = state.focusStyle, material = state.material) {
                val paired = state.paired
                Box(Modifier.fillMaxSize()) {
                if (paired == null) {
                    // First launch / disconnected: no blocking connect screen. Show a usable dock (apps + inputs) on
                    // the Misty-coast photo background with a connect banner; the pairing screen and app grid open over it.
                    when {
                        state.connectOpen -> ConnectScreen(
                            state = state.connect,
                            initialAddress = state.lastAddress,
                            onConnect = viewModel::connect,
                            onCancel = viewModel::cancelPairing,
                        )
                        state.appGridOpen -> {
                            BackHandler(onBack = viewModel::closeAppGrid)
                            AppsScreen(
                                apps = state.appGrid,
                                message = state.message,
                                onApp = viewModel::launchAppFromGrid,
                                onMessageShown = viewModel::clearMessage,
                            )
                        }
                        else -> HomeScreen(
                            state = state.copy(homeLayout = "dock", bgMode = "photo", wallpaper = "misty"),
                            address = ServerAddress("", ""),
                            onItem = {},
                            onApp = viewModel::launchApp,
                            onInput = viewModel::launchInput,
                            onSearch = viewModel::openConnect,
                            onScreenSaver = { viewModel.startScreenSaver() },
                            showHomePrompt = false,
                            onHomeSetup = {},
                            onHomePromptDismiss = {},
                            onRefresh = {},
                            onLobbySettings = viewModel::openConnect,
                            onSettings = viewModel::openSystemSettings,
                            onDisconnect = {},
                            onMessageShown = viewModel::clearMessage,
                            onOpenApps = viewModel::openAppGrid,
                            onMoveApp = viewModel::moveDockApp,
                            showConnectBanner = !state.connectBannerDismissed,
                            onConnect = viewModel::openConnect,
                            onConnectDismiss = viewModel::dismissConnectBanner,
                        )
                    }
                } else if (state.homeSetup) {
                    BackHandler(onBack = viewModel::closeHomeSetup)
                    HomeSetupScreen(
                        isDefaultHome = state.isDefaultHome,
                        message = state.message,
                        onSetHome = ::requestHomeRole,
                        onHomeSettings = viewModel::openHomeSettings,
                        onDone = viewModel::closeHomeSetup,
                        onMessageShown = viewModel::clearMessage,
                    )
                } else if (state.settings != null) {
                    BackHandler(onBack = viewModel::closeSettings)
                    SettingsScreen(
                        homeState = state,
                        address = paired.address,
                        settings = state.settings!!,
                        screenSaverMinutes = state.screenSaverMinutes,
                        isDefaultHome = state.isDefaultHome,
                        apps = state.allApps,
                        inputs = state.allInputs,
                        hiddenApps = state.hiddenApps,
                        hiddenInputs = state.hiddenInputs,
                        tvName = paired.tvName.ifBlank { "This TV" },
                        host = paired.address.origin,
                        homeFont = state.homeFont,
                        bgMode = state.bgMode,
                        wallpaper = state.wallpaper,
                        focusStyle = state.focusStyle,
                        material = state.material,
                        message = state.message,
                        actions = settingsActions,
                        onMessageShown = viewModel::clearMessage,
                    )
                } else if (state.details != null) {
                    BackHandler(onBack = viewModel::closeDetails)
                    DetailsScreen(
                        details = state.details!!,
                        message = state.message,
                        address = paired.address,
                        onRequest = viewModel::requestFromDetails,
                        onPlay = viewModel::playFromDetails,
                        onClose = viewModel::closeDetails,
                        onMessageShown = viewModel::clearMessage,
                    )
                } else if (state.appGridOpen) {
                    BackHandler(onBack = viewModel::closeAppGrid)
                    AppsScreen(
                        apps = state.appGrid,
                        message = state.message,
                        onApp = viewModel::launchAppFromGrid,
                        onMessageShown = viewModel::clearMessage,
                    )
                } else if (state.search != null) {
                    BackHandler(onBack = viewModel::closeSearch)
                    SearchScreen(
                        search = state.search!!,
                        message = state.message,
                        address = paired.address,
                        onQuery = viewModel::onSearchQuery,
                        onItem = viewModel::onItem,
                        onMessageShown = viewModel::clearMessage,
                    )
                } else {
                    HomeScreen(
                        state = state,
                        address = paired.address,
                        onItem = viewModel::onItem,
                        onApp = viewModel::launchApp,
                        onInput = viewModel::launchInput,
                        onSearch = viewModel::openSearch,
                        onScreenSaver = { viewModel.startScreenSaver() },
                        showHomePrompt = !state.isDefaultHome && !state.homePromptDismissed,
                        onHomeSetup = viewModel::openHomeSetup,
                        onHomePromptDismiss = viewModel::dismissHomePrompt,
                        onRefresh = viewModel::refreshHome,
                        onLobbySettings = { viewModel.openSettings() },
                        showUpdateBanner = state.updateAvailable && state.showUpdateNotice &&
                            state.latestVersion != null && state.latestVersion != state.updateDismissedVersion,
                        updateVersion = state.latestVersion,
                        onUpdate = { viewModel.openSettings("System") },
                        onUpdateDismiss = viewModel::dismissUpdateNotice,
                        onSettings = viewModel::openSystemSettings,
                        onDisconnect = viewModel::disconnect,
                        onMessageShown = viewModel::clearMessage,
                        onOpenApps = viewModel::openAppGrid,
                        onMoveApp = viewModel::moveDockApp,
                    )
                }

                state.requestPicker?.let { picker ->
                    paired?.let { server ->
                        RequesterDialog(
                            picker = picker,
                            address = server.address,
                            onChoose = viewModel::chooseRequester,
                            onDismiss = viewModel::dismissRequesterPicker,
                        )
                    }
                }

                val onHome = paired != null && state.settings == null && state.details == null && state.search == null &&
                    state.requestPicker == null && !state.homeSetup
                IdleWatcher(
                    enabled = onHome,
                    minutes = state.screenSaverMinutes,
                    activity = viewModel.activity,
                    onIdle = { viewModel.startScreenSaver(automatic = true) },
                )
                // After its own idle delay, Lobby goes quiet (stops animating/polling) so the box can sleep.
                IdleWatcher(
                    enabled = onHome,
                    minutes = state.quietOnIdleMinutes,
                    activity = viewModel.activity,
                    onIdle = { viewModel.setQuiet(true) },
                )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Coming back from the Jellyfin/Emby app: Continue Watching and Next Up have probably changed.
        if (viewModel.state.value.paired != null) viewModel.refreshHome()
        // The user may have changed the home app in Android's settings while Lobby was in the background.
        viewModel.refreshHomeStatus()
        // Lobby (the launcher) stays resident, so the launch-time check rarely re-runs; re-check on resume, throttled
        // to once every 24h, so the update banner surfaces on its own.
        viewModel.maybeCheckForUpdates()
    }

    // Every key press counts as activity, which restarts the idle countdown for the screen saver.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) viewModel.userActivity()
        return super.dispatchKeyEvent(event)
    }
}
