package com.noirmusic.app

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
    val violet = Color(0xFF9B5CFF)
    val pink = Color(0xFFFF5CD2)
    val ink = Color(0xFF06020F)
    val reveal = remember { androidx.compose.animation.core.Animatable(0f) }
    val ring = remember { androidx.compose.animation.core.Animatable(0f) }
    val note = remember { androidx.compose.animation.core.Animatable(0f) }
    val title = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { reveal.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow)) }
        launch { ring.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
        launch { delay(380); note.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
        launch { delay(650); title.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    }
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "splash")
    val spin by inf.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(tween(9000, easing = androidx.compose.animation.core.LinearEasing)), label = "spin")
    val beat by inf.animateFloat(0f, (2 * Math.PI).toFloat(), androidx.compose.animation.core.infiniteRepeatable(tween(1600, easing = androidx.compose.animation.core.LinearEasing)), label = "beat")
    val twinkle by inf.animateFloat(0f, (2 * Math.PI).toFloat(), androidx.compose.animation.core.infiniteRepeatable(tween(3200, easing = androidx.compose.animation.core.LinearEasing)), label = "twinkle")
    val shimmer by inf.animateFloat(-1f, 2f, androidx.compose.animation.core.infiniteRepeatable(tween(1500, easing = androidx.compose.animation.core.LinearEasing)), label = "shimmer")
    val stars = remember { List(26) { Triple(((it * 37) % 100) / 100f, ((it * 61 + 13) % 100) / 100f, (it % 5) * .9f) } }

    Box(Modifier.fillMaxSize().background(ink).pointerInput(Unit) {}, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            // soft violet and pink light pools, like the glass waves in the icon
            drawCircle(Brush.radialGradient(listOf(violet.copy(alpha = .30f), Color.Transparent), center = Offset(size.width * .15f, size.height * .12f), radius = size.width * .85f), radius = size.width * .85f, center = Offset(size.width * .15f, size.height * .12f))
            drawCircle(Brush.radialGradient(listOf(pink.copy(alpha = .22f), Color.Transparent), center = Offset(size.width * .95f, size.height * .92f), radius = size.width * .9f), radius = size.width * .9f, center = Offset(size.width * .95f, size.height * .92f))
            drawCircle(Brush.radialGradient(listOf(violet.copy(alpha = .20f), Color.Transparent), center = Offset(size.width / 2, size.height * .46f), radius = size.width * .8f), radius = size.width * .8f, center = Offset(size.width / 2, size.height * .46f))
            stars.forEach { (fx, fy, ph) ->
                val a = (.35f + .65f * (.5f + .5f * kotlin.math.sin(twinkle + ph))) * reveal.value
                drawCircle(Color.White.copy(alpha = a * .8f), radius = (1.1f + (ph % 1.6f)).dp.toPx(), center = Offset(size.width * fx, size.height * fy))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(300.dp).graphicsLayer { val k = .72f + .28f * reveal.value; scaleX = k; scaleY = k; alpha = reveal.value.coerceIn(0f, 1f) }, contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val c = center
                    val r = size.minDimension * .40f
                    // neon glow behind the ring
                    drawCircle(Brush.radialGradient(listOf(pink.copy(alpha = .30f), violet.copy(alpha = .16f), Color.Transparent), center = c, radius = r * 1.55f), radius = r * 1.55f, center = c)
                    // vinyl disc with grooves, slowly turning
                    rotate(spin, c) {
                        drawCircle(Brush.radialGradient(listOf(Color(0xFF1C0838), Color(0xFF07020F)), center = c, radius = r), radius = r, center = c)
                        var g = r * .36f
                        while (g < r * .97f) { drawCircle(Color.White.copy(alpha = .05f), radius = g, center = c, style = Stroke(.8.dp.toPx())); g += 3.4.dp.toPx() }
                        drawArc(Brush.sweepGradient(listOf(Color.Transparent, violet.copy(alpha = .38f), Color.Transparent, Color.Transparent, pink.copy(alpha = .22f), Color.Transparent), center = c), startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = Offset(c.x - r * .98f, c.y - r * .98f), size = androidx.compose.ui.geometry.Size(r * 1.96f, r * 1.96f), style = Stroke(r * .62f))
                    }
                    // glowing neon ring that draws itself
                    val sw = 4.dp.toPx()
                    val ringBrush = Brush.sweepGradient(listOf(violet, pink, violet, Color(0xFFC9A0FF), violet), center = c)
                    drawCircle(ringBrush, radius = r, center = c, alpha = .25f * ring.value, style = Stroke(sw * 3.2f))
                    drawArc(ringBrush, startAngle = -90f, sweepAngle = 360f * ring.value, useCenter = false, topLeft = Offset(c.x - r, c.y - r), size = androidx.compose.ui.geometry.Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round))
                    // waveform bars either side of the note
                    val bars = 11
                    for (side in listOf(-1, 1)) for (i in 0 until bars) {
                        val d = (i + 1) / bars.toFloat()
                        val env = (1f - d * .55f) * (.35f + .65f * kotlin.math.abs(kotlin.math.sin(beat * 1.0f + i * .7f + if (side > 0) 1.3f else 0f)))
                        val h = r * .62f * env * note.value
                        val x = c.x + side * (r * .24f + d * r * .98f)
                        drawLine(Brush.horizontalGradient(listOf(violet, pink), startX = c.x - r, endX = c.x + r), Offset(x, c.y - h / 2), Offset(x, c.y + h / 2), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round, alpha = .85f - d * .35f)
                    }
                }
                val noteScale = note.value
                Icon(
                    Icons.Rounded.MusicNote, null, tint = Color.White,
                    modifier = Modifier.size(112.dp)
                        .graphicsLayer { scaleX = noteScale; scaleY = noteScale; alpha = noteScale.coerceIn(0f, 1f); compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                        .drawWithContent { drawContent(); drawRect(Brush.linearGradient(listOf(Color(0xFFEAD6FF), violet, pink), start = Offset(0f, 0f), end = Offset(size.width, size.height)), blendMode = androidx.compose.ui.graphics.BlendMode.SrcIn) }
                )
            }
            Spacer(Modifier.height(26.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 20f }) {
                Text("NOIR", color = Color(0xFFF7F0FF), fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = (9 + 12 * (1f - title.value)).sp)
                Text("MUSIC PLAYER", color = Color(0xFFB596E8), fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 6.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp).width(110.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(.4f).graphicsLayer { translationX = shimmer * size.width * 2.5f }.background(Brush.horizontalGradient(listOf(Color.Transparent, pink, Color.Transparent))))
        }
    }
}
