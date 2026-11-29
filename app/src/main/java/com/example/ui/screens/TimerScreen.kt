package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cube.CubeState
import com.example.cube.Move
import com.example.data.local.ChartPoint
import com.example.data.local.RubikRepository
import com.example.data.local.SolveRecordEntity
import com.example.data.local.TimerStats
import com.example.ui.components.CubeNet2D
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@Composable
fun TimerScreen(
    solveHistory: List<SolveRecordEntity>,
    stats: TimerStats,
    initialScramble: String? = null,
    onSaveSolve: (timeMs: Long, scramble: String) -> Unit,
    onTogglePlusTwo: (SolveRecordEntity) -> Unit,
    onToggleDnf: (SolveRecordEntity) -> Unit,
    onDeleteSolve: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentScramble by remember(initialScramble) {
        mutableStateOf(
            if (!initialScramble.isNullOrBlank()) {
                val moves = Move.parseSequence(initialScramble)
                moves to CubeState.solved().applyMoves(moves)
            } else {
                CubeState.generateScramble(20)
            }
        )
    }

    var isRunning by remember { mutableStateOf(false) }
    var startTimeNs by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var chartByWeek by remember { mutableStateOf(false) }

    val hostView = LocalView.current
    DisposableEffect(isRunning) {
        hostView.keepScreenOn = isRunning
        onDispose { hostView.keepScreenOn = false }
    }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            elapsedMs = (System.nanoTime() - startTimeNs) / 1_000_000L
            delay(16L)
        }
    }

    val scrambleText = remember(currentScramble) {
        currentScramble.first.joinToString(" ") { it.notation }
    }

    fun onTimerPadTap() {
        if (!isRunning) {
            elapsedMs = 0L
            startTimeNs = System.nanoTime()
            isRunning = true
        } else {
            val finalMs = ((System.nanoTime() - startTimeNs) / 1_000_000L).coerceAtLeast(10L)
            elapsedMs = finalMs
            isRunning = false
            onSaveSolve(finalMs, scrambleText)
            currentScramble = CubeState.generateScramble(20)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Đồng hồ bấm giờ Rubik", style = MaterialTheme.typography.headlineSmall)

            // Scramble + Mini 2D preview
            if (!isRunning) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Công thức xáo trộn:", style = MaterialTheme.typography.labelLarge)
                                IconButton(
                                    onClick = { currentScramble = CubeState.generateScramble(20) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Đổi xáo trộn", modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = scrambleText,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        CubeNet2D(cubeState = currentScramble.second, cellSize = 7.dp)
                    }
                }
            }

            // Vùng chạm lớn để Bắt đầu / Dừng bấm giờ
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable { onTimerPadTap() }
                    .testTag("timer_touch_pad"),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isRunning) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = RubikRepository.formatTimeMs(elapsedMs),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRunning) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isRunning) "CHẠM BẤT KỲ ĐÂU ĐỂ DỪNG" else "CHẠM ĐỂ BẮT ĐẦU BẤM GIỜ",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isRunning) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // 4 thẻ chỉ số: Tốt nhất (PB), Ao5, Ao12, Số lần
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChipCard("Tốt nhất", stats.bestMs?.let { RubikRepository.formatTimeMs(it) } ?: "--", Modifier.weight(1f))
                StatChipCard("Ao5", stats.ao5Ms?.let { RubikRepository.formatTimeMs(it) } ?: "--", Modifier.weight(1f))
                StatChipCard("Ao12", stats.ao12Ms?.let { RubikRepository.formatTimeMs(it) } ?: "--", Modifier.weight(1f))
                StatChipCard("Tổng lần", "${stats.totalCount}", Modifier.weight(0.8f))
            }

            // Biểu đồ tiến bộ theo Ngày / Tuần
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Timeline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Biểu đồ tiến bộ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = !chartByWeek, onClick = { chartByWeek = false }, label = { Text("Ngày") })
                            FilterChip(selected = chartByWeek, onClick = { chartByWeek = true }, label = { Text("Tuần") })
                        }
                    }

                    val points = if (chartByWeek) stats.weeklyChart else stats.dailyChart
                    ProgressLineChart(points = points, modifier = Modifier.fillMaxWidth().height(140.dp))
                }
            }

            // Lịch sử các lần giải
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lịch sử giải (${solveHistory.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (solveHistory.isNotEmpty()) {
                            TextButton(onClick = onClearAll) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Xóa hết")
                            }
                        }
                    }

                    if (solveHistory.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                            Text(
                                "Chưa có thành tích nào. Hãy chạm vào đồng hồ ở trên để bấm giờ lần đầu tiên!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        solveHistory.take(25).forEachIndexed { idx, record ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("#${solveHistory.size - idx}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = RubikRepository.formatTimeMs(record.effectiveTimeMs) +
                                            if (record.isPlusTwo) "+" else "",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (record.isDnf) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FilterChip(
                                        selected = record.isPlusTwo,
                                        onClick = { onTogglePlusTwo(record) },
                                        label = { Text("+2") }
                                    )
                                    FilterChip(
                                        selected = record.isDnf,
                                        onClick = { onToggleDnf(record) },
                                        label = { Text("DNF") }
                                    )
                                    IconButton(onClick = { onDeleteSolve(record.id) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Xóa lần giải", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatChipCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProgressLineChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val pointDotColor = MaterialTheme.colorScheme.secondary

    if (points.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                "Hoàn thành ít nhất 1 lần bấm giờ để hiển thị biểu đồ tiến bộ.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val minVal = points.minOf { it.avgMs }.toFloat()
            val maxVal = points.maxOf { it.avgMs }.toFloat()
            val span = (maxVal - minVal).coerceAtLeast(1000f)

            // Đường lưới ngang
            for (i in 0..2) {
                val y = size.height * (i / 2f)
                drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 2f)
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) size.width / 2f
                else size.width * (idx / (points.size - 1).toFloat())
                val normY = (pt.avgMs - minVal) / span
                val y = size.height * (0.85f - normY * 0.70f)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val path = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
                }
                drawPath(path = path, color = lineColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            }

            coords.forEach { pt ->
                drawCircle(color = pointDotColor, radius = 10f, center = pt)
                drawCircle(color = Color.White, radius = 4f, center = pt)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = "${pt.label}\n${RubikRepository.formatTimeMs(pt.avgMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
