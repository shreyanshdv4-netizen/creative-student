package com.example.ui.screens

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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.AccuracyDonutChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScoreTrendLineChart
import com.example.ui.components.WeeklyActivityBarChart
import com.example.ui.theme.BrandAmberGold
import com.example.ui.theme.BrandEmeraldSuccess
import com.example.ui.theme.BrandRoseError
import com.example.viewmodel.ProgressAnalytics

@Composable
fun ProgressScreen(
    analytics: ProgressAnalytics,
    onPracticeTopic: (String) -> Unit,
    onLearnTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Learning Progress", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Track mastery, quiz accuracy, study streaks, and topics that need extra focus.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProgressKpiTile(
                            title = "Topics Completed",
                            value = "${analytics.totalTopicsCompleted}",
                            icon = Icons.Filled.School,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        ProgressKpiTile(
                            title = "Questions Tried",
                            value = "${analytics.totalQuestionsAttempted}",
                            icon = Icons.Filled.Quiz,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProgressKpiTile(
                            title = "Average Score",
                            value = if (analytics.totalQuestionsAttempted > 0) "${analytics.averageScore}%" else "—",
                            icon = Icons.Filled.TrendingUp,
                            tint = BrandEmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        ProgressKpiTile(
                            title = "Learning Streak",
                            value = "${analytics.streakDays} days",
                            icon = Icons.Filled.LocalFireDepartment,
                            tint = BrandAmberGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Weekly Learning Activity Bar Chart
            item {
                AnalyticsCard(title = "Weekly Learning Activity", subtitle = "Lessons, quizzes & teacher sessions over the last 7 days") {
                    WeeklyActivityBarChart(points = analytics.weeklyActivity)
                }
            }

            // Correct vs Incorrect Donut Chart
            item {
                AnalyticsCard(title = "Answer Accuracy Breakdown", subtitle = "Correct vs. incorrect quiz responses") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        AccuracyDonutChart(
                            correct = analytics.totalCorrectAnswers,
                            incorrect = analytics.totalIncorrectAnswers
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            LegendRow(
                                label = "Correct Answers",
                                value = "${analytics.totalCorrectAnswers}",
                                color = BrandEmeraldSuccess
                            )
                            LegendRow(
                                label = "Incorrect Answers",
                                value = "${analytics.totalIncorrectAnswers}",
                                color = BrandRoseError
                            )
                            LegendRow(
                                label = "Total Attempted",
                                value = "${analytics.totalQuestionsAttempted}",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Improvement Over Time Line Chart
            item {
                AnalyticsCard(title = "Improvement Over Time", subtitle = "Your quiz score progression across recent attempts") {
                    if (analytics.scoreTrend.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Analytics,
                            title = "No quiz history yet",
                            subtitle = "Complete your first Practice Quiz to unlock your score improvement curve."
                        )
                    } else {
                        ScoreTrendLineChart(points = analytics.scoreTrend)
                    }
                }
            }

            // Subject-wise Performance
            if (analytics.subjectPerformance.isNotEmpty()) {
                item {
                    AnalyticsCard(title = "Subject-Wise Performance", subtitle = "Average mastery score grouped by subject") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            analytics.subjectPerformance.forEach { subj ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(subj.subject, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${subj.averageScore}% (${subj.attempts} quiz${if (subj.attempts == 1) "" else "zes"})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (subj.averageScore / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Weak Topics
            item {
                Text("Focus & Weak Topics", style = MaterialTheme.typography.titleLarge)
            }

            if (analytics.weakTopics.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.TrendingUp,
                        title = "No weak topics detected",
                        subtitle = "Keep taking practice quizzes—any topic scoring under 75% will appear here with quick revision actions."
                    )
                }
            } else {
                items(analytics.weakTopics) { (topicName, score) ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BrandRoseError.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topicName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Average score: $score% • Recommended for review",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandRoseError
                                )
                            }
                            OutlinedButton(onClick = { onLearnTopic(topicName) }) {
                                Text("Review")
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            OutlinedButton(onClick = { onPracticeTopic(topicName) }) {
                                Text("Quiz")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ProgressKpiTile(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnalyticsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

@Composable
private fun LegendRow(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Column {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
