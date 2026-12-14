package com.noirmusic.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Calendar

class ListStates {
    val home = LazyListState()
    val songs = LazyListState()
    val albums = LazyGridState()
    val artists = LazyListState()
    val folders = LazyListState()
    val playlists = LazyListState()
    val search = LazyListState()
    val settings = LazyListState()
}

// ============================ HOME ============================

@Composable
fun HomeScreen(state: LazyListState) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when { hour < 5 -> t("Good night"); hour < 12 -> t("Good morning"); hour < 18 -> t("Good afternoon"); else -> t("Good evening") }
    val currentId = vm.current?.id
    LazyColumn(flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("NOIR MUSIC")
                    Spacer(Modifier.height(5.dp))
                    DisplayTitle(greeting, size = 32.sp)
                    if (vm.tracks.isNotEmpty()) {
                        Text(tf("%s songs • %s artists", vm.tracks.size, vm.artists.size), color = N.muted, fontSize = 12.5.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                NoirIconButton(Icons.Rounded.Equalizer, "Equalizer", { ui.navigate(Route.Equalizer) }, size = 42.dp, iconSize = 20.dp, tint = N.accent)
            }
        }
        if (!vm.permissionGranted) {
            item { EmptyState(title = "Music access required", subtitle = "Allow audio access so Noir Music can find the songs on this device.", actionLabel = "Allow access", onAction = ui.requestPermission) }
            return@LazyColumn
        }
        if (vm.loading && vm.tracks.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(60.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = N.accent, strokeWidth = 2.5.dp) } }
            return@LazyColumn
        }
        if (vm.tracks.isEmpty()) {
            item { EmptyState(title = "No music found", subtitle = "Add songs to this device, or lower the minimum duration in Settings.", actionLabel = "Rescan", onAction = { vm.loadLibrary() }) }
            return@LazyColumn
        }
        item { HeroCard() }
        item {
            val actions = buildList<@Composable (Modifier) -> Unit> {
                add { m -> QuickAction("Shuffle all", songCount(vm.tracks.size), Icons.Rounded.Shuffle, true, m) { vm.playShuffled(vm.sortedTracks) } }
                if (vm.favoriteTracks.isNotEmpty()) add { m -> QuickAction("Favorites", songCount(vm.favoriteTracks.size), Icons.Rounded.Favorite, false, m) { ui.navigate(Route.Favorites) } }
                if (vm.recentTracks.isNotEmpty()) add { m -> QuickAction("Recently played", songCount(vm.recentTracks.size), Icons.Rounded.History, false, m) { ui.navigate(Route.Recent) } }
                if (vm.mostPlayed.isNotEmpty()) add { m -> QuickAction("Most played", songCount(vm.mostPlayed.size), Icons.Rounded.TrendingUp, false, m) { ui.navigate(Route.MostPlayed) } }
            }
            Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { tile -> tile(Modifier.weight(1f)) }
                        if (rowItems.size == 1 && actions.size > 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (vm.playlists.isNotEmpty()) {
            item { SectionHeader("Your playlists", action = "See all") { ui.navigate(Route.Playlists) } }
            item {
                LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(vm.playlists.keys.toList(), key = { "pl$it" }) { name ->
                        val list = vm.playlistTracks(name)
                        Column(Modifier.width(136.dp).bounceClick { ui.navigate(Route.Playlist(name)) }) {
                            PlaylistCover(name, list.firstOrNull(), Modifier.size(136.dp), px = 420, corner = 22.dp)
                            Spacer(Modifier.height(9.dp))
                            Text(name, color = N.text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(songCount(list.size), color = N.muted, fontSize = 11.5.sp, maxLines = 1, modifier = Modifier.padding(top = 1.dp))
                        }
                    }
                }
            }
        }
        if (vm.recentTracks.isNotEmpty()) {
            item { SectionHeader("Jump back in", action = "See all") { ui.navigate(Route.Recent) } }
            item {
                val list = vm.recentTracks.take(15)
                LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(list, key = { _, t -> "r${t.id}" }) { i, t -> Box(Modifier.staggerIn(i)) { TrackCard(t, t.id == currentId) { vm.play(list, i) } } }
                }
            }
        }
        item { SectionHeader("Recently added") }
        item {
            val list = vm.recentlyAdded.take(15)
            LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                itemsIndexed(list, key = { _, t -> "a${t.id}" }) { i, t -> Box(Modifier.staggerIn(i)) { TrackCard(t, t.id == currentId) { vm.play(list, i) } } }
            }
        }
        if (vm.albums.isNotEmpty()) {
            item { SectionHeader("Albums") }
            item {
                LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(vm.albums.take(20), key = { "al${it.id}" }) { a -> AlbumCard(a, Modifier.width(138.dp)) { ui.navigate(Route.Album(a.id)) } }
                }
            }
        }
        if (vm.mostPlayed.isNotEmpty()) {
            item { SectionHeader("Most played", action = "See all") { ui.navigate(Route.MostPlayed) } }
            val top = vm.mostPlayed.take(5)
            itemsIndexed(top, key = { _, t -> "m${t.id}" }) { i, t ->
                TrackRow(t, t.id == currentId, vm.isPlaying, { vm.play(top, i) }, index = i, modifier = Modifier.staggerIn(i), scope = top)
            }
        }
    }
}

