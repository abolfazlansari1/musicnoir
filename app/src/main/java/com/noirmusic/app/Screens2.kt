package com.noirmusic.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

// ============================ SEARCH ============================

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(state: LazyListState) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val q = remember(query) { PlayerViewModel.normalize(query) }
    val songs = remember(q, vm.tracks, vm.searchIndex) {
        if (q.isEmpty()) emptyList() else vm.tracks.filter { vm.searchIndex[it.id]?.contains(q) == true }
    }
    val albums = remember(q, vm.albums) {
        if (q.isEmpty()) emptyList() else vm.albums.filter { PlayerViewModel.normalize("${it.name} ${it.artist}").contains(q) }.take(20)
    }
    val artists = remember(q, vm.artists) {
        if (q.isEmpty()) emptyList() else vm.artists.filter { PlayerViewModel.normalize(it.name).contains(q) }.take(20)
    }
    val currentId = vm.current?.id
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Search")
        SearchField(query, { query = it }, { query = "" }, { keyboard?.hide(); vm.addSearch(query) })
        Spacer(Modifier.height(10.dp))
        when {
            q.isEmpty() -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                SectionHeader("Browse")
                Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickAction("Favorites", songCount(vm.favoriteTracks.size), Icons.Rounded.Favorite, true, Modifier.weight(1f)) { ui.navigate(Route.Favorites) }
                        QuickAction("Recently played", songCount(vm.recentTracks.size), Icons.Rounded.History, false, Modifier.weight(1f)) { ui.navigate(Route.Recent) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickAction("Most played", songCount(vm.mostPlayed.size), Icons.Rounded.TrendingUp, false, Modifier.weight(1f)) { ui.navigate(Route.MostPlayed) }
                        QuickAction("Playlists", songCount(vm.playlists.size), Icons.Rounded.QueueMusic, false, Modifier.weight(1f)) { ui.navigate(Route.Playlists) }
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (vm.searchHistory.isNotEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp).noirPanel(RoundedCornerShape(24.dp)).padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Eyebrow("Recent searches", color = N.muted)
                            Spacer(Modifier.weight(1f))
                            Text(
                                t("Clear"), color = N.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { vm.clearSearchHistory() }.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            vm.searchHistory.forEach { h ->
                                Row(
                                    Modifier.clip(RoundedCornerShape(50)).background(N.panel2.copy(alpha = .7f))
                                        .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(50)).clickable { query = h }
                                        .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.History, null, tint = N.accent, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(h, color = N.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, tint = N.muted.copy(alpha = .7f), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("Type a song, artist or album name. Persian and Arabic letters match each other."), color = N.muted, fontSize = 12.5.sp, lineHeight = 18.sp)
                    }
                }
            }
            songs.isEmpty() && albums.isEmpty() && artists.isEmpty() -> EmptyState(icon = Icons.Rounded.Search, title = "No results", subtitle = tf("Nothing matches \"%s\".", query))
            else -> Column(Modifier.fillMaxSize()) {
                Text(
                    tf("%s songs • %s albums • %s artists", songs.size, albums.size, artists.size),
                    color = N.muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 2.dp)
                )
                LazyColumn(flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(bottom = 24.dp)) {
                if (artists.isNotEmpty()) {
                    item { SectionHeader("Artists") }
                    item {
                        LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(artists, key = { "ar${it.name}" }) { a ->
                                Column(Modifier.width(92.dp).bounceClick { ui.navigate(Route.Artist(a.name)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                                        Box(Modifier.size(86.dp).clip(CircleShape).border(1.dp, N.accent.copy(alpha = .25f), CircleShape))
                                        Artwork(a.tracks.first(), Modifier.size(78.dp), px = 200, corner = 39.dp)
                                    }
                                    Text(a.name, color = N.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
                                }
                            }
                        }
                    }
                }
                if (albums.isNotEmpty()) {
                    item { SectionHeader("Albums") }
                    item {
                        LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(albums, key = { "al${it.id}" }) { a -> AlbumCard(a, Modifier.width(134.dp)) { ui.navigate(Route.Album(a.id)) } }
                        }
                    }
                }
                if (songs.isNotEmpty()) {
                    item { SectionHeader(tf("Songs (%s)", songs.size)) }
                    itemsIndexed(songs, key = { _, t -> t.id }) { i, t ->
                        TrackRow(t, t.id == currentId, vm.isPlaying, { keyboard?.hide(); vm.addSearch(query); vm.play(songs, i, false) }, modifier = Modifier.staggerIn(i), scope = songs)
                    }
                }
                }
            }
        }
    }
}

