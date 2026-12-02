/**
 * Loading placeholders with shimmer (`core:ui`, component, P3.3, ADR-009 "loading uses shimmer").
 *
 * - [SkeletonBox]: one grey shape that shimmers; build custom skeletons from it.
 * - [SkeletonLoader]: a ready-made list of file-row placeholders (thumbnail + two lines), the
 *   loading state of the library, recents and pickers.
 * TalkBack reads the whole loader once as "Loading" instead of each grey box.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.shimmer
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * A shimmering placeholder shape. Give it a size through [modifier].
 *
 * @param modifier size and position.
 * @param shape corner shape; small radius by default.
 */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(PaperloomTheme.radii.sm)) {
    Box(
        modifier = modifier
            .background(PaperloomTheme.colors.surfaceVariant, shape)
            .shimmer()
    )
}

/**
 * Placeholder list shaped like `FileRow`s.
 *
 * @param modifier position; fills the width.
 * @param rowCount how many placeholder rows to show (enough to fill the visible area).
 */
@Composable
fun SkeletonLoader(modifier: Modifier = Modifier, rowCount: Int = Skeleton.DEFAULT_ROWS) {
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val loading = stringResource(R.string.state_loading)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        repeat(rowCount) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(modifier = Modifier.size(sizes.rowThumbnailWidth, sizes.rowThumbnailHeight))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(Skeleton.TITLE_WIDTH)
                            .height(sizes.skeletonLine)
                    )
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(Skeleton.DETAILS_WIDTH)
                            .height(sizes.skeletonLine)
                    )
                }
            }
        }
    }
}

/** Placeholder proportions: a long title line and a shorter details line, like a real row. */
private object Skeleton {
    const val DEFAULT_ROWS = 5
    const val TITLE_WIDTH = 0.7f
    const val DETAILS_WIDTH = 0.4f
}

@PreviewLightDark
@Composable
private fun SkeletonLoaderPreview() {
    PaperloomTheme(reduceMotion = true) {
        Surface(color = PaperloomTheme.colors.background) {
            SkeletonLoader(modifier = Modifier.padding(vertical = PaperloomTheme.spacing.md), rowCount = 3)
        }
    }
}
