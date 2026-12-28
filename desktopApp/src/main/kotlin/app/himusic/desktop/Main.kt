package app.himusic.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.himusic.compose.preferences.CommonPreferencesHolder
import app.himusic.compose.preferences.DesktopPreferenceStore
import app.himusic.core.data.db.DesktopLibraryRepository
import app.himusic.core.data.player.PlaybackState
import app.himusic.core.data.player.PlaybackTrack
import app.himusic.providers.innertube.Innertube
import app.himusic.providers.innertube.models.bodies.BrowseBody
import app.himusic.providers.innertube.models.bodies.SearchBody
import app.himusic.providers.innertube.requests.discoverPage
import app.himusic.providers.innertube.requests.playlistPage
import app.himusic.providers.innertube.requests.searchPage
import app.himusic.providers.innertube.utils.from
import app.himusic.providers.lrclib.LrcLib
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object DesktopPreferences : CommonPreferencesHolder(DesktopPreferenceStore("preferences")) {
    var darkTheme by boolean(defaultValue = true)
}

private enum class DesktopTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Search("Search", Icons.Rounded.Search),
    Favorites("Favorites", Icons.Rounded.Favorite),
    Recent("Recent", Icons.Rounded.History),
    Queue("Queue", Icons.AutoMirrored.Rounded.QueueMusic)
}

private val HiMusicDarkScheme = darkColorScheme(
    primary = Color(0xff7b83ff),
    onPrimary = Color(0xff0b0e38),
    primaryContainer = Color(0xff2c328a),
    onPrimaryContainer = Color(0xffe0e2ff),
    secondary = Color(0xffb8c4ff),
    background = Color(0xff121318),
    surface = Color(0xff181920),
    surfaceVariant = Color(0xff232530),
    surfaceContainerHigh = Color(0xff242632),
    onBackground = Color(0xffe6e6eb),
    onSurface = Color(0xffe6e6eb),
    onSurfaceVariant = Color(0xffa7a9b4)
)

private val HiMusicLightScheme = lightColorScheme(
    primary = Color(0xff3e44ce),
    onPrimary = Color.White,
    primaryContainer = Color(0xffe0e2ff),
    onPrimaryContainer = Color(0xff0b0e38),
    secondary = Color(0xff5a5d72),
    background = Color(0xfffafafe),
    surface = Color(0xffffffff),
    surfaceVariant = Color(0xffeeeff6),
    surfaceContainerHigh = Color(0xffe8e9f2),
    onBackground = Color(0xff1b1b22),
    onSurface = Color(0xff1b1b22),
    onSurfaceVariant = Color(0xff5a5c68)
)

fun main() = application {
    val libraryRepository = remember { DesktopLibraryRepository() }
    val playerController = remember { DesktopPlayerController(libraryRepository) }
    val playbackState by playerController.state.collectAsState()
    var isWindowVisible by remember { mutableStateOf(true) }
    val windowState = rememberWindowState(width = 1160.dp, height = 760.dp)

    Tray(
        icon = ColorPainter(Color(0xff3e44ce)),
        tooltip = playbackState.currentTrack?.let { "HiMusic - ${it.title}" } ?: "HiMusic",
        menu = {
            Item(if (isWindowVisible) "Hide HiMusic" else "Show HiMusic") {
                isWindowVisible = !isWindowVisible
            }
            Separator()
            Item(if (playbackState.isPlaying) "Pause" else "Play") {
                playerController.togglePlayPause()
            }
            Item("Next Track") { playerController.next() }
            Item("Previous Track") { playerController.previous() }
            Separator()
            Item("Quit") {
                playerController.release()
                exitApplication()
            }
        }
    )

    Window(
        onCloseRequest = {
            playerController.release()
            exitApplication()
        },
        visible = isWindowVisible,
        state = windowState,
        title = playbackState.currentTrack?.let { "HiMusic — ${it.title}" } ?: "HiMusic",
        onPreviewKeyEvent = { event ->
            if (event.type != KeyEventType.KeyDown) return@Window false
            when {
                event.isCtrlPressed && event.key == Key.DirectionRight -> {
                    playerController.next()
                    true
                }
                event.isCtrlPressed && event.key == Key.DirectionLeft -> {
                    playerController.previous()
                    true
                }
                event.isCtrlPressed && event.key == Key.Spacebar -> {
                    playerController.togglePlayPause()
                    true
                }
                else -> false
            }
        }
    ) {
        val isDark = DesktopPreferences.darkTheme
        MaterialTheme(colorScheme = if (isDark) HiMusicDarkScheme else HiMusicLightScheme) {
            HiMusicDesktopApp(
                playbackState = playbackState,
                playerController = playerController,
                libraryRepository = libraryRepository,
                isDark = isDark,
                onToggleTheme = { DesktopPreferences.darkTheme = !isDark }
            )
        }
    }
}

