@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
package com.noirmusic.app

import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.requiredSize
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.animateFloat
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: PlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        Lang.init(this)
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            NoirTheme(vm.accent, vm.amoled) { NoirRoot(vm) }
        }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: android.content.Intent?) {
        when (i?.action) {
            android.content.Intent.ACTION_VIEW -> i.data?.let { vm.playExternal(it) }
            ACTION_SHUFFLE_ALL -> { vm.pendingShortcut = "shuffle"; i.action = null }
            ACTION_OPEN_FAVORITES -> { vm.pendingShortcut = "favorites"; i.action = null }
            ACTION_OPEN_SEARCH -> { vm.pendingShortcut = "search"; i.action = null }
            ACTION_OPEN_EQUALIZER -> { vm.pendingShortcut = "equalizer"; i.action = null }
        }
    }

    override fun onStart() { super.onStart(); vm.setForeground(true) }
    override fun onStop() { vm.setForeground(false); super.onStop() }
}

private const val ACTION_SHUFFLE_ALL = "com.noirmusic.app.action.SHUFFLE_ALL"
private const val ACTION_OPEN_FAVORITES = "com.noirmusic.app.action.OPEN_FAVORITES"
private const val ACTION_OPEN_SEARCH = "com.noirmusic.app.action.OPEN_SEARCH"
private const val ACTION_OPEN_EQUALIZER = "com.noirmusic.app.action.OPEN_EQUALIZER"

private data class Nav(val route: Route?, val depth: Int)

