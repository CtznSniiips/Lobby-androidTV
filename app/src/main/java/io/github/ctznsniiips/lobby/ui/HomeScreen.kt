@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)

package io.github.ctznsniiips.lobby.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.ctznsniiips.lobby.R
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.palette.graphics.Palette
import androidx.tv.material3.Border
import androidx.tv.material3.CardDefaults
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Size as CoilSize
import coil.transform.Transformation
import android.graphics.Bitmap
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch
import io.github.ctznsniiips.lobby.data.HomeItem
import io.github.ctznsniiips.lobby.data.HomeRow
import io.github.ctznsniiips.lobby.data.ServerAddress
import io.github.ctznsniiips.lobby.data.WeatherNow
import io.github.ctznsniiips.lobby.device.DockApp
import io.github.ctznsniiips.lobby.device.TvInput
import kotlinx.coroutines.delay

private const val LANDSCAPE_W = 164
private const val LANDSCAPE_H = 92
private const val POSTER_W = 84
private const val POSTER_H = 126
private const val ROTATE_MS = 8000L
// Room for a focused card to grow into without the row clipping it, especially the first card in a row.
private val ROW_H_PAD = 14.dp
private val ROW_V_PAD = 10.dp
// Width of the soft fade on a row edge that still has cards scrolled off-screen. The focused card is kept at least
// this far from either edge so it never sits inside the fade.
private val ROW_EDGE_FADE = 40.dp
// The hero text and greeting are inset to clear the floating rail; the rows start much further left.
private val HERO_INSET = 76.dp
private val ROWS_INSET = 16.dp

/**
 * Width of the List-layout app column for the current app display. Icons and Text need far less room than Icons+Text,
 * so they're narrower and the media rows reclaim the space (see APP_LIST_INSET).
 */
private fun appListWidth(appDisplay: String): androidx.compose.ui.unit.Dp = when (appDisplay) {
    "icons" -> 128.dp
    "text" -> 180.dp
    else -> 228.dp
}

/**
 * Space reserved on the left for the app list before the media rows begin: the list's start padding (24dp), the list
 * itself, and a 48dp gap. Narrower app columns (Icons/Text) therefore let the rows start further left.
 */
private fun appListInset(appDisplay: String): androidx.compose.ui.unit.Dp = appListWidth(appDisplay) + 72.dp

/** Max width of the bottom app dock — sized to show 9 tiles on a 1080p screen (14 + 9×88 + 8×8 + 14 dp); beyond
 *  that the tile row scrolls horizontally. */
private val DOCK_MAX_WIDTH = 884.dp

/** Height of a row's header (title + the LazyRow's top gap) above its cards, used to pin the whole row — title
 *  included — rather than clipping the title off the top. */
private val ROW_HEADER_PAD = 24.dp

/**
 * The stock minimal-scroll behaviour. Re-provided inside each row's horizontal LazyRow so cards keep their usual
 * bring-into-view (they'd otherwise inherit the pin-to-top spec above and jump to the left edge when focused).
 */
private val DefaultBringIntoView = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val leadingEdge = offset
        val trailingEdge = offset + size
        return when {
            leadingEdge >= 0f && trailingEdge <= containerSize -> 0f
            leadingEdge < 0f && trailingEdge > containerSize -> 0f
            kotlin.math.abs(leadingEdge) < kotlin.math.abs(trailingEdge - containerSize) -> leadingEdge
            else -> trailingEdge - containerSize
        }
    }
}

/**
 * Home, laid out like the Samsung app: the focused (or featured) title's backdrop fills the screen, a slim rail of
 * utilities runs down the left, the hero text sits top-left with its action button, and the rows and app dock
 * scroll underneath. Focusing a card makes the hero describe that title.
 */