@Composable
private fun HiMusicDesktopApp(
    playbackState: PlaybackState,
    playerController: DesktopPlayerController,
    libraryRepository: DesktopLibraryRepository,
    isDark: Boolean,
    onToggleTheme: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(DesktopTab.Home) }
    var showLyrics by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    val shuffleEnabled by playerController.shuffleEnabled.collectAsState()
    val repeatEnabled by playerController.repeatEnabled.collectAsState()

    var discoverPage by remember { mutableStateOf<Innertube.DiscoverPage?>(null) }
    var discoverLoading by remember { mutableStateOf(true) }

    var query by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaybackTrack>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    var lyricsText by remember { mutableStateOf<String?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }

    val favorites by libraryRepository.observeFavorites().collectAsState(initial = emptyList())
    val recent by libraryRepository.observeRecentTracks().collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        discoverPage = withContext(Dispatchers.IO) { Innertube.discoverPage()?.getOrNull() }
        discoverLoading = false
    }

    LaunchedEffect(playbackState.currentTrack?.id, showLyrics) {
        val track = playbackState.currentTrack
        if (!showLyrics || track == null) return@LaunchedEffect
        lyricsLoading = true
        lyricsText = null
        lyricsText = withContext(Dispatchers.IO) {
            val result = LrcLib.lyrics(
                artist = track.artist.orEmpty(),
                title = track.title,
                synced = false
            )?.getOrNull()?.firstOrNull()
            result?.plainLyrics ?: result?.syncedLyrics ?: "No lyrics found for this track."
        }
        lyricsLoading = false
    }

    fun performSearch() {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        searching = true
        searchError = null
        scope.launch {
            libraryRepository.recordSearchQuery(trimmed)
            val result = withContext(Dispatchers.IO) {
                Innertube.searchPage(
                    body = SearchBody(
                        query = trimmed,
                        params = Innertube.SearchFilter.Song.value
                    ),
                    fromMusicShelfRendererContent = Innertube.SongItem.Companion::from
                )
            }
            val items = result?.getOrNull()?.items.orEmpty()
            searchResults = items.map { song ->
                PlaybackTrack(
                    id = song.key,
                    title = song.info?.name.orEmpty().ifBlank { song.key },
                    artist = song.authors?.joinToString(", ") { it.name.orEmpty() },
                    album = song.album?.name,
                    durationText = song.durationText,
                    thumbnailUrl = song.thumbnail?.url
                ).withFallbackArtwork()
            }
            if (result == null || result.isFailure) {
                searchError = result?.exceptionOrNull()?.message ?: "Search failed"
            }
            searching = false
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (showNowPlaying && playbackState.currentTrack != null) {
                    NowPlayingView(
                        state = playbackState,
                        shuffleEnabled = shuffleEnabled,
                        repeatEnabled = repeatEnabled,
                        isFavorite = favorites.any { it.id == playbackState.currentTrack?.id },
                        showLyrics = showLyrics,
                        onBack = { showNowPlaying = false },
                        onToggleFavorite = {
                            playbackState.currentTrack?.let { track ->
                                scope.launch { libraryRepository.toggleFavorite(track) }
                            }
                        },
                        onToggleShuffle = { playerController.toggleQueueMode(QueueModeToggle.Shuffle) },
                        onToggleRepeat = { playerController.toggleQueueMode(QueueModeToggle.Repeat) },
                        onTogglePlayPause = { playerController.togglePlayPause() },
                        onPrevious = { playerController.previous() },
                        onNext = { playerController.next() },
                        onSeek = { playerController.seekTo(it) },
                        onToggleLyrics = { showLyrics = !showLyrics },
                        modifier = Modifier.weight(1f)
                    )
                    if (showLyrics) {
                        LyricsSidePanel(
                            track = playbackState.currentTrack,
                            loading = lyricsLoading,
                            lyrics = lyricsText
                        )
                    }
                } else {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = "HiMusic",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        DesktopTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        IconButton(onClick = onToggleTheme, modifier = Modifier.padding(bottom = 12.dp)) {
                            Icon(
                                imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle theme"
                            )
                        }
                    }

                    // Main Content
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(20.dp)) {
                        when (activeTab) {
                            DesktopTab.Home -> HomeDiscoverView(
                                discoverPage = discoverPage,
                                loading = discoverLoading,
                                onOpenAlbumOrMood = { browseId, params ->
                                    scope.launch {
                                        val page = withContext(Dispatchers.IO) {
                                            Innertube.playlistPage(
                                                BrowseBody(browseId = browseId, params = params)
                                            )?.getOrNull()
                                        }
                                        val tracks = page?.songsPage?.items.orEmpty().map { song ->
                                            PlaybackTrack(
                                                id = song.key,
                                                title = song.info?.name.orEmpty().ifBlank { song.key },
                                                artist = song.authors?.joinToString(", ") { it.name.orEmpty() },
                                                album = song.album?.name,
                                                durationText = song.durationText,
                                                thumbnailUrl = song.thumbnail?.url
                                            ).withFallbackArtwork()
                                        }
                                        if (tracks.isNotEmpty()) {
                                            playerController.playQueue(tracks, 0)
                                        }
                                    }
                                }
                            )

                            DesktopTab.Search -> Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        placeholder = { Text("Search songs, artists, or albums...") },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(28.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilledTonalButton(
                                        onClick = ::performSearch,
                                        enabled = !searching,
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Text("Search")
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                when {
                                    searching -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                    searchError != null -> Text(
                                        text = searchError.orEmpty(),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    searchResults.isEmpty() -> Box(
                                        Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Search YouTube Music to start listening",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    else -> TrackList(
                                        tracks = searchResults,
                                        currentTrackId = playbackState.currentTrack?.id,
                                        favorites = favorites,
                                        onPlay = { index -> playerController.playQueue(searchResults, index) },
                                        onToggleFavorite = { track ->
                                            scope.launch { libraryRepository.toggleFavorite(track) }
                                        }
                                    )
                                }
                            }

                            DesktopTab.Favorites -> TrackListSection(
                                title = "Favorites",
                                emptyMessage = "No favorite tracks yet",
                                tracks = favorites,
                                currentTrackId = playbackState.currentTrack?.id,
                                favorites = favorites,
                                onPlay = { index -> playerController.playQueue(favorites, index) },
                                onToggleFavorite = { track ->
                                    scope.launch { libraryRepository.toggleFavorite(track) }
                                }
                            )

                            DesktopTab.Recent -> TrackListSection(
                                title = "Recently Played",
                                emptyMessage = "No recently played tracks yet",
                                tracks = recent,
                                currentTrackId = playbackState.currentTrack?.id,
                                favorites = favorites,
                                onPlay = { index -> playerController.playQueue(recent, index) },
                                onToggleFavorite = { track ->
                                    scope.launch { libraryRepository.toggleFavorite(track) }
                                }
                            )

                            DesktopTab.Queue -> TrackListSection(
                                title = "Up Next Queue",
                                emptyMessage = "Queue is empty",
                                tracks = playbackState.queue,
                                currentTrackId = playbackState.currentTrack?.id,
                                favorites = favorites,
                                onPlay = { index -> playerController.playQueue(playbackState.queue, index) },
                                onToggleFavorite = { track ->
                                    scope.launch { libraryRepository.toggleFavorite(track) }
                                }
                            )
                        }
                    }

                    if (showLyrics) {
                        LyricsSidePanel(
                            track = playbackState.currentTrack,
                            loading = lyricsLoading,
                            lyrics = lyricsText
                        )
                    }
                }
            }

            if (!showNowPlaying || playbackState.currentTrack == null) {
                HorizontalDivider()

                MaterialPlayerBar(
                    state = playbackState,
                    showLyrics = showLyrics,
                    onToggleLyrics = { showLyrics = !showLyrics },
                    onOpenNowPlaying = { showNowPlaying = true },
                    onTogglePlayPause = { playerController.togglePlayPause() },
                    onPrevious = { playerController.previous() },
                    onNext = { playerController.next() },
                    onSeek = { playerController.seekTo(it) }
                )
            }
        }
    }
}

