@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
package com.noirmusic.app

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.border
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
private fun Modifier.dragToDismiss(offsetY: Animatable<Float, AnimationVector1D>, onClose: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val close by rememberUpdatedState(onClose)
    return pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragEnd = { if (offsetY.value > 260f) close() else scope.launch { offsetY.animateTo(0f, spring()) } },
            onDragCancel = { scope.launch { offsetY.animateTo(0f, spring()) } }
        ) { change, dy ->
            change.consume()
            scope.launch { offsetY.snapTo((offsetY.value + dy).coerceAtLeast(0f)) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(onClose: () -> Unit, sts: SharedTransitionScope? = null, vis: AnimatedVisibilityScope? = null) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val track = vm.current
    if (track == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val view = LocalView.current
    DisposableEffect(vm.keepScreenOn) {
        view.keepScreenOn = vm.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    val haptic = rememberHaptic()
    val offsetY = remember { Animatable(0f) }
    var showLyrics by remember { mutableStateOf(false) }
    val tint by animateColorAsState(vm.artColor ?: N.accent.copy(alpha = .45f), tween(700), label = "tint")
    val sleepActive by SleepTimer.remainingSec.collectAsState()
    val endOfTrack by SleepTimer.endOfTrack.collectAsState()

    Box(
        Modifier.fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .background(N.bg)
            .background(Brush.verticalGradient(colorStops = arrayOf(0f to tint, .85f to N.bg)))
    ) {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            Artwork(track, Modifier.fillMaxSize().graphicsLayer { alpha = .55f }.blur(80.dp), px = 128, corner = 0.dp)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(colorStops = arrayOf(0f to Color.Black.copy(alpha = .10f), .5f to N.bg.copy(alpha = .45f), .9f to N.bg.copy(alpha = .94f)))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().dragToDismiss(offsetY, onClose), verticalAlignment = Alignment.CenterVertically) {
                NoirIconButton(Icons.Rounded.KeyboardArrowDown, "Close player", onClose, size = 42.dp, iconSize = 24.dp, tint = N.text)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Eyebrow("NOW PLAYING", color = N.text.copy(alpha = .82f))
                    if (vm.queue.isNotEmpty()) Text(tf("%s of %s", vm.queueIndex + 1, vm.queue.size), color = N.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                }
                NoirIconButton(Icons.Rounded.MoreVert, "More", { ui.menu(track) }, size = 42.dp, iconSize = 20.dp, tint = N.text)
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
                val side = if (maxWidth < maxHeight) maxWidth else maxHeight
                AnimatedContent(showLyrics, label = "artlyrics", transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) }) { lyricsMode ->
                    if (lyricsMode) LyricsView(track) else ArtworkPager(side, Modifier.dragToDismiss(offsetY, onClose), sts, vis)
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(track, label = "titles", modifier = Modifier.weight(1f), transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }) { t ->
                    Column {
                        Text(t.title, color = N.text, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = ls(-.5f), maxLines = 1, modifier = Modifier.basicMarquee())
                        Text(t.artist, color = N.accentSoft, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(6.dp)).clickable { onClose(); ui.navigate(Route.Artist(t.artist)) }.basicMarquee())
                    }
                }
                Spacer(Modifier.width(6.dp))
                FavoriteButton(vm.isFavorite(track.id), { vm.toggleFavorite(track) }, size = 28.dp)
            }

            SeekSection()

            Ltr { Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                ControlIcon(Icons.Rounded.Shuffle, "Shuffle", vm.shuffle) { vm.toggleShuffle() }
                Box(
                    Modifier.size(50.dp).clip(CircleShape).background(Color.White.copy(alpha = .07f)).border(1.dp, Color.White.copy(alpha = .10f), CircleShape)
                        .bounceClick { vm.previous() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.SkipPrevious, t("Previous"), tint = N.text, modifier = Modifier.size(28.dp)) }
                Box(
                    Modifier.size(78.dp).shadow(24.dp, CircleShape, ambientColor = N.accent, spotColor = N.accent).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(N.accentSoft, N.accent, androidx.compose.ui.graphics.lerp(N.accent, Color(0xFFFF5CD2), .42f))))
                        .bounceClick { haptic(); vm.togglePlay() },
                    contentAlignment = Alignment.Center
                ) { PlayPauseIcon(vm.isPlaying, N.onAccent, Modifier.size(40.dp)) }
                Box(
                    Modifier.size(50.dp).clip(CircleShape).background(Color.White.copy(alpha = .07f)).border(1.dp, Color.White.copy(alpha = .10f), CircleShape)
                        .bounceClick { vm.next() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.SkipNext, t("Next"), tint = N.text, modifier = Modifier.size(28.dp)) }
                ControlIcon(if (vm.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Repeat", vm.repeat != Player.REPEAT_MODE_OFF) { vm.cycleRepeat() }
            } }

            vm.upNext?.let { nx ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp).noirPanel(RoundedCornerShape(20.dp), N.panel2, .62f)
                        .clickable { ui.showQueue() }.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Artwork(nx, Modifier.size(40.dp), px = 96, corner = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Eyebrow("UP NEXT", color = N.accentSoft)
                        Text("${nx.title}  ·  ${nx.artist}", color = N.text.copy(alpha = .92f), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
                    }
                    Icon(Icons.Rounded.QueueMusic, null, tint = N.muted, modifier = Modifier.padding(horizontal = 6.dp).size(20.dp))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp).noirPanel(RoundedCornerShape(26.dp), N.panel2, .55f).padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
            ) {
                DockIcon(Icons.Rounded.Lyrics, "Lyrics", showLyrics) { showLyrics = !showLyrics }
                DockIcon(Icons.Rounded.Speed, "Speed and pitch", vm.speed != 1f || vm.pitch != 1f) { ui.showSpeed() }
                DockIcon(Icons.Rounded.Timer, "Sleep timer", sleepActive > 0 || endOfTrack) { ui.showSleep() }
                DockIcon(Icons.Rounded.Equalizer, "Equalizer", false) { ui.navigate(Route.Equalizer) }
                DockIcon(Icons.Rounded.QueueMusic, "Queue", false) { ui.showQueue() }
            }
        }
    }
}

