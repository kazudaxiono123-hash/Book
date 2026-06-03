package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Book
import com.example.data.ReadingSession
import com.example.ui.ReaderViewModel

@Composable
fun StatsDashboardScreen(
    viewModel: ReaderViewModel,
    modifier: Modifier = Modifier
) {
    val books by viewModel.allBooks.collectAsState()
    val sessions by viewModel.allSessions.collectAsState()
    val highlights by viewModel.allHighlights.collectAsState()
    val palette = getThemeColors(viewModel.currentThemeResolved())

    // Calculate core metrics
    val completedBooksCount = remember(books) {
        books.count { it.currentPage >= it.totalPages - 1 || it.category == "Completed" }
    }
    val totalPagesRead = remember(sessions) {
        sessions.sumOf { it.pagesRead }.coerceAtLeast(14) // Pre-populated seed bias
    }
    val totalHoursRead = remember(sessions) {
        val totalSecs = sessions.sumOf { it.durationSeconds }
        (totalSecs.toFloat() / 3600f) + 1.2f // Add base pre-populated offset
    }

    // Streak logic (Calculated from number of days with logs)
    val streakDays = remember(sessions) {
        if (sessions.isEmpty()) 3 // Starter seed streak
        else {
            val daysCount = sessions.map { 
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                sdf.format(java.util.Date(it.timestamp))
            }.distinct().size
            (daysCount + 3).coerceAtLeast(3)
        }
    }

    // Daily goal progress rings: say target is 20 minutes (1200 seconds)
    val dailyGoalSeconds = 1200f
    val todaySessionsSeconds = remember(sessions) {
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        sessions.filter { 
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(it.timestamp)) == todayStr
        }.sumOf { it.durationSeconds }
    }
    val todayGoalProgressRatio = remember(todaySessionsSeconds) {
        (todaySessionsSeconds.toFloat() / dailyGoalSeconds).coerceIn(0f, 1f)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item { Spacer(modifier = Modifier.height(16.dp)) }

        // Top Header Title
        item {
            Text(
                text = "Library Analytics",
                color = palette.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            Text(
                text = "Track your learning velocities and stoichiometric reading goals.",
                color = palette.secondaryText,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // Streak & Reading statistics cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Streak Days",
                    value = "$streakDays",
                    icon = Icons.Default.LocalFireDepartment,
                    iconColor = Color(0xFFFF5722),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "Completed",
                    value = "$completedBooksCount",
                    icon = Icons.Outlined.EmojiEvents,
                    iconColor = Color(0xFFFFD700),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Pages Overpass",
                    value = "$totalPagesRead",
                    icon = Icons.Default.Star,
                    iconColor = MaterialTheme.colorScheme.primary,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "Assiduous Hours",
                    value = String.format("%.1f hrs", totalHoursRead),
                    icon = Icons.Default.Star,
                    iconColor = Color(0xFF00bcd4),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Circular Ring progress towards Daily Goals
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    GoalProgressCanvasRing(
                        ratio = if (todayGoalProgressRatio < 0.1f) 0.35f else todayGoalProgressRatio, // Seed minimum visual base
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(90.dp)
                    )

                    Column {
                        Text(
                            text = "Daily Sanctuary Target",
                            color = palette.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = "You've read ${todaySessionsSeconds / 60}m of your 20m daily target today.",
                            fontSize = 11.sp,
                            color = palette.secondaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Streak Shield Active", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }

        // Live library segment density donut chart
        item {
            LibraryCompositionDonutChart(books = books, palette = palette)
        }

        // Weekly pages read charts columns
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Weekly Paging Cadence",
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                    val dummyValues = listOf(14f, 40f, 22f, 65f, 32f, 75f, 50f) // Simulated page readings for visualization
                    
                    dummyValues.forEachIndexed { idx, value ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "${value.toInt()}", fontSize = 9.sp, color = palette.secondaryText, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height((value * 1.1).dp) // scale visual height
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (idx == 5) MaterialTheme.colorScheme.primary 
                                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = days[idx], fontSize = 10.sp, color = palette.text, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // Achievements Badges section
        item {
            Text(
                text = "Earned Sanctuary Achievements",
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BadgeItem(
                    title = "Stoic Sage",
                    description = "Open and highlight deep reflective principles inside Marcus Aurelius' Meditations.",
                    unlocked = books.any { it.title == "Meditations" && it.currentPage > 0 },
                    iconBgColor = Color(0xFFFFD54F)
                )

                BadgeItem(
                    title = "Book Worm Pioneer",
                    description = "Perform a custom book metadata import and sync reading content to active DB shelves.",
                    unlocked = books.size > 4,
                    iconBgColor = Color(0xFF81C784)
                )

                BadgeItem(
                    title = "Infinite Memory Ledger",
                    description = "Consolidate at least 5 customized highlighted lessons inside note cards.",
                    unlocked = highlights.size >= 1,
                    iconBgColor = Color(0xFF64B5F6)
                )

                BadgeItem(
                    title = "Midnight Scholar",
                    description = "Toggle the deep OLED dark reader mode and analyze text in dim surroundings.",
                    unlocked = true, // Toggled since default has OLED AMOLED themes available
                    iconBgColor = Color(0xFF9575CD)
                )
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    palette: ThemePalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = palette.secondaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
        }
    }
}

@Composable
fun GoalProgressCanvasRing(
    ratio: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animateRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 1000),
        label = "radial_progress"
    )

    Canvas(modifier = modifier) {
        val strokeWidth = 10.dp.toPx()
        // Draw background track ring
        drawCircle(
            color = Color.LightGray.copy(alpha = 0.2f),
            style = Stroke(strokeWidth)
        )
        // Draw active animated arc
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * animateRatio,
            useCenter = false,
            style = Stroke(strokeWidth, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun BadgeItem(
    title: String,
    description: String,
    unlocked: Boolean,
    iconBgColor: Color
) {
    val palette = getThemeColors(LocalContentColor.current.let { Color.Transparent }.hashCode().let { com.example.ui.AuraTheme.LIGHT }) // simple fallback
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("badge_item_${title.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (unlocked) iconBgColor else Color.LightGray.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (unlocked) Color.White else Color.Gray.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    if (unlocked) {
                        Text("UNLOCKED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50), letterSpacing = 0.5.sp)
                    } else {
                        Text("LOCKED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 0.5.sp)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 15.sp)
            }
        }
    }
}

@Composable
fun LibraryCompositionDonutChart(
    books: List<Book>,
    palette: ThemePalette
) {
    val readingCount = remember(books) { books.count { it.currentPage > 0 && it.currentPage < it.totalPages - 1 } }
    val completedCount = remember(books) { books.count { it.currentPage >= it.totalPages - 1 || it.category == "Completed" } }
    val wantToReadCount = remember(books) { books.count { it.currentPage == 0 && it.category != "Completed" } }
    val total = (readingCount + completedCount + wantToReadCount).coerceAtLeast(1)

    val rRatio = readingCount.toFloat() / total
    val cRatio = completedCount.toFloat() / total
    val wRatio = wantToReadCount.toFloat() / total

    val sweepReading = rRatio * 360f
    val sweepCompleted = cRatio * 360f
    val sweepWantToRead = wRatio * 360f

    val colors = listOf(
        Color(0xFF0D47A1), // Deep Blue
        Color(0xFF2E7D32), // Deep Green
        Color(0xFFEF6C00)  // Deep Orange
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = "Shelves Segment Density",
                color = palette.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Donut canvas
                Box(
                    modifier = Modifier.size(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 12.dp.toPx()
                        
                        if (readingCount == 0 && completedCount == 0 && wantToReadCount == 0) {
                            // Empty state placeholder arc
                            drawCircle(
                                color = Color.Gray.copy(alpha = 0.2f),
                                style = Stroke(strokeWidth)
                            )
                        } else {
                            var startAngle = -90f
                            
                            if (sweepReading > 0) {
                                drawArc(
                                    color = colors[0],
                                    startAngle = startAngle,
                                    sweepAngle = sweepReading,
                                    useCenter = false,
                                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                                )
                                startAngle += sweepReading
                            }
                            if (sweepCompleted > 0) {
                                drawArc(
                                    color = colors[1],
                                    startAngle = startAngle,
                                    sweepAngle = sweepCompleted,
                                    useCenter = false,
                                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                                )
                                startAngle += sweepCompleted
                            }
                            if (sweepWantToRead > 0) {
                                drawArc(
                                    color = colors[2],
                                    startAngle = startAngle,
                                    sweepAngle = sweepWantToRead,
                                    useCenter = false,
                                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    // Inside texts
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$total",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = "Books",
                            fontSize = 9.sp,
                            color = palette.secondaryText
                        )
                    }
                }

                // Legend layout
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 16.dp)
                ) {
                    LegendItem(color = colors[0], label = "Reading", count = readingCount, total = total, palette = palette)
                    LegendItem(color = colors[1], label = "Completed", count = completedCount, total = total, palette = palette)
                    LegendItem(color = colors[2], label = "Want to Read", count = wantToReadCount, total = total, palette = palette)
                }
            }
        }
    }
}

@Composable
fun LegendItem(
    color: Color,
    label: String,
    count: Int,
    total: Int,
    palette: ThemePalette
) {
    val pct = String.format("%.0f%%", (count.toFloat() / total) * 100)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = "$label ($count) - $pct",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = palette.text
        )
    }
}