@Composable
private fun NoirRoot(vm: PlayerViewModel) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(vm.startTab) }
    var librarySub by rememberSaveable { mutableIntStateOf(0) }
    val stack = remember { mutableStateListOf<Route>() }
    val states = remember { ListStates() }
    var expanded by remember { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var infoTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var editTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var deleteTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var playlistTargets by remember { mutableStateOf<List<MusicTrack>?>(null) }
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }

    // ---- permissions ----
    val audioPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.onPermission(granted)
        if (granted && Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(ctx, audioPermission) == PackageManager.PERMISSION_GRANTED
        vm.onPermission(granted)
        if (!granted) permissionLauncher.launch(audioPermission)
        else if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // ---- delete confirmation from the system ----
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        vm.onDeleteResult(r.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(vm.pendingDelete) {
        vm.pendingDelete?.let { runCatching { deleteLauncher.launch(IntentSenderRequest.Builder(it).build()) } }
    }

    val ui = remember {
        UiActions(
            navigate = { r -> expanded = false; vm.clearSelection(); stack.add(r) },
            back = { vm.clearSelection(); if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) },
            openPlayer = { expanded = true },
            menu = { menuTrack = it },
            addToPlaylist = { playlistTargets = it },
            showQueue = { showQueue = true },
            showSleep = { showSleep = true },
            showSpeed = { showSpeed = true },
            requestPermission = { permissionLauncher.launch(audioPermission) }
        )
    }

    // ---- launcher shortcuts (long-press on the app icon) ----
    LaunchedEffect(vm.pendingShortcut, vm.controllerReady, vm.loading, vm.tracks.size) {
        when (vm.pendingShortcut) {
            null -> {}
            "search" -> { vm.clearShortcut(); expanded = false; stack.clear(); tab = 2 }
            "favorites" -> { vm.clearShortcut(); expanded = false; stack.clear(); tab = 1; stack.add(Route.Favorites) }
            "equalizer" -> { vm.clearShortcut(); expanded = false; stack.clear(); tab = 3; stack.add(Route.Equalizer) }
            "shuffle" -> if (vm.controllerReady && !vm.loading && vm.tracks.isNotEmpty()) {
                vm.clearShortcut(); expanded = false; vm.playShuffled(vm.sortedTracks)
            }
            else -> vm.clearShortcut()
        }
    }

    BackHandler(enabled = expanded) { expanded = false }
    BackHandler(enabled = !expanded && stack.isNotEmpty()) { stack.removeAt(stack.lastIndex) }
    BackHandler(enabled = !expanded && stack.isEmpty() && tab != 0) { tab = 0 }
    BackHandler(enabled = vm.selecting && !expanded) { vm.clearSelection() }

    CompositionLocalProvider(LocalVm provides vm, LocalUi provides ui) {
        SharedTransitionLayout {
        val sts = this
        Box(Modifier.fillMaxSize()) {
            val glow by animateColorAsState(vm.artColor ?: N.accent, tween(900), label = "rootglow")
            Box(Modifier.fillMaxSize().noirBackdrop(glow, .17f))
            val depth by animateFloatAsState(if (expanded) 1f else 0f, tween(420, easing = FastOutSlowInEasing), label = "depth")
            Scaffold(
                modifier = Modifier.graphicsLayer {
                    val s = 1f - .07f * depth
                    scaleX = s; scaleY = s; alpha = 1f - .55f * depth
                    shape = RoundedCornerShape((28 * depth).dp); clip = depth > 0f
                },
                containerColor = Color.Transparent,
                bottomBar = {
                    Column {
                        AnimatedVisibility(visible = vm.selecting, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) { SelectionBar() }
                        AnimatedVisibility(
                            visible = vm.current != null && !vm.selecting,
                            enter = slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it } + fadeIn() + expandVertically(),
                            exit = slideOutVertically { it } + fadeOut() + shrinkVertically()
                        ) {
                            Box(Modifier.fillMaxWidth().height(MiniPlayerHeight)) {
                                FadeHost(visible = !expanded) {
                                    MiniPlayer(onOpen = { expanded = true }, sts = sts, vis = this)
                                }
                            }
                        }
                        NoirNavBar(tab, stack.isEmpty()) { i -> vm.clearSelection(); stack.clear(); tab = i }
                    }
                }
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    AnimatedContent(
                        targetState = Nav(stack.lastOrNull(), stack.size), label = "nav",
                        transitionSpec = {
                            if (targetState.depth >= initialState.depth)
                                (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(260))) togetherWith fadeOut(tween(160))
                            else fadeIn(tween(260)) togetherWith (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(200)))
                        }
                    ) { nav ->
                        if (nav.route == null) {
                            AnimatedContent(
                                tab, label = "tabs",
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { dir * it / 4 } + fadeIn(tween(280, delayMillis = 40)))
                                        .togetherWith(slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -dir * it / 6 } + fadeOut(tween(160)))
                                }
                            ) { t ->
                                when (t) {
                                    0 -> HomeScreen(states.home)
                                    1 -> LibraryScreen(states, librarySub) { librarySub = it }
                                    2 -> SearchScreen(states.search)
                                    else -> SettingsScreen(states.settings)
                                }
                            }
                        } else RouteScreen(nav.route)
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded && vm.current != null,
                enter = fadeIn(tween(300)) + scaleIn(tween(380, easing = FastOutSlowInEasing), initialScale = .96f) + slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it / 14 },
                exit = fadeOut(tween(240)) + scaleOut(tween(300, easing = FastOutSlowInEasing), targetScale = .96f)
            ) { NowPlayingScreen(onClose = { expanded = false }, sts = sts, vis = this) }
        }
        }

        Box(Modifier.fillMaxSize()) { ToastHost(vm, expanded, Modifier.align(Alignment.BottomCenter)) }
        var splashGone by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!splashGone) {
                delay(1500)
                kotlinx.coroutines.withTimeoutOrNull(2500) { snapshotFlow { vm.loading }.first { !it } }
                splashGone = true
            }
        }
        AnimatedVisibility(visible = !splashGone, enter = fadeIn(tween(1)), exit = fadeOut(tween(520)) + scaleOut(tween(520), targetScale = 1.08f)) { SplashOverlay() }
        menuTrack?.let { t ->
            TrackMenuSheet(t, onDismiss = { menuTrack = null }, onInfo = { infoTrack = t }, onDelete = { deleteTrack = t }, onEdit = { editTrack = t })
        }
        infoTrack?.let { InfoDialog(it) { infoTrack = null } }
        editTrack?.let { EditTrackSheet(it) { editTrack = null } }
        deleteTrack?.let { t -> DeleteDialog(t, onConfirm = { vm.requestDelete(t) }, onDismiss = { deleteTrack = null }) }
        playlistTargets?.let { PlaylistPicker(it) { playlistTargets = null } }
        if (showQueue) QueueSheet { showQueue = false }
        if (showSleep) SleepSheet { showSleep = false }
        if (showSpeed) SpeedDialog { showSpeed = false }
    }
}

