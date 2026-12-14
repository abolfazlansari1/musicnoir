package com.noirmusic.app

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class UiActions(
    val navigate: (Route) -> Unit,
    val back: () -> Unit,
    val openPlayer: () -> Unit,
    val menu: (MusicTrack) -> Unit,
    val addToPlaylist: (List<MusicTrack>) -> Unit,
    val showQueue: () -> Unit,
    val showSleep: () -> Unit,
    val showSpeed: () -> Unit,
    val requestPermission: () -> Unit
)

val LocalVm = staticCompositionLocalOf<PlayerViewModel> { error("PlayerViewModel not provided") }
val LocalUi = staticCompositionLocalOf<UiActions> { error("UiActions not provided") }

/** Click with a subtle spring "press" scale. */
@Composable
fun Modifier.bounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .95f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = LocalIndication.current, enabled = enabled, onClick = onClick)
}

@Composable
fun EqBars(color: Color, playing: Boolean, modifier: Modifier = Modifier.size(18.dp)) {
    val t = rememberInfiniteTransition(label = "eqbars")
    val a by t.animateFloat(.25f, 1f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(.35f, 1f, infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by t.animateFloat(.2f, .9f, infiniteRepeatable(tween(660, easing = LinearEasing), RepeatMode.Reverse), label = "c")
    Canvas(modifier) {
        val w = size.width / 5f
        listOf(a, b, c).forEachIndexed { i, h ->
            val hh = size.height * (if (playing) h else .25f)
            drawRoundRect(color, Offset(i * 2 * w, size.height - hh), Size(w, hh), CornerRadius(w / 2))
        }
    }
}

fun Modifier.hairline(shape: androidx.compose.ui.graphics.Shape): Modifier =
    this.border(1.dp, Color.White.copy(alpha = .07f), shape)

@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        t(title), color = N.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = ls(-.5f),
        modifier = modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp)
    )
}

@Composable
fun rememberHaptic(): () -> Unit {
    val vm = LocalVm.current
    val h = LocalHapticFeedback.current
    return remember(vm.haptics, h) { { if (vm.haptics) h.performHapticFeedback(HapticFeedbackType.LongPress) } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: MusicTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int? = null,
    selectable: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val haptic = rememberHaptic()
    val selectedState = remember(track.id, selectable) { derivedStateOf { selectable && vm.selection.any { it.id == track.id } } }
    val selected by selectedState
    val bg by animateColorAsState(
        when { selected -> N.accent.copy(alpha = .24f); isCurrent -> N.accent.copy(alpha = .13f); else -> Color.Transparent }, label = "rowbg"
    )
    Row(
        modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(16.dp)).background(bg)
            .combinedClickable(
                onClick = { if (selectable && vm.selecting) vm.toggleSelect(track) else onClick() },
                onLongClick = if (selectable) ({ haptic(); vm.toggleSelect(track) }) else null
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (index != null) {
            Text(Lang.num(index + 1), color = N.muted, fontSize = 12.sp, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
        }
        Box(Modifier.size(56.dp)) {
            Artwork(track, Modifier.fillMaxSize(), px = 160, corner = 13.dp)
            if (selected) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp)).background(N.accent.copy(alpha = .85f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = N.onAccent, modifier = Modifier.size(26.dp))
                }
            } else if (isCurrent) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp)).background(Color.Black.copy(alpha = .45f)), contentAlignment = Alignment.Center) {
                    EqBars(N.accentSoft, isPlaying, Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = if (isCurrent) N.accent else N.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist}  •  ${formatTime(track.duration)}", color = N.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) trailing() else IconButton(onClick = { ui.menu(track) }) { Icon(Icons.Rounded.MoreVert, t("More"), tint = N.muted) }
    }
}