@Composable
private fun LyricsSidePanel(
    track: PlaybackTrack?,
    loading: Boolean,
    lyrics: String?
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.width(320.dp).fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                text = "Lyrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            when {
                track == null -> Text(
                    "Play a song to view lyrics",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                else -> Text(
                    text = lyrics.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            }
        }
    }
}

@Composable
private fun HomeDiscoverView(
    discoverPage: Innertube.DiscoverPage?,
    loading: Boolean,
    onOpenAlbumOrMood: (browseId: String, params: String?) -> Unit
) {
    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Text(
                text = "Discover",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        val albums = discoverPage?.newReleaseAlbums.orEmpty()
        if (albums.isNotEmpty()) {
            item {
                Text(
                    text = "New Releases",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(albums) { album ->
                        ElevatedCard(
                            modifier = Modifier
                                .width(164.dp)
                                .clickable { onOpenAlbumOrMood(album.key, null) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                AsyncImage(
                                    model = album.thumbnail?.url,
                                    contentDescription = album.info?.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(144.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = album.info?.name.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                album.authors?.joinToString(", ") { it.name.orEmpty() }?.let { artist ->
                                    Text(
                                        text = artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val moods = discoverPage?.moods.orEmpty()
        if (moods.isNotEmpty()) {
            item {
                Text(
                    text = "Moods & Genres",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(moods) { mood ->
                        AssistChip(
                            onClick = {
                                mood.endpoint.browseId?.let { id ->
                                    onOpenAlbumOrMood(id, mood.endpoint.params)
                                }
                            },
                            label = { Text(mood.title) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackListSection(
    title: String,
    emptyMessage: String,
    tracks: List<PlaybackTrack>,
    currentTrackId: String?,
    favorites: List<PlaybackTrack>,
    onPlay: (Int) -> Unit,
    onToggleFavorite: (PlaybackTrack) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        if (tracks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(emptyMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            TrackList(tracks, currentTrackId, favorites, onPlay, onToggleFavorite)
        }
    }
}

@Composable
private fun TrackList(
    tracks: List<PlaybackTrack>,
    currentTrackId: String?,
    favorites: List<PlaybackTrack>,
    onPlay: (Int) -> Unit,
    onToggleFavorite: (PlaybackTrack) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        itemsIndexed(tracks) { index, track ->
            val isCurrent = track.id == currentTrackId
            val isFav = favorites.any { it.id == track.id }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                modifier = Modifier.fillMaxWidth().clickable { onPlay(index) }
            ) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = {
                        AsyncImage(
                            model = track.thumbnailUrl,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    },
                    headlineContent = {
                        Text(
                            text = track.title,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    supportingContent = {
                        track.artist?.takeIf { it.isNotBlank() }?.let {
                            Text(text = it, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            track.durationText?.let { dur ->
                                Text(
                                    text = dur,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(track) }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MaterialPlayerBar(
    state: PlaybackState,
    showLyrics: Boolean,
    onToggleLyrics: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            state.error?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = state.currentTrack != null, onClick = onOpenNowPlaying),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = state.currentTrack?.thumbnailUrl,
                        contentDescription = state.currentTrack?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Column {
                        Text(
                            text = state.currentTrack?.title ?: "Nothing playing",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        state.currentTrack?.artist?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    MusicVisualizer(isPlaying = state.isPlaying)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onPrevious, enabled = state.currentTrack != null) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous")
                    }
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        enabled = state.currentTrack != null,
                        modifier = Modifier.size(44.dp)
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play"
                            )
                        }
                    }
                    IconButton(onClick = onNext, enabled = state.currentTrack != null) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next")
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenNowPlaying,
                            enabled = state.currentTrack != null
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandLess,
                                contentDescription = "Open now playing"
                            )
                        }
                        IconButton(onClick = onToggleLyrics) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = "Lyrics",
                                tint = if (showLyrics) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            if (state.durationMs > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatMs(state.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.toFloat()),
                        onValueChange = { onSeek(it.toLong()) },
                        valueRange = 0f..state.durationMs.toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatMs(state.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun PlaybackTrack.withFallbackArtwork(): PlaybackTrack =
    if (thumbnailUrl.isNullOrBlank()) {
        copy(thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg")
    } else {
        this
    }

internal fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