@Composable
private fun NoirNavBar(selected: Int, onMain: Boolean, onSelect: (Int) -> Unit) {
    val items = listOf(t("Home") to Icons.Rounded.Home, t("Library") to Icons.Rounded.LibraryMusic, t("Search") to Icons.Rounded.Search, t("Settings") to Icons.Rounded.Settings)
    val shape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(64.dp)
                .shadow(22.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(N.panel2.copy(alpha = .96f), N.panel.copy(alpha = .98f))))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .15f), Color.White.copy(alpha = .04f))), shape)
        ) {
            val itemW = maxWidth / items.size
            val x by animateDpAsState(itemW * selected, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow), label = "navx")
            val show by animateFloatAsState(if (onMain) 1f else 0f, tween(220), label = "navshow")
            Box(
                Modifier.offset(x = x).width(itemW).fillMaxHeight().padding(7.dp)
                    .graphicsLayer { alpha = show; scaleX = .92f + .08f * show; scaleY = .92f + .08f * show }
                    .clip(RoundedCornerShape(21.dp)).background(N.accent.copy(alpha = .16f))
                    .border(1.dp, N.accent.copy(alpha = .34f), RoundedCornerShape(21.dp))
            )
            Row(Modifier.fillMaxSize()) {
                items.forEachIndexed { i, (label, icon) ->
                    val sel = onMain && selected == i
                    val tint by animateColorAsState(if (sel) N.accent else N.muted, tween(220), label = "navtint")
                    val lift by animateFloatAsState(if (sel) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "navlift")
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) },
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(icon, label, tint = tint, modifier = Modifier.size(23.dp).graphicsLayer { val k = 1f + .10f * lift; scaleX = k; scaleY = k; translationY = -1.5.dp.toPx() * lift })
                        Text(label, color = tint, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ToastHost(vm: PlayerViewModel, expanded: Boolean, modifier: Modifier) {
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(vm.toast) {
        val t = vm.toast
        if (t != null) { shown = t; delay(2200); vm.clearToast() }
    }
    AnimatedVisibility(
        visible = vm.toast != null, modifier = modifier,
        enter = slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160))
    ) {
        Row(
            Modifier.padding(bottom = if (expanded) 96.dp else 168.dp, start = 24.dp, end = 24.dp)
                .navigationBarsPadding().noirPanel(RoundedCornerShape(50), N.panel2)
                .padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(N.accent))
            Spacer(Modifier.width(10.dp))
            Text(shown, color = N.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun SplashOverlay() {
    val violet = Color(0xFF8A3BFF)
    val magenta = Color(0xFFE06BFF)
    val intro = remember { androidx.compose.animation.core.Animatable(0f) }
    val title = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { intro.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        launch { delay(280); title.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    }
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "splash")
    val spin by inf.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(tween(5600, easing = androidx.compose.animation.core.LinearEasing)), label = "spin")
    val breathe by inf.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "breathe")
    val shimmer by inf.animateFloat(-1f, 2f, androidx.compose.animation.core.infiniteRepeatable(tween(1600, easing = androidx.compose.animation.core.LinearEasing)), label = "shimmer")

    // Starts on the same colour and the same circular artwork as the system splash, so the hand-over is seamless.
    Box(Modifier.fillMaxSize().background(Color(0xFF050208)).pointerInput(Unit) {}, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val a = intro.value
            drawCircle(Brush.radialGradient(listOf(violet.copy(alpha = .22f * a), Color.Transparent), center = Offset(size.width * .08f, size.height * .06f), radius = size.width * .82f), radius = size.width * .82f, center = Offset(size.width * .08f, size.height * .06f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF7B2BFF).copy(alpha = .18f * a), Color.Transparent), center = Offset(size.width * .94f, size.height * .96f), radius = size.width * .86f), radius = size.width * .86f, center = Offset(size.width * .94f, size.height * .96f))
            val halo = (.16f + .12f * breathe) * a
            drawCircle(Brush.radialGradient(listOf(violet.copy(alpha = halo), Color.Transparent), center = center, radius = 182.dp.toPx()), radius = 182.dp.toPx(), center = center)
        }
        // slim orbit ring with a slowly turning gradient arc around the icon
        androidx.compose.foundation.Canvas(Modifier.size(214.dp).graphicsLayer { alpha = intro.value }) {
            val sw = 1.6.dp.toPx()
            drawCircle(Color.White.copy(alpha = .07f), radius = size.minDimension / 2 - sw, center = center, style = Stroke(1.dp.toPx()))
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, violet.copy(alpha = 0f), magenta.copy(alpha = .9f), violet, Color.Transparent), center = center),
                startAngle = spin, sweepAngle = 110f, useCenter = false,
                topLeft = Offset(sw, sw), size = androidx.compose.ui.geometry.Size(size.width - sw * 2, size.height - sw * 2),
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        Image(
            painterResource(R.drawable.ic_splash_icon), null,
            Modifier.size(160.dp).graphicsLayer {
                val k = (.88f + .12f * intro.value) * (1f + .018f * breathe)
                scaleX = k; scaleY = k; alpha = intro.value
            }
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = 182.dp).graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 18f }
        ) {
            Text(t("NOIR MUSIC"), color = Color(0xFFF7F0FF), fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = ls(5f + 7f * (1f - title.value)))
            Spacer(Modifier.height(9.dp))
            Box(Modifier.width(30.dp).height(2.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(violet, magenta))))
            Spacer(Modifier.height(9.dp))
            Text(t("MUSIC PLAYER"), color = Color(0xFFB596E8), fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = ls(5f))
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp).width(120.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(.42f).graphicsLayer { translationX = shimmer * size.width * 2.4f }.background(Brush.horizontalGradient(listOf(Color.Transparent, magenta, Color.Transparent))))
        }
    }
}

@Composable
private fun FadeHost(visible: Boolean, content: @Composable androidx.compose.animation.AnimatedVisibilityScope.() -> Unit) {
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(220)), exit = fadeOut(tween(160)), content = content)
}
