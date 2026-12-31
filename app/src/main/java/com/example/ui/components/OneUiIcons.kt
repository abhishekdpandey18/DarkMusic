package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.IconStyleOption
import com.example.domain.model.LibraryTab

/**
 * Unified Samsung One UI iconography resolver mapping the user's selected
 * internal UI icon pack (One UI Rounded / Minimal Outline / Filled) across the app.
 */
object OneUiIcons {
    fun play(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.PlayArrow
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.PlayArrow
        IconStyleOption.BOLD_SOLID -> Icons.Filled.PlayArrow
    }

    fun pause(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Pause
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Pause
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Pause
    }

    fun skipNext(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.SkipNext
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.SkipNext
        IconStyleOption.BOLD_SOLID -> Icons.Filled.SkipNext
    }

    fun skipPrev(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.SkipPrevious
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.SkipPrevious
        IconStyleOption.BOLD_SOLID -> Icons.Filled.SkipPrevious
    }

    fun shuffle(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Shuffle
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Shuffle
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Shuffle
    }

    fun repeat(style: IconStyleOption, isOne: Boolean): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> if (isOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
        IconStyleOption.MINIMAL_OUTLINE -> if (isOne) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat
        IconStyleOption.BOLD_SOLID -> if (isOne) Icons.Filled.RepeatOne else Icons.Filled.Repeat
    }

    fun favorite(style: IconStyleOption, isFav: Boolean): ImageVector = if (isFav) {
        when (style) {
            IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Favorite
            IconStyleOption.MINIMAL_OUTLINE -> Icons.Rounded.Favorite
            IconStyleOption.BOLD_SOLID -> Icons.Filled.Favorite
        }
    } else {
        when (style) {
            IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.FavoriteBorder
            IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.FavoriteBorder
            IconStyleOption.BOLD_SOLID -> Icons.Outlined.FavoriteBorder
        }
    }

    fun search(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Search
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Search
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Search
    }

    fun settings(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Settings
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Settings
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Settings
    }

    fun equalizer(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Equalizer
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Equalizer
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Equalizer
    }

    fun lyrics(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Lyrics
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Lyrics
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Lyrics
    }

    fun share(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Share
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Share
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Share
    }

    fun info(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Info
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Info
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Info
    }

    fun timer(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.Rounded.Timer
        IconStyleOption.MINIMAL_OUTLINE -> Icons.Outlined.Timer
        IconStyleOption.BOLD_SOLID -> Icons.Filled.Timer
    }

    fun queue(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.AutoMirrored.Rounded.QueueMusic
        IconStyleOption.MINIMAL_OUTLINE -> Icons.AutoMirrored.Outlined.QueueMusic
        IconStyleOption.BOLD_SOLID -> Icons.AutoMirrored.Filled.QueueMusic
    }

    fun playlistAdd(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.AutoMirrored.Rounded.PlaylistAdd
        IconStyleOption.MINIMAL_OUTLINE -> Icons.AutoMirrored.Outlined.PlaylistAdd
        IconStyleOption.BOLD_SOLID -> Icons.AutoMirrored.Rounded.PlaylistAdd
    }

    fun volume(style: IconStyleOption): ImageVector = when (style) {
        IconStyleOption.CLASSIC_ONE_UI -> Icons.AutoMirrored.Rounded.VolumeUp
        IconStyleOption.MINIMAL_OUTLINE -> Icons.AutoMirrored.Outlined.VolumeUp
        IconStyleOption.BOLD_SOLID -> Icons.AutoMirrored.Rounded.VolumeUp
    }

    fun tabIcon(tab: LibraryTab, style: IconStyleOption): ImageVector = when (tab) {
        LibraryTab.FAVORITES -> favorite(style, isFav = true)
        LibraryTab.PLAYLISTS -> queue(style)
        LibraryTab.TRACKS -> Icons.Rounded.MusicNote
        LibraryTab.ALBUMS -> Icons.Rounded.Album
        LibraryTab.ARTISTS -> Icons.Rounded.Person
        LibraryTab.GENRES -> Icons.Rounded.Style
        LibraryTab.FOLDERS -> Icons.Rounded.Folder
        LibraryTab.COMPOSERS -> Icons.Rounded.LibraryMusic
    }
}