@Composable
private fun ControlIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) N.accent else N.text.copy(alpha = .62f), label = "ctl")
    Column(Modifier.clip(RoundedCornerShape(14.dp)).bounceClick(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, t(desc), tint = tint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(4.dp))
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (active) N.accent else Color.Transparent))
    }
}

@Composable
private fun DockIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) N.accent else N.text.copy(alpha = .68f), label = "dock")
    Column(Modifier.clip(RoundedCornerShape(16.dp)).bounceClick(onClick = onClick).padding(horizontal = 13.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, t(desc), tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(5.dp))
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (active) N.accent else Color.Transparent))
    }
}

@Composable
private fun SeekSection() { Ltr { SeekSectionInner() } }

@Composable
private fun SeekSectionInner() {
    val vm = LocalVm.current
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        SeekBar(progress = if (vm.duration > 0) vm.position.toFloat() / vm.duration else 0f, onSeek = { vm.seekFraction(it) }, color = N.accent)
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(formatTime(vm.position), color = N.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(formatTime(vm.duration), color = N.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
}

@Composable
private fun ArtworkPager(side: androidx.compose.ui.unit.Dp, modifier: Modifier, sts: SharedTransitionScope?, vis: AnimatedVisibilityScope?) {
    val vm = LocalVm.current
    val queue = vm.queue
    val pager = rememberPagerState(initialPage = vm.queueIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))) { queue.size }
    var userSwiped by remember { mutableStateOf(false) }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) userSwiped = true }
    LaunchedEffect(vm.queueIndex, queue.size) {
        val i = vm.queueIndex
        if (i in 0 until queue.size && pager.currentPage != i && !pager.isScrollInProgress) pager.animateScrollToPage(i)
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { p ->
            if (userSwiped) {
                userSwiped = false
                if (p != vm.queueIndex && p in 0 until vm.queue.size) vm.skipTo(p)
            }
        }
    }
    val scale by animateFloatAsState(if (vm.isPlaying) 1f else .86f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "artscale")
    HorizontalPager(pager, modifier.fillMaxSize(), pageSpacing = 12.dp, beyondViewportPageCount = 1) { page ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Artwork(
                queue.getOrNull(page),
                (if (page == vm.queueIndex) Modifier.coverShared(sts, vis, 30.dp) else Modifier).size(side).graphicsLayer { scaleX = scale; scaleY = scale }.shadow(32.dp, RoundedCornerShape(30.dp), clip = false, ambientColor = vm.artColor ?: Color.Black, spotColor = vm.artColor ?: Color.Black),
                px = 720, corner = 30.dp
            )
        }
    }
}