/** Hand-built search field so the most-used input in the app does not look like a stock Material text box. */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onClear: () -> Unit, onSubmit: () -> Unit) {
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    val shape = RoundedCornerShape(20.dp)
    val rim by animateColorAsState(if (focused) N.accent.copy(alpha = .85f) else Color.White.copy(alpha = .09f), label = "srim")
    val iconTint by animateColorAsState(if (focused || query.isNotEmpty()) N.accent else N.muted, label = "sicon")
    BasicTextField(
        value = query, onValueChange = onQuery, singleLine = true,
        textStyle = TextStyle(color = N.text, fontSize = 15.sp, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(N.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        interactionSource = focus,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(N.panel2.copy(alpha = .78f), N.panel.copy(alpha = .92f))))
            .border(1.dp, rim, shape).padding(horizontal = 14.dp, vertical = 14.dp),
        decorationBox = { inner ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = iconTint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(t("Songs, artists, albums"), color = N.muted, fontSize = 15.sp)
                    inner()
                }
                if (query.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(24.dp).clip(CircleShape).background(N.panel2).clickable(onClick = onClear), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, t("Clear"), tint = N.muted, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    )
}

// ============================ SETTINGS ============================

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(N.panel2.copy(alpha = .50f), N.panel)))
            .hairline(RoundedCornerShape(26.dp)).padding(vertical = 6.dp)
    ) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 13.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(3.dp).height(13.dp).clip(CircleShape).background(N.accent))
            Spacer(Modifier.width(8.dp))
            Text(t(title).uppercase(), color = N.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = ls(1.8f))
        }
        content()
    }
}

@Composable
private fun SettingDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Color.White.copy(alpha = .05f)))
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(N.accent.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = N.accent, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String? = null, icon: ImageVector? = null, onClick: (() -> Unit)? = null, enabled: Boolean = true, trailing: @Composable () -> Unit = {}) {
    val dim = Modifier.graphicsLayer { alpha = if (enabled) 1f else .45f }
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Box(dim) { RowIcon(icon) }; Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f).then(dim)) {
            Text(t(title), color = N.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(t(subtitle), color = N.muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 1.dp))
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

@Composable
private fun NoirSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked, onChange,
        colors = SwitchDefaults.colors(checkedThumbColor = N.onAccent, checkedTrackColor = N.accent, uncheckedThumbColor = N.muted, uncheckedTrackColor = N.panel2, uncheckedBorderColor = Color(0xFF3A3047))
    )
}

/** A setting row that opens an inline drop-down panel with a springy chevron and a smooth expand/collapse. */
@Composable
private fun ExpandableSetting(
    icon: ImageVector, title: String, value: String, expanded: Boolean, onToggle: () -> Unit,
    preview: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val rot by animateFloatAsState(if (expanded) 180f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "chevron")
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            RowIcon(icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t(title), color = N.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(value, color = N.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
            }
            if (preview != null) { preview(); Spacer(Modifier.width(10.dp)) }
            Box(Modifier.size(26.dp).clip(CircleShape).background(if (expanded) N.accent.copy(alpha = .18f) else N.panel2), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ExpandMore, null, tint = if (expanded) N.accent else N.muted, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rot })
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(210, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp), content = content)
        }
    }
}

