package com.aarush.monofocus.appintro

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue

@Composable
fun IntroPager(
    pages: List<IntroPage>,
    pagerState: PagerState,
    modifier: Modifier = Modifier
) {
    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxSize(),
        pageSpacing = 0.dp,
        userScrollEnabled = false
    ) { page ->
        val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
        IntroPageContent(
            page = pages[page],
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = 1f - (0.08f * offset.coerceIn(0f, 1f))
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - (0.45f * offset.coerceIn(0f, 1f))
                },
            isVisible = page == pagerState.currentPage
        )
    }
}
