package com.aarush.monofocus.appintro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IntroPageContent(
    page: IntroPage,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true
) {
    val bg = page.backgroundColor ?: MaterialTheme.colorScheme.background
    val fg = page.contentColor ?: MaterialTheme.colorScheme.onBackground
    val visibleState = remember { MutableTransitionState(false) }

    LaunchedEffect(isVisible) {
        visibleState.targetState = isVisible
    }

    Box(
        modifier = modifier
            .background(bg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (page.customContent != null) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(180))
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    page.customContent.invoke()
                }
            }
            return
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 84.dp)
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(260)) + scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    initialScale = 0.85f
                ),
                exit = fadeOut(tween(180))
            ) {
                when {
                    page.illustration != null -> {
                        Box(
                            modifier = Modifier.padding(bottom = 32.dp),
                            contentAlignment = Alignment.Center
                        ) { page.illustration.invoke() }
                    }
                    page.icon != null || page.painter != null -> {
                        Surface(
                            modifier = Modifier.size(128.dp),
                            shape = CircleShape,
                            color = fg.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.16f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (page.icon != null) {
                                    Icon(
                                        imageVector = page.icon,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(56.dp)
                                    )
                                } else if (page.painter != null) {
                                    Icon(
                                        painter = page.painter,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(56.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(260, delayMillis = 80)) + slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    initialOffsetY = { it / 4 }
                ),
                exit = fadeOut(tween(160))
            ) {
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(260, delayMillis = 150)) + slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    initialOffsetY = { it / 5 }
                ),
                exit = fadeOut(tween(140))
            ) {
                Text(
                    text = page.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = fg.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.9f)
                )
            }
        }
    }
}
