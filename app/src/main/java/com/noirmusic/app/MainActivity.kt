package com.noirmusic.app

import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.requiredSize
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.rounded.MusicNote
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
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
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
        if (i?.action == android.content.Intent.ACTION_VIEW) i.data?.let { vm.playExternal(it) }
    }

    override fun onStart() { super.onStart(); vm.setForeground(true) }
    override fun onStop() { vm.setForeground(false); super.onStop() }
}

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

    BackHandler(enabled = expanded) { expanded = false }
    BackHandler(enabled = !expanded && stack.isNotEmpty()) { stack.removeAt(stack.lastIndex) }
    BackHandler(enabled = !expanded && stack.isEmpty() && tab != 0) { tab = 0 }
    BackHandler(enabled = vm.selecting && !expanded) { vm.clearSelection() }

    CompositionLocalProvider(LocalVm provides vm, LocalUi provides ui) {
        Box(Modifier.fillMaxSize().background(N.bg)) {
            val glow by animateColorAsState(vm.artColor ?: N.accent, tween(900), label = "rootglow")
            Box(Modifier.fillMaxWidth().height(340.dp).background(Brush.verticalGradient(listOf(glow.copy(alpha = .26f), Color.Transparent))))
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
                        ) { MiniPlayer(onOpen = { expanded = true }) }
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
                enter = slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(320, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(250))
            ) { NowPlayingScreen(onClose = { expanded = false }) }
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
            TrackMenuSheet(t, onDismiss = { menuTrack = null }, onInfo = { infoTrack = t }, onDelete = { deleteTrack = t })
        }
        infoTrack?.let { InfoDialog(it) { infoTrack = null } }
        deleteTrack?.let { t -> DeleteDialog(t, onConfirm = { vm.requestDelete(t) }, onDismiss = { deleteTrack = null }) }
        playlistTargets?.let { PlaylistPicker(it) { playlistTargets = null } }
        if (showQueue) QueueSheet { showQueue = false }
        if (showSleep) SleepSheet { showSleep = false }
        if (showSpeed) SpeedDialog { showSpeed = false }
    }
}

@Composable
private fun NoirNavBar(selected: Int, onMain: Boolean, onSelect: (Int) -> Unit) {
    val items = listOf("Home" to Icons.Rounded.Home, "Library" to Icons.Rounded.LibraryMusic, "Search" to Icons.Rounded.Search, "Settings" to Icons.Rounded.Settings)
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 10.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(66.dp)
                .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape).background(N.panel).border(1.dp, Color.White.copy(alpha = .08f), shape)
        ) {
            val itemW = maxWidth / items.size
            val x by animateDpAsState(itemW * selected, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow), label = "navx")
            val show by animateFloatAsState(if (onMain) 1f else 0f, tween(220), label = "navshow")
            Box(
                Modifier.offset(x = x).width(itemW).fillMaxHeight().padding(6.dp)
                    .graphicsLayer { alpha = show; scaleX = .9f + .1f * show; scaleY = .9f + .1f * show }
                    .clip(RoundedCornerShape(26.dp)).background(N.accent.copy(alpha = .18f))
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
                        Icon(icon, label, tint = tint, modifier = Modifier.size(24.dp).graphicsLayer { val k = 1f + .14f * lift; scaleX = k; scaleY = k; translationY = -2.dp.toPx() * lift })
                        Text(label, color = tint, fontSize = 11.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, modifier = Modifier.padding(top = 3.dp))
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
        Box(
            Modifier.padding(bottom = if (expanded) 96.dp else 168.dp, start = 24.dp, end = 24.dp)
                .navigationBarsPadding()
                .clip(RoundedCornerShape(50)).background(N.panel2).hairline(RoundedCornerShape(50))
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) { Text(shown, color = N.text, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
    }
}

@Composable
private fun SplashOverlay() {
    val accent = N.accent
    val soft = N.accentSoft
    val rose = Color(0xFFFF7AB6)
    val sweep = remember { androidx.compose.animation.core.Animatable(0f) }
    val appear = remember { androidx.compose.animation.core.Animatable(0f) }
    val note = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { sweep.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
        launch { delay(250); note.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
        launch { delay(450); appear.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    }
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "splash")
    val ripple by inf.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(2400, easing = androidx.compose.animation.core.LinearEasing)), label = "ripple")
    val shimmer by inf.animateFloat(-1f, 2f, androidx.compose.animation.core.infiniteRepeatable(tween(1500, easing = androidx.compose.animation.core.LinearEasing)), label = "shimmer")
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B0A12))
            .background(Brush.radialGradient(listOf(accent.copy(alpha = .22f), Color.Transparent), center = androidx.compose.ui.geometry.Offset.Unspecified, radius = 900f))
            .pointerInput(Unit) {},
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.requiredSize(360.dp)) {
                for (k in 0..2) {
                    val p = (ripple + k / 3f) % 1f
                    drawCircle(accent.copy(alpha = (1f - p) * .28f), radius = (62.dp.toPx()) + p * 110.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
                }
            }
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val stroke = 4.dp.toPx()
                    drawCircle(Color.White.copy(alpha = .06f), radius = size.minDimension / 2 - stroke, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                    drawArc(
                        brush = Brush.sweepGradient(listOf(soft, accent, rose, soft)),
                        startAngle = -90f, sweepAngle = 360f * sweep.value, useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(stroke, stroke),
                        size = androidx.compose.ui.geometry.Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }
                Icon(Icons.Rounded.MusicNote, null, tint = soft, modifier = Modifier.size(60.dp).graphicsLayer { scaleX = note.value; scaleY = note.value; alpha = note.value.coerceIn(0f, 1f) })
            }
            Spacer(Modifier.height(34.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 18f }) {
                Text("NOIR", color = Color(0xFFF7F4FB), fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = (8 + 10 * (1f - appear.value)).sp)
                Text("MUSIC PLAYER", color = Color(0xFF9A91AA), fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 6.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp).width(110.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = .09f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(.4f).graphicsLayer { translationX = shimmer * size.width * 2.5f }.background(Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.Transparent))))
        }
    }
}