@Composable
fun HomeScreen(
    state: LobbyState,
    address: ServerAddress,
    onItem: (HomeItem) -> Unit,
    onApp: (DockApp) -> Unit,
    onInput: (TvInput) -> Unit,
    onSearch: () -> Unit,
    onScreenSaver: () -> Unit,
    showHomePrompt: Boolean,
    onHomeSetup: () -> Unit,
    onHomePromptDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onLobbySettings: () -> Unit,
    onSettings: () -> Unit,
    onDisconnect: () -> Unit,
    onMessageShown: () -> Unit,
    showUpdateBanner: Boolean = false,
    updateVersion: String? = null,
    onUpdate: () -> Unit = {},
    onUpdateDismiss: () -> Unit = {},
    onOpenApps: () -> Unit = {},
    onMoveApp: (packageName: String, direction: Int) -> Unit = { _, _ -> },
    showConnectBanner: Boolean = false,
    onConnect: () -> Unit = {},
    onConnectDismiss: () -> Unit = {},
    preview: Boolean = false,
) {
    val home = state.home
    // The hero shows curated featured titles only — never Continue Watching / Next Up entries, which have their own
    // rows. Drop any featured item whose id appears in those rows.
    val featured = remember(home) {
        val continueIds = home?.rows.orEmpty()
            .filter { it.id == "continue" || it.id == "nextup" }
            .flatMap { it.items }
            .mapTo(HashSet()) { it.id }
        home?.featured.orEmpty().distinctBy { it.id }.filter { it.id !in continueIds }
    }
    var featuredIndex by remember { mutableIntStateOf(0) }
    var browsed by remember { mutableStateOf<HomeItem?>(null) }
    // Watch layout: when focus sits on the left rail, the hero text dims (as in the Samsung version) so attention
    // follows the rail. The backdrop stays at full strength — only the overlaid text/logo fades.
    var railFocused by remember { mutableStateOf(false) }
    // When the "Dim behind app bar" setting is on, focus landing on the bottom dock dims the rest of the screen.
    var dockFocused by remember { mutableStateOf(false) }
    val heroItem = browsed ?: featured.getOrNull(featuredIndex.coerceIn(0, (featured.size - 1).coerceAtLeast(0)))

    val searchFocus = remember { FocusRequester() }
    val heroFocus = remember { FocusRequester() }
    val dockFocus = remember { FocusRequester() }
    val hasApps = state.apps.isNotEmpty()
    // Watch is the full layout led by the hero; Dock drops the hero for an open top; List puts the apps
    // in a vertical list down the left. Watch and Dock both keep the bottom app dock.
    val isList = state.homeLayout == "list"
    val isDock = state.homeLayout == "dock"
    // Dock and List drop the hero and move the clock to the top-left and the rail to a horizontal strip top-right,
    // freeing the middle for more rows. Watch keeps the hero and the vertical left rail.
    val heroLess = isDock || isList
    val hasBottomDock = hasApps && !isList
    val hasAppList = hasApps && isList

    // Rotate the featured titles while nothing in the rows is focused. Paused while Lobby is quiet (idle), so the
    // Home screen stops redrawing and the box can go to sleep.
    LaunchedEffect(featured, browsed, preview, state.quiet) {
        if (!preview && !state.quiet && browsed == null && featured.size > 1) {
            while (true) {
                delay(ROTATE_MS)
                featuredIndex = (featuredIndex + 1) % featured.size
            }
        }
    }
    // In preview mode (the settings previewer) nothing grabs focus — the settings UI keeps it.
    // Dock and List have no hero to focus, so initial focus goes to the app dock (or app list) instead.
    LaunchedEffect(featured.isNotEmpty(), state.homeLayout, hasApps) {
        if (preview) return@LaunchedEffect
        if (!isDock && !isList && featured.isNotEmpty()) {
            runCatching { heroFocus.requestFocus() }
        } else if (hasApps) {
            runCatching { dockFocus.requestFocus() }
        }
    }

    val settingsFocus = remember { FocusRequester() }
    val heroArt = address.imageUrl(heroItem?.backdropUrl ?: heroItem?.landscapeUrl, width = 400)
    val accent = rememberAccentColor(heroArt)

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val wallpaper = remember(state.wallpaper) { Wallpapers.firstOrNull { it.id == state.wallpaper } ?: Wallpapers.first() }
    Box(Modifier.fillMaxSize().background(LobbyColors.background).onSizeChanged { rootSize = it }) {
        // Photo background mode: the chosen wallpaper fills the screen behind a readability scrim.
        if (state.bgMode == "photo") {
            AsyncImage(model = wallpaper.fullUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            // Readability scrim, tuned by the Material: Frost adds a soft wash, Clear tint a cooler, deeper one.
            val scrim = when (state.material) {
                "frost" -> Color(0x660C0A08)
                "tint" -> Color(0x80060A0E)
                else -> Color(0x730B0D10)
            }
            Box(Modifier.fillMaxSize().background(scrim))
        }

        // Dock drops the hero entirely, so there's no backdrop art or colour wash — just open space up top.
        if (!heroLess) HeroBackdrop(heroItem, address)

        // A soft wash of the hero image's dominant colour, kept to the upper-left so it doesn't bleed into the rows.
        if (!heroLess && accent != Color.Transparent) {
            Box(
                Modifier.fillMaxSize().drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            0f to accent.copy(alpha = 0.30f),
                            0.55f to Color.Transparent,
                            center = Offset(size.width * 0.14f, size.height * 0.24f),
                            radius = size.width * 0.42f,
                        ),
                    )
                },
            )
        }

        // Content fills the width; the rail is an overlay, so the rows reach almost to the left edge while the
        // hero text and greeting are inset enough to clear it.
        // Reserve the dock's band at the bottom so the rows end above it instead of rendering under it (as in Samsung).
        Column(Modifier.fillMaxSize().padding(start = if (hasAppList) appListInset(state.appDisplay) else 0.dp, end = 40.dp, top = if (heroLess) 54.dp else 20.dp, bottom = if (hasBottomDock) 86.dp else 0.dp)) {
            // Watch keeps the greeting + clock bar and the hero inline. Dock and List relocate the clock to the
            // top-left and the rail to the top-right (overlays below) and drop the hero so the rows fill the space.
            if (!heroLess) {
                Row(
                    Modifier.fillMaxWidth().padding(start = HERO_INSET),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(greeting(), fontSize = 16.sp, color = LobbyColors.soft, modifier = Modifier.weight(1f))
                    if (state.loading) Text("Loading…", fontSize = 14.sp, color = LobbyColors.mute, modifier = Modifier.padding(end = 20.dp))
                    ClockText(paused = state.quiet)
                    state.weather?.let { WeatherChip(it, Modifier.padding(start = 18.dp)) }
                }

                // Returning focus to the hero clears the browsed title, so the hero shows the featured carousel again
                // (and left/right cycles it) instead of staying stuck on whichever row card was focused on the way up.
                Box(Modifier.onFocusChanged { if (it.hasFocus) browsed = null }) {
                    Hero(
                        item = heroItem,
                        address = address,
                        count = featured.size,
                        index = featuredIndex,
                        onItem = onItem,
                        dim = railFocused,
                        // The seasonal row carries the active season's name as its title (e.g. "Halloween"); reuse it
                        // so a seasonal hero pick names the season instead of a generic "Seasonal".
                        seasonLabel = home?.rows?.firstOrNull { it.id == "seerr-seasonal" }?.title,
                        searchFocus = searchFocus,
                        heroFocus = heroFocus,
                        onCycle = { delta ->
                            // Left always falls through to the rail; Right cycles forward through every featured
                            // title, wrapping around (so Right alone walks the whole carousel).
                            if (delta < 0 || featured.size <= 1) false
                            else {
                                featuredIndex = (featuredIndex + 1) % featured.size
                                true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(start = HERO_INSET).height(164.dp),
                    )
                }
            }

            // The rows sit a little lower, in a band that fades softly at the top and bottom. The focused row is
            // pinned to a fixed spot, so moving down carries the previous row fully out of view and lifts the next
            // one into the same place (as in the Samsung version).
            val rowList = home?.rows
                ?.let { if (state.combineContinueNextUp) mergeContinueRows(it) else it }
                ?.filter { it.items.isNotEmpty() }
                .orEmpty()
            val rowsState = rememberLazyListState()
            // Pin the focused ROW (title included) to a fixed spot in one scroll pass. The framework's focus
            // bring-into-view carries the focused card's bounds, so offsetting by the row header lifts the whole row —
            // not just the card — to the top, replacing the old focusedRowId + animateScrollToItem effect that raced
            // this same bring-into-view and left an intermediate layout until the next horizontal move.
            val rowHeaderPx = with(LocalDensity.current) { ROW_HEADER_PAD.toPx() }
            val pinRowSpec = remember(rowHeaderPx) {
                object : BringIntoViewSpec {
                    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = offset - rowHeaderPx
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        // Only the bottom edge fades (so a cut-off bottom row dissolves). The focused row is pinned to
                        // the top, so its title sits in the top band — fading the top would just shadow that title.
                        val stops = if (heroLess) {
                            arrayOf(0f to Color.White, 0.90f to Color.White, 1f to Color.Transparent)
                        } else {
                            arrayOf(0f to Color.White, 0.88f to Color.White, 1f to Color.Transparent)
                        }
                        drawRect(
                            Brush.verticalGradient(*stops),
                            blendMode = BlendMode.DstIn,
                        )
                        // The horizontal edge fades now live per-row (MediaRow), so each row fades only the side it has
                        // actually scrolled off — a global fade here would shadow the first card of rows that aren't
                        // scrolled at all.
                    },
            ) {
                // Pin the focused row (title included) to a fixed spot in one pass. The inner LazyRows restore the
                // default spec so cards keep their minimal-scroll horizontal behaviour.
                CompositionLocalProvider(LocalBringIntoViewSpec provides pinRowSpec) {
                LazyColumn(
                    state = rowsState,
                    modifier = Modifier.fillMaxSize().padding(start = ROWS_INSET),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = if (hasBottomDock) 12.dp else 28.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (showConnectBanner) {
                        item { ConnectBanner(onConnect, onConnectDismiss) }
                    }

                    if (showUpdateBanner) {
                        item { UpdateBanner(updateVersion, onUpdate, onUpdateDismiss) }
                    }

                    if (showHomePrompt) {
                        item { HomePrompt(onHomeSetup, onHomePromptDismiss) }
                    }

                    state.homeError?.let { error ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(error, color = LobbyColors.error)
                                Button(onClick = onRefresh) { Text("Try again") }
                            }
                        }
                    }

                    // Left from a row's first card goes to a real target: the app list in List, otherwise the rail.
                    val rowLeftFocus = if (hasAppList) dockFocus else searchFocus
                    items(rowList, key = { it.id }) { row ->
                        MediaRow(row, address, onItem, onFocused = { browsed = it }, leftFocus = rowLeftFocus)
                    }

                    if (state.inputs.isNotEmpty()) {
                        item { Box(Modifier.onFocusChanged { if (it.hasFocus) browsed = null }) { InputRow(state.inputs, onInput) } }
                    }
                }
                }
            }
        }

        // The rail of utilities. Watch keeps it vertical on the left; Dock and List move it to a horizontal
        // strip in the top-right and put the date/time/weather in the top-left.
        // The rail's Apps button opens a full-screen grid of every app on the system (not just the dock).
        val onApps: (() -> Unit)? = if (state.allApps.isNotEmpty() || state.apps.isNotEmpty()) onOpenApps else null
        if (heroLess) {
            Rail(
                onSearch = onSearch,
                onScreenSaver = onScreenSaver,
                onApps = onApps,
                onSettings = onLobbySettings,
                searchFocus = searchFocus,
                settingsFocus = settingsFocus,
                settingsDown = if (hasApps) dockFocus else null,
                horizontal = true,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp),
            )
            Row(
                Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClockText(paused = state.quiet)
                state.weather?.let { WeatherChip(it, Modifier.padding(start = 18.dp)) }
            }
        } else {
            Rail(
                onSearch = onSearch,
                onScreenSaver = onScreenSaver,
                onApps = onApps,
                onSettings = onLobbySettings,
                searchFocus = searchFocus,
                settingsFocus = settingsFocus,
                settingsDown = if (hasApps) dockFocus else null,
                modifier = Modifier.align(Alignment.TopStart).onFocusChanged { railFocused = it.hasFocus },
            )
        }

        // List layout: the apps run down the left as a vertical list, centred vertically, clear of the clock.
        if (hasAppList) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxHeight()
                    .padding(start = 24.dp, top = 48.dp, bottom = 16.dp)
                    .onFocusChanged { if (it.hasFocus) browsed = null },
            ) { AppList(state.apps, onApp, dockFocus, appDisplay = state.appDisplay, onMove = onMoveApp) }
        }

        // "Dim behind app bar": a full-screen scrim drawn just under the dock when focus is in the dock, so the bar
        // stands out. It sits above everything else here but below the dock Box (which is composed after it), and is
        // non-focusable so it never intercepts input. On a light background it lightens (white) rather than darkens,
        // so the effect reads with the palette instead of muddying a light screen.
        if (hasBottomDock && state.appBarDim) {
            val dimAlpha by animateFloatAsState(if (dockFocused) 0.6f else 0f, label = "appBarDim")
            if (dimAlpha > 0.001f) {
                val scrimColor = if (LobbyColors.palette.light) Color.White else Color.Black
                Box(Modifier.fillMaxSize().drawBehind { drawRect(scrimColor, alpha = dimAlpha) })
            }
        }

        // The app dock stays pinned along the bottom, centred, over the rows (Dock and Watch).
        if (hasBottomDock) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    // A little extra bottom room so the focus glow's lower edge stays on-screen — the drawn glow is
                    // visually gone by ~12dp, so this is about as low as the dock goes without clipping it.
                    .padding(bottom = 12.dp)
                    .onFocusChanged {
                        dockFocused = it.hasFocus
                        if (it.hasFocus) browsed = null
                    },
            ) { AppDock(state.apps, onApp, dockFocus, glass = state.bgMode == "photo", wallpaperUri = wallpaper.fullUri, material = state.material, rootSize = rootSize, appDisplay = state.appDisplay, glowEnabled = state.appBarGlow, glowLevel = state.appBarGlowLevel, onMove = onMoveApp) }
        }

        MessageToast(state.message, onMessageShown, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun HeroBackdrop(item: HomeItem?, address: ServerAddress) {
    val art = address.imageUrl(item?.backdropUrl ?: item?.landscapeUrl, width = 1600)
    // The image lives in the upper-right of the screen and dissolves into the page toward the left and the bottom,
    // the way the Samsung app frames it — the rows and hero text sit over flat background, not over the picture.
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth(0.68f)
                .fillMaxHeight(0.66f)
                .align(Alignment.TopEnd)
                // Fade the image's own alpha at the left and bottom edges, so it melts into whatever is behind it
                // (the page colour or a wallpaper) with no hard seam — works the same in dark, light and photo modes.
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.45f to Color.White), blendMode = BlendMode.DstIn)
                    drawRect(Brush.verticalGradient(0.55f to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                },
        ) {
            Crossfade(targetState = art, animationSpec = tween(600), label = "backdrop") { url ->
                if (url != null) {
                    AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun Hero(
    item: HomeItem?,
    address: ServerAddress,
    count: Int,
    index: Int,
    onItem: (HomeItem) -> Unit,
    dim: Boolean = false,
    seasonLabel: String? = null,
    searchFocus: FocusRequester,
    heroFocus: FocusRequester,
    onCycle: (delta: Int) -> Boolean,
    modifier: Modifier = Modifier,
) {
    // Fade the hero's text block when the rail takes focus — just the left info column. The logo/title treatment
    // and the backdrop (drawn separately) stay at full strength.
    val heroAlpha by animateFloatAsState(if (dim) 0.4f else 1f, label = "heroDim")
    Box(modifier) {
        if (item != null) {
            // Right side: the show's logo (title treatment), bottom-right over the backdrop, as the Samsung app
            // places it; its title text when there is no logo. Sized and positioned so it never meets the text.
            val logo = address.imageUrl(item.logoUrl, width = 640)
            when {
                logo != null -> AsyncImage(
                    model = logo,
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomEnd,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp).heightIn(max = 96.dp).widthIn(max = 300.dp),
                )
                // Matches Samsung's .wa-title: big display-weight text, right-aligned, wrapping up to three lines
                // and clipping (never an ellipsis), in a wide box so a full title like "The Lord of the Rings:" sits
                // on its own line instead of breaking mid-phrase.
                !item.tagline.isNullOrBlank() -> Text(
                    item.title,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.8).sp,
                    color = Color.White,
                    textAlign = TextAlign.End,
                    maxLines = 3,
                    overflow = TextOverflow.Clip,
                    style = TextStyle(shadow = Shadow(Color(0x8C000000), blurRadius = 22f)),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp).widthIn(max = 380.dp),
                )
            }

            // Left side (Samsung .w-info, ~52% width so it clears the logo): tagline heading, overview, button + meta.
            Column(
                Modifier.align(Alignment.TopStart).fillMaxWidth(0.52f).graphicsLayer { alpha = heroAlpha },
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val heading = item.tagline?.takeIf { it.isNotBlank() } ?: item.title
                Text(
                    heading,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    color = LobbyColors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val desc = item.overview?.takeIf { it.isNotBlank() }
                if (desc != null) {
                    Text(desc, fontSize = 13.sp, lineHeight = 17.sp, color = LobbyColors.soft, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    HeroButton(
                        text = heroVerb(item),
                        heroFocus = heroFocus,
                        searchFocus = searchFocus,
                        onCycle = onCycle,
                        onClick = { onItem(item) },
                    )
                    val details = heroDetails(item, seasonLabel)
                    if (details.isNotBlank()) {
                        Text(details, fontSize = 12.sp, color = LobbyColors.mute, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (count > 1) {
                Row(Modifier.align(Alignment.BottomEnd).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(count) { i ->
                        Box(
                            Modifier
                                .height(5.dp)
                                .width(if (i == index) 22.dp else 5.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                .background(if (i == index) Color.White else Color(0x66FFFFFF)),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The hero action button. Built on Surface with explicit padding (not the stock Button) so the label is never
 * clipped, and styled like Samsung's .wi-btn: subtle fill, solid white with dark text on focus.
 */
@Composable
private fun HeroButton(
    text: String,
    heroFocus: FocusRequester,
    searchFocus: FocusRequester,
    onCycle: (delta: Int) -> Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val glassFocus = LobbyColors.focusStyle == "glass"
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = LobbyColors.chromeSubtle,
            contentColor = LobbyColors.ink,
            // In Glass mode the plate is the frosted selector drawn below (matching the dock and rail); in Type mode
            // it's the solid focusFill.
            focusedContainerColor = if (glassFocus) Color.Transparent else LobbyColors.focusFill,
            focusedContentColor = LobbyColors.focusContent,
        ),
        modifier = Modifier
            .focusRequester(heroFocus)
            .focusProperties { up = searchFocus }
            // Right cycles the featured titles (wrapping); Left always falls through to the rail.
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown) when (e.key) {
                    Key.DirectionRight -> onCycle(1)
                    Key.DirectionLeft -> onCycle(-1)
                    else -> false
                } else false
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (focused && glassFocus) {
                if (LobbyColors.palette.light) LightSelector(shape) else GlassSelector(shape)
            }
            Box(Modifier.padding(horizontal = 18.dp, vertical = 7.dp)) {
                Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun heroVerb(item: HomeItem): String = when {
    item.defaultAction == "request" && item.requestStatus != "available" -> "Request"
    item.defaultAction == "resume" || item.playAction == "resume" -> "Resume"
    else -> "Play"
}

/** The detail line beside the hero button: why it's featured, plus its metadata (year · runtime · genres). For a
 *  seasonal pick, [seasonLabel] is the active season's name (e.g. "Halloween") so the hero names the season; it falls
 *  back to a generic "Seasonal" when the season name isn't available (e.g. the row is hidden on this TV). */
private fun heroDetails(item: HomeItem, seasonLabel: String? = null): String {
    val reason = when (item.featureReason) {
        "game" -> "Your team"
        "resume" -> "Continue watching"
        "nextup" -> "Up next"
        "new" -> "New in your library"
        "trending" -> "Trending"
        "seasonal" -> seasonLabel?.takeIf { it.isNotBlank() } ?: "Seasonal"
        else -> null
    }
    return listOfNotNull(reason, item.meta?.takeIf { it.isNotBlank() }).joinToString("  ·  ")
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
private fun ClockText(paused: Boolean = false) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(paused) {
        if (paused) return@LaunchedEffect
        while (true) {
            now = LocalDateTime.now()
            delay(15_000)
        }
    }
    val text = remember(now) { now.format(DateTimeFormatter.ofPattern("EEE, MMM d   h:mm a")) }
    Text(text, fontSize = 16.sp, color = LobbyColors.ink)
}

internal enum class RailIcon { Search, Art, Apps, Settings }

/** The slim left rail: search, screen saver, apps, Lobby settings. */
@Composable
private fun Rail(
    onSearch: () -> Unit,
    onScreenSaver: () -> Unit,
    onApps: (() -> Unit)?,
    onSettings: () -> Unit,
    searchFocus: FocusRequester,
    settingsFocus: FocusRequester,
    settingsDown: FocusRequester?,
    horizontal: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val showLabel = !horizontal
    val search = @Composable { RailButton(RailIcon.Search, "Search", onSearch, Modifier.focusRequester(searchFocus), showLabel) }
    val art = @Composable { RailButton(RailIcon.Art, "Screensaver", onScreenSaver, showLabel = showLabel) }
    val apps = @Composable { if (onApps != null) RailButton(RailIcon.Apps, "Go to apps", onApps, showLabel = showLabel) }
    val settings = @Composable {
        RailButton(
            RailIcon.Settings,
            "Lobby Settings",
            onSettings,
            Modifier.focusRequester(settingsFocus).then(
                if (settingsDown != null) Modifier.focusProperties { down = settingsDown } else Modifier,
            ),
            showLabel,
        )
    }
    if (horizontal) {
        Row(
            modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) { search(); art(); apps(); settings() }
    } else {
        Column(
            modifier.width(60.dp).padding(start = 8.dp, top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { search(); art(); apps(); settings() }
    }
}

/** Current weather beside the clock: the Samsung weather glyph (as a vector drawable) and the temperature. */
@Composable
private fun WeatherChip(weather: WeatherNow, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            painter = painterResource(weatherIconRes(weather.code, weather.day)),
            contentDescription = null,
            tint = LobbyColors.ink,
            modifier = Modifier.size(22.dp),
        )
        Text(weather.text, fontSize = 16.sp, color = LobbyColors.ink)
    }
}

/** WMO weather code → the matching drawable, using the Samsung app's own mapping. */
private fun weatherIconRes(code: Int, day: Boolean): Int = when {
    code == 0 -> if (day) R.drawable.wx_sun else R.drawable.wx_moon
    code == 1 || code == 2 -> if (day) R.drawable.wx_partly else R.drawable.wx_cloud
    code == 3 -> R.drawable.wx_cloud
    code == 45 || code == 48 -> R.drawable.wx_fog
    (code in 71..77) || code == 85 || code == 86 -> R.drawable.wx_snow
    code >= 95 -> R.drawable.wx_storm
    code in 51..82 -> R.drawable.wx_rain
    else -> R.drawable.wx_cloud
}

@Composable
private fun RailButton(icon: RailIcon, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, showLabel: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // On a light background the focused plate (LightSelector) is a mid-tone, so keep the icon dark (ink) for contrast;
    // elsewhere the Type fill is solid, so focusContent (which flips to the background colour) is right.
    val tint = if (focused) { if (LobbyColors.palette.light) LobbyColors.ink else LobbyColors.focusContent } else LobbyColors.soft
    Box {
        val glassFocus = LobbyColors.focusStyle == "glass"
        val light = LobbyColors.palette.light
        // On a light background draw the dark LightSelector for both focus styles (the Glass white sheen is invisible
        // on light); otherwise Glass draws the custom plate and Type uses the solid fill.
        val drawSelector = glassFocus || light
        Surface(
            onClick = onClick,
            interactionSource = interaction,
            shape = ClickableSurfaceDefaults.shape(androidx.compose.foundation.shape.CircleShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = if (drawSelector) Color.Transparent else LobbyColors.focusFill,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
            modifier = modifier.size(34.dp).semantics { contentDescription = label },
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (focused && drawSelector) {
                    if (light) LightSelector(androidx.compose.foundation.shape.CircleShape)
                    else GlassSelector(androidx.compose.foundation.shape.CircleShape)
                }
                Canvas(Modifier.size(15.dp)) { drawRailIcon(icon, tint) }
            }
        }
        // On focus, a label pill appears to the right of the icon. A Popup lets it overflow the narrow rail
        // without widening it or shifting the icons. The horizontal rail skips it so it can't overlap the next icon.
        if (focused && showLabel) {
            val gap = with(LocalDensity.current) { 44.dp.roundToPx() }
            Popup(alignment = Alignment.CenterStart, offset = IntOffset(gap, 0), properties = PopupProperties(focusable = false)) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LobbyColors.background,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .background(LobbyColors.ink)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

internal fun DrawScope.drawRailIcon(icon: RailIcon, tint: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (icon) {
        RailIcon.Search -> {
            drawCircle(tint, radius = w * 0.32f, center = Offset(w * 0.43f, w * 0.43f), style = stroke)
            drawLine(tint, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.9f, w * 0.9f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        }
        RailIcon.Art -> {
            drawRoundRect(tint, topLeft = Offset(w * 0.08f, w * 0.14f), size = Size(w * 0.84f, w * 0.72f), cornerRadius = CornerRadius(w * 0.1f), style = stroke)
            drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.34f, w * 0.38f))
            val hills = Path().apply {
                moveTo(w * 0.12f, w * 0.78f); lineTo(w * 0.38f, w * 0.54f); lineTo(w * 0.55f, w * 0.68f); lineTo(w * 0.68f, w * 0.56f); lineTo(w * 0.88f, w * 0.76f)
            }
            drawPath(hills, tint, style = stroke)
        }
        RailIcon.Apps -> {
            val side = w * 0.32f
            for (x in listOf(0.1f, 0.58f)) for (y in listOf(0.1f, 0.58f)) {
                drawRoundRect(tint, topLeft = Offset(w * x, w * y), size = Size(side, side), cornerRadius = CornerRadius(w * 0.07f), style = stroke)
            }
        }
        RailIcon.Settings -> {
            drawCircle(tint, radius = w * 0.17f, center = Offset(w / 2, w / 2), style = stroke)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val inner = w * 0.32f
                val outer = w * 0.44f
                drawLine(
                    tint,
                    Offset(w / 2 + (inner * cos(a)).toFloat(), w / 2 + (inner * sin(a)).toFloat()),
                    Offset(w / 2 + (outer * cos(a)).toFloat(), w / 2 + (outer * sin(a)).toFloat()),
                    strokeWidth = stroke.width * 1.4f,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(tint, radius = w * 0.32f, center = Offset(w / 2, w / 2), style = stroke)
        }
    }
}

/** One-line feedback from an action. Clears itself after a few seconds. */
@Composable
fun MessageToast(message: String?, onShown: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(5000)
            onShown()
        }
    }
    if (message != null) {
        Box(
            modifier
                .padding(32.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                .background(LobbyColors.scrim)
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) { Text(message, fontSize = 18.sp) }
    }
}

/** First-run nudge: shown on Home until Lobby is the home app or the user says "Not now". */
@Composable
private fun ConnectBanner(onConnect: () -> Unit, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Connect to your media server", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Link Lobby to your Emby or Jellyfin server to see Continue Watching, your library and more. You can also do this later in Lobby settings.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onConnect) { Text("Connect") }
        Button(onClick = onDismiss) { Text("Later") }
    }
}

@Composable
private fun HomePrompt(onSetup: () -> Unit, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Make Lobby your home screen", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "So the Home button on your remote opens Lobby.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onSetup) { Text("Set up") }
        Button(onClick = onDismiss) { Text("Not now") }
    }
}

/** A slim banner on Home when an update is ready: a shortcut to apply it, and a way to hide it for this release. */
@Composable
private fun UpdateBanner(version: String?, onUpdate: () -> Unit, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Update available", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                version?.let { "Lobby $it is ready to install." } ?: "A new version of Lobby is ready to install.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onUpdate) { Text("Update") }
        Button(onClick = onDismiss) { Text("Hide") }
    }
}

/** Fold the server's Continue Watching and Next Up rows into one, in-progress titles first (as the Samsung app does). */
internal fun mergeContinueRows(rows: List<HomeRow>): List<HomeRow> {
    val hasBoth = rows.any { it.id == "continue" } && rows.any { it.id == "nextup" }
    if (!hasBoth) return rows
    val out = ArrayList<HomeRow>(rows.size)
    var slot = -1
    val items = linkedMapOf<String, HomeItem>()
    for (row in rows) {
        if (row.id == "continue" || row.id == "nextup") {
            if (slot < 0) { slot = out.size; out.add(row) }
            row.items.forEach { items.putIfAbsent(it.id, it) }
        } else {
            out.add(row)
        }
    }
    val ordered = items.values.sortedByDescending { it.defaultAction == "resume" || it.playAction == "resume" }
    out[slot] = HomeRow(id = "continue", title = "Continue Watching", layout = rows.first { it.id == "continue" }.layout, items = ordered)
    return out
}

/** The dominant colour of the hero image, for the left-side wash. Transparent until it loads (or if it can't). */
@Composable
internal fun rememberAccentColor(url: String?): Color {
    val context = LocalContext.current
    var color by remember { mutableStateOf(Color.Transparent) }
    LaunchedEffect(url) {
        color = Color.Transparent
        if (url.isNullOrBlank()) return@LaunchedEffect
        val request = ImageRequest.Builder(context).data(url).allowHardware(false).size(160).build()
        val drawable = (context.imageLoader.execute(request) as? SuccessResult)?.drawable
        val bitmap = (drawable as? BitmapDrawable)?.bitmap ?: return@LaunchedEffect
        val palette = withContext(Dispatchers.Default) { Palette.from(bitmap).generate() }
        val swatch = palette.vibrantSwatch ?: palette.lightVibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
        swatch?.let { color = Color(it.rgb) }
    }
    return color
}

/** Loads a small, software-blurred copy of the wallpaper as an ImageBitmap, for drawing an aligned slice behind the dock. */
@Composable
private fun rememberBlurredWallpaper(uri: String): ImageBitmap? {
    val context = LocalContext.current
    var bmp by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        // A sharp, high-detail decode; the clean Gaussian blur is applied at draw time, so there's no downscale
        // blockiness. The Material sets the blur radius.
        val request = ImageRequest.Builder(context).data(uri).allowHardware(false).size(1280).build()
        val drawable = (context.imageLoader.execute(request) as? SuccessResult)?.drawable
        bmp = (drawable as? BitmapDrawable)?.bitmap?.asImageBitmap()
    }
    return bmp
}

@Composable
internal fun MediaRow(row: HomeRow, address: ServerAddress, onItem: (HomeItem) -> Unit, onFocused: (HomeItem?) -> Unit = {}, leftFocus: FocusRequester? = null) {
    val poster = row.layout == "poster"
    // Samsung brightens a row's title only while that row is active (holds the focused card): ~95% vs ~58% ink.
    var active by remember { mutableStateOf(false) }
    val titleColor by animateColorAsState(if (active) LobbyColors.ink else LobbyColors.mute, tween(140), label = "rowTitle")
    Column(
        Modifier.onFocusChanged { active = it.hasFocus },
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Text(
            row.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
            color = titleColor,
            modifier = Modifier.padding(start = ROW_H_PAD),
        )
        val listState = rememberLazyListState()
        // Keep the focused card clear of the edge fade: bring it into view with the fade width (plus a hair) of space
        // between the card and whichever edge it's heading toward, instead of the default minimal scroll that leaves it
        // right at the cut. Clamping at the list ends means arrowing back to the first card settles flush at the start
        // with no left fade, matching the resting state. (The vertical LazyColumn's pin-to-row spec is overridden here.)
        val cardClearPx = with(LocalDensity.current) { (ROW_EDGE_FADE + 4.dp).toPx() }
        val rowBringIntoView = remember(cardClearPx) {
            object : BringIntoViewSpec {
                override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                    val leadingEdge = offset - cardClearPx
                    val trailingEdge = offset + size + cardClearPx
                    return when {
                        leadingEdge >= 0f && trailingEdge <= containerSize -> 0f
                        leadingEdge < 0f && trailingEdge > containerSize -> 0f
                        kotlin.math.abs(leadingEdge) < kotlin.math.abs(trailingEdge - containerSize) -> leadingEdge
                        else -> trailingEdge - containerSize
                    }
                }
            }
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides rowBringIntoView) {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                // Small top gap keeps the title close to its cards; the bottom gap gives a focused card room to scale.
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = ROW_H_PAD, end = ROW_H_PAD, top = 3.dp, bottom = ROW_V_PAD),
                modifier = Modifier
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        // Fade whichever edge still has cards scrolled off, so they dissolve at the cut.
                        val fade = (ROW_EDGE_FADE.toPx() / size.width).coerceIn(0f, 0.5f)
                        if (listState.canScrollBackward) {
                            drawRect(Brush.horizontalGradient(0f to Color.Transparent, fade to Color.White), blendMode = BlendMode.DstIn)
                        }
                        if (listState.canScrollForward) {
                            drawRect(Brush.horizontalGradient((1f - fade) to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                        }
                    },
            ) {
                val cards = row.items.distinctBy { it.id }
                itemsIndexed(cards, key = { _, it -> it.id }) { index, item ->
                    // The leftmost card sends Left to a defined target (the rail, or the app list) instead of letting
                    // Compose hunt for the nearest focusable, which otherwise lands invisibly on an app in the dock.
                    val cardModifier = if (index == 0 && leftFocus != null) {
                        Modifier.focusProperties { left = leftFocus }
                    } else {
                        Modifier
                    }
                    MediaCard(item, address, poster, row.id == "seerr-trending", onItem, onFocused, cardModifier)
                }
            }
        }
    }
}

@Composable
private fun MediaCard(item: HomeItem, address: ServerAddress, poster: Boolean, trending: Boolean, onItem: (HomeItem) -> Unit, onFocused: (HomeItem?) -> Unit, modifier: Modifier = Modifier) {
    val width = if (poster) POSTER_W else LANDSCAPE_W
    val height = if (poster) POSTER_H else LANDSCAPE_H
    val art = address.imageUrl(if (poster) item.posterUrl ?: item.landscapeUrl else item.landscapeUrl ?: item.posterUrl, width = width * 2)

    // Discover rows (Trending, Popular Movies, Popular Shows) use posters that already carry the title.
    val discover = item.kind == "discover"
    val logo = address.imageUrl(item.logoUrl, width = 240)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val titleColor by animateColorAsState(if (focused) Color(0xFFF4F2EE) else Color(0x99F4F2EE), tween(140), label = "title")
    val progress = item.progressPercent?.takeIf { it > 0 }
    val sub = item.subtitle ?: item.meta?.takeIf { discover }

    // Top-left badge. For a game (program): "Live" in red when airing, else its start time. Otherwise the
    // Seerr/library status if the title has one; or, in the Trending row only, its type.
    val programBadge: Pair<String, Color>? = if (item.kind == "program") {
        if (item.isAiring == true) "Live" to Color(0xFFC8372D)
        else gameTimeText(item.startDate)?.let { it to Color(0xB80A0C0E) }
    } else {
        null
    }
    val status = item.requestStatus?.takeIf { it != "none" }?.takeIf { discover }
    val typeBadge = if (trending && status == null && item.mediaType != null) {
        if (item.mediaType == "tv") "Series" else "Movie"
    } else {
        null
    }

    // Samsung behaviour: the show's logo sits bottom-left on the card (muted title if it has no logo); the detail
    // line shows below the card only while focused (a fixed slot is reserved so the row doesn't jump).
    Column(Modifier.width(width.dp)) {
        Card(
            onClick = { onItem(item) },
            interactionSource = interaction,
            scale = CardDefaults.scale(focusedScale = 1.04f),
            border = CardDefaults.border(
                focusedBorder = Border(BorderStroke(1.5.dp, Color(0x9EFFFFFF)), shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
            ),
            modifier = modifier.onFocusChanged { if (it.isFocused) onFocused(item) },
        ) {
            Box(Modifier.fillMaxWidth().height(height.dp)) {
                if (art != null) {
                    AsyncImage(model = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                // The discovery rows show no on-card title (the poster already has it).
                if (!discover) {
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xA6000000))))
                            .padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = if (progress != null) 10.dp else 7.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        if (logo != null) {
                            AsyncImage(
                                model = logo,
                                contentDescription = item.title,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.BottomStart,
                                modifier = Modifier.heightIn(max = 22.dp).widthIn(max = (width * 0.74f).dp),
                            )
                        } else {
                            Text(item.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Status, program-time, or type badge, top-left.
                val badgeMax = (width - 12).dp
                when {
                    programBadge != null -> CardBadge(programBadge.first, programBadge.second, badgeMax, Modifier.align(Alignment.TopStart))
                    status != null -> CardBadge(statusLabel(status), statusColor(status), badgeMax, Modifier.align(Alignment.TopStart))
                    typeBadge != null -> CardBadge(typeBadge, Color(0xB80A0C0E), badgeMax, Modifier.align(Alignment.TopStart))
                }

                progress?.let { percent ->
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).background(Color(0x55FFFFFF))) {
                        Box(Modifier.fillMaxWidth((percent / 100.0).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(LobbyColors.accent))
                    }
                }
            }
        }
        // Discovery cards show nothing below (and so pack their rows closer); other cards reserve a detail slot.
        if (!discover) {
            Box(Modifier.fillMaxWidth().height(16.dp).padding(top = 3.dp, start = 2.dp)) {
                if (focused && !sub.isNullOrBlank()) {
                    Text(sub, fontSize = 10.sp, color = LobbyColors.soft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** A small rounded badge in the top-left of a card (status or type), sized like Samsung's .wc .mc-badge. */
@Composable
private fun CardBadge(text: String, background: Color, maxWidth: Dp, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .padding(start = 5.dp, top = 5.dp)
            .widthIn(max = maxWidth)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp))
            .background(background)
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
    )
}

/** A program's start time formatted like the Samsung app ("7:00 pm"), in the device's zone. Null if unparseable. */
private fun gameTimeText(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    val zone = java.time.ZoneId.systemDefault()
    val time = runCatching { java.time.OffsetDateTime.parse(iso).atZoneSameInstant(zone) }.getOrNull()
        ?: runCatching { java.time.Instant.parse(iso).atZone(zone) }.getOrNull()
        ?: runCatching { java.time.LocalDateTime.parse(iso).atZone(zone) }.getOrNull()
        ?: return null
    return time.format(DateTimeFormatter.ofPattern("h:mm a")).lowercase()
}

/** Seerr/library status → label and colour, matching the Samsung app's badge set. */
private fun statusLabel(status: String): String = when (status) {
    "available" -> "Available"
    "partial" -> "Partly available"
    "processing" -> "Processing"
    "requested" -> "Requested"
    else -> status.replaceFirstChar { it.uppercase() }
}

private fun statusColor(status: String): Color = when (status) {
    "available" -> Color(0xEB207848)
    "partial" -> Color(0xEB206082)
    "processing", "requested" -> Color(0xEB785214)
    else -> Color(0xB80A0C0E)
}

@Composable
private fun InputRow(inputs: List<TvInput>, onInput: (TvInput) -> Unit) {
    var active by remember { mutableStateOf(false) }
    val titleColor by animateColorAsState(if (active) LobbyColors.ink else LobbyColors.mute, tween(140), label = "inputsTitle")
    Column(
        Modifier.onFocusChanged { active = it.hasFocus },
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Text("Inputs", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp, color = titleColor, modifier = Modifier.padding(start = ROW_H_PAD))
        // Restore the default horizontal bring-into-view (the rows' LazyColumn provides a pin-to-top spec descendants
        // would otherwise inherit, snapping each focused chip to the left edge).
        CompositionLocalProvider(LocalBringIntoViewSpec provides DefaultBringIntoView) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = ROW_H_PAD, vertical = ROW_V_PAD)) {
                items(inputs, key = { it.id }) { input ->
                    Button(onClick = { onInput(input) }) { Text(input.label, fontSize = 14.sp) }
                }
            }
        }
    }
}

/**
 * Blurs a bitmap in software by shrinking it and scaling it back up with bilinear filtering. Baking the blur into
 * the pixels (rather than Modifier.blur, which only works on API 31+) makes the frosted dock blur on every Android
 * version, including older TV boxes.
 */
private class DownscaleBlur(private val factor: Int = 20) : Transformation {
    override val cacheKey: String = "DownscaleBlur($factor)"
    override suspend fun transform(input: Bitmap, size: CoilSize): Bitmap {
        val w = (input.width / factor).coerceAtLeast(2)
        val h = (input.height / factor).coerceAtLeast(2)
        val small = Bitmap.createScaledBitmap(input, w, h, true)
        val blurred = Bitmap.createScaledBitmap(small, input.width.coerceAtLeast(2), input.height.coerceAtLeast(2), true)
        if (small != blurred) small.recycle()
        return blurred
    }
}

/**
 * The Glass focus selector: a lit, frosted translucent plate. A bright top-lit gradient fades straight down for a
 * glass sheen, capped by a crisp top highlight. No drop shadow (it showed through the translucent plate as a faint
 * box) and the gradient no longer brightens again at the bottom. Shared by the dock apps and, in Glass mode, the rail.
 */
@Composable
internal fun BoxScope.GlassSelector(shape: Shape) {
    Box(
        Modifier.matchParentSize()
            .clip(shape)
            // Bright at the top, fading straight down — a clear glass sheen, no brighter bottom band.
            .background(Brush.verticalGradient(0f to Color(0x66FFFFFF), 0.55f to Color(0x2EFFFFFF), 1f to Color(0x1FFFFFFF)))
            // A crisp bright top highlight.
            .border(1.dp, Brush.verticalGradient(0f to Color(0x80FFFFFF), 0.2f to Color.Transparent), shape),
    )
}

/**
 * The Type focus selector for the dark dock: a flat, even warm-white plate — no top-lit highlight or rim — so it
 * reads as a plain solid fill, clearly different from the Glass selector's lit sheen.
 */
@Composable
internal fun BoxScope.SubtleSelector(shape: Shape) {
    Box(
        Modifier.matchParentSize()
            .clip(shape)
            .background(Color(0x26F6F1E7)),
    )
}

/** The focus selector for a Light background: a dark glass plate lit from above — a soft white sheen over the top
 *  half and a crisp top-edge highlight fading to a darker lower edge — so it reads as a raised 3D surface (like the
 *  Glass selector in dark mode) rather than a flat fill, and stands out against the light app bar and rows. */
@Composable
internal fun BoxScope.LightSelector(shape: Shape) {
    Box(
        Modifier.matchParentSize()
            .clip(shape)
            // Dark glass body, then a white sheen fading down over the top half (the lit face).
            .background(Color(0x401D1A16))
            .background(Brush.verticalGradient(0f to Color(0x3DFFFFFF), 0.5f to Color.Transparent))
            // Crisp light highlight on the top edge; a soft dark edge at the bottom for depth.
            .border(1.dp, Brush.verticalGradient(0f to Color(0x73FFFFFF), 0.25f to Color.Transparent, 1f to Color(0x261D1A16)), shape),
    )
}

/**
 * The app-bar focus glow: a halo feathered evenly outward from a rounded-rect panel (concentric rounded-rect strokes
 * with a quadratic alpha falloff), bounded to `spreadPx`. Shared by the real dock and the settings preview so they
 * match. `peak` is the alpha at the panel edge. `color` is white on dark backgrounds, but must be a dark tone on a
 * light background — a white halo there merges with the near-white bar into one lighter block with a stepped edge.
 */
internal fun DrawScope.drawDockGlow(spreadPx: Float, cornerPx: Float, peak: Float, color: Color = Color.White) {
    val steps = 16
    val stepPx = spreadPx / steps
    for (i in 1..steps) {
        val out = stepPx * i
        val t = i.toFloat() / steps
        drawRoundRect(
            color = color.copy(alpha = peak * (1f - t) * (1f - t)),
            topLeft = Offset(-out, -out),
            size = Size(size.width + 2f * out, size.height + 2f * out),
            cornerRadius = CornerRadius(cornerPx + out),
            style = Stroke(width = stepPx * 2f),
        )
    }
}

/** The app dock: a compact, centred rounded bar of launchable apps pinned at the bottom, like the Samsung app's. */
@Composable
private fun AppDock(
    apps: List<DockApp>,
    onApp: (DockApp) -> Unit,
    firstFocus: FocusRequester,
    glass: Boolean,
    wallpaperUri: String,
    material: String,
    rootSize: IntSize,
    appDisplay: String = "both",
    glowEnabled: Boolean = true,
    glowLevel: String = "medium",
    onMove: (packageName: String, direction: Int) -> Unit = { _, _ -> },
) {
    val list = remember(apps) { apps.distinctBy { it.packageName } }
    val dockScroll = rememberScrollState()
    // Long-press puts a tile into "move mode": left/right then reposition it, centre/back commits. Null when idle.
    var movingPackage by remember { mutableStateOf<String?>(null) }
    // Swallows the long-press's own key-up so releasing it doesn't immediately finalize the move.
    var justEntered by remember { mutableStateOf(false) }
    // A tile that's no longer present (uninstalled, or hidden) can't stay in move mode.
    if (movingPackage != null && list.none { it.packageName == movingPackage }) movingPackage = null
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
    val light = LobbyColors.palette.light
    val context = LocalContext.current
    // A heavily downscaled decode of the wallpaper: scaled back up it reads as a soft blur on EVERY Android
    // version (Modifier.blur only blurs on API 31+), which is what makes the dock look like frosted glass.
    // A fallback blurred fill (used until the aligned slice is ready), baked into the bitmap so it blurs everywhere.
    val blurModel = remember(wallpaperUri) {
        ImageRequest.Builder(context).data(wallpaperUri).transformations(DownscaleBlur(22)).allowHardware(false).build()
    }
    // How frosted each Material is, as a clean Gaussian radius: Clear tint stays sharp, Soft a gentle frost, Frost heavy.
    val blurRadius: Dp = when (material) {
        "tint" -> 1.dp
        "frost" -> 42.dp
        else -> 24.dp
    }
    // The sharp wallpaper copy whose aligned slice is drawn behind the dock for the true "window" look.
    val blurredBmp = if (glass) rememberBlurredWallpaper(wallpaperUri) else null
    var panelPos by remember { mutableStateOf(Offset.Zero) }
    // Samsung tokens: a near-weightless bar whose only edge is a soft top hairline (no prominent outer border or
    // shadow). Over a Photo the glass (above) provides the fill; on a flat Dark/Light background the plate's tone
    // follows the Material so the setting still reads — every variant stays clearly distinct from the background.
    val barFill = when {
        glass -> Color.Transparent
        // Opaque on a light background: a translucent bar lets its own drop shadow show through near the edges, which
        // reads as a darker frame (a nested rectangle) inside the near-cream fill. Opaque tones keep each Material
        // distinct and clearly set the bar off from the background.
        light -> when (material) {
            "frost" -> Color(0xFFF8F9FB)
            "tint" -> Color(0xFFE2E6EC)
            else -> Color(0xFFECEEF0)
        }
        else -> when (material) {
            "frost" -> Color(0xDB2E3340)
            "tint" -> Color(0xCC1B2531)
            else -> Color(0xD3222731)
        }
    }
    val topLine = if (light) Color(0x1F1C1A17) else Color(0x3DFFFFFF)
    val faintRim = if (light) Color(0x0A1C1A17) else Color(0x0AFFFFFF)
    // A white glow around the whole bar whenever focus is anywhere in it, so arriving in the app bar from the rows is
    // obvious. Hand-drawn (see drawBehind below) rather than an elevation shadow, so it's bright and even on every
    // side. This is just the fade-in amount: 0 when idle (nothing drawn), 1 when focused.
    var dockFocused by remember { mutableStateOf(false) }
    val glowAlpha by animateFloatAsState(if (dockFocused) 1f else 0f, label = "dockGlow")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      // A compact coachmark while a tile is lifted, so the long-press gesture is discoverable.
      if (movingPackage != null) {
          Row(
              Modifier
                  .padding(bottom = 8.dp)
                  .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                  .background(if (light) Color(0xF2FFFFFF) else Color(0xF21E2128))
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
          ) {
              Text(
                  "◀ ▶  Move   ·   OK to place   ·   Back to finish",
                  color = if (light) Color(0xE6000000) else LobbyColors.ink,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
              )
          }
      }
    Box(
        Modifier
            // Cap the dock so it shows at most DOCK_MAX_APPS tiles (sized for a 1080p screen); more than that and the
            // tile row scrolls horizontally, bringing an off-screen focused tile into view automatically.
            .widthIn(max = DOCK_MAX_WIDTH)
            .onFocusChanged { dockFocused = it.hasFocus }
            // Keep the resting drop shadow slight on a light background (a 6dp black shadow there reads as a grey ring
            // around the bar). Dark/photo keep the deeper shadow.
            .shadow(if (glass) 16.dp else if (light) 1.dp else 6.dp, shape, clip = false)
            // Focus glow: a hand-drawn halo (see drawDockGlow), fading in when focus enters. On a light background it's
            // drawn dark (a white halo is invisible on the near-white bar) so it reads as a soft shadow-lift; now that
            // the bar is opaque it no longer bleeds a frame inside the bar. Off when the setting is off.
            .drawBehind {
                if (glowEnabled && glowAlpha > 0.01f) {
                    drawDockGlow(16.dp.toPx(), 14.dp.toPx(), glowAlpha * glowPeakAlpha(glowLevel), if (light) Color.Black else Color.White)
                }
            }
            .clip(shape)
            // Mostly a top-lit hairline, fading to almost nothing around the sides — not a full bright rim.
            .border(1.dp, Brush.verticalGradient(0f to topLine, 0.12f to faintRim), shape)
            .then(if (glass) Modifier.onGloballyPositioned { panelPos = it.positionInWindow() } else Modifier),
    ) {
        // Backdrop layer. Over a photo it's the frosted-glass window; otherwise a subtle toned plate.
        if (!glass) {
            Box(Modifier.matchParentSize().clip(shape).background(barFill))
        }
        if (glass) {
            Box(Modifier.matchParentSize().clip(shape)) {
                if (blurredBmp != null && rootSize.width > 0) {
                    // Draw the exact slice of the wallpaper that sits behind the dock, replicating the background's
                    // ContentScale.Crop, then apply a clean Gaussian blur — a true window onto the frosted wallpaper.
                    // Clear tint uses a 0dp radius (no blur): the wallpaper shows through sharp.
                    Canvas(
                        Modifier.matchParentSize()
                            .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius, BlurredEdgeTreatment.Unbounded) else Modifier),
                    ) {
                        val cw = size.width
                        val ch = size.height
                        val sw = rootSize.width.toFloat()
                        val sh = rootSize.height.toFloat()
                        val iw = blurredBmp.width.toFloat()
                        val ih = blurredBmp.height.toFloat()
                        val imageAspect = iw / ih
                        val screenAspect = sw / sh
                        var visW = 1f
                        var visH = 1f
                        var left = 0f
                        var top = 0f
                        if (screenAspect >= imageAspect) { visH = imageAspect / screenAspect; top = (1f - visH) / 2f }
                        else { visW = screenAspect / imageAspect; left = (1f - visW) / 2f }
                        val fx = (panelPos.x / sw).coerceIn(0f, 1f)
                        val fy = (panelPos.y / sh).coerceIn(0f, 1f)
                        val fw = (cw / sw).coerceIn(0f, 1f)
                        val fh = (ch / sh).coerceIn(0f, 1f)
                        val srcL = (left + fx * visW) * iw
                        val srcT = (top + fy * visH) * ih
                        val srcW = (fw * visW * iw).coerceAtLeast(1f)
                        val srcH = (fh * visH * ih).coerceAtLeast(1f)
                        drawImage(
                            image = blurredBmp,
                            srcOffset = IntOffset(srcL.roundToInt(), srcT.roundToInt()),
                            srcSize = IntSize(srcW.roundToInt(), srcH.roundToInt()),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(cw.roundToInt(), ch.roundToInt()),
                        )
                    }
                } else {
                    AsyncImage(
                        model = blurModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                // Material-matched veil over the blurred wallpaper (dark neutral glass, as in the reference). Clear
                // tint stays the most transparent; Soft a medium darkening; Frost the deepest, coolest frost.
                val veil = when (material) {
                    "frost" -> Color(0x52FFFFFF)
                    "tint" -> Color(0x470A0E14)
                    else -> Color(0x730B0D10)
                }
                Box(Modifier.matchParentSize().background(veil))
            }
        }
        Row(
            Modifier
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    // Short fade on whichever edge still has apps scrolled off-screen, so tiles dissolve at the cut.
                    val fade = (36.dp.toPx() / size.width).coerceIn(0f, 0.5f)
                    if (dockScroll.value > 0) {
                        drawRect(Brush.horizontalGradient(0f to Color.Transparent, fade to Color.White), blendMode = BlendMode.DstIn)
                    }
                    if (dockScroll.value < dockScroll.maxValue) {
                        drawRect(Brush.horizontalGradient((1f - fade) to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                    }
                }
                .horizontalScroll(dockScroll)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        list.forEachIndexed { i, app ->
          // key() gives each tile a stable identity, so when the order changes the moving tile keeps its focus and
          // simply slides to its new slot rather than focus jumping to whatever lands in that position. Fully
          // qualified because the short name collides with the KeyEvent.key import used for remote input.
          androidx.compose.runtime.key(app.packageName) {
            val bitmap = remember(app.packageName) { app.icon?.toBitmap(240, 135)?.asImageBitmap() }
            val tileInteraction = remember { MutableInteractionSource() }
            val tileFocused by tileInteraction.collectIsFocusedAsState()
            val tileShape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
            val moving = movingPackage == app.packageName
            Surface(
                onClick = { if (moving) movingPackage = null else onApp(app) },
                onLongClick = { if (moving) { movingPackage = null } else { movingPackage = app.packageName; justEntered = true } },
                interactionSource = tileInteraction,
                shape = ClickableSurfaceDefaults.shape(tileShape),
                colors = ClickableSurfaceDefaults.colors(
                    // The focused plate is drawn as a custom 3D glass selector below, so the surface stays clear.
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = if (moving) 1.12f else 1.09f),
                modifier = Modifier.width(88.dp)
                    .then(if (i == 0) Modifier.focusRequester(firstFocus) else Modifier)
                    // While a tile is being moved, left/right reposition it and centre/back commit; other keys are
                    // swallowed so focus can't wander out of move mode by accident.
                    .onPreviewKeyEvent { ev ->
                        if (!moving) return@onPreviewKeyEvent false
                        when (ev.key) {
                            Key.DirectionLeft -> { if (ev.type == KeyEventType.KeyDown) { justEntered = false; onMove(app.packageName, -1) }; true }
                            Key.DirectionRight -> { if (ev.type == KeyEventType.KeyDown) { justEntered = false; onMove(app.packageName, 1) }; true }
                            Key.DirectionCenter, Key.Enter -> {
                                // The key-up ending the long-press that STARTED move mode must not finalize it: swallow
                                // that first release, then a real button press commits the new position.
                                if (ev.type == KeyEventType.KeyUp) { if (justEntered) justEntered = false else movingPackage = null }
                                true
                            }
                            Key.Back -> { if (ev.type == KeyEventType.KeyUp) movingPackage = null; true }
                            Key.DirectionUp, Key.DirectionDown -> true
                            else -> false
                        }
                    },
            ) {
                // fillMaxWidth (not fillMaxSize): in the wrap-height dock Row, fillMaxSize would stretch the tile to
                // the whole screen. The Column sizes the height; the selector plate matches via matchParentSize.
                Box(
                    Modifier.fillMaxWidth()
                        .then(if (moving) Modifier.border(2.dp, LobbyColors.accent, tileShape) else Modifier),
                ) {
                    if (tileFocused && !moving) {
                        // Follow the Focus style setting (Settings → Focus → Type), same as the rail: Glass uses the
                        // frosted plate; Type uses a solid plate. On a light background both use the dark LightSelector
                        // — the Glass selector's white sheen is invisible on the near-white bar.
                        when {
                            light -> LightSelector(tileShape)
                            LobbyColors.focusStyle == "glass" -> GlassSelector(tileShape)
                            else -> SubtleSelector(tileShape)
                        }
                    }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    // Fill a rounded tile with the banner so the icon's own corners are rounded off.
                    if (appDisplay != "text") {
                        Box(
                            Modifier
                                .width(52.dp)
                                .height(28.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                                .background(Color(0x22000000)),
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = app.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    // Matches Samsung's .wapp-name: SemiBold, soft ink. A soft shadow keeps it legible on bright frost.
                    if (appDisplay != "icons") {
                        Text(
                            app.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LobbyColors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = Shadow(Color(0x99000000), blurRadius = 8f)),
                        )
                    }
                }
                }
            }
          }
        }
        }
        // Scroll affordance: a chevron at each edge of the dock when more apps sit off-screen that way.
        val arrowColor = (if (light) Color(0xCC000000) else LobbyColors.ink).copy(alpha = 0.55f)
        if (dockScroll.value > 0) {
            Text(
                "❮",
                color = arrowColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = Shadow(Color(0x66000000), blurRadius = 6f)),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 9.dp),
            )
        }
        if (dockScroll.value < dockScroll.maxValue) {
            Text(
                "❯",
                color = arrowColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = Shadow(Color(0x66000000), blurRadius = 6f)),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 9.dp),
            )
        }
    }
    }
}

/**
 * The List layout's vertical app list down the left: each app is a focusable row with an icon and/or name,
 * following the App display setting. The focused row shows the same glass selector as the dock.
 */
@Composable
private fun AppList(
    apps: List<DockApp>,
    onApp: (DockApp) -> Unit,
    firstFocus: FocusRequester,
    appDisplay: String,
    onMove: (packageName: String, direction: Int) -> Unit = { _, _ -> },
) {
    val list = remember(apps) { apps.distinctBy { it.packageName } }
    val glass = LobbyColors.photo
    val light = LobbyColors.palette.light
    // Long-press puts a row into "move mode": up/down then reposition it, centre/back commits. Null when idle.
    var movingPackage by remember { mutableStateOf<String?>(null) }
    // Swallows the long-press's own key-up so releasing it doesn't immediately finalize the move.
    var justEntered by remember { mutableStateOf(false) }
    if (movingPackage != null && list.none { it.packageName == movingPackage }) movingPackage = null
    Box(Modifier.width(appListWidth(appDisplay)).fillMaxHeight()) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        items(list, key = { it.packageName }) { app ->
            val i = list.indexOf(app)
            val moving = movingPackage == app.packageName
            val bitmap = remember(app.packageName) { app.icon?.toBitmap(240, 135)?.asImageBitmap() }
            val tileInteraction = remember { MutableInteractionSource() }
            val tileFocused by tileInteraction.collectIsFocusedAsState()
            val rowShape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
            Surface(
                onClick = { if (moving) movingPackage = null else onApp(app) },
                onLongClick = { if (moving) { movingPackage = null } else { movingPackage = app.packageName; justEntered = true } },
                interactionSource = tileInteraction,
                shape = ClickableSurfaceDefaults.shape(rowShape),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = if (moving) 1.06f else 1.03f),
                modifier = Modifier.fillMaxWidth()
                    .then(if (i == 0) Modifier.focusRequester(firstFocus) else Modifier)
                    // While a row is being moved, up/down reposition it and centre/back commit; other keys are
                    // swallowed so focus can't wander out of move mode by accident.
                    .onPreviewKeyEvent { ev ->
                        if (!moving) return@onPreviewKeyEvent false
                        when (ev.key) {
                            Key.DirectionUp -> { if (ev.type == KeyEventType.KeyDown) { justEntered = false; onMove(app.packageName, -1) }; true }
                            Key.DirectionDown -> { if (ev.type == KeyEventType.KeyDown) { justEntered = false; onMove(app.packageName, 1) }; true }
                            Key.DirectionCenter, Key.Enter -> {
                                // The key-up ending the long-press that STARTED move mode must not finalize it: swallow
                                // that first release, then a real button press commits the new position.
                                if (ev.type == KeyEventType.KeyUp) { if (justEntered) justEntered = false else movingPackage = null }
                                true
                            }
                            Key.Back -> { if (ev.type == KeyEventType.KeyUp) movingPackage = null; true }
                            Key.DirectionLeft, Key.DirectionRight -> true
                            else -> false
                        }
                    },
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .then(if (moving) Modifier.border(2.dp, LobbyColors.accent, rowShape) else Modifier),
                ) {
                    if (tileFocused && !moving) {
                        when {
                            light -> LightSelector(rowShape)
                            glass -> GlassSelector(rowShape)
                            else -> SubtleSelector(rowShape)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (appDisplay != "text") {
                            // With no name, the icon grows to fill the row width; with a name it stays a small banner.
                            Box(
                                Modifier
                                    .then(if (appDisplay == "icons") Modifier.fillMaxWidth().height(48.dp) else Modifier.width(52.dp).height(28.dp))
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(9.dp))
                                    .background(Color(0x22000000)),
                            ) {
                                if (bitmap != null) {
                                    Image(bitmap = bitmap, contentDescription = app.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                        if (appDisplay != "icons") {
                            Text(
                                app.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LobbyColors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(shadow = Shadow(Color(0x99000000), blurRadius = 8f)),
                            )
                        }
                    }
                }
            }
        }
    }
      // A compact coachmark while a row is lifted, so the long-press gesture is discoverable.
      if (movingPackage != null) {
          Row(
              Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                  .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                  .background(if (light) Color(0xF2FFFFFF) else Color(0xF21E2128))
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
          ) {
              Text(
                  "▲ ▼  Move   ·   OK to place   ·   Back to finish",
                  color = if (light) Color(0xE6000000) else LobbyColors.ink,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                  textAlign = TextAlign.Center,
              )
          }
      }
    }
}