/** Full-bleed "continue listening" card: the cover becomes the backdrop, text sits on a tinted scrim. */
@Composable
private fun HeroCard() {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val ctx = LocalContext.current
    val track = vm.current ?: vm.recentTracks.firstOrNull() ?: return
    val isCurrent = vm.current?.id == track.id
    val accent by produceState<Color?>(null, track.id) { value = ArtCache.accentFor(ctx, track) }
    val tint by animateColorAsState(accent ?: N.accent.copy(alpha = .55f), tween(500), label = "herotint")
    val shape = RoundedCornerShape(30.dp)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp).height(190.dp).clip(shape)
            .bounceClick { if (isCurrent) ui.openPlayer() else vm.play(vm.recentTracks, 0, false) }
    ) {
        Artwork(track, Modifier.matchParentSize(), px = 360, corner = 0.dp)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to tint.copy(alpha = .34f), .42f to N.panel.copy(alpha = .74f), 1f to N.panel.copy(alpha = .98f)
        )))
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .20f), Color.White.copy(alpha = .04f))), shape))
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent && vm.isPlaying) { EqBars(N.accent, true, Modifier.size(12.dp)); Spacer(Modifier.width(6.dp)) }
                    Eyebrow(if (isCurrent) "NOW PLAYING" else "CONTINUE LISTENING", color = N.accentSoft)
                }
                Spacer(Modifier.height(5.dp))
                Text(track.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = ls(-.4f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = Color.White.copy(alpha = .72f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.size(54.dp).shadow(16.dp, CircleShape, ambientColor = N.accent, spotColor = N.accent)
                    .clip(CircleShape).background(Brush.linearGradient(listOf(N.accentSoft, N.accent)))
                    .bounceClick { if (isCurrent) vm.togglePlay() else vm.play(vm.recentTracks, 0, false) },
                contentAlignment = Alignment.Center
            ) { PlayPauseIcon(isCurrent && vm.isPlaying, N.onAccent, Modifier.size(28.dp)) }
        }
        if (isCurrent && vm.duration > 0) {
            val frac = (vm.position.toFloat() / vm.duration).coerceIn(0f, 1f)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = .10f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(Brush.horizontalGradient(listOf(N.accentSoft, N.accent))))
            }
        }
    }
}

