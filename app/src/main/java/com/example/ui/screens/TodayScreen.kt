package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BlockCategory
import com.example.data.EnergyLevel
import com.example.data.PlanTier
import com.example.data.ScheduleBlock
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun TodayScreen(
    profileState: UiState<UserProfile?>,
    blocksState: UiState<List<ScheduleBlock>>,
    isAiPlotting: Boolean,
    aiSummary: String?,
    onSetEnergy: (EnergyLevel) -> Unit,
    onSaveContext: (String, String, EnergyLevel, Boolean) -> Unit,
    onLiveAiPlot: () -> Unit,
    onAutoReschedule: (Int) -> Unit,
    onAddManualBlock: (String, String, String, BlockCategory, EnergyLevel, String) -> Unit,
    onToggleBlock: (ScheduleBlock) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onOpenPlans: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val blocks = (blocksState as? UiState.Success)?.data.orEmpty()
    val currentEnergy = EnergyLevel.fromRaw(profile?.energyLevel)
    val activeTier = PlanTier.fromRaw(profile?.activeTier)
    val completedCount = blocks.count { it.completed }
    val totalCount = blocks.size
    val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    var showContextDialog by remember { mutableStateOf(false) }
    var showAddBlockDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner Card with Focus Score Ring
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_brain),
                            contentDescription = null,
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.42f
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ObsidianBg.copy(alpha = 0.92f), ObsidianBg.copy(alpha = 0.55f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(99.dp)
                                    ) {
                                        Text(
                                            text = "${activeTier.label.uppercase()} • ${profile?.streakDays ?: 1}D STREAK",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Hi, ${profile?.displayName?.substringBefore(" ") ?: "Student"}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = if (totalCount == 0) "Plot your day in 30 seconds."
                                    else "$completedCount of $totalCount blocks done today",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = CyanSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Tasks are 100% private by default",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            FocusScoreRing(progress = progress, completed = completedCount, total = totalCount)
                        }
                    }
                }
            }

            // Daily Energy Selector (Zero-Guilt Adaptive Workload)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Today's Energy Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Text(currentEnergy.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EnergyLevel.entries.forEach { level ->
                            val selected = level == currentEnergy
                            FilterChip(
                                selected = selected,
                                onClick = { onSetEnergy(level) },
                                label = {
                                    Text(
                                        text = level.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    containerColor = ObsidianSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ObsidianOutline,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("energy_chip_${level.code.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Action Strip: 30s Context Setup + Live AI Plot + Auto-Reschedule
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onLiveAiPlot,
                            enabled = !isAiPlotting,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(50.dp)
                                .testTag("live_ai_plot_button")
                        ) {
                            if (isAiPlotting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = ObsidianBg,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Plotting…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Live AI Plot", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { onAutoReschedule(25) },
                            enabled = !isAiPlotting,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CyanSecondary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("auto_reschedule_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Late? Fix", color = CyanSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showContextDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("context_setup_button")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("30s Setup", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { showAddBlockDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_block_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Block", color = Color.White)
                        }
                    }
                }
            }

            // AI Strategy Note
            item {
                AnimatedVisibility(visible = !aiSummary.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = aiSummary.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Timeline Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Today's Adaptive Plot", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    if (activeTier == PlanTier.FREE) {
                        TextButton(onClick = onOpenPlans) {
                            Text("Upgrade →", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            when (blocksState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = blocksState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (blocks.isEmpty()) {
                        item {
                            Surface(
                                color = ObsidianSurface,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, ObsidianOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        "No blocks plotted yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Tap '30s Setup' to paste fixed hours and goals, then hit 'Live AI Plot' to build your realistic day.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(blocks, key = { it.id }) { block ->
                            ScheduleBlockCard(
                                block = block,
                                onToggle = { onToggleBlock(block) },
                                onDelete = { onDeleteBlock(block.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showContextDialog) {
        ContextSetupDialog(
            initialFixed = profile?.fixedHoursText.orEmpty(),
            initialGoals = profile?.dailyGoalsText.orEmpty(),
            initialEnergy = currentEnergy,
            onDismiss = { showContextDialog = false },
            onSave = { fixed, goals, energy, plotNow ->
                showContextDialog = false
                onSaveContext(fixed, goals, energy, plotNow)
            }
        )
    }

    if (showAddBlockDialog) {
        AddBlockDialog(
            defaultEnergy = currentEnergy,
            onDismiss = { showAddBlockDialog = false },
            onAdd = { title, start, end, category, energy, notes ->
                showAddBlockDialog = false
                onAddManualBlock(title, start, end, category, energy, notes)
            }
        )
    }
}

@Composable
private fun FocusScoreRing(progress: Float, completed: Int, total: Int) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier.size(86.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 8.dp.toPx()
            drawArc(
                color = Color(0xFF1F2A3E),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = (progress.coerceIn(0f, 1f) * 360f),
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = "$completed/$total",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ScheduleBlockCard(
    block: ScheduleBlock,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val category = BlockCategory.fromRaw(block.category)
    val catColor = when (category) {
        BlockCategory.FIXED -> Color(0xFF64748B)
        BlockCategory.DEEP_WORK -> MaterialTheme.colorScheme.primary
        BlockCategory.STUDY -> CyanSecondary
        BlockCategory.BREAK -> Color(0xFFF59E0B)
        BlockCategory.HABIT -> Color(0xFFA855F7)
        BlockCategory.WORKOUT -> EmeraldPrimary
    }
    val catIcon = when (category) {
        BlockCategory.FIXED -> Icons.Rounded.Schedule
        BlockCategory.DEEP_WORK -> Icons.Rounded.AutoAwesome
        BlockCategory.STUDY -> Icons.Rounded.MenuBook
        BlockCategory.BREAK -> Icons.Rounded.FreeBreakfast
        BlockCategory.HABIT -> Icons.Rounded.Repeat
        BlockCategory.WORKOUT -> Icons.Rounded.FitnessCenter
    }

    Surface(
        color = if (block.completed) ObsidianSurface.copy(alpha = 0.6f) else ObsidianSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (block.completed) ObsidianOutline.copy(alpha = 0.5f) else catColor.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag("schedule_block_card_${block.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle, modifier = Modifier.testTag("toggle_block_${block.id}")) {
                Icon(
                    imageVector = if (block.completed) Icons.Rounded.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = if (block.completed) "Mark incomplete" else "Mark complete",
                    tint = if (block.completed) EmeraldPrimary else TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.width(56.dp)) {
                Text(
                    text = block.startTime,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (block.completed) TextMuted else Color.White
                )
                Text(
                    text = block.endTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (block.completed) TextMuted.copy(alpha = 0.4f) else catColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (block.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (block.completed) TextMuted else Color.White
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(catIcon, contentDescription = null, tint = catColor, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(category.label, style = MaterialTheme.typography.labelSmall, color = catColor)
                    }
                    if (block.aiGenerated) {
                        Surface(
                            color = ObsidianSurfaceHigh,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSecondary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (block.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(block.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_block_${block.id}")) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete block",
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ContextSetupDialog(
    initialFixed: String,
    initialGoals: String,
    initialEnergy: EnergyLevel,
    onDismiss: () -> Unit,
    onSave: (String, String, EnergyLevel, Boolean) -> Unit
) {
    var fixed by remember { mutableStateOf(initialFixed) }
    var goals by remember { mutableStateOf(initialGoals) }
    var energy by remember { mutableStateOf(initialEnergy) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("30-Second Context Setup", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Tell PlotPlan your real routine once. Gemini finds free spaces automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = fixed,
                    onValueChange = { fixed = it },
                    label = { Text("Fixed hours") },
                    placeholder = { Text("College 08:00-14:00, Coaching 16:00-18:00") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("context_fixed_input")
                )
                OutlinedTextField(
                    value = goals,
                    onValueChange = { goals = it },
                    label = { Text("Today's goals & tasks") },
                    placeholder = { Text("Math practice, Physics numericals, 30m workout") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("context_goals_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EnergyLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = energy == lvl,
                            onClick = { energy = lvl },
                            label = { Text(lvl.label) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fixed, goals, energy, true) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                modifier = Modifier.testTag("context_save_plot_button")
            ) {
                Text("Save & Plot")
            }
        },
        dismissButton = {
            TextButton(onClick = { onSave(fixed, goals, energy, false) }) {
                Text("Save Only", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AddBlockDialog(
    defaultEnergy: EnergyLevel,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, BlockCategory, EnergyLevel, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("18:30") }
    var end by remember { mutableStateOf("19:30") }
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(BlockCategory.STUDY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Add Time Block", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_block_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("Start") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it },
                        label = { Text("End") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(BlockCategory.STUDY, BlockCategory.DEEP_WORK, BlockCategory.BREAK).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Focus note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAdd(title, start, end, category, defaultEnergy, notes)
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_add_block_button")
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
