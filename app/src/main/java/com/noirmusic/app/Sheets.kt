package com.noirmusic.app

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun MenuItem(icon: ImageVector, label: String, tint: Color = N.text, onClick: () -> Unit) {
    val danger = tint == Color(0xFFFF6B6B)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 1.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background((if (danger) tint else N.accent).copy(alpha = .13f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = if (danger) tint else if (tint == N.text) N.accent else tint, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(14.dp))
        Text(t(label), color = if (danger) tint else N.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackMenuSheet(track: MusicTrack, onDismiss: () -> Unit, onInfo: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit = {}) {
    val vm = LocalVm.current
    val ui = LocalUi.current
    val ctx = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = N.panel, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = .18f)) }) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(track, Modifier.size(62.dp), px = 160, corner = 18.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = N.text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${track.artist} • ${track.album}", color = N.muted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            NoirDivider(horizontalPadding = 20.dp)
            Spacer(Modifier.height(8.dp))
            MenuItem(Icons.Rounded.PlaylistPlay, "Play next") { vm.playNext(track); onDismiss() }
            MenuItem(Icons.Rounded.AddToQueue, "Add to queue") { vm.addToQueue(track); onDismiss() }
            MenuItem(Icons.Rounded.PlaylistAdd, "Add to playlist") { onDismiss(); ui.addToPlaylist(listOf(track)) }
            MenuItem(Icons.Rounded.Edit, "Edit title & cover") { onDismiss(); onEdit() }
            val fav = vm.isFavorite(track.id)
            MenuItem(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (fav) "Remove from favorites" else "Add to favorites") { vm.toggleFavorite(track); onDismiss() }
            MenuItem(Icons.Rounded.Album, "Go to album") { onDismiss(); ui.navigate(Route.Album(track.albumKey)) }
            MenuItem(Icons.Rounded.Person, "Go to artist") { onDismiss(); ui.navigate(Route.Artist(track.artist)) }
            MenuItem(Icons.Rounded.Share, "Share") {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = track.mime.ifBlank { "audio/*" }
                    putExtra(Intent.EXTRA_STREAM, track.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { ctx.startActivity(Intent.createChooser(send, t("Share song")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                onDismiss()
            }
            MenuItem(Icons.Rounded.Info, "Details") { onDismiss(); onInfo() }
            if (vm.canDelete()) MenuItem(Icons.Rounded.Delete, "Delete from device", tint = Color(0xFFFF6B6B)) { onDismiss(); onDelete() }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Bottom sheet for editing a song's display title and cover without touching the audio file. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTrackSheet(track: MusicTrack, onDismiss: () -> Unit) {
    val vm = LocalVm.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(track.id) { mutableStateOf(track.title) }
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setTrackCover(track, uri)
    }
    val launchPicker = { pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val hasCover = vm.hasCustomCover(track.id)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = N.panel, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = .18f)) }) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp)) {
            Eyebrow("EDIT TRACK", color = N.accentSoft)
            Spacer(Modifier.height(4.dp))
            Text(t("Title and cover"), color = N.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(108.dp).bounceClick(onClick = launchPicker)) {
                    Artwork(track, Modifier.fillMaxSize(), px = 360, corner = 24.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(6.dp).size(34.dp).clip(CircleShape)
                            .background(Color.Black.copy(alpha = .66f)).border(1.dp, Color.White.copy(alpha = .24f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.PhotoCamera, t("Change cover"), tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("Choose cover", launchPicker, icon = Icons.Rounded.PhotoCamera, primary = true)
                    if (hasCover) PillButton("Remove cover", { vm.removeTrackCover(track) }, icon = Icons.Rounded.Close, primary = false)
                }
            }
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                title, { title = it }, label = { Text(t("Song title")) }, singleLine = true,
                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
            )
            Text(t("The original file on your device is not modified."), color = N.muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Cancel", onDismiss, Modifier.weight(1f), primary = false)
                PillButton("Save", { if (vm.renameTrack(track, title)) onDismiss() }, Modifier.weight(1f), primary = true, enabled = title.isNotBlank())
            }
        }
    }
}

