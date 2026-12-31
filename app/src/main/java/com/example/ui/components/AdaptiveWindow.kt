package com.example.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WidthWindowClass { COMPACT, MEDIUM, EXPANDED }
enum class HeightWindowClass { COMPACT, MEDIUM, EXPANDED }

@Immutable
data class AdaptiveLayoutInfo(
    val widthDp: Dp = 412.dp,
    val heightDp: Dp = 915.dp,
    val widthClass: WidthWindowClass = WidthWindowClass.COMPACT,
    val heightClass: HeightWindowClass = HeightWindowClass.EXPANDED
) {
    val isLandscape: Boolean get() = widthDp > heightDp
    val isMediumOrExpandedWidth: Boolean get() = widthClass != WidthWindowClass.COMPACT
    val isExpandedWidth: Boolean get() = widthClass == WidthWindowClass.EXPANDED
    val isCompactHeight: Boolean get() = heightClass == HeightWindowClass.COMPACT
    val recommendedGridColumns: Int
        get() = when (widthClass) {
            WidthWindowClass.COMPACT -> 2
            WidthWindowClass.MEDIUM -> 3
            WidthWindowClass.EXPANDED -> 4
        }
}

val LocalAdaptiveLayoutInfo = compositionLocalOf { AdaptiveLayoutInfo() }

/**
 * Dynamic container-based WindowSizeClass provider using [BoxWithConstraints] so
 * phones, foldables, multi-window splits, and tablets (16:10, 4:3, 3:2) scale smoothly.
 */
@Composable
fun ProvideAdaptiveLayoutInfo(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wClass = when {
            maxWidth < 600.dp -> WidthWindowClass.COMPACT
            maxWidth < 840.dp -> WidthWindowClass.MEDIUM
            else -> WidthWindowClass.EXPANDED
        }
        val hClass = when {
            maxHeight < 480.dp -> HeightWindowClass.COMPACT
            maxHeight < 900.dp -> HeightWindowClass.MEDIUM
            else -> HeightWindowClass.EXPANDED
        }
        val info = AdaptiveLayoutInfo(
            widthDp = maxWidth,
            heightDp = maxHeight,
            widthClass = wClass,
            heightClass = hClass
        )
        CompositionLocalProvider(LocalAdaptiveLayoutInfo provides info) {
            content()
        }
    }
}