@Composable
private fun TrackCard(track: MusicTrack, current: Boolean, onClick: () -> Unit) {
    val vm = LocalVm.current
    Column(Modifier.width(136.dp).bounceClick(onClick = onClick)) {
        Box(Modifier.size(136.dp)) {
            Artwork(track, Modifier.fillMaxSize(), px = 320, corner = 22.dp)
            if (current) {
                Box(
                    Modifier.align(Alignment.BottomStart).padding(8.dp).size(26.dp).clip(CircleShape).background(Color.Black.copy(alpha = .55f)),
                    contentAlignment = Alignment.Center
                ) { EqBars(N.accentSoft, vm.isPlaying, Modifier.size(12.dp)) }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(track.title, color = if (current) N.accentSoft else N.text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(track.artist, color = N.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
    }
}

@Composable
fun AlbumCard(album: AlbumItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.bounceClick(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            Artwork(album.cover, Modifier.fillMaxSize(), px = 360, corner = 20.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(album.name, color = N.text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${album.artist}  ·  ${songCount(album.tracks.size)}", color = N.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
    }
}

// ============================ LIBRARY ============================

@Composable
fun LibraryScreen(states: ListStates, sub: Int, onSub: (Int) -> Unit) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val labels = listOf(t("Songs"), t("Albums"), t("Artists"), t("Folders"))
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Library")
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).noirPanel(RoundedCornerShape(26.dp)).padding(horizontal = 5.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShortcutItem("Favorites", vm.favoriteTracks.size.toString(), Icons.Rounded.Favorite, Modifier.weight(1f)) { ui.navigate(Route.Favorites) }
            RailDivider()
            ShortcutItem("Playlists", vm.playlists.size.toString(), Icons.Rounded.QueueMusic, Modifier.weight(1f)) { ui.navigate(Route.Playlists) }
            RailDivider()
            ShortcutItem("Recent", vm.recentTracks.size.toString(), Icons.Rounded.History, Modifier.weight(1f)) { ui.navigate(Route.Recent) }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            items(listOf(0, 1, 2, 3)) { i ->
                val selected = sub == i
                val color by animateColorAsState(if (selected) N.text else N.muted, tween(200), label = "tabcolor")
                val ind by animateFloatAsState(if (selected) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "tabind")
                Column(Modifier.clip(RoundedCornerShape(10.dp)).bounceClick { onSub(i) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.Start) {
                    Text(labels[i], color = color, fontSize = 19.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium)
                    Box(
                        Modifier.padding(top = 5.dp).width(22.dp).height(3.dp)
                            .graphicsLayer { scaleX = ind; alpha = ind; transformOrigin = TransformOrigin(0f, .5f) }
                            .clip(CircleShape).background(Brush.horizontalGradient(listOf(N.accentSoft, N.accent)))
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (!vm.permissionGranted) {
            EmptyState(title = "Music access required", subtitle = "Allow audio access to see your library.", actionLabel = "Allow access", onAction = ui.requestPermission)
            return
        }
        val order = listOf(0, 1, 2, 3)
        AnimatedContent(sub, label = "libsub", transitionSpec = {
            val dir = if (order.indexOf(targetState) > order.indexOf(initialState)) 1 else -1
            (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { dir * it / 5 } + fadeIn(tween(260, delayMillis = 40)))
                .togetherWith(slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -dir * it / 6 } + fadeOut(tween(140)))
        }) { s ->
            when (s) {
                0 -> SongsTab(states.songs)
                1 -> AlbumsTab(states.albums)
                2 -> ArtistsTab(states.artists)
                else -> FoldersTab(states.folders)
            }
        }
    }
}

@Composable
private fun SongsTab(state: LazyListState) {
    val vm = LocalVm.current
    val songs = vm.sortedTracks
    val currentId = vm.current?.id
    if (songs.isEmpty()) {
        EmptyState(title = if (vm.loading) "Scanning…" else "No songs", subtitle = "Songs on this device appear here.", actionLabel = if (vm.loading) null else "Rescan", onAction = { vm.loadLibrary() })
        return
    }
    Column(Modifier.fillMaxSize()) {
        ShuffleRow(onShuffle = { vm.playShuffled(songs) }, subtitle = "${songCount(songs.size)} • ${SortKey.entries[vm.sortKey].label}") {
            var open by remember { mutableStateOf(false) }
            Box {
                NoirIconButton(Icons.Rounded.Sort, "Sort", { open = true }, tint = N.accent)
                DropdownMenu(open, { open = false }, containerColor = N.panel2) {
                    SortKey.entries.forEachIndexed { i, k ->
                        DropdownMenuItem(
                            text = { Text(k.label, color = if (vm.sortKey == i) N.accent else N.text, fontWeight = if (vm.sortKey == i) FontWeight.Bold else FontWeight.Normal) },
                            onClick = { vm.setSort(i, if (vm.sortKey == i) !vm.sortAsc else true); open = false },
                            trailingIcon = { if (vm.sortKey == i) Icon(if (vm.sortAsc) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, null, tint = N.accent, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        val letters = remember(songs, vm.sortKey) { if (vm.sortKey in 0..2 && songs.size > 40) buildLetters(songs, vm.sortKey) else emptyList() }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp, end = if (letters.isEmpty()) 0.dp else 14.dp)) {
                itemsIndexed(songs, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { i, t ->
                    TrackRow(t, t.id == currentId, vm.isPlaying, { vm.play(songs, i, false) }, modifier = Modifier.staggerIn(i), scope = songs)
                }
            }
            if (letters.isNotEmpty()) FastScroller(letters, state, Modifier.align(Alignment.CenterEnd))
        }
    }
}

private fun buildLetters(songs: List<MusicTrack>, key: Int): List<Pair<Char, Int>> {
    val out = LinkedHashMap<Char, Int>()
    songs.forEachIndexed { i, t ->
        val text = when (key) { 1 -> t.artist; 2 -> t.album; else -> t.title }
        val c = PlayerViewModel.normalize(text).firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.let { if (it.isDigit()) '#' else it } ?: '#'
        out.putIfAbsent(c, i)
    }
    return out.map { it.key to it.value }
}

@Composable
private fun FastScroller(letters: List<Pair<Char, Int>>, state: LazyListState, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf<Char?>(null) }
    var height by remember { mutableIntStateOf(1) }
    val shown = remember(letters) {
        val step = ((letters.size + 17) / 18).coerceAtLeast(1)
        letters.filterIndexed { i, _ -> i % step == 0 }
    }
    val pick: (Float) -> Unit = { y ->
        val i = ((y / height) * letters.size).toInt().coerceIn(0, letters.lastIndex)
        active = letters[i].first
        scope.launch { state.scrollToItem(letters[i].second) }
    }
    Box(
        modifier.fillMaxHeight().padding(vertical = 8.dp).width(26.dp).onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(letters) { detectTapGestures(onPress = { o -> pick(o.y); tryAwaitRelease(); active = null }) }
            .pointerInput(letters) {
                detectVerticalDragGestures(onDragStart = { o -> pick(o.y) }, onDragEnd = { active = null }, onDragCancel = { active = null }) { c, _ ->
                    c.consume(); pick(c.position.y)
                }
            }
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
            shown.forEach { (ch, _) -> Text(ch.toString(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (active == ch) N.accent else N.muted.copy(alpha = .8f)) }
        }
        active?.let {
            Box(Modifier.align(Alignment.CenterStart).offset(x = (-72).dp).size(54.dp).clip(RoundedCornerShape(18.dp)).background(N.accent), contentAlignment = Alignment.Center) {
                Text(it.toString(), color = N.onAccent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** Shared list row for artists, folders and playlists: leading visual, title + meta, trailing chevron. */
@Composable
private fun ListRow(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit, leading: @Composable () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = N.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = N.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
        }
        if (trailing != null) trailing() else Icon(Icons.Rounded.ChevronRight, null, tint = N.muted.copy(alpha = .45f), modifier = Modifier.padding(end = 4.dp).size(18.dp).mirrorRtl())
    }
}

@Composable
private fun AlbumsTab(state: LazyGridState) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    if (vm.albums.isEmpty()) { EmptyState(title = "No albums", subtitle = "Albums are built from your songs' tags."); return }
    var order by rememberSaveable { mutableIntStateOf(0) }
    var asList by rememberSaveable { mutableStateOf(false) }
    val labels = listOf("Name", "Artist", "Songs")
    val albums = remember(vm.albums, order) {
        when (order) {
            1 -> vm.albums.sortedWith(compareBy({ it.artist.lowercase() }, { it.name.lowercase() }))
            2 -> vm.albums.sortedByDescending { it.tracks.size }
            else -> vm.albums.sortedBy { it.name.lowercase() }
        }
    }
    LazyVerticalGrid(
        GridCells.Fixed(2), flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp, top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                labels.forEachIndexed { i, l -> NoirChip(l, order == i, { order = i }) }
                Spacer(Modifier.weight(1f))
                NoirIconButton(if (asList) Icons.Rounded.GridView else Icons.Rounded.ViewList, if (asList) "Grid view" else "List view", { asList = !asList }, size = 38.dp, iconSize = 19.dp, tint = N.accent)
            }
        }
        if (asList) items(albums, key = { "l${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { a ->
            ListRow(a.name, "${a.artist}  ·  ${songCount(a.tracks.size)}", onClick = { ui.navigate(Route.Album(a.id)) }, leading = { Artwork(a.cover, Modifier.size(52.dp), px = 160, corner = 15.dp) })
        } else itemsIndexed(albums, key = { _, a -> a.id }) { i, a -> Box(Modifier.staggerIn(i / 2)) { AlbumCard(a) { ui.navigate(Route.Album(a.id)) } } }
    }
}

@Composable
private fun ArtistsTab(state: LazyListState) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    if (vm.artists.isEmpty()) { EmptyState(title = "No artists", subtitle = "Artists are built from your songs' tags."); return }
    LazyColumn(flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp)) {
        items(vm.artists, key = { it.name }) { a ->
            ListRow(a.name, tf("%s songs • %s albums", a.tracks.size, a.albumCount), onClick = { ui.navigate(Route.Artist(a.name)) }, leading = {
                Artwork(a.tracks.first(), Modifier.size(52.dp), px = 160, corner = 26.dp)
            })
        }
    }
}

@Composable
private fun FoldersTab(state: LazyListState) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    if (vm.folders.isEmpty()) { EmptyState(title = "No folders", subtitle = "Folders appear when songs are found."); return }
    LazyColumn(flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp)) {
        items(vm.folders, key = { it.path }) { f ->
            ListRow(f.name, tf("%s songs • %s", f.tracks.size, f.path), onClick = { ui.navigate(Route.Folder(f.path)) }, leading = {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(N.accent.copy(alpha = .26f), N.accent.copy(alpha = .08f))))
                        .border(1.dp, N.accent.copy(alpha = .22f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Folder, null, tint = N.accent, modifier = Modifier.size(24.dp)) }
            }, trailing = {
                IconButton(onClick = { vm.hideFolder(f.path) }) { Icon(Icons.Rounded.VisibilityOff, t("Hide folder"), tint = N.muted) }
            })
        }
    }
}

@Composable
private fun PlaylistsTab(state: LazyListState) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    var create by remember { mutableStateOf(false) }
    LazyColumn(flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp).noirPanel(RoundedCornerShape(22.dp)).bounceClick { create = true }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(Brush.linearGradient(listOf(N.accentSoft, N.accent))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, null, tint = N.onAccent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t("New playlist"), color = N.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(t("Group your favourite songs"), color = N.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = N.muted.copy(alpha = .5f), modifier = Modifier.size(20.dp).mirrorRtl())
            }
        }
        if (vm.playlists.isEmpty()) item { EmptyState(icon = Icons.Rounded.QueueMusic, title = "No playlists yet", subtitle = "Create one here, or choose Add to playlist from any song's menu.") }
        items(vm.playlists.keys.toList(), key = { it }) { name ->
            val ids = vm.playlists[name].orEmpty()
            val cover = ids.firstNotNullOfOrNull { id -> vm.tracks.firstOrNull { it.id == id } }
            ListRow(name, songCount(ids.size), onClick = { ui.navigate(Route.Playlist(name)) }, leading = {
                PlaylistCover(name, cover, Modifier.size(52.dp), px = 160, corner = 15.dp)
            })
        }
    }
    if (create) TextInputDialog("New playlist", "", "Create", "Playlist name", { vm.createPlaylist(it) }, { create = false })
}

// ============================ COLLECTIONS ============================

@Composable
fun RouteScreen(route: Route) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    when (route) {
        is Route.Album -> {
            val a = vm.albums.firstOrNull { it.id == route.id }
            if (a == null) MissingScreen("Album") else CollectionScreen(a.name, tf("%s • %s songs • %s", a.artist, a.tracks.size, formatTime(a.tracks.sumOf { it.duration })), a.tracks, a.cover, showIndex = true, eyebrow = "Album")
        }
        is Route.Artist -> {
            val a = vm.artists.firstOrNull { it.name.equals(route.name, true) }
            if (a == null) MissingScreen("Artist") else CollectionScreen(a.name, tf("%s songs • %s albums", a.tracks.size, a.albumCount), a.tracks, a.tracks.first(), round = true, eyebrow = "Artist", headerExtra = {
                val albs = vm.albums.filter { al -> al.tracks.any { it.artist.equals(a.name, true) } }
                if (albs.size > 1) {
                    SectionHeader("Albums")
                    LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(albs, key = { it.id }) { al -> AlbumCard(al, Modifier.width(132.dp)) { ui.navigate(Route.Album(al.id)) } }
                    }
                }
            })
        }
        is Route.Folder -> {
            val f = vm.folders.firstOrNull { it.path == route.path }
            if (f == null) MissingScreen("Folder") else CollectionScreen(f.name, tf("%s songs • %s", f.tracks.size, f.path), f.tracks, f.tracks.first(), eyebrow = "Folder")
        }
        Route.Favorites -> CollectionScreen(t("Favorites"), songCount(vm.favoriteTracks.size), vm.favoriteTracks, vm.favoriteTracks.firstOrNull(), emptyText = "Tap the heart on any song to add it here.", eyebrow = "Favorites")
        Route.Recent -> CollectionScreen(t("Recently played"), songCount(vm.recentTracks.size), vm.recentTracks, vm.recentTracks.firstOrNull(), emptyText = "Songs you play will show up here.", eyebrow = "Recently played")
        Route.MostPlayed -> CollectionScreen(t("Most played"), songCount(vm.mostPlayed.size), vm.mostPlayed, vm.mostPlayed.firstOrNull(), emptyText = "Play some songs to build this list.", eyebrow = "Most played")
        Route.Equalizer -> EqualizerScreen(onBack = ui.back)
        Route.About -> AboutScreen(onBack = ui.back)
        Route.Playlists -> Column(Modifier.fillMaxSize()) { TopBar("Playlists", ui.back); PlaylistsTab(rememberLazyListState()) }
        is Route.Playlist -> PlaylistScreen(route.name)
    }
}

@Composable
private fun MissingScreen(what: String) {
    val ui = LocalUi.current
    Column(Modifier.fillMaxSize()) {
        TopBar("", ui.back)
        EmptyState(title = tf("%s not found", t(what)), subtitle = "It may have been removed from the device.", actionLabel = "Go back", onAction = ui.back)
    }
}

@Composable
private fun PlaylistScreen(name: String) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    if (!vm.playlists.containsKey(name)) { MissingScreen("Playlist"); return }
    val tracks = vm.playlistTracks(name)
    var rename by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    val coverPath = vm.playlistCoverPath(name)
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPlaylistCover(name, uri)
    }
    val launchPicker = { pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    CollectionScreen(
        title = name, subtitle = songCount(tracks.size), tracks = tracks, cover = tracks.firstOrNull(),
        coverPath = coverPath, onCoverClick = launchPicker,
        onRemoveCover = if (coverPath != null) ({ vm.removePlaylistCover(name) }) else null,
        emptyText = "Add songs from the ⋮ menu on any track.", showIndex = true, eyebrow = "Playlist",
        actions = {
            NoirIconButton(Icons.Rounded.PhotoCamera, "Change cover", launchPicker)
            Spacer(Modifier.width(8.dp))
            NoirIconButton(Icons.Rounded.Edit, "Rename", { rename = true })
            Spacer(Modifier.width(8.dp))
            NoirIconButton(Icons.Rounded.Delete, "Delete playlist", { delete = true })
        },
        trailing = { t -> { IconButton(onClick = { vm.removeFromPlaylist(name, t.id) }) { Icon(Icons.Rounded.Close, tr("Remove from playlist"), tint = N.muted) } } }
    )
    if (rename) TextInputDialog("Rename playlist", name, "Save", "Playlist name", { newName ->
        val ok = vm.renamePlaylist(name, newName)
        if (ok) ui.back()
        ok
    }, { rename = false })
    if (delete) AlertDialog(
        onDismissRequest = { delete = false }, containerColor = N.panel2, shape = RoundedCornerShape(28.dp),
        title = { Text(t("Delete playlist?"), color = N.text, fontWeight = FontWeight.ExtraBold) },
        text = { Text(tf("\"%s\" will be removed. Your songs are not deleted.", name), color = N.muted) },
        confirmButton = { TextButton(onClick = { vm.deletePlaylist(name); delete = false; ui.back() }) { Text(t("Delete"), color = N.accent, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { delete = false }) { Text(t("Cancel"), color = N.muted) } }
    )
}

@Composable
fun CollectionScreen(
    title: String, subtitle: String, tracks: List<MusicTrack>, cover: MusicTrack?,
    round: Boolean = false, showIndex: Boolean = false, emptyText: String = "No songs here.",
    actions: @Composable () -> Unit = {},
    headerExtra: @Composable () -> Unit = {},
    trailing: ((MusicTrack) -> (@Composable () -> Unit))? = null,
    eyebrow: String? = null,
    coverPath: String? = null,
    onCoverClick: (() -> Unit)? = null,
    onRemoveCover: (() -> Unit)? = null
) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val ctx = LocalContext.current
    val accent by produceState<Color?>(null, cover?.id, coverPath) {
        value = if (coverPath != null) ArtCache.accentForFile(coverPath) else cover?.let { ArtCache.accentFor(ctx, it) }
    }
    val tint by animateColorAsState(accent ?: N.accent.copy(alpha = .5f), tween(600), label = "coltint")
    val currentId = vm.current?.id
    val coverCorner = if (round) 98.dp else 28.dp
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to tint.copy(alpha = .44f), .36f to Color.Transparent)))
        Column(Modifier.fillMaxSize()) {
            TopBar("", ui.back) {
                if (tracks.isNotEmpty()) NoirIconButton(Icons.Rounded.QueueMusic, "Add all to playlist", { ui.addToPlaylist(tracks) })
                actions()
            }
            LazyColumn(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(226.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(226.dp).background(Brush.radialGradient(listOf(tint.copy(alpha = .6f), Color.Transparent)), CircleShape))
                            val coverMod = Modifier.size(196.dp).shadow(26.dp, RoundedCornerShape(coverCorner), clip = false, ambientColor = tint, spotColor = tint)
                            Box(if (onCoverClick != null) coverMod.bounceClick(onClick = onCoverClick) else coverMod) {
                                if (coverPath != null) CoverImage(coverPath, Modifier.fillMaxSize(), corner = coverCorner, px = 520)
                                else Artwork(cover, Modifier.fillMaxSize(), px = 520, corner = coverCorner)
                                if (onCoverClick != null) {
                                    Box(
                                        Modifier.align(Alignment.BottomEnd).padding(12.dp).size(40.dp).clip(CircleShape)
                                            .background(Color.Black.copy(alpha = .64f)).border(1.dp, Color.White.copy(alpha = .24f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) { Icon(Icons.Rounded.PhotoCamera, t("Change cover"), tint = Color.White, modifier = Modifier.size(19.dp)) }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (eyebrow != null) { Eyebrow(eyebrow, color = N.accentSoft); Spacer(Modifier.height(6.dp)) }
                        Text(title, color = N.text, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = ls(-.6f), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        Text(subtitle, color = N.muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                        if (tracks.isNotEmpty() || onRemoveCover != null) {
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (tracks.isNotEmpty()) {
                                    PillButton("Play", { vm.play(tracks, 0, false) }, icon = Icons.Rounded.PlayArrow)
                                    PillButton("Shuffle", { vm.playShuffled(tracks) }, icon = Icons.Rounded.Shuffle, primary = false)
                                }
                                if (onRemoveCover != null) {
                                    PillButton("Remove cover", onRemoveCover, icon = Icons.Rounded.Close, primary = false)
                                }
                            }
                        }
                    }
                }
                if (tracks.isEmpty()) {
                    item { EmptyState(title = "Nothing here yet", subtitle = emptyText) }
                } else {
                    item { Spacer(Modifier.height(12.dp)) }
                    item { headerExtra() }
                    item { Spacer(Modifier.height(2.dp)) }
                    itemsIndexed(tracks, key = { i, t -> "${t.id}#$i" }) { i, t ->
                        TrackRow(t, t.id == currentId, vm.isPlaying, { vm.play(tracks, i, false) }, modifier = Modifier.animateItem().staggerIn(i), index = if (showIndex) i else null, trailing = trailing?.invoke(t), scope = tracks)
                    }
                }
            }
        }
    }
}

@Composable
fun TextInputDialog(title: String, initial: String, confirm: String, label: String, onConfirm: (String) -> Boolean, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = N.panel2, shape = RoundedCornerShape(28.dp),
        title = { Text(t(title), color = N.text, fontWeight = FontWeight.ExtraBold) },
        text = {
            OutlinedTextField(
                text, { text = it; error = false }, label = { Text(t(label)) }, singleLine = true, isError = error,
                supportingText = { if (error) Text(t("Enter a unique name")) }, shape = RoundedCornerShape(14.dp)
            )
        },
        confirmButton = { TextButton(onClick = { if (onConfirm(text)) onDismiss() else error = true }) { Text(t(confirm), color = N.accent, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancel"), color = N.muted) } }
    )
}
