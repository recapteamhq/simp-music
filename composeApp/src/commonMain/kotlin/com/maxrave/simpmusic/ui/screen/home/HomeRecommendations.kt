package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.home.Content
import com.maxrave.domain.data.model.home.HomeItem
import com.maxrave.domain.data.model.streams.YouTubeWatchEndpoint
import com.maxrave.domain.utils.isRadioQueueId
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import com.maxrave.simpmusic.extension.mouseDragScroll
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.component.playlistTitleGradient
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.OPEN_LOCAL_PLAYLISTS
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.viewModel.HomeViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.home_forgotten_favourites
import simpmusic.composeapp.generated.resources.home_mixed_for_you
import simpmusic.composeapp.generated.resources.home_my_playlists
import simpmusic.composeapp.generated.resources.home_play_mix
import simpmusic.composeapp.generated.resources.home_playlists_for_you
import simpmusic.composeapp.generated.resources.home_see_all
import simpmusic.composeapp.generated.resources.home_song_options
import simpmusic.composeapp.generated.resources.home_songs_for_you
import simpmusic.composeapp.generated.resources.liked_songs_count
import simpmusic.composeapp.generated.resources.play_all

private val ThumbnailShape = RoundedCornerShape(14.dp)
private val ShelfPadding = PaddingValues(horizontal = 16.dp)