@Composable
fun SelectionBar(modifier: Modifier = Modifier) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val sel = vm.selection
    Row(
        modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).clip(RoundedCornerShape(22.dp))
            .background(N.panel2).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { vm.clearSelection() }) { Icon(Icons.Rounded.Close, t("Cancel selection"), tint = N.text) }
        Text(tf("%s selected", sel.size), color = N.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        IconButton(onClick = { vm.play(sel, 0, false); vm.clearSelection() }) { Icon(Icons.Rounded.PlayArrow, t("Play"), tint = N.accent) }
        IconButton(onClick = { vm.playNextAll(sel); vm.clearSelection() }) { Icon(Icons.Rounded.PlaylistPlay, t("Play next"), tint = N.text) }
        IconButton(onClick = { vm.addAllToQueue(sel); vm.clearSelection() }) { Icon(Icons.Rounded.AddToQueue, t("Add to queue"), tint = N.text) }
        IconButton(onClick = { ui.addToPlaylist(sel); vm.clearSelection() }) { Icon(Icons.Rounded.PlaylistAdd, t("Add to playlist"), tint = N.text) }
        IconButton(onClick = { vm.favoriteAll(sel); vm.clearSelection() }) { Icon(Icons.Rounded.Favorite, t("Favorite"), tint = N.text) }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(t(title), color = N.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        if (action != null) Text(t(action), color = N.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(6.dp))
    }
}

@Composable
fun ShuffleRow(onShuffle: () -> Unit, subtitle: String? = null, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).bounceClick(onClick = onShuffle).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(Brush.linearGradient(listOf(N.accentSoft, N.accent))),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Shuffle, null, tint = N.onAccent, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(t("Shuffle playback"), color = N.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                if (subtitle != null) Text(subtitle, color = N.muted, fontSize = 12.sp, maxLines = 1)
            }
        }
        trailing?.invoke()
    }
}

/** Compact, wide gradient shortcut card: icon and count on top, label at the bottom, optional faded artwork behind. */
@Composable
fun FeatureCard(title: String, subtitle: String?, icon: ImageVector, base: Color, modifier: Modifier = Modifier, art: MusicTrack? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.height(66.dp).clip(shape)
            .background(Brush.linearGradient(listOf(base, androidx.compose.ui.graphics.lerp(base, Color.Black, .4f))))
            .border(1.dp, Color.White.copy(alpha = .10f), shape)
            .bounceClick(onClick = onClick)
    ) {
        if (art != null) Artwork(art, Modifier.fillMaxSize().graphicsLayer { alpha = .26f }, px = 160, corner = 0.dp)
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.weight(1f))
            if (subtitle != null) Text(Lang.digits(t(subtitle)), color = Color.White.copy(alpha = .75f), fontSize = 11.sp, maxLines = 1)
        }
        Text(t(title), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 9.dp, end = 12.dp))
    }
}

val CardViolet = Color(0xFF7B3FE4)
val CardTeal = Color(0xFF2F9E8F)
val CardAmber = Color(0xFFC8902F)
val CardRose = Color(0xFFD14D72)

@Composable
fun EmptyState(icon: ImageVector = Icons.Rounded.LibraryMusic, title: String, subtitle: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).clip(CircleShape).background(N.panel2), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = N.accent, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(t(title), color = N.text, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(t(subtitle), color = N.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        if (actionLabel != null) {
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = N.accent, contentColor = N.onAccent)) { Text(t(actionLabel), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun NoirChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(if (selected) N.accent else N.panel2, label = "chipbg")
    val fg by animateColorAsState(if (selected) N.onAccent else N.muted, label = "chipfg")
    Box(modifier.clip(RoundedCornerShape(50)).background(bg).bounceClick(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(t(label), color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, t("Back"), tint = N.text) }
        Text(t(title), color = N.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        actions()
    }
}

@Composable
fun FavoriteButton(favorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
    val ring = remember { androidx.compose.animation.core.Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(favorite) {
        if (first) { first = false; return@LaunchedEffect }
        if (favorite) {
            launch { pop.snapTo(.6f); pop.animateTo(1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium)) }
            ring.snapTo(0f); ring.animateTo(1f, tween(520))
        }
    }
    val accent = N.accent
    IconButton(onClick = onClick, modifier = modifier) {
        Canvas(Modifier.size(size * 1.9f)) {
            if (ring.value < 1f) drawCircle(accent.copy(alpha = (1f - ring.value) * .55f), radius = size.toPx() * (.35f + .6f * ring.value), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx() * (1f - ring.value) + .5f))
        }
        AnimatedContent(
            favorite, label = "fav",
            transitionSpec = { (scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) + fadeIn()) togetherWith (scaleOut() + fadeOut()) }
        ) { fav ->
            Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) t("Remove from favorites") else t("Add to favorites"), tint = if (fav) N.accent else N.muted, modifier = Modifier.size(size).graphicsLayer { scaleX = pop.value; scaleY = pop.value })
        }
    }
}

