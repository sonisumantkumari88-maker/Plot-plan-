package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlanTier
import com.example.data.PublicProfile
import com.example.data.UserProfile
import com.example.ui.theme.AmethystPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PlatinumPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun FriendsScreen(
    profile: UserProfile?,
    friends: List<PublicProfile>,
    communityProfiles: List<PublicProfile>,
    onAddFriendByHandle: (String) -> Unit,
    onRemoveFriend: (String) -> Unit
) {
    val context = LocalContext.current
    var handleInput by remember { mutableStateOf("") }
    val activeTier = PlanTier.fromRaw(profile?.activeTier)
    val friendIds = remember(friends) { friends.map { it.userId }.toSet() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Accountability Without Noise", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "Share streaks with friends while keeping personal tasks locked.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Shareable Profile Card
            item {
                val cardAccent = when (activeTier) {
                    PlanTier.AMETHYST -> AmethystPrimary
                    PlanTier.PLATINUM -> PlatinumPrimary
                    PlanTier.EMERALD -> EmeraldPrimary
                    PlanTier.FREE -> EmeraldPrimary
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.2.dp, cardAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(cardAccent.copy(alpha = 0.16f), ObsidianSurface, ObsidianSurfaceHigh)
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = cardAccent.copy(alpha = 0.2f),
                                        shape = CircleShape,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = (profile?.displayName?.firstOrNull() ?: 'P').uppercase(),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = cardAccent
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(profile?.displayName ?: "Student", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                        Text("@${profile?.handle ?: "student"}", style = MaterialTheme.typography.labelMedium, color = cardAccent)
                                    }
                                }
                                Surface(
                                    color = ObsidianBg.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Text(
                                        text = "LVL ${profile?.level ?: 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatMiniPill(
                                    label = "TODAY",
                                    value = "${profile?.completedToday ?: 0}/${profile?.totalToday ?: 0} Done",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = "STREAK",
                                    value = "${profile?.streakDays ?: 1} Days",
                                    tint = WarningAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = "PRIVACY",
                                    value = "100%",
                                    tint = CyanSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val shareText = "PlotPlan Streak Card\n@${profile?.handle ?: "student"} • ${activeTier.label}\n" +
                                        "Progress today: ${profile?.completedToday ?: 0}/${profile?.totalToday ?: 0} Done\n" +
                                        "Streak: ${profile?.streakDays ?: 1} days | Level ${profile?.level ?: 1}\n" +
                                        "Plot It. Not Procrastinate."
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share PlotPlan Card"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, cardAccent),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_profile_card_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = cardAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Share Profile Card", color = cardAccent)
                            }
                        }
                    }
                }
            }

            // Instant Friend Add by @handle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Add friend by @handle") },
                        placeholder = { Text("@arjun") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("friend_handle_input")
                    )
                    Button(
                        onClick = {
                            onAddFriendByHandle(handleInput)
                            handleInput = ""
                        },
                        enabled = handleInput.trim().length >= 2,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = ObsidianBg),
                        modifier = Modifier.height(54.dp).testTag("add_friend_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Add friend")
                    }
                }
            }

            // Friends Circle
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Group, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("My Streak Circle (${friends.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
            }

            if (friends.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No friends added yet. Search by @handle above or tap Add on a student below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(friends, key = { "friend_${it.userId}" }) { friend ->
                    PublicProfileRow(
                        card = friend,
                        isFriend = true,
                        isSelf = false,
                        onToggle = { onRemoveFriend(friend.userId) }
                    )
                }
            }

            // Community Discover (Non-PII Public Cards)
            val discover = communityProfiles.filter { it.userId != profile?.userId && it.userId !in friendIds }
            if (discover.isNotEmpty()) {
                item {
                    Text("PlotPlan Community", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                items(discover.take(15), key = { "comm_${it.userId}" }) { card ->
                    PublicProfileRow(
                        card = card,
                        isFriend = false,
                        isSelf = false,
                        onToggle = { onAddFriendByHandle(card.handle) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun StatMiniPill(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tint)
        }
    }
}

@Composable
private fun PublicProfileRow(
    card: PublicProfile,
    isFriend: Boolean,
    isSelf: Boolean,
    onToggle: () -> Unit
) {
    val tier = PlanTier.fromRaw(card.activeTier)
    val accent = when (tier) {
        PlanTier.AMETHYST -> AmethystPrimary
        PlanTier.PLATINUM -> PlatinumPrimary
        PlanTier.EMERALD -> EmeraldPrimary
        PlanTier.FREE -> CyanSecondary
    }
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = CircleShape,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = card.displayName.firstOrNull()?.uppercase() ?: "S",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(card.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("@${card.handle}", style = MaterialTheme.typography.labelSmall, color = accent)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(13.dp))
                        Text("${card.streakDays}d", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                    }
                    Text("${card.completedToday}/${card.totalToday} Done", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(11.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Tasks private", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
            if (!isSelf) {
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (isFriend) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                        contentDescription = if (isFriend) "Remove friend" else "Add friend",
                        tint = if (isFriend) TextSecondary else EmeraldPrimary
                    )
                }
            }
        }
    }
}
