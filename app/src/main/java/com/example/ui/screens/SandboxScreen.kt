package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BotState
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHigh
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.StatusPausedAmber
import com.example.ui.theme.StatusRunningGreen
import com.example.ui.theme.StatusStoppedRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.BotViewModel

data class SandboxPost(
    val id: Int,
    val author: String,
    val tag: String,
    val title: String,
    val description: String,
    val likesCount: Int
)

@Composable
fun SandboxScreen(
    viewModel: BotViewModel,
    modifier: Modifier = Modifier
) {
    val botState by viewModel.botState.collectAsState()
    val scrollCount by viewModel.scrollCount.collectAsState()
    val totalActions by viewModel.totalActions.collectAsState()
    val likedItems = remember { mutableStateMapOf<Int, Boolean>() }

    val samplePosts = remember {
        listOf(
            SandboxPost(1, "CyberFalcon", "AI & Robotics", "Next-Gen Autonomous Assistive Tools", "Exploring how native accessibility gestures empower automated mobile interaction.", 142),
            SandboxPost(2, "NeonPilot", "Mobile Tech", "Safaricom Neon Ray Ultra Deep Dive", "Optimizing memory and battery life on Android 13 devices with lightweight native Kotlin code.", 98),
            SandboxPost(3, "CommandaDev", "Automation", "Gesture Dispatching vs Touch Emulation", "Comparing AccessibilityService dispatchGesture reliability for non-intrusive scrolling.", 256),
            SandboxPost(4, "QuantumBot", "Futuristic UI", "Cyberpunk Aesthetic Design Systems", "Creating stunning dark mode palettes with electric purples, cyan accents and neon red visors.", 312),
            SandboxPost(5, "ByteCraft", "Android Architecture", "DataStore vs SharedPreferences in 2026", "Type-safe, non-blocking asynchronous preferences persistence without external servers.", 184),
            SandboxPost(6, "AuroraTech", "Accessibility", "Building Responsible Automation", "Why user confirmations for social likes protect accounts and guarantee safety.", 420),
            SandboxPost(7, "RoboGeek", "Hardware Testing", "Ultra-Low Memory Footprint on Neon Devices", "Keeping APK sizes below 10MB and memory under 45MB during continuous operation.", 160),
            SandboxPost(8, "SwiftScroll", "UX Insights", "Natural Interval Randomization", "Simulating human reading cadence with stochastic pause bounds (1.5s - 4.0s).", 289),
            SandboxPost(9, "PixelMatrix", "Compose UI", "Clean Edge-to-Edge Navigation in M3", "Handling WindowInsets, status bars and floating draggable widgets smoothly.", 215),
            SandboxPost(10, "EchoWave", "Android 13", "Foreground Service Types and Overlay Permissions", "Navigating SYSTEM_ALERT_WINDOW and Android 13 special use foreground services.", 304),
            SandboxPost(11, "AlphaBot", "Robotics", "Adaptive Mascot Character Design", "Turning a vibrant purple and blue bird into a friendly cybernetic robot helper.", 512),
            SandboxPost(12, "ZenithCode", "Testing", "Local Sandbox Feed for Live Debugging", "Empowering users to verify auto-scroll speeds without needing third-party app setups.", 175)
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SandboxControlHeader(
                    botState = botState,
                    scrollCount = scrollCount,
                    totalActions = totalActions,
                    onStart = { viewModel.startBot() },
                    onPause = { viewModel.pauseBot() },
                    onResume = { viewModel.resumeBot() },
                    onStop = { viewModel.stopBot() }
                )
            }

            itemsIndexed(samplePosts) { index, post ->
                val isLiked = likedItems[post.id] == true

                SandboxPostCard(
                    post = post,
                    isLiked = isLiked,
                    onLikeClick = {
                        val newLikedState = !isLiked
                        likedItems[post.id] = newLikedState
                        if (newLikedState) {
                            viewModel.recordManualLike()
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun SandboxControlHeader(
    botState: BotState,
    scrollCount: Int,
    totalActions: Int,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyberBorder, RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SANDBOX TEST FEED",
                        color = CyberCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Scrolls: $scrollCount  •  Actions: $totalActions",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                StatusBadge(botState = botState)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (botState) {
                    BotState.STOPPED -> {
                        Button(
                            onClick = onStart,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("sandbox_start_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Start In Feed", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    BotState.RUNNING -> {
                        Button(
                            onClick = onPause,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("sandbox_pause_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusPausedAmber),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Pause, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Pause", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }

                        Button(
                            onClick = onStop,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("sandbox_stop_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusStoppedRed),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Stop", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    BotState.PAUSED -> {
                        Button(
                            onClick = onResume,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("sandbox_resume_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusRunningGreen),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Resume", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }

                        Button(
                            onClick = onStop,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("sandbox_stop_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusStoppedRed),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Stop", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SandboxPostCard(
    post: SandboxPost,
    isLiked: Boolean,
    onLikeClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CyberBorder, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ElectricPurple.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = post.author.take(2).uppercase(),
                        color = ElectricPurple,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.author,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = post.tag,
                        color = CyberCyan,
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CyberSurfaceHigh)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "#${post.id}",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = post.title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = post.description,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Social Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onLikeClick,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("post_like_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like Post",
                            tint = if (isLiked) NeonRed else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "${post.likesCount + if (isLiked) 1 else 0}",
                        color = if (isLiked) NeonRed else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(onClick = {}, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(onClick = {}, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(onClick = {}, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Bookmark",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
