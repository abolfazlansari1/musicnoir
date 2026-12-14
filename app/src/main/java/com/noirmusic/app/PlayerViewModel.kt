package com.noirmusic.app

import android.app.Application
import android.app.RecoverableSecurityException
import android.content.ComponentName
import android.content.IntentSender
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.ContentUris
import android.media.MediaMetadataRetriever
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.Normalizer

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    val store = Store(app)
    private val repo = MusicRepository(app)
    private val ctx get() = getApplication<Application>()

    // ---------- library ----------
    var tracks by mutableStateOf<List<MusicTrack>>(emptyList()); private set
    var albums by mutableStateOf<List<AlbumItem>>(emptyList()); private set
    var artists by mutableStateOf<List<ArtistItem>>(emptyList()); private set
    var folders by mutableStateOf<List<FolderItem>>(emptyList()); private set
    var loading by mutableStateOf(true); private set
    var permissionGranted by mutableStateOf(false); private set
    var searchIndex by mutableStateOf<Map<Long, String>>(emptyMap()); private set
    private var rawTracks: List<MusicTrack> = emptyList()
    private val known = HashMap<Long, MusicTrack>()
    private val byId by derivedStateOf { tracks.associateBy { it.id } }

    // ---------- user edits (custom titles, covers, playlist covers) ----------
    var titleOverrides by mutableStateOf(store.trackTitles); private set
    var coverOverrides by mutableStateOf(store.trackCovers); private set
    var playlistCovers by mutableStateOf(store.loadPlaylistCovers()); private set

    // ---------- settings ----------
    var accent by mutableIntStateOf(store.accent); private set
    var amoled by mutableStateOf(store.amoled); private set
    var minDurationSec by mutableIntStateOf(store.minDurationSec); private set
    var includeNonMusic by mutableStateOf(store.includeNonMusic); private set
    var keepScreenOn by mutableStateOf(store.keepScreenOn); private set
    var haptics by mutableStateOf(store.haptics); private set
    var startTab by mutableIntStateOf(store.startTab); private set
    var hiddenFolders by mutableStateOf(store.hiddenFolders); private set
    var searchHistory by mutableStateOf(store.searchHistory); private set
    var notice by mutableStateOf<String?>(null)
    var toast by mutableStateOf<String?>(null); private set
    fun showToast(message: String) { toast = message }
    fun clearToast() { toast = null }
    var selection by mutableStateOf<List<MusicTrack>>(emptyList()); private set
    var selectionScope by mutableStateOf<List<MusicTrack>>(emptyList()); private set
    val selecting: Boolean get() = selection.isNotEmpty()
    var pendingShortcut by mutableStateOf<String?>(null)
    var controllerReady by mutableStateOf(false); private set
    fun clearShortcut() { pendingShortcut = null }
    var skipSilence by mutableStateOf(store.skipSilence); private set
    var sortKey by mutableIntStateOf(store.sortKey); private set
    var sortAsc by mutableStateOf(store.sortAsc); private set

    // ---------- user data ----------
    var favorites by mutableStateOf(store.favorites); private set
    var playlists by mutableStateOf(store.loadPlaylists()); private set
    var recents by mutableStateOf(store.recents); private set
    var playCounts by mutableStateOf(store.playCounts); private set

    val sortedTracks: List<MusicTrack> by derivedStateOf { sortTracks(tracks, SortKey.entries[sortKey.coerceIn(0, SortKey.entries.lastIndex)], sortAsc) }
    val favoriteTracks: List<MusicTrack> by derivedStateOf { sortedTracks.filter { it.id in favorites } }
    val recentTracks: List<MusicTrack> by derivedStateOf { recents.mapNotNull { byId[it] } }
    val recentlyAdded: List<MusicTrack> by derivedStateOf { tracks.sortedByDescending { it.dateAdded }.take(30) }
    val mostPlayed: List<MusicTrack> by derivedStateOf {
        playCounts.entries.sortedByDescending { it.value }.mapNotNull { e -> byId[e.key] }.take(50)
    }

    // ---------- playback ----------
    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    var current by mutableStateOf<MusicTrack?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    var position by mutableLongStateOf(0L); private set
    var duration by mutableLongStateOf(0L); private set
    var shuffle by mutableStateOf(false); private set
    var repeat by mutableIntStateOf(Player.REPEAT_MODE_OFF); private set
    var speed by mutableFloatStateOf(1f); private set
    var pitch by mutableFloatStateOf(1f); private set
    var queue by mutableStateOf<List<MusicTrack>>(emptyList()); private set
    var queueIndex by mutableIntStateOf(-1); private set
    var artColor by mutableStateOf<Color?>(null); private set
    var upNext by mutableStateOf<MusicTrack?>(null); private set
    private var artFor = -1L
    private var lastRecorded = -1L
    private var restored = false
    private var pendingUri: Uri? = null
    private var foreground = true
    private var coverRev = 0L

    // ---------- lyrics / delete ----------
    var lyrics by mutableStateOf<LyricsState>(LyricsState.Idle); private set
    private var lyricsFor = -1L
    private var lyricsJob: Job? = null
    var pendingDelete by mutableStateOf<IntentSender?>(null)
    private var deleting: MusicTrack? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION)) lastRecorded = -1L
            if (events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_PLAYLIST_METADATA_CHANGED
                )
            ) syncQueue()
            syncState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) recordPlay()
        }
    }

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) { scheduleReload() }
    }
    private var reloadJob: Job? = null
    private val favListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "favorites") { val f = store.favorites; if (f != favorites) favorites = f }
    }

    init {
        store.sp.registerOnSharedPreferenceChangeListener(favListener)
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val c = future.get()
                controller = c
                controllerReady = true
                c.addListener(listener)
                if (c.mediaItemCount == 0) {
                    c.shuffleModeEnabled = store.shuffle
                    c.repeatMode = store.repeat
                    c.playbackParameters = PlaybackParameters(store.speed, store.pitch)
                }
                syncQueue(); syncState()
                tryRestore()
                tryPlayPending()
            }
        }, MoreExecutors.directExecutor())
        runCatching { app.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer) }
        viewModelScope.launch {
            while (true) {
                val c = controller
                if (c != null && foreground) {
                    position = c.currentPosition.coerceAtLeast(0)
                    if (c.duration > 0) duration = c.duration
                }
                delay(if (isPlaying && foreground) 200 else 700)
            }
        }
    }

    override fun onCleared() {
        store.sp.unregisterOnSharedPreferenceChangeListener(favListener)
        runCatching { ctx.contentResolver.unregisterContentObserver(observer) }
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }

    fun setForeground(value: Boolean) {
        foreground = value
        if (value) { syncState(); controller?.let { position = it.currentPosition.coerceAtLeast(0) } }
    }

    // ---------- library loading ----------
    fun onPermission(granted: Boolean) {
        permissionGranted = granted
        if (granted) loadLibrary() else loading = false
    }

    fun loadLibrary(silent: Boolean = false) {
        if (!permissionGranted) return
        viewModelScope.launch {
            if (!silent) loading = true
            val list = withContext(Dispatchers.IO) {
                runCatching { repo.loadAudio(minDurationSec * 1000L, includeNonMusic) }.getOrDefault(emptyList())
                    .filter { it.folder !in hiddenFolders }
            }
            rawTracks = list
            applyLibrary(list)
            loading = false
            ArtCache.forgetMisses()
            prefetchArt(sortedTracks)
            tryRestore()
            syncQueue(); syncState()
        }
    }

    private var prefetchJob: kotlinx.coroutines.Job? = null
    /** Warm the artwork cache in the background so lists never wait on image decoding while scrolling. */
    private fun prefetchArt(list: List<MusicTrack>) {
        prefetchJob?.cancel()
        val ctx = getApplication<Application>().applicationContext
        val batch = list.take(450)
        prefetchJob = viewModelScope.launch(Dispatchers.Default) {
            for (t in batch) { this.ensureActive(); ArtCache.load(ctx, t.id, t.uri, t.artworkUri, 160) }
        }
    }

    private fun scheduleReload() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch { delay(1500); loadLibrary(silent = true) }
    }

    private suspend fun applyLibrary(raw: List<MusicTrack>) {
        val overrides = titleOverrides
        val grouped = withContext(Dispatchers.Default) {
            val list = if (overrides.isEmpty()) raw else raw.map { t -> overrides[t.id]?.takeIf { it != t.title }?.let { t.copy(title = it) } ?: t }
            val al = list.groupBy { it.albumKey }.map { (id, ts) ->
                val sorted = ts.sortedWith(compareBy({ it.trackNo }, { it.title.lowercase() }))
                val artistNames = ts.map { it.artist }.distinct()
                AlbumItem(id, ts.first().album, if (artistNames.size == 1) artistNames[0] else tr("Various artists"), sorted)
            }.sortedBy { it.name.lowercase() }
            val ar = list.groupBy { it.artist.lowercase() }.map { (_, ts) ->
                ArtistItem(ts.first().artist, ts, ts.map { it.albumId }.distinct().size)
            }.sortedBy { it.name.lowercase() }
            val fo = list.groupBy { it.folder }.map { (path, ts) ->
                FolderItem(path, if (path == "Internal storage" || path == "External") tr(path) else path.substringAfterLast('/').ifBlank { path }, ts)
            }.sortedBy { it.name.lowercase() }
            val index = list.associate { it.id to normalize("${it.title} ${it.artist} ${it.album}") }
            Triple(Triple(al, ar, fo), index, list)
        }
        val (groups, index, list) = grouped
        searchIndex = index
        tracks = list
        known.putAll(list.associateBy { it.id })
        albums = groups.first; artists = groups.second; folders = groups.third
    }

    // ---------- settings ----------
    fun chooseAccent(i: Int) { accent = i; store.accent = i }
    fun chooseAmoled(v: Boolean) { amoled = v; store.amoled = v }
    fun chooseSkipSilence(v: Boolean) { skipSilence = v; store.skipSilence = v }
    fun setMinDuration(sec: Int) { minDurationSec = sec; store.minDurationSec = sec; loadLibrary(silent = true) }
    fun chooseIncludeNonMusic(v: Boolean) { includeNonMusic = v; store.includeNonMusic = v; loadLibrary(silent = true) }
    fun setSort(key: Int, asc: Boolean) { sortKey = key; sortAsc = asc; store.sortKey = key; store.sortAsc = asc }

    fun chooseKeepScreenOn(v: Boolean) { keepScreenOn = v; store.keepScreenOn = v }
    fun chooseHaptics(v: Boolean) { haptics = v; store.haptics = v }
    fun chooseStartTab(v: Int) { startTab = v; store.startTab = v }
    fun chooseLanguage(code: String) { Lang.set(code); store.language = code; loadLibrary(silent = true) }

    fun hideFolder(path: String) { hiddenFolders = hiddenFolders + path; store.hiddenFolders = hiddenFolders; loadLibrary(silent = true); showToast(tr("Folder hidden. Show it again in Settings")) }
    fun unhideFolder(path: String) { hiddenFolders = hiddenFolders - path; store.hiddenFolders = hiddenFolders; loadLibrary(silent = true) }

    fun addSearch(q: String) {
        val s = q.trim()
        if (s.length < 2) return
        searchHistory = (listOf(s) + searchHistory.filter { !it.equals(s, true) }).take(8)
        store.searchHistory = searchHistory
    }
    fun clearSearchHistory() { searchHistory = emptyList(); store.searchHistory = emptyList() }

    // ---------- multi-select ----------
    fun toggleSelect(t: MusicTrack, scope: List<MusicTrack>? = null) {
        if (scope != null) selectionScope = scope
        selection = if (selection.any { it.id == t.id }) selection.filter { it.id != t.id } else selection + t
        if (selection.isEmpty()) selectionScope = emptyList()
    }
    fun clearSelection() { selection = emptyList(); selectionScope = emptyList() }
    fun selectAll(list: List<MusicTrack>) { selection = list; selectionScope = list }
    fun selectAllScope() { if (selectionScope.isNotEmpty()) selection = selectionScope }
    val allSelected: Boolean get() = selectionScope.isNotEmpty() && selection.size >= selectionScope.size
    fun playNextAll(list: List<MusicTrack>) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) { play(list); return }
        known.putAll(list.associateBy { it.id })
        c.addMediaItems(c.currentMediaItemIndex + 1, list.map(::toItem))
        showToast(tf("%s songs will play next", list.size))
    }
    fun favoriteAll(list: List<MusicTrack>) {
        favorites = favorites + list.map { it.id }
        store.favorites = favorites
        showToast(tf("Added %s songs to favorites", list.size))
    }

    // ---------- backup / restore ----------
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    fun ref(id: Long): JSONObject? {
                        val t = known[id] ?: return null
                        return JSONObject().put("id", t.id).put("title", t.title).put("artist", t.artist)
                    }
                    val o = JSONObject().put("app", "NoirMusic").put("version", 1)
                    o.put("favorites", JSONArray().also { a -> favorites.mapNotNull { ref(it) }.forEach { a.put(it) } })
                    val pl = JSONObject()
                    playlists.forEach { (n, ids) -> pl.put(n, JSONArray().also { a -> ids.mapNotNull { ref(it) }.forEach { a.put(it) } }) }
                    o.put("playlists", pl)
                    ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(o.toString(2).toByteArray()) }
                }.isSuccess
            }
            notice = if (ok) tr("Backup saved") else tr("Backup failed")
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
            }
            if (text == null) { notice = tr("Could not read the file"); return@launch }
            try {
                val o = JSONObject(text)
                val byKey = tracks.associateBy { normalize(it.title) + "|" + normalize(it.artist) }
                fun resolve(r: JSONObject): Long? {
                    val id = r.optLong("id", -1)
                    val direct = byId[id]
                    if (direct != null && normalize(direct.title) == normalize(r.optString("title"))) return id
                    return byKey[normalize(r.optString("title")) + "|" + normalize(r.optString("artist"))]?.id
                }
                val favs = favorites.toMutableSet()
                o.optJSONArray("favorites")?.let { a -> for (i in 0 until a.length()) resolve(a.getJSONObject(i))?.let { favs.add(it) } }
                val pls = playlists.toMutableMap()
                o.optJSONObject("playlists")?.let { po ->
                    for (name in po.keys()) {
                        val a = po.getJSONArray(name)
                        val cur = pls[name].orEmpty().toMutableList()
                        for (i in 0 until a.length()) resolve(a.getJSONObject(i))?.let { if (it !in cur) cur.add(it) }
                        pls[name] = cur
                    }
                }
                favorites = favs; store.favorites = favs
                savePlaylists(pls)
                notice = tr("Backup restored")
            } catch (_: Exception) {
                notice = tr("This is not a valid backup file")
            }
        }
    }

    fun importLyrics(t: MusicTrack, uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }.toString(Charsets.UTF_8).removePrefix("\uFEFF") }.getOrNull()
            }
            if (text.isNullOrBlank()) { lyrics = LyricsState.Message(tr("That file could not be read.")); return@launch }
            val synced = Regex("\\[\\d{1,3}:\\d{2}").containsMatchIn(text)
            Lyrics.writeCache(File(ctx.filesDir, "lyrics"), t.id, Lyrics.Found(synced, text))
            lyricsFor = -1L
            loadLyrics(t)
        }
    }

    fun clearHistory() {
        recents = emptyList(); playCounts = emptyMap()
        store.recents = emptyList(); store.playCounts = emptyMap()
    }

    fun clearLyricsCache() {
        runCatching { File(ctx.filesDir, "lyrics").deleteRecursively() }
        lyrics = LyricsState.Idle; lyricsFor = -1L
    }

    // ---------- playback sync ----------
    /**
     * Resolves a controller item to a track. Falls back to the item's metadata when the id is not in
     * [known] (for example after the process was restarted), so [queue] never drops entries and its
     * indices always match the player's media item indices.
     */
    private fun trackFor(item: MediaItem?): MusicTrack? {
        if (item == null) return null
        val id = item.mediaId.toLongOrNull() ?: return null
        known[id]?.let { return it }
        val meta = item.mediaMetadata
        val title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: tr("Unknown title")
        val artist = meta.artist?.toString()?.takeIf { it.isNotBlank() } ?: tr("Unknown artist")
        val album = meta.albumTitle?.toString()?.takeIf { it.isNotBlank() } ?: tr("Unknown album")
        val t = MusicTrack(id, title, artist, album, 0L, item.localConfiguration?.uri ?: Uri.EMPTY, 0L, null, folder = "External")
        known[id] = t
        return t
    }

    private fun syncQueue() {
        val c = controller ?: return
        val n = c.mediaItemCount
        val list = ArrayList<MusicTrack>(n)
        for (i in 0 until n) trackFor(c.getMediaItemAt(i))?.let { list.add(it) }
        queue = list
    }

    private fun syncState() {
        val c = controller ?: return
        isPlaying = c.isPlaying
        shuffle = c.shuffleModeEnabled
        repeat = c.repeatMode
        speed = c.playbackParameters.speed
        pitch = c.playbackParameters.pitch
        queueIndex = c.currentMediaItemIndex
        val now = trackFor(c.currentMediaItem)
        if (now?.id != current?.id) {
            current = now
            if (now != null) updateArtColor(now) else artColor = null
        }
        duration = if (c.duration > 0) c.duration else (current?.duration ?: 0L)
        val ni = c.nextMediaItemIndex
        upNext = if (ni in 0 until c.mediaItemCount) trackFor(c.getMediaItemAt(ni)) else null
    }

    private fun updateArtColor(t: MusicTrack) {
        if (artFor == t.id) return
        artFor = t.id
        viewModelScope.launch { val col = ArtCache.accentFor(ctx, t); if (artFor == t.id) artColor = col }
    }

    private fun recordPlay() {
        val id = current?.id ?: return
        if (id == lastRecorded) return
        lastRecorded = id
        recents = (listOf(id) + recents.filter { it != id }).take(40)
        playCounts = playCounts + (id to ((playCounts[id] ?: 0) + 1))
        store.recents = recents; store.playCounts = playCounts
    }

    private fun tryRestore() {
        val c = controller ?: return
        if (restored || tracks.isEmpty()) return
        restored = true
        if (c.mediaItemCount > 0) return
        val list = store.lastQueue.mapNotNull { byId[it] }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == store.lastCurrentId }.coerceAtLeast(0)
        c.setMediaItems(list.map(::toItem), idx, store.lastPosition)
        c.prepare()
    }

    private fun toItem(t: MusicTrack): MediaItem {
        val artVersion = if (t.id in coverOverrides) coverRev + 1 else 0L
        val meta = MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist).setAlbumTitle(t.album)
            .setIsPlayable(true).setIsBrowsable(false)
            .setArtworkUri(ArtProvider.uriFor(t, artVersion)).build()
        return MediaItem.Builder().setUri(t.uri).setMediaId(t.id.toString()).setMediaMetadata(meta).build()
    }

    // ---------- open an audio file from outside the app ----------
    fun playExternal(uri: Uri) { pendingUri = uri; tryPlayPending() }

    private fun tryPlayPending() {
        val uri = pendingUri ?: return
        if (controller == null) return
        pendingUri = null
        viewModelScope.launch {
            val track = withContext(Dispatchers.IO) { resolveExternal(uri) }
            play(listOf(track))
        }
    }

    private fun resolveExternal(uri: Uri): MusicTrack {
        val mediaId = runCatching { if (uri.authority == "media") ContentUris.parseId(uri) else -1L }.getOrDefault(-1L)
        tracks.firstOrNull { it.id == mediaId }?.let { return it }
        var title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { null } ?: tr("Unknown title")
        var artist = tr("Unknown artist"); var album = tr("Unknown album"); var dur = 0L
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
        } finally { runCatching { r.release() } }
        val id = -(Math.abs(uri.toString().hashCode().toLong()) + 1_000_000L)
        return MusicTrack(id, title, artist, album, dur, uri, 0L, null, folder = "External")
    }

    // ---------- playback actions ----------
    fun play(list: List<MusicTrack>, start: Int = 0, shuffleOn: Boolean? = null) {
        val c = controller ?: return
        if (list.isEmpty()) return
        val idx = start.coerceIn(0, list.lastIndex)
        // very large queues are windowed around the chosen track to keep the session snappy
        val from = if (list.size > 1000) (idx - 200).coerceAtLeast(0) else 0
        val to = if (list.size > 1000) (from + 1000).coerceAtMost(list.size) else list.size
        val window = list.subList(from, to)
        known.putAll(window.associateBy { it.id })
        shuffleOn?.let { c.shuffleModeEnabled = it; store.shuffle = it }
        c.setMediaItems(window.map(::toItem), idx - from, 0L)
        c.prepare(); c.play()
    }

    fun playShuffled(list: List<MusicTrack>) {
        if (list.isEmpty()) return
        play(list, (list.indices).random(), true)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else { if (c.playbackState == Player.STATE_IDLE) c.prepare(); c.play() }
    }

    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }
    fun seekTo(ms: Long) { controller?.seekTo(ms); position = ms }
    fun seekBy(deltaMs: Long) { if (duration > 0) seekTo((position + deltaMs).coerceIn(0L, duration)) }
    fun seekFraction(f: Float) { if (duration > 0) seekTo((duration * f).toLong()) }
    fun skipTo(index: Int) { controller?.let { if (index in 0 until it.mediaItemCount && index != it.currentMediaItemIndex) { it.seekToDefaultPosition(index) } } }

    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled; store.shuffle = it.shuffleModeEnabled } }
    fun cycleRepeat() {
        controller?.let {
            val next = when (it.repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF }
            it.repeatMode = next; store.repeat = next
        }
    }

    fun setSpeedPitch(s: Float, p: Float) {
        controller?.playbackParameters = PlaybackParameters(s, p)
        store.speed = s; store.pitch = p
        speed = s; pitch = p
    }

    fun playNext(t: MusicTrack) {
        val c = controller ?: return
        known[t.id] = t
        if (c.mediaItemCount == 0) { play(listOf(t)); return }
        c.addMediaItem(c.currentMediaItemIndex + 1, toItem(t))
        showToast(tr("Playing next"))
    }

    fun addToQueue(t: MusicTrack) {
        val c = controller ?: return
        known[t.id] = t
        if (c.mediaItemCount == 0) { play(listOf(t)); return }
        c.addMediaItem(toItem(t))
        showToast(tr("Added to queue"))
    }

    fun addAllToQueue(list: List<MusicTrack>) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) { play(list); return }
        known.putAll(list.associateBy { it.id })
        c.addMediaItems(list.map(::toItem))
        showToast(tf("Added %s songs to queue", list.size))
    }

    fun removeFromQueue(index: Int) { controller?.let { if (index in 0 until it.mediaItemCount) it.removeMediaItem(index) } }
    fun moveInQueue(from: Int, to: Int) { controller?.let { if (from in 0 until it.mediaItemCount && to in 0 until it.mediaItemCount) it.moveMediaItem(from, to) } }
    fun clearUpcoming() {
        controller?.let { if (it.currentMediaItemIndex + 1 < it.mediaItemCount) it.removeMediaItems(it.currentMediaItemIndex + 1, it.mediaItemCount) }
    }

    // ---------- favorites & playlists ----------
    fun isFavorite(id: Long) = id in favorites
    fun toggleFavorite(t: MusicTrack) {
        val removing = t.id in favorites
        favorites = if (removing) favorites - t.id else favorites + t.id
        store.favorites = favorites
        showToast(if (removing) tr("Removed from favorites") else tr("Added to favorites"))
    }

    fun createPlaylist(name: String, initial: List<MusicTrack> = emptyList()): Boolean {
        val n = name.trim()
        if (n.isEmpty() || playlists.keys.any { it.equals(n, true) }) return false
        savePlaylists(playlists + (n to initial.map { it.id }.distinct()))
        showToast(if (initial.isEmpty()) tr("Playlist created") else tf("Saved to \"%s\"", n))
        return true
    }

    fun renamePlaylist(old: String, new: String): Boolean {
        val n = new.trim()
        if (n.isEmpty() || (!old.equals(n, true) && playlists.keys.any { it.equals(n, true) })) return false
        val ids = playlists[old] ?: return false
        savePlaylists((playlists - old) + (n to ids))
        playlistCovers[old]?.let { fn ->
            playlistCovers = (playlistCovers - old) + (n to fn)
            store.savePlaylistCovers(playlistCovers)
        }
        return true
    }

    fun deletePlaylist(name: String) {
        savePlaylists(playlists - name)
        playlistCovers[name]?.let { fn ->
            playlistCovers = playlistCovers - name
            store.savePlaylistCovers(playlistCovers)
            CoverStore.delete(ctx, CoverStore.PLAYLIST_DIR, fn)
        }
    }

    fun addToPlaylist(name: String, list: List<MusicTrack>) {
        val cur = playlists[name] ?: return
        savePlaylists(playlists + (name to (cur + list.map { it.id }.filter { it !in cur }).distinct()))
        showToast(if (list.size == 1) tf("Added to \"%s\"", name) else tf("Added %s songs to \"%s\"", list.size, name))
    }

    fun removeFromPlaylist(name: String, id: Long) {
        val cur = playlists[name] ?: return
        savePlaylists(playlists + (name to cur.filter { it != id }))
    }

    fun playlistTracks(name: String): List<MusicTrack> = playlists[name].orEmpty().mapNotNull { byId[it] }

    private fun savePlaylists(m: Map<String, List<Long>>) {
        playlists = m.toSortedMap(compareBy<String> { it.lowercase() })
        store.savePlaylists(playlists)
    }

    // ---------- playlist covers ----------
    fun playlistCoverPath(name: String): String? =
        playlistCovers[name]?.let { fn -> CoverStore.file(ctx, CoverStore.PLAYLIST_DIR, fn).takeIf { it.exists() }?.absolutePath }

    fun setPlaylistCover(name: String, uri: Uri) {
        viewModelScope.launch {
            val fn = "pl_${System.nanoTime()}.jpg"
            val ok = withContext(Dispatchers.IO) { CoverStore.saveSquare(ctx, uri, CoverStore.PLAYLIST_DIR, fn) }
            if (!ok) { showToast(tr("Could not load that image")); return@launch }
            val old = playlistCovers[name]
            playlistCovers = playlistCovers + (name to fn)
            store.savePlaylistCovers(playlistCovers)
            if (old != null) CoverStore.delete(ctx, CoverStore.PLAYLIST_DIR, old)
            showToast(tr("Playlist cover updated"))
        }
    }

    fun removePlaylistCover(name: String) {
        val old = playlistCovers[name] ?: return
        playlistCovers = playlistCovers - name
        store.savePlaylistCovers(playlistCovers)
        CoverStore.delete(ctx, CoverStore.PLAYLIST_DIR, old)
        showToast(tr("Playlist cover removed"))
    }

    // ---------- song title and cover edits ----------
    fun hasCustomCover(id: Long): Boolean = id in coverOverrides

    fun renameTrack(t: MusicTrack, newTitle: String): Boolean {
        val n = newTitle.trim()
        if (n.isEmpty()) return false
        val original = rawTracks.firstOrNull { it.id == t.id }?.title ?: t.title
        val map = titleOverrides.toMutableMap()
        if (n == original) map.remove(t.id) else map[t.id] = n
        titleOverrides = map
        store.trackTitles = map
        viewModelScope.launch {
            if (rawTracks.isNotEmpty()) applyLibrary(rawTracks)
            known[t.id]?.let { refreshTrackMeta(it) }
            showToast(tr("Title updated"))
        }
        return true
    }

    fun setTrackCover(t: MusicTrack, uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { CoverStore.saveSquare(ctx, uri, CoverStore.TRACK_DIR, "${t.id}.jpg") }
            if (!ok) { showToast(tr("Could not load that image")); return@launch }
            coverOverrides = coverOverrides + (t.id to "${t.id}.jpg")
            store.trackCovers = coverOverrides
            coverRev++
            ArtCache.invalidate(ctx, t.id)
            artFor = -1L
            known[t.id]?.let { refreshTrackMeta(it) }
            current?.let { if (it.id == t.id) updateArtColor(it) }
            showToast(tr("Cover updated"))
        }
    }

    fun removeTrackCover(t: MusicTrack) {
        if (t.id !in coverOverrides) return
        coverOverrides = coverOverrides - t.id
        store.trackCovers = coverOverrides
        coverRev++
        CoverStore.delete(ctx, CoverStore.TRACK_DIR, "${t.id}.jpg")
        ArtCache.invalidate(ctx, t.id)
        artFor = -1L
        known[t.id]?.let { refreshTrackMeta(it) }
        current?.let { if (it.id == t.id) updateArtColor(it) }
        showToast(tr("Cover removed"))
    }

    /** Replaces the player's media item with fresh metadata so the player, notification and queue show the edit. */
    private fun refreshTrackMeta(t: MusicTrack) {
        val c = controller ?: return
        known[t.id] = t
        val idx = (0 until c.mediaItemCount).firstOrNull { c.getMediaItemAt(it).mediaId == t.id.toString() }
        if (idx == null) { syncQueue(); syncState(); return }
        val isCurrent = idx == c.currentMediaItemIndex
        val pos = if (isCurrent) c.currentPosition.coerceAtLeast(0) else 0L
        val wasPlaying = c.playWhenReady
        runCatching {
            c.replaceMediaItem(idx, toItem(t))
            if (isCurrent) {
                if (pos > 0) c.seekTo(idx, pos)
                if (wasPlaying) { c.prepare(); c.play() }
            }
        }
        if (current?.id == t.id) current = t
        syncQueue(); syncState()
    }

    // ---------- artwork cache ----------
    fun artworkCacheBytes(): Long = runCatching {
        File(ctx.cacheDir, "art").walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    fun clearArtworkCache() {
        ArtCache.clearAll()
        runCatching { File(ctx.cacheDir, "art").deleteRecursively() }
        showToast(tr("Artwork cache cleared"))
    }

    // ---------- delete ----------
    fun canDelete() = Build.VERSION.SDK_INT >= 29

    fun requestDelete(t: MusicTrack) {
        val r = ctx.contentResolver
        if (Build.VERSION.SDK_INT >= 30) {
            deleting = t
            pendingDelete = MediaStore.createDeleteRequest(r, listOf(t.uri)).intentSender
        } else if (Build.VERSION.SDK_INT >= 29) {
            deleteApi29(t)
        }
    }

    @RequiresApi(29)
    private fun deleteApi29(t: MusicTrack) {
        try {
            if (ctx.contentResolver.delete(t.uri, null, null) > 0) onDeleted(t)
        } catch (e: RecoverableSecurityException) {
            deleting = t
            pendingDelete = e.userAction.actionIntent.intentSender
        } catch (_: Exception) {}
    }

    fun onDeleteResult(ok: Boolean) {
        pendingDelete = null
        val t = deleting
        deleting = null
        if (!ok || t == null) return
        if (Build.VERSION.SDK_INT == 29) deleteApi29(t) else onDeleted(t)
    }

    private fun onDeleted(t: MusicTrack) {
        controller?.let { c ->
            for (i in c.mediaItemCount - 1 downTo 0) if (c.getMediaItemAt(i).mediaId == t.id.toString()) c.removeMediaItem(i)
        }
        if (t.id in favorites) { favorites = favorites - t.id; store.favorites = favorites }
        if (t.id in titleOverrides) { titleOverrides = titleOverrides - t.id; store.trackTitles = titleOverrides }
        if (t.id in coverOverrides) { coverOverrides = coverOverrides - t.id; store.trackCovers = coverOverrides; coverRev++ }
        CoverStore.delete(ctx, CoverStore.TRACK_DIR, "${t.id}.jpg")
        ArtCache.invalidate(ctx, t.id)
        savePlaylists(playlists.mapValues { (_, ids) -> ids.filter { it != t.id } })
        loadLibrary(silent = true)
    }

    // ---------- lyrics ----------
    fun loadLyrics(t: MusicTrack, force: Boolean = false) {
        if (!force && lyricsFor == t.id && lyrics !is LyricsState.Message) return
        lyricsFor = t.id
        lyricsJob?.cancel()
        lyrics = LyricsState.Loading
        val dir = File(ctx.filesDir, "lyrics")
        lyricsJob = viewModelScope.launch {
            val result: LyricsState = withContext(Dispatchers.IO) {
                try {
                    val cached = if (force) null else Lyrics.readCache(dir, t.id)
                    val found = cached ?: Lyrics.fetch(t.copy(artist = if (Lang.isUnknown(t.artist)) "Unknown artist" else t.artist, album = if (Lang.isUnknown(t.album)) "Unknown album" else t.album))?.also { Lyrics.writeCache(dir, t.id, it) }
                    when {
                        found == null -> LyricsState.Message(tr("No lyrics found for this track."))
                        found.instrumental -> LyricsState.Message(tr("This track is instrumental."))
                        else -> LyricsState.Loaded(Lyrics.toLines(found), found.synced, if (cached != null) tr("Saved") else "LRCLIB")
                    }
                } catch (_: IOException) {
                    LyricsState.Message(tr("Could not load lyrics. Check your internet connection."))
                } catch (_: Exception) {
                    LyricsState.Message(tr("Lyrics could not be read."))
                }
            }
            if (lyricsFor == t.id) lyrics = result
        }
    }

    companion object {
        fun sortTracks(list: List<MusicTrack>, key: SortKey, asc: Boolean): List<MusicTrack> {
            val cmp: Comparator<MusicTrack> = when (key) {
                SortKey.TITLE -> compareBy { normalize(it.title) }
                SortKey.ARTIST -> compareBy<MusicTrack> { normalize(it.artist) }.thenBy { normalize(it.title) }
                SortKey.ALBUM -> compareBy<MusicTrack> { normalize(it.album) }.thenBy { it.trackNo }
                SortKey.DATE -> compareBy { it.dateAdded }
                SortKey.DURATION -> compareBy { it.duration }
            }
            return list.sortedWith(if (asc) cmp else cmp.reversed())
        }

        /** Lowercase, strip diacritics and unify Arabic/Persian letter variants so search and sorting feel natural. */
        fun normalize(s: String): String {
            val d = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .replace('ي', 'ی').replace('ك', 'ک').replace('ة', 'ه').replace('ۀ', 'ه')
            return d.lowercase().trim()
        }
    }
}