/** Pill-shaped segmented selector with a sliding accent highlight. Labels must already be localized. */
@Composable
private fun SegmentedPicker(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(N.panel2.copy(alpha = .65f)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) N.accent else Color.Transparent, label = "segBg")
            val fg by animateColorAsState(if (sel) N.onAccent else N.muted, label = "segFg")
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(bg).clickable { onSelect(i) }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LanguagePicker(selected: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(N.panel2.copy(alpha = .55f)).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Lang.FA to "فارسی", Lang.EN to "English").forEach { (code, label) ->
            val sel = selected == code
            val border by animateColorAsState(if (sel) N.accent else Color.Transparent, label = "langBorder")
            val bg by animateColorAsState(if (sel) N.accent.copy(alpha = .16f) else Color.Transparent, label = "langBg")
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(bg).border(1.5.dp, border, RoundedCornerShape(14.dp)).clickable { onPick(code) }.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
            ) {
                Text(label, color = if (sel) N.text else N.muted, fontSize = 15.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                if (sel) { Spacer(Modifier.width(8.dp)); Icon(Icons.Rounded.Check, null, tint = N.accent, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AccentPicker(selected: Int, swatches: List<Pair<String, Color>>, onPick: (Int) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(N.panel2.copy(alpha = .55f)).padding(horizontal = 16.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        swatches.forEachIndexed { i, (name, color) ->
            val sel = selected == i
            val scale by animateFloatAsState(if (sel) 1.1f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "swScale")
            Box(
                Modifier.size(44.dp).scale(scale).clip(CircleShape).background(color)
                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.White.copy(alpha = .14f), CircleShape)
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onPick(i) },
                contentAlignment = Alignment.Center
            ) {
                if (sel) Icon(Icons.Rounded.Check, t(name), tint = Color.Black.copy(alpha = .78f), modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
fun SettingsScreen(state: LazyListState) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val ctx = LocalContext.current
    val remaining by SleepTimer.remainingSec.collectAsState()
    val endOfTrack by SleepTimer.endOfTrack.collectAsState()
    var cleared by remember { mutableStateOf<String?>(null) }
    var artBytes by remember { mutableStateOf(vm.artworkCacheBytes()) }
    var openPanel by rememberSaveable { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) vm.exportBackup(uri) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importBackup(uri) }
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }
    val swatches = remember(ctx) {
        AccentChoices.toMutableList().also {
            if (android.os.Build.VERSION.SDK_INT >= 31) it.add("Material You" to androidx.compose.material3.dynamicDarkColorScheme(ctx).primary)
        }
    }
    val accentIndex = vm.accent.coerceIn(0, swatches.lastIndex)
    LazyColumn(flingBehavior = rememberSmoothFling(), state = state, contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenTitle("Settings") }
        item {
            SettingsCard("Appearance") {
                ExpandableSetting(
                    icon = Icons.Rounded.Palette, title = "Accent color",
                    value = t(swatches[accentIndex].first),
                    expanded = openPanel == "accent",
                    onToggle = { openPanel = if (openPanel == "accent") "" else "accent" },
                    preview = { Box(Modifier.size(22.dp).clip(CircleShape).background(swatches[accentIndex].second).border(1.dp, Color.White.copy(alpha = .25f), CircleShape)) }
                ) {
                    AccentPicker(vm.accent, swatches) { vm.chooseAccent(it) }
                }
                SettingDivider()
                ExpandableSetting(
                    icon = Icons.Rounded.Language, title = "Language",
                    value = if (Lang.current == Lang.FA) "فارسی" else "English",
                    expanded = openPanel == "language",
                    onToggle = { openPanel = if (openPanel == "language") "" else "language" }
                ) {
                    LanguagePicker(Lang.current) { code -> openPanel = ""; vm.chooseLanguage(code) }
                }
                SettingDivider()
                SettingRow("Pure black background", "Saves battery on OLED screens", icon = Icons.Rounded.DarkMode) { NoirSwitch(vm.amoled) { vm.chooseAmoled(it) } }
            }
        }
        item {
            SettingsCard("Behavior") {
                SettingRow("Open the app on", icon = Icons.Rounded.RocketLaunch)
                SegmentedPicker(listOf(t("Home"), t("Library")), vm.startTab) { vm.chooseStartTab(it) }
                Spacer(Modifier.height(8.dp))
                SettingDivider()
                SettingRow("Keep screen on in player", "Stops the display from turning off while Now Playing is open", icon = Icons.Rounded.ScreenLockPortrait) { NoirSwitch(vm.keepScreenOn) { vm.chooseKeepScreenOn(it) } }
                SettingDivider()
                SettingRow("Haptic feedback", "Short vibration on long-press and play/pause", icon = Icons.Rounded.Vibration) { NoirSwitch(vm.haptics) { vm.chooseHaptics(it) } }
            }
        }
        item {
            SettingsCard("Playback") {
                SettingRow(
                    "Sleep timer",
                    when { endOfTrack -> "Stops after this song"; remaining > 0 -> tf("Stops in %s", formatTime(remaining * 1000L)); else -> "Off" },
                    icon = Icons.Rounded.Timer, onClick = ui.showSleep
                ) { Icon(Icons.Rounded.ChevronRight, null, tint = N.muted, modifier = Modifier.mirrorRtl()) }
                SettingDivider()
                SettingRow("Speed and pitch", tf("Speed %s×  •  Pitch %s×", Lang.dec(vm.speed, 2), Lang.dec(vm.pitch, 2)), icon = Icons.Rounded.Speed, onClick = ui.showSpeed) { Icon(Icons.Rounded.ChevronRight, null, tint = N.muted, modifier = Modifier.mirrorRtl()) }
                SettingDivider()
                SettingRow("Skip silence", "Jump over silent parts of tracks", icon = Icons.Rounded.VolumeOff) { NoirSwitch(vm.skipSilence) { vm.chooseSkipSilence(it) } }
                SettingDivider()
                SettingRow("Equalizer", "Presets, bands, bass boost, virtualizer", icon = Icons.Rounded.Equalizer, onClick = { ui.navigate(Route.Equalizer) }) { Icon(Icons.Rounded.ChevronRight, null, tint = N.muted, modifier = Modifier.mirrorRtl()) }
            }
        }
        item {
            SettingsCard("Library") {
                SettingRow("Hide songs shorter than", icon = Icons.Rounded.MusicOff)
                val durations = listOf(0, 15, 30, 60)
                SegmentedPicker(listOf(t("Show all"), tf("%s s", 15), tf("%s s", 30), tf("%s s", 60)), durations.indexOf(vm.minDurationSec)) { vm.setMinDuration(durations[it]) }
                Spacer(Modifier.height(8.dp))
                SettingDivider()
                SettingRow("Include non-music audio", "Voice notes, recordings and similar files", icon = Icons.Rounded.AudioFile) { NoirSwitch(vm.includeNonMusic) { vm.chooseIncludeNonMusic(it) } }
                SettingDivider()
                SettingRow("Rescan library", tf("%s songs • %s albums • %s artists", vm.tracks.size, vm.albums.size, vm.artists.size), icon = Icons.Rounded.Refresh, onClick = { vm.loadLibrary() })
                vm.hiddenFolders.sorted().forEach { path ->
                    SettingDivider()
                    SettingRow(tf("Hidden: %s", path.substringAfterLast('/').ifBlank { path }), path, icon = Icons.Rounded.FolderOff) {
                        TextButton(onClick = { vm.unhideFolder(path) }) { Text(t("Show"), color = N.accent, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        item {
            SettingsCard("Data") {
                SettingRow("Back up favorites and playlists", "Saves a file you can restore after reinstalling", icon = Icons.Rounded.CloudUpload, onClick = { exportLauncher.launch("noir-music-backup.json") })
                SettingDivider()
                SettingRow("Restore from backup", "Merges favorites and playlists from a backup file", icon = Icons.Rounded.SettingsBackupRestore, onClick = { importLauncher.launch(arrayOf("*/*")) })
                vm.notice?.let { Text(it, color = N.accent, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
                SettingDivider()
                SettingRow("Artwork cache", formatSize(artBytes), icon = Icons.Rounded.Image) {
                    TextButton(onClick = { vm.clearArtworkCache(); artBytes = vm.artworkCacheBytes(); cleared = t("Artwork cache cleared") }) {
                        Text(t("Clear"), color = N.accent, fontWeight = FontWeight.Bold)
                    }
                }
                SettingDivider()
                SettingRow("Clear play history", "Recently played and most played lists", icon = Icons.Rounded.History, onClick = { vm.clearHistory(); cleared = t("Play history cleared") })
                SettingDivider()
                SettingRow("Clear saved lyrics", "Downloaded lyrics are re-fetched when needed", icon = Icons.Rounded.DeleteSweep, onClick = { vm.clearLyricsCache(); cleared = t("Saved lyrics cleared") })
                cleared?.let { Text(it, color = N.accent, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
            }
        }
        item {
            SettingsCard("Myket") {
                SettingRow(
                    "Rate on Myket", "Open the Myket page and rate Noir Music",
                    icon = Icons.Rounded.Star, onClick = { Myket.openRatePage(ctx) }
                ) { Icon(Icons.Rounded.OpenInNew, null, tint = N.muted, modifier = Modifier.size(18.dp)) }
                SettingDivider()
                SettingRow(
                    "Noir Music on Myket", "Open the app page in Myket",
                    icon = Icons.Rounded.OpenInNew, onClick = { Myket.openAppPage(ctx) }
                ) { Icon(Icons.Rounded.ChevronRight, null, tint = N.muted, modifier = Modifier.mirrorRtl()) }
                SettingDivider()
                SettingRow(
                    "Check for updates", "Check Myket for a newer version",
                    icon = Icons.Rounded.SystemUpdate, onClick = { Myket.checkUpdate(ctx) }
                ) { Icon(Icons.Rounded.OpenInNew, null, tint = N.muted, modifier = Modifier.size(18.dp)) }
                SettingDivider()
                SettingRow(
                    "More apps by the developer", "See the developer's apps in Myket",
                    icon = Icons.Rounded.Apps, onClick = { Myket.openDeveloperApps(ctx) }
                ) { Icon(Icons.Rounded.ChevronRight, null, tint = N.muted, modifier = Modifier.mirrorRtl()) }
            }
        }
        item {
            SettingsCard("About") {
                SettingRow("About Noir Music", tf("Version %s", Lang.digits(version)), icon = Icons.Rounded.Info, onClick = { ui.navigate(Route.About) }) { Icon(Icons.Rounded.ChevronRight, null, tint = N.muted, modifier = Modifier.mirrorRtl()) }
                SettingDivider()
                SettingRow("Share Noir Music", "Tell your friends about the app", icon = Icons.Rounded.Share, onClick = { Myket.shareApp(ctx) })
                SettingDivider()
                SettingRow("Lyrics", "Provided by LRCLIB (lrclib.net)", icon = Icons.Rounded.Subtitles)
            }
        }
    }
}

// ============================ EQUALIZER ============================

@Composable
fun EqualizerScreen(onBack: () -> Unit) {
    val fx by AudioFx.state.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            TopBar("Equalizer", onBack) {
                TextButton(onClick = { AudioFx.reset() }, enabled = fx.available) { Text(t("Reset"), color = if (fx.available) N.accent else N.muted, fontWeight = FontWeight.Bold) }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).noirPanel(RoundedCornerShape(24.dp)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(N.accent.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Equalizer, null, tint = N.accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t("Audio effects"), color = N.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (fx.available && fx.enabled) N.accent else N.muted.copy(alpha = .55f)))
                        Spacer(Modifier.width(6.dp))
                        Text(t(if (fx.available) (if (fx.enabled) "On" else "Off") else "Not available on this device"), color = N.muted, fontSize = 12.sp)
                    }
                }
                NoirSwitch(fx.enabled) { AudioFx.setEnabled(it) }
            }
        }
        if (fx.available && fx.presets.isNotEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).noirPanel(RoundedCornerShape(24.dp)).padding(vertical = 14.dp)) {
                    Eyebrow("Presets", color = N.muted, modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(10.dp))
                    LazyRow(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { NoirChip("Custom", fx.preset == -1, { }) }
                        itemsIndexed(fx.presets) { i, name -> NoirChip(name, fx.preset == i, { AudioFx.usePreset(i) }) }
                    }
                }
            }
        }
        if (fx.available) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).noirPanel(RoundedCornerShape(24.dp)).padding(vertical = 16.dp, horizontal = 8.dp)) {
                    Eyebrow("Equalizer curve", color = N.muted, modifier = Modifier.padding(horizontal = 12.dp))
                    Spacer(Modifier.height(6.dp))
                    EqCurve(fx.levels, fx.minLevel, fx.maxLevel, fx.enabled)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        fx.levels.withIndex().let { if (Lang.isFa) it.reversed() else it.toList() }.forEach { (i, level) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(Lang.digits(String.format(Locale.US, "%+.1f", level / 100f)), color = if (fx.enabled) N.accentSoft else N.muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                BandSlider(level, fx.minLevel, fx.maxLevel, fx.enabled) { AudioFx.setBand(i, it) }
                                Spacer(Modifier.height(6.dp))
                                val hz = fx.freqsHz.getOrElse(i) { 0 }
                                Text(Lang.digits(if (hz >= 1000) String.format(Locale.US, "%.1fk", hz / 1000f).replace(".0k", "k") else "$hz"), color = N.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text("Hz", color = N.muted, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).noirPanel(RoundedCornerShape(24.dp)).padding(16.dp)) {
                Eyebrow("Enhancements", color = N.muted)
                Spacer(Modifier.height(8.dp))
                FxSlider("Bass boost", fx.bass / 10, fx.available && fx.bassSupported) { AudioFx.setBass(it * 10) }
                FxSlider("Virtualizer", fx.virt / 10, fx.available && fx.virtSupported) { AudioFx.setVirtualizer(it * 10) }
                FxSlider("Loudness boost", fx.loud / 20, fx.available) { AudioFx.setLoudness(it * 20) }
                Text(t("Effects are applied by the Android audio engine. Support differs between devices."), color = N.muted, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun FxSlider(label: String, percent: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(t(label), color = if (enabled) N.text else N.muted, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Box(Modifier.clip(RoundedCornerShape(50)).background((if (enabled) N.accent else N.muted).copy(alpha = .14f)).padding(horizontal = 9.dp, vertical = 3.dp)) {
            Text(Lang.num(percent) + "%", color = if (enabled) N.accent else N.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
    Slider(
        value = percent.toFloat(), onValueChange = { onChange(it.toInt()) }, valueRange = 0f..100f, enabled = enabled,
        colors = SliderDefaults.colors(thumbColor = N.accent, activeTrackColor = N.accent, inactiveTrackColor = N.panel2, disabledThumbColor = N.muted, disabledActiveTrackColor = N.panel2, disabledInactiveTrackColor = N.panel2)
    )
}

@Composable
private fun BandSlider(level: Int, min: Int, max: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    val change by rememberUpdatedState(onChange)
    val span = (max - min).coerceAtLeast(1)
    val frac = ((level - min).toFloat() / span).coerceIn(0f, 1f)
    val fill by animateColorAsState(if (enabled) N.accent else N.muted, label = "bandfill")
    val trackColor = Color.White.copy(alpha = .09f)
    fun toLevel(y: Float, h: Float): Int = (min + (1f - (y / h).coerceIn(0f, 1f)) * span).toInt()
    Canvas(
        Modifier.width(40.dp).height(190.dp)
            .pointerInput(enabled) { if (enabled) detectTapGestures { o -> change(toLevel(o.y, size.height.toFloat())) } }
            .pointerInput(enabled) {
                if (enabled) detectDragGestures(onDragStart = { o -> change(toLevel(o.y, size.height.toFloat())) }) { c, _ ->
                    c.consume(); change(toLevel(c.position.y, size.height.toFloat()))
                }
            }
    ) {
        val w = 6.dp.toPx()
        val x = size.width / 2 - w / 2
        val pad = 9.dp.toPx()
        val usable = size.height - pad * 2
        val thumbY = pad + usable * (1f - frac)
        val zeroY = pad + usable * (1f - (0f - min).toFloat() / span).coerceIn(0f, 1f)
        drawRoundRect(trackColor, Offset(x, pad), Size(w, usable), CornerRadius(w / 2))
        drawRoundRect(fill, Offset(x, minOf(thumbY, zeroY)), Size(w, kotlin.math.abs(thumbY - zeroY)), CornerRadius(w / 2))
        drawRect(Color.White.copy(alpha = .22f), Offset(x - 5.dp.toPx(), zeroY - 0.5f), Size(w + 10.dp.toPx(), 1.dp.toPx()))
        drawCircle(fill.copy(alpha = .26f), 14.dp.toPx(), Offset(size.width / 2, thumbY))
        drawCircle(Color.White, 8.5.dp.toPx(), Offset(size.width / 2, thumbY))
    }
}

@Composable
private fun EqCurve(levels: List<Int>, min: Int, max: Int, enabled: Boolean) {
    val color by animateColorAsState(if (enabled) N.accent else N.muted, label = "curve")
    Canvas(Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 20.dp)) {
        if (levels.size < 2) return@Canvas
        val span = (max - min).coerceAtLeast(1).toFloat()
        val pts = levels.mapIndexed { i, l -> Offset(size.width * i / (levels.size - 1), size.height * (1f - (l - min) / span)) }
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val mx = (pts[i - 1].x + pts[i].x) / 2
                cubicTo(mx, pts[i - 1].y, mx, pts[i].y, pts[i].x, pts[i].y)
            }
        }
        val fill = Path().apply { addPath(path); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = .35f), Color.Transparent)))
        drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }
}
