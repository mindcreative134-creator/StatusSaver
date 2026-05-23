package com.self.statussaver.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.self.statussaver.ui.theme.*

// ─── Data model for each onboarding page ─────────────────────────────────────

private data class OnboardPage(
    val icon: ImageVector,
    val iconBg: Color,
    val gradientColors: List<Color>,
    val title: String,
    val subtitle: String,
    val badge: String
)

private val onboardPages = listOf(
    OnboardPage(
        icon = Icons.Default.Bolt,
        iconBg = Color.White.copy(alpha = 0.2f),
        gradientColors = listOf(Color(0xFF00C853), Color(0xFF00A84F)),
        title = "Save Statuses Instantly",
        subtitle = "Download statuses from your messaging apps — images and videos — with a single tap, directly to your gallery.",
        badge = "Dual Support"
    ),
    OnboardPage(
        icon = Icons.Default.RemoveRedEye,
        iconBg = Color.White.copy(alpha = 0.2f),
        gradientColors = listOf(Color(0xFF1A73E8), Color(0xFF0D47A1)),
        title = "View First, Save Later",
        subtitle = "Open the messaging app and view the status you want to save. Once viewed, come back here — it'll be ready to download.",
        badge = "Step 1 → 2 → Done"
    ),
    OnboardPage(
        icon = Icons.Default.CollectionsBookmark,
        iconBg = Color.White.copy(alpha = 0.2f),
        gradientColors = listOf(Color(0xFF7C3AED), Color(0xFF4C1D95)),
        title = "Your Gallery, Forever",
        subtitle = "Saved media goes straight to Pictures/StatusSaver & Videos/StatusSaver. Access anytime, even offline.",
        badge = "100% Private"
    )
)

// ─── Main Onboarding Screen ───────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { onboardPages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == onboardPages.lastIndex

    Box(modifier = Modifier.fillMaxSize()) {
        // Pager fills screen
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            OnboardingPageContent(page = onboardPages[page])
        }

        // Bottom control panel — page dots + button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated pill page indicator
            AnimatedPillIndicator(
                pageCount = onboardPages.size,
                currentPage = pagerState.currentPage
            )

            Spacer(modifier = Modifier.height(32.dp))

            // CTA Button
            val btnText = if (isLastPage) "Get Started 🚀" else "Next"
            Button(
                onClick = {
                    if (isLastPage) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = if (isLastPage) Color(0xFF7C3AED) else Color(0xFF00C853)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp, pressedElevation = 2.dp)
            ) {
                AnimatedContent(
                    targetState = btnText,
                    transitionSpec = {
                        slideInVertically { it } + fadeIn() togetherWith
                                slideOutVertically { -it } + fadeOut()
                    },
                    label = "btn_text"
                ) { text ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            if (isLastPage) Icons.Default.CheckCircle else Icons.Default.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Skip button (hidden on last page)
            if (!isLastPage) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onFinish) {
                    Text(
                        "Skip for now",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ─── Single Page Content ──────────────────────────────────────────────────────

@Composable
private fun OnboardingPageContent(page: OnboardPage) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(page.gradientColors))
    ) {
        // Subtle decorative circles in background
        Box(
            modifier = Modifier
                .size(300.dp)
                .offset(x = (-80).dp, y = (-80).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )
        Box(
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 60.dp, y = 60.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .align(Alignment.Center)
                .offset(y = (-60).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon card
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(page.iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    page.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(64.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Badge pill
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.18f),
                contentColor = Color.White
            ) {
                Text(
                    page.badge,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Title
            Text(
                page.title,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 34.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Subtitle
            Text(
                page.subtitle,
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                lineHeight = 24.sp
            )
        }
    }
}

// ─── Animated Pill Indicator ─────────────────────────────────────────────────

@Composable
private fun AnimatedPillIndicator(pageCount: Int, currentPage: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isSelected) 28.dp else 8.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "indicator_width_$index"
            )
            val alpha by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0.4f,
                label = "indicator_alpha_$index"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = alpha))
            )
        }
    }
}