@Composable
internal fun HomeRecommendations(
    shelves: List<HomeItem>,
    quickPicks: HomeItem?,
    localPlaylists: List<LocalPlaylistEntity>,
    forgottenFavourites: List<SongEntity>,
    viewModel: HomeViewModel,
    navController: NavController,
) {
    val (songs, playlists, mixes) =
        remember(shelves, quickPicks) {
            val feed = shelves.flatMap { it.contents.filterNotNull() }
            val songs = (quickPicks?.contents?.filterNotNull().orEmpty() + feed)
                .asSequence()
                .filter { !it.videoId.isNullOrBlank() }
                .distinctBy { it.videoId }
                .take(18)
                .toList()
            val (mixes, playlists) = feed
                .mapNotNull { item ->
                    val playlistId = item.playlistId?.removePrefix("VL")?.takeIf { it.isNotBlank() }
                    playlistId?.let { item.copy(playlistId = it) }
                }.distinctBy { it.playlistId }
                .partition { it.playlistId?.isRadioQueueId() == true || it.playEndpoint?.playlistId?.isRadioQueueId() == true }
            Triple(songs, playlists.take(16), mixes.take(16))
        }
    var menuSong by remember { mutableStateOf<SongEntity?>(null) }
    menuSong?.let { song ->
        NowPlayingBottomSheet(
            onDismiss = { menuSong = null },
            song = song,
            navController = navController,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        if (songs.isNotEmpty()) {
            val pages = remember(songs) { songs.chunked(3) }
            HomeShelf(
                title = Res.string.home_songs_for_you,
                actionLabel = Res.string.play_all,
                onAction = quickPicks?.takeIf { it.playAllEndpoint != null }?.let { shelf ->
                    { viewModel.playAll(shelf) }
                },
            ) {
                val pager = rememberPagerState { pages.size }
                HorizontalPager(
                    state = pager,
                    contentPadding = PaddingValues(start = 16.dp, end = if (pages.size > 1) 30.dp else 16.dp),
                    pageSpacing = 10.dp,
                ) { page ->
                    Column(Modifier.height(174.dp)) {
                        pages[page].forEach { song ->
                            SongRow(
                                song = song,
                                onPlay = { viewModel.playHomeSong(song.toTrack()) },
                                onOptions = { menuSong = song.toTrack().toSongEntity() },
                            )
                        }
                    }
                }
            }
        }
        if (playlists.isNotEmpty()) {
            HomeShelf(Res.string.home_playlists_for_you) {
                HomeCardRow(playlists, { it.playlistId.orEmpty() }) { playlist ->
                    val playlistId = requireNotNull(playlist.playlistId)
                    CoverCard(
                        title = playlist.title,
                        subtitle = playlist.description,
                        artwork = playlist.thumbnails.lastOrNull()?.url,
                        width = 152.dp,
                        onClick = { navController.navigate(PlaylistDestination(playlistId)) },
                    )
                }
            }
        }
        if (mixes.isNotEmpty()) {
            HomeShelf(Res.string.home_mixed_for_you) {
                HomeCardRow(mixes, { it.playlistId.orEmpty() }) { mix ->
                    val playlistId = requireNotNull(mix.playlistId)
                    val endpoint = mix.playEndpoint ?: YouTubeWatchEndpoint(playlistId = playlistId)
                    MixCard(mix) { viewModel.playFromEndpoint(endpoint, mix.title) }
                }
            }
        }
        if (localPlaylists.isNotEmpty()) {
            HomeShelf(
                title = Res.string.home_my_playlists,
                onAction = {
                    navController.navigate(LibraryDestination) { launchSingleTop = true }
                    navController.currentBackStackEntry?.savedStateHandle?.set(OPEN_LOCAL_PLAYLISTS, true)
                },
            ) {
                HomeCardRow(localPlaylists.take(16), { it.id }) { playlist ->
                    val count = playlist.tracks.orEmpty().size
                    CoverCard(
                        title = playlist.title,
                        subtitle = pluralStringResource(Res.plurals.liked_songs_count, count, count),
                        artwork = playlist.thumbnail,
                        width = 108.dp,
                        onClick = { navController.navigate(LocalPlaylistDestination(playlist.id)) },
                    )
                }
            }
        }
        if (forgottenFavourites.isNotEmpty()) {
            HomeShelf(Res.string.home_forgotten_favourites) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val cardWidth = ((maxWidth - 42.dp) / 2).coerceIn(80.dp, 240.dp)
                    HomeCardRow(forgottenFavourites, { it.videoId }) { song ->
                        CoverCard(
                            title = song.title,
                            subtitle = song.artistName?.joinToString(", "),
                            artwork = song.thumbnails,
                            width = cardWidth,
                            aspectRatio = 16f / 9,
                            onClick = { viewModel.playHomeSong(song.toTrack()) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShelf(
    title: StringResource,
    actionLabel: StringResource = Res.string.home_see_all,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(title),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            )
            if (onAction != null) {
                TextButton(onClick = onAction) {
                    Text(stringResource(actionLabel))
                }
            }
        }
        content()
    }
}

@Composable
private fun <T> HomeCardRow(
    cards: List<T>,
    key: (T) -> Any,
    card: @Composable (T) -> Unit,
) {
    val state = rememberLazyListState()
    LazyRow(
        state = state,
        modifier = Modifier.mouseDragScroll(state),
        contentPadding = ShelfPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(cards, key = key) { card(it) }
    }
}

@Composable
private fun SongRow(
    song: Content,
    onPlay: () -> Unit,
    onOptions: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onPlay),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Artwork(song.thumbnails.lastOrNull()?.url, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
        Column(Modifier.weight(1f)) {
            CardText(song.title, song.artists?.joinToString(", ") { it.name })
        }
        IconButton(onClick = onOptions) {
            Icon(
                imageVector = SimpIcons.MoreVert,
                contentDescription = stringResource(Res.string.home_song_options, song.title),
            )
        }
    }
}

@Composable
private fun CoverCard(
    title: String,
    subtitle: String?,
    artwork: String?,
    width: Dp,
    aspectRatio: Float = 1f,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(width).clip(ThumbnailShape).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(aspectRatio).clip(ThumbnailShape)) {
            if (artwork.isNullOrBlank()) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(playlistTitleGradient(title))))
            } else {
                Artwork(artwork, Modifier.fillMaxSize())
            }
        }
        CardText(title, subtitle)
    }
}

@Composable
private fun MixCard(mix: Content, onPlay: () -> Unit) {
    val colors = remember(mix.title) { playlistTitleGradient(mix.title) }
    Box(
        Modifier.width(152.dp).aspectRatio(1f).clip(ThumbnailShape)
            .background(Brush.linearGradient(colors))
            .clickable(role = Role.Button, onClick = onPlay),
    ) {
        val artwork = mix.thumbnails.lastOrNull()?.url
        if (!artwork.isNullOrBlank()) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.65f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.83f)))))
        Text(
            text = mix.title,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            color = Color.White,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(
            onClick = onPlay,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
        ) {
            Box(Modifier.size(32.dp).background(Color.Black.copy(alpha = 0.62f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = SimpIcons.PlayArrow,
                    contentDescription = stringResource(Res.string.home_play_mix, mix.title),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun Artwork(url: String?, modifier: Modifier) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
private fun CardText(title: String, subtitle: String?) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 13.sp,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    if (!subtitle.isNullOrBlank()) {
        Text(
            text = subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontFamily = FontFamily.SansSerif,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