@Composable
fun InfoDialog(track: MusicTrack, onDismiss: () -> Unit) {
    val rows = listOf(
        "Title" to track.title, "Artist" to track.artist, "Album" to track.album,
        "Year" to (if (track.year > 0) Lang.num(track.year) else "-"),
        "Duration" to formatTime(track.duration), "Format" to track.mime.ifBlank { "-" },
        "Size" to formatSize(track.size), "Folder" to track.folder,
        "Added" to (if (track.dateAdded > 0) Lang.digits(DateFormat.getDateInstance().format(Date(track.dateAdded * 1000))) else "-")
    )
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = N.panel2, shape = RoundedCornerShape(28.dp),
        title = { Text(t("Details"), color = N.text, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                rows.forEachIndexed { i, (k, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(t(k), color = N.muted, fontSize = 12.sp, modifier = Modifier.width(84.dp))
                        Text(v, color = N.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    }
                    if (i < rows.lastIndex) NoirDivider(horizontalPadding = 0.dp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t("Close"), color = N.accent, fontWeight = FontWeight.Bold) } }
    )
}

@Composable
fun DeleteDialog(track: MusicTrack, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = N.panel2, shape = RoundedCornerShape(28.dp),
        title = { Text(t("Delete song?"), color = N.text, fontWeight = FontWeight.ExtraBold) },
        text = { Text(tf("\"%s\" will be permanently deleted from this device.", track.title), color = N.muted) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(t("Delete"), color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancel"), color = N.muted) } }
    )
}

@Composable
fun PlaylistPicker(tracks: List<MusicTrack>, onDismiss: () -> Unit) {
    val vm = LocalVm.current
    var create by remember { mutableStateOf(false) }
    if (create) {
        TextInputDialog("New playlist", "", "Create", "Playlist name", { vm.createPlaylist(it, tracks) }, { create = false; onDismiss() })
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = N.panel2, shape = RoundedCornerShape(28.dp),
        title = { Text(if (tracks.size == 1) t("Add to playlist") else tf("Add %s songs to playlist", tracks.size), color = N.text, fontWeight = FontWeight.ExtraBold) },
        text = {
            LazyColumn(Modifier.heightIn(max = 320.dp), flingBehavior = rememberSmoothFling()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(16.dp)).background(N.accent.copy(alpha = .10f)).clickable { create = true }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(N.accent.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, tint = N.accent, modifier = Modifier.size(18.dp)) }
                        Spacer(Modifier.width(12.dp))
                        Text(t("New playlist"), color = N.accent, fontWeight = FontWeight.Bold)
                    }
                }
                items(vm.playlists.keys.toList(), key = { it }) { name ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(16.dp)).clickable { vm.addToPlaylist(name, tracks); onDismiss() }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlaylistCover(name, vm.playlistTracks(name).firstOrNull(), Modifier.size(38.dp), px = 120, corner = 12.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(name, color = N.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Lang.num(vm.playlists[name]?.size ?: 0), color = N.muted, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t("Cancel"), color = N.muted) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(onDismiss: () -> Unit) {
    val vm = LocalVm.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val state = rememberLazyListState()
    LaunchedEffect(Unit) { if (vm.queueIndex > 2) state.scrollToItem(vm.queueIndex - 2) }
    var saving by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = N.panel, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = .18f)) }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.85f).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Eyebrow("UP NEXT", color = N.accentSoft)
                    Text(t("Queue"), color = N.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 2.dp))
                    Text(songCount(vm.queue.size), color = N.muted, fontSize = 12.sp)
                }
                TextButton(onClick = { saving = true }, enabled = vm.queue.isNotEmpty()) { Text(t("Save"), color = if (vm.queue.isNotEmpty()) N.accent else N.muted) }
                TextButton(onClick = { vm.clearUpcoming() }, enabled = vm.queueIndex < vm.queue.lastIndex) { Text(t("Clear upcoming"), color = if (vm.queueIndex < vm.queue.lastIndex) N.accent else N.muted) }
            }
            if (vm.queue.isEmpty()) {
                EmptyState(icon = Icons.Rounded.QueueMusic, title = "Queue is empty", subtitle = "Play a song or add some with Add to queue.")
            } else LazyColumn(flingBehavior = rememberSmoothFling(), state = state) {
                itemsIndexed(vm.queue, key = { i, t -> "${t.id}#$i" }) { i, t ->
                    val isCurrent = i == vm.queueIndex
                    var dragY by remember { mutableFloatStateOf(0f) }
                    var dragging by remember { mutableStateOf(false) }
                    val rowPx = with(LocalDensity.current) { 70.dp.toPx() }
                    val lastIndex = vm.queue.lastIndex
                    TrackRow(
                        t, isCurrent, vm.isPlaying, { vm.skipTo(i) },
                        modifier = (if (dragging) Modifier else Modifier.animateItem())
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer { translationY = dragY; if (dragging) { scaleX = 1.03f; scaleY = 1.03f; shadowElevation = 24f } },
                        selectable = false,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { vm.removeFromQueue(i) }, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.Close, tr("Remove"), tint = N.muted, modifier = Modifier.size(18.dp)) }
                                Box(
                                    Modifier.size(40.dp).pointerInput(i, lastIndex) {
                                        detectDragGestures(
                                            onDragStart = { dragging = true },
                                            onDragEnd = {
                                                val steps = Math.round(dragY / rowPx)
                                                val target = (i + steps).coerceIn(0, lastIndex)
                                                dragging = false; dragY = 0f
                                                if (target != i) vm.moveInQueue(i, target)
                                            },
                                            onDragCancel = { dragging = false; dragY = 0f },
                                            onDrag = { change, amount -> change.consume(); dragY += amount.y }
                                        )
                                    },
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Rounded.DragHandle, tr("Drag to reorder"), tint = N.muted, modifier = Modifier.size(22.dp)) }
                            }
                        }
                    )
                }
            }
        }
    }
    if (saving) TextInputDialog("Save queue as playlist", "", "Save", "Playlist name", { vm.createPlaylist(it, vm.queue) }, { saving = false })
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepSheet(onDismiss: () -> Unit) {
    val remaining by SleepTimer.remainingSec.collectAsState()
    val endOfTrack by SleepTimer.endOfTrack.collectAsState()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = N.panel, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = .18f)) }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Eyebrow("Playback", color = N.accentSoft)
            Text(t("Sleep timer"), color = N.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                when { endOfTrack -> t("Playback stops after this song"); remaining > 0 -> tf("Playback stops in %s", formatTime(remaining * 1000L)); else -> t("Choose when playback should stop") },
                color = if (remaining > 0 || endOfTrack) N.accent else N.muted, fontSize = 13.sp
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30, 45, 60, 90).forEach { m ->
                    NoirChip(tf("%s min", m), remaining in (m * 60 - 59)..(m * 60), { SleepTimer.startMinutes(m); onDismiss() })
                }
                NoirChip("End of song", endOfTrack, { SleepTimer.startEndOfTrack(); onDismiss() })
            }
            if (remaining > 0 || endOfTrack) {
                TextButton(onClick = { SleepTimer.cancel(); onDismiss() }) { Text(t("Turn off timer"), color = N.accent, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SpeedDialog(onDismiss: () -> Unit) {
    val vm = LocalVm.current
    val colors = SliderDefaults.colors(thumbColor = N.accent, activeTrackColor = N.accent, inactiveTrackColor = N.panel)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = N.panel2, shape = RoundedCornerShape(28.dp),
        title = { Text(t("Speed and pitch"), color = N.text, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("Speed"), color = N.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Box(Modifier.clip(RoundedCornerShape(50)).background(N.accent.copy(alpha = .15f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(Lang.dec(vm.speed, 2) + "×", color = N.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Slider(vm.speed, { vm.setSpeedPitch(Math.round(it * 20) / 20f, vm.pitch) }, valueRange = 0.5f..2f, steps = 29, colors = colors)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Text(t("Pitch"), color = N.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Box(Modifier.clip(RoundedCornerShape(50)).background(N.accent.copy(alpha = .15f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(Lang.dec(vm.pitch, 2) + "×", color = N.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Slider(vm.pitch, { vm.setSpeedPitch(vm.speed, Math.round(it * 20) / 20f) }, valueRange = 0.5f..2f, steps = 29, colors = colors)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t("Done"), color = N.accent, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { vm.setSpeedPitch(1f, 1f) }) { Text(t("Reset"), color = N.muted) } }
    )
}
