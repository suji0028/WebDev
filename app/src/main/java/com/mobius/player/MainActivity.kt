package com.mobius.player

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.delay
import java.util.Locale

private val Black = Color(0xFF080808)
private val Surface = Color(0xFF191919)
private val Red = Color(0xFFE34853)
private val Muted = Color(0xFF999397)

class MainActivity : ComponentActivity() {
    private var controller: MediaController? = null
    private var future: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        future = MediaController.Builder(this, token).buildAsync()
        future?.addListener({
            try { controller = future?.get() } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(this))

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Black, surface = Surface, primary = Red,
                onBackground = Color.White, onSurface = Color.White
            )) {
                MobiusScreen(
                    context = this,
                    player = { controller },
                    play = { list, index -> playSongs(list, index) }
                )
            }
        }
    }

    private fun playSongs(list: List<Song>, index: Int) {
        val p = controller ?: return
        val media = list.map { song ->
            MediaItem.Builder().setUri(song.uri).setMediaMetadata(
                MediaMetadata.Builder().setTitle(song.title)
                    .setArtist(song.artist).setAlbumTitle(song.album)
                    .setArtworkUri(song.artwork).build()
            ).build()
        }
        p.setMediaItems(media, index, 0L)
        p.prepare()
        p.play()
    }

    override fun onDestroy() {
        future?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}