/** Fades and slides an item in once when it first appears; the delay grows with its position so lists cascade in. */
@Composable
fun Modifier.staggerIn(index: Int, maxStagger: Int = 5): Modifier {
    val p = remember { androidx.compose.animation.core.Animatable(if (index < 6) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) { delay(index.coerceAtMost(maxStagger) * 40L); p.animateTo(1f, tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    }
    return this.graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 36.dp.toPx() }
}

@Composable
fun PlayPauseIcon(playing: Boolean, tint: Color, modifier: Modifier = Modifier) {
    AnimatedContent(playing, label = "pp", transitionSpec = { (scaleIn(tween(160)) + fadeIn(tween(160))) togetherWith (scaleOut(tween(120)) + fadeOut(tween(120))) }) { p ->
        Icon(if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (p) t("Pause") else t("Play"), tint = tint, modifier = modifier)
    }
}

@Composable
fun SeekBar(progress: Float, onSeek: (Float) -> Unit, modifier: Modifier = Modifier, color: Color = N.accent) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val seek by rememberUpdatedState(onSeek)
    val shown = if (dragging) dragValue else progress.coerceIn(0f, 1f)
    val thumb by animateDpAsState(if (dragging) 11.dp else 6.dp, spring(Spring.DampingRatioMediumBouncy), label = "thumb")
    val barH by animateDpAsState(if (dragging) 8.dp else 5.dp, label = "barh")
    val halo by animateFloatAsState(if (dragging) 1f else 0f, tween(200), label = "halo")
    val track = N.text.copy(alpha = .16f)
    Canvas(
        modifier.fillMaxWidth().height(34.dp)
            .pointerInput(Unit) { detectTapGestures { o -> seek((o.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragging = true; dragValue = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { seek(dragValue); dragging = false },
                    onDragCancel = { dragging = false }
                ) { change, _ -> dragValue = (change.position.x / size.width).coerceIn(0f, 1f) }
            }
    ) {
        val h = barH.toPx()
        val y = size.height / 2
        drawRoundRect(track, Offset(0f, y - h / 2), Size(size.width, h), CornerRadius(h / 2))
        drawRoundRect(color, Offset(0f, y - h / 2), Size(size.width * shown, h), CornerRadius(h / 2))
        if (halo > 0f) drawCircle(color.copy(alpha = .28f * halo), thumb.toPx() * 2.1f, Offset(size.width * shown, y))
        drawCircle(Color.White, thumb.toPx(), Offset(size.width * shown, y))
    }
}

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return Lang.digits(if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s))
}

fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "-"
    val mb = bytes / 1048576.0
    return Lang.digits(if (mb >= 1) String.format(Locale.US, "%.1f", mb) + " " + t("MB") else String.format(Locale.US, "%.0f", bytes / 1024.0) + " " + t("KB"))
}

fun songCount(n: Int) = if (n == 1) t("1 song") else tf("%s songs", n)

@Composable
fun rememberSmoothFling(): androidx.compose.foundation.gestures.FlingBehavior = androidx.compose.foundation.gestures.ScrollableDefaults.flingBehavior()