@Composable
private fun LyricsView(track: MusicTrack) {
    val vm = LocalVm.current
    LaunchedEffect(track.id) { vm.loadLyrics(track) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importLyrics(track, uri) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val s = vm.lyrics) {
            LyricsState.Idle, LyricsState.Loading -> CircularProgressIndicator(color = N.accent)
            is LyricsState.Message -> Column(Modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(N.accent.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lyrics, null, tint = N.accent, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(s.text, color = N.text.copy(alpha = .86f), fontSize = 15.sp, lineHeight = 23.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                PillButton("Try again", { vm.loadLyrics(track, true) })
                Spacer(Modifier.height(6.dp))
                Text(
                    t("Import .lrc or .txt file"), color = N.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { picker.launch(arrayOf("*/*")) }.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
            is LyricsState.Loaded -> LyricsList(s) { picker.launch(arrayOf("*/*")) }
        }
    }
}

@Composable
private fun LyricsList(s: LyricsState.Loaded, onImport: () -> Unit) {
    val vm = LocalVm.current
    val listState = rememberLazyListState()
    val position = vm.position
    val active = if (s.synced) s.lines.indexOfLast { it.timeMs <= position + 300 } else -1
    LaunchedEffect(active) {
        if (active >= 0) listState.animateScrollToItem(active, -(listState.layoutInfo.viewportSize.height / 3))
    }
    LazyColumn(Modifier.fillMaxSize(), flingBehavior = rememberSmoothFling(), state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 90.dp)) {
        itemsIndexed(s.lines) { i, line ->
            val isActive = i == active
            val color by animateColorAsState(if (!s.synced || isActive) N.text else N.text.copy(alpha = .34f), tween(250), label = "lc")
            val sc by animateFloatAsState(if (isActive) 1.05f else 1f, spring(stiffness = Spring.StiffnessLow), label = "ls")
            Text(
                line.text.ifBlank { "♪" }, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .then(if (s.synced) Modifier.clickable { vm.seekTo(line.timeMs) } else Modifier)
                    .padding(vertical = 8.dp, horizontal = 2.dp)
                    .graphicsLayer { scaleX = sc; scaleY = sc; transformOrigin = TransformOrigin(0f, .5f) }
            )
        }
        item {
            Column(Modifier.padding(top = 16.dp)) {
                Text(if (s.synced) tf("Synced lyrics • tap a line to jump • %s", s.source) else tf("Plain lyrics • %s", s.source), color = N.muted, fontSize = 11.sp)
                Text(t("Import a different lyrics file"), color = N.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onImport).padding(vertical = 8.dp))
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.coverShared(sts: SharedTransitionScope?, vis: AnimatedVisibilityScope?, corner: androidx.compose.ui.unit.Dp): Modifier {
    if (sts == null || vis == null) return this
    return with(sts) {
        this@coverShared.sharedElement(
            rememberSharedContentState("noir-cover"), vis,
            boundsTransform = { _, _ -> spring(dampingRatio = .82f, stiffness = 380f) },
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(corner))
        )
    }
}

private fun Modifier.fadeRightEdge(width: androidx.compose.ui.unit.Dp = 16.dp): Modifier =
    graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val f = (width.toPx() / size.width).coerceIn(0f, .4f)
            drawRect(
                Brush.horizontalGradient(0f to Color.Black, (1f - f) to Color.Black, 1f to Color.Transparent),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
            )
        }

val MiniPlayerHeight = 84.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MiniPlayer(onOpen: () -> Unit, sts: SharedTransitionScope? = null, vis: AnimatedVisibilityScope? = null) {
    val vm = LocalVm.current
    val track = vm.current ?: return
    val haptic = rememberHaptic()
    val tint by animateColorAsState(vm.artColor ?: N.panel2, tween(600), label = "minitint")
    val x = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    var dir by remember { mutableIntStateOf(1) }
    val coverScale by animateFloatAsState(if (vm.isPlaying) 1f else .92f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "minicover")
    val shape = RoundedCornerShape(30.dp)
    val accent = N.accent
    val accentSoft = N.accentSoft

    Box(Modifier.fillMaxWidth().height(MiniPlayerHeight).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Box(
            Modifier.fillMaxSize()
                .offset { IntOffset(x.value.roundToInt(), lift.value.roundToInt()) }
                .graphicsLayer { alpha = 1f - (kotlin.math.abs(x.value) / 700f).coerceIn(0f, .5f) }
                .shadow(18.dp, shape, ambientColor = tint, spotColor = tint)
                .clip(shape).background(N.panel2)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dx = 0f; dy = 0f },
                        onDragEnd = {
                            val horizontal = kotlin.math.abs(dx) > kotlin.math.abs(dy)
                            val s = if (Lang.isFa) -dx else dx
                            if (horizontal && s > 140f) { dir = -1; vm.previous() }
                            else if (horizontal && s < -140f) { dir = 1; vm.next() }
                            else if (!horizontal && dy < -60f) onOpen()
                            scope.launch { x.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
                            scope.launch { lift.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
                        },
                        onDragCancel = {
                            scope.launch { x.animateTo(0f) }
                            scope.launch { lift.animateTo(0f) }
                        }
                    ) { change, amount ->
                        change.consume(); dx += amount.x; dy += amount.y
                        if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) scope.launch { x.snapTo(x.value + amount.x * .6f) }
                        else scope.launch { lift.snapTo((lift.value + amount.y * .5f).coerceIn(-48f, 0f)) }
                    }
                }
                .clickable(onClick = onOpen)
        ) {
            // blurred cover backdrop
            Crossfade(track, animationSpec = tween(500), modifier = Modifier.fillMaxSize(), label = "miniback") { t ->
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    Artwork(t, Modifier.fillMaxSize().graphicsLayer { alpha = .6f; scaleX = 1.4f; scaleY = 1.4f }.blur(28.dp), px = 64, corner = 0.dp)
                }
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        listOf(
                            androidx.compose.ui.graphics.lerp(tint, N.bg, .35f).copy(alpha = .72f),
                            androidx.compose.ui.graphics.lerp(tint, N.bg, .70f).copy(alpha = .88f)
                        )
                    )
                )
            )
            Box(Modifier.fillMaxSize().border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .22f), Color.White.copy(alpha = .04f))), shape))

            Row(Modifier.fillMaxSize().padding(start = 8.dp, end = 10.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.coverShared(sts, vis, 16.dp).size(50.dp)
                        .graphicsLayer { scaleX = coverScale; scaleY = coverScale }
                        .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = tint, spotColor = tint)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Artwork(track, Modifier.fillMaxSize(), px = 160, corner = 16.dp)
                }
                Spacer(Modifier.width(12.dp))
                AnimatedContent(
                    track, label = "minititle", modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(tween(260)) + slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { dir * it / 5 }) togetherWith
                            (fadeOut(tween(140)) + slideOutHorizontally(tween(240)) { -dir * it / 6 })
                    }
                ) { t ->
                    Column(Modifier.fadeRightEdge()) {
                        Text(t.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, modifier = Modifier.basicMarquee(initialDelayMillis = 1800))
                        Text(t.artist, color = Color.White.copy(alpha = .66f), fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 1.dp).basicMarquee(initialDelayMillis = 2400))
                    }
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(44.dp)
                        .shadow(12.dp, CircleShape, ambientColor = accent, spotColor = accent)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(accentSoft, accent)))
                        .bounceClick { haptic(); vm.togglePlay() },
                    contentAlignment = Alignment.Center
                ) { PlayPauseIcon(vm.isPlaying, N.onAccent, Modifier.size(22.dp)) }
                Box(
                    Modifier.size(40.dp).clip(CircleShape).bounceClick { dir = 1; vm.next() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.SkipNext, t("Next"), tint = Color.White.copy(alpha = .92f), modifier = Modifier.size(26.dp)) }
            }

            // thin progress line along the bottom edge
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(10.dp).padding(horizontal = 26.dp)
                    .drawBehind {
                        val h = 2.5.dp.toPx()
                        val y = size.height - h - 3.dp.toPx()
                        val r = androidx.compose.ui.geometry.CornerRadius(h / 2)
                        drawRoundRect(Color.White.copy(alpha = .14f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, h), r)
                        val p = if (vm.duration > 0) (vm.position.toFloat() / vm.duration).coerceIn(0f, 1f) else 0f
                        if (p > 0f) {
                            drawRoundRect(
                                Brush.horizontalGradient(listOf(accentSoft, accent), 0f, size.width),
                                androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(size.width * p, h), r
                            )
                            drawCircle(Color.White, h * .9f, androidx.compose.ui.geometry.Offset(size.width * p, y + h / 2))
                        }
                    }
            )
        }
    }
}