@Composable
private fun MobiusScreen(
    context: Context,
    player: () -> MediaController?,
    play: (List<Song>, Int) -> Unit
) {
    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("All Songs") }
    var granted by remember { mutableStateOf(hasAudioPermission(context)) }
    var title by remember { mutableStateOf("Choose a track") }
    var artist by remember { mutableStateOf("Your library is waiting") }
    var playing by remember { mutableStateOf(false) }
    var duration by remember { mutableLongStateOf(0L) }
    var position by remember { mutableLongStateOf(0L) }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        granted = ok
        if (ok) songs = MusicRepository.load(context)
    }

    LaunchedEffect(granted) {
        if (granted) songs = MusicRepository.load(context)
    }
    LaunchedEffect(Unit) {
        while (true) {
            player()?.let { p ->
                p.currentMediaItem?.mediaMetadata?.let {
                    title = it.title?.toString() ?: title
                    artist = it.artist?.toString() ?: artist
                }
                playing = p.isPlaying
                duration = p.duration.coerceAtLeast(0L)
                position = p.currentPosition.coerceAtLeast(0L)
            }
            delay(450)
        }
    }

    val visible = songs.filter {
        val q = query.trim().lowercase(Locale.getDefault())
        q.isEmpty() || it.title.lowercase().contains(q) ||
            it.artist.lowercase().contains(q) || it.album.lowercase().contains(q)
    }

    Scaffold(
        containerColor = Black,
        bottomBar = {
            Column(Modifier.background(Black)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .background(Surface).clickable { tab = "Now Playing" }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Art(title, Modifier.size(44.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                        Text(artist, color = Muted, maxLines = 1, fontSize = 11.sp)
                    }
                    IconButton(onClick = {
                        player()?.let { if (it.isPlaying) it.pause() else it.play() }
                    }) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White) }
                }
                NavigationBar(containerColor = Surface) {
                    listOf(
                        "All Songs" to Icons.Default.LibraryMusic,
                        "Albums" to Icons.Default.Album,
                        "Search" to Icons.Default.Search,
                        "Now Playing" to Icons.Default.GraphicEq
                    ).forEach { (name, icon) ->
                        NavigationBarItem(
                            selected = tab == name, onClick = { tab = name },
                            icon = { Icon(icon, null) }, label = { Text(name, fontSize = 9.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Red, indicatorColor = Red.copy(alpha = .15f),
                                unselectedIconColor = Muted, selectedTextColor = Color.White,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .background(Brush.verticalGradient(listOf(Color(0xFF21090D), Black, Black)))
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFB8B4FF)), contentAlignment = Alignment.Center) {
                    Text("∞", color = Color(0xFF28151D), fontSize = 38.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("M O B I U S", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(tab, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(onClick = { if (granted) songs = MusicRepository.load(context) }) {
                    Icon(Icons.Default.Refresh, "Rescan", tint = Color.White)
                }
            }
            Spacer(Modifier.height(20.dp))

            if (tab == "Search") {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Songs, artists, albums…", color = Muted) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true, shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Red, unfocusedBorderColor = Surface,
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White
                    )
                )
                Spacer(Modifier.height(14.dp))
            } else if (tab == "All Songs") {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    ActionPill(Icons.Default.Shuffle, "Shuffle") {
                        if (songs.isNotEmpty()) play(songs.shuffled(), 0)
                    }
                    ActionPill(Icons.Default.PlayArrow, "Play all") {
                        if (songs.isNotEmpty()) play(songs, 0)
                    }
                    ActionPill(Icons.Default.Search, "Find") { tab = "Search" }
                }
                Spacer(Modifier.height(18.dp))
            }

            if (!granted) {
                EmptyLibrary("Allow audio access", "Mobius needs permission to scan music stored on this phone.", "Grant access") {
                    permission.launch(audioPermission())
                }
            } else when (tab) {
                "Albums" -> {
                    val albums = songs.groupBy { it.album }
                    Text("${albums.size} ALBUMS", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(albums.keys.toList()) { album ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                    .background(Surface).clickable {
                                        val list = albums[album].orEmpty()
                                        if (list.isNotEmpty()) play(list, 0)
                                    }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Art(album, Modifier.size(54.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(album, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${albums[album]?.size ?: 0} tracks", color = Muted, fontSize = 12.sp)
                                }
                                Icon(Icons.Default.PlayCircle, null, tint = Red)
                            }
                        }
                    }
                }
                "Now Playing" -> {
                    val p = player()
                    Spacer(Modifier.height(30.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Art(title, Modifier.size(260.dp)) }
                    Spacer(Modifier.height(24.dp))
                    Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = Muted)
                    Slider(
                        value = position.toFloat().coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
                        onValueChange = { position = it.toLong() },
                        onValueChangeFinished = { if (duration > 0) p?.seekTo(position) },
                        valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = Red, activeTrackColor = Red)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(clock(position), color = Muted, fontSize = 11.sp)
                        Text(clock(duration), color = Muted, fontSize = 11.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { p?.shuffleModeEnabled = !(p?.shuffleModeEnabled ?: false) }) { Icon(Icons.Default.Shuffle, null, tint = Muted) }
                        IconButton(onClick = { p?.seekToPrevious() }) { Icon(Icons.Default.SkipPrevious, null, modifier = Modifier.size(36.dp)) }
                        FilledIconButton(
                            onClick = { if (p?.isPlaying == true) p.pause() else p?.play() },
                            modifier = Modifier.size(66.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Red)
                        ) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(34.dp)) }
                        IconButton(onClick = { p?.seekToNext() }) { Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(36.dp)) }
                        IconButton(onClick = { p?.repeatMode = if (p?.repeatMode == 2) 0 else 2 }) { Icon(Icons.Default.Repeat, null, tint = Muted) }
                    }
                }
                else -> {
                    Text("${visible.size} TRACKS", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.height(8.dp))
                    if (visible.isEmpty()) {
                        EmptyLibrary(
                            if (songs.isEmpty()) "No music found" else "No matches",
                            if (songs.isEmpty()) "Add audio files to your phone, then rescan your library." else "Try another title, artist or album.",
                            "Rescan library"
                        ) { songs = MusicRepository.load(context) }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(visible, key = { it.id }) { song ->
                                SongRow(song) { play(visible, visible.indexOf(song)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, click: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(28.dp)).background(Surface)
            .clickable(onClick = click).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SongRow(song: Song, click: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
            .clickable(onClick = click).padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Art(song.album, Modifier.size(53.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${song.artist} • ${song.album}", color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(clock(song.duration), color = Muted, fontSize = 11.sp)
        Spacer(Modifier.width(5.dp))
        Icon(Icons.Default.MoreVert, null, tint = Muted)
    }
}

@Composable
private fun Art(seed: String, modifier: Modifier = Modifier) {
    val colors = when (seed.hashCode().ushr(1) % 5) {
        0 -> listOf(Color(0xFF4B1019), Color(0xFFB52B36))
        1 -> listOf(Color(0xFF14232A), Color(0xFF476B75))
        2 -> listOf(Color(0xFF332044), Color(0xFF9B527B))
        3 -> listOf(Color(0xFF6B3518), Color(0xFFE49A3B))
        else -> listOf(Color(0xFF1B263D), Color(0xFF697CB4))
    }
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center
    ) { Text("♪", color = Color.White.copy(alpha = .85f), fontSize = 38.sp) }
}

@Composable
private fun EmptyLibrary(title: String, subtitle: String, action: String, click: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 55.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.LibraryMusic, null, tint = Red, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(subtitle, color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Button(onClick = click, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text(action) }
    }
}

private fun audioPermission() =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasAudioPermission(context: Context) =
    ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED

private fun clock(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
