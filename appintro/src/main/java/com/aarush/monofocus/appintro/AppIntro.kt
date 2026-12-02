package com.aarush.monofocus.appintro

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppIntro(
    pages: List<IntroPage>,
    onSkip: () -> Unit = {},
    onFinish: () -> Unit,
    showSkipButton: Boolean = true,
    useAnimatedPager: Boolean = true,
    nextButtonText: String = "Next",
    skipButtonText: String = "Skip",
    finishButtonText: String = "Get Started",
    backButtonText: String = "Back"
) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    val bg by remember(pagerState.currentPage) {
        derivedStateOf { pages.getOrNull(pagerState.currentPage)?.backgroundColor ?: scheme.background }
    }
    val fg by remember(pagerState.currentPage) {
        derivedStateOf { pages.getOrNull(pagerState.currentPage)?.contentColor ?: scheme.onBackground }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (useAnimatedPager) {
            IntroPager(pages = pages, pagerState = pagerState, modifier = Modifier.fillMaxSize())
        } else {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                IntroPageContent(
                    page = pages[page],
                    modifier = Modifier.fillMaxSize(),
                    isVisible = page == pagerState.currentPage
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            PageIndicators(
                pageCount = pages.size,
                currentPage = pagerState.currentPage,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                activeColor = fg,
                inactiveColor = fg.copy(alpha = 0.25f)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = showSkipButton && pagerState.currentPage < pages.size - 1,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it }
                ) {
                    TextButton(
                        onClick = onSkip,
                        colors = ButtonDefaults.textButtonColors(contentColor = fg)
                    ) {
                        Text(
                            text = skipButtonText,
                            style = MaterialTheme.typography.bodyLargeEmphasized,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                AnimatedVisibility(
                    visible = pagerState.currentPage > 0,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it }
                ) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                if (pagerState.currentPage > 0) {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = fg)
                    ) {
                        Text(
                            text = backButtonText,
                            style = MaterialTheme.typography.bodyLargeEmphasized,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                val isLastPage = pagerState.currentPage >= pages.size - 1
                if (!isLastPage) {
                    FilledTonalButton(
                        onClick = {
                            val canProceed = pages[pagerState.currentPage].onNext?.invoke() ?: true
                            if (canProceed) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = fg.copy(alpha = 0.14f),
                            contentColor = fg
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .height(48.dp)
                    ) {
                        AnimatedContent(
                            targetState = nextButtonText,
                            transitionSpec = {
                                (slideInVertically { it } + fadeIn() + scaleIn(initialScale = 0.92f))
                                    .togetherWith(slideOutVertically { -it } + fadeOut() + scaleOut(targetScale = 1.08f))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "next_text"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLargeEmphasized,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            val canFinish = pages[pagerState.currentPage].onNext?.invoke() ?: true
                            if (canFinish) onFinish()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = fg,
                            contentColor = bg
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .height(50.dp)
                    ) {
                        Text(
                            text = finishButtonText,
                            style = MaterialTheme.typography.bodyLargeEmphasized,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
