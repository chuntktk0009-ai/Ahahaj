package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cube.CubeState
import com.example.cube.Move
import com.example.cube.SolveResult
import com.example.ui.components.RubikCube3D
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SolverGuideScreen(
    initialCube: CubeState?,
    solveResult: SolveResult?,
    isEasyMode: Boolean,
    playbackSpeed: Float,
    onToggleEasyMode: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onBackToInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (initialCube == null || solveResult == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Chưa có lời giải nào được tính.", style = MaterialTheme.typography.titleMedium)
                Button(onClick = onBackToInput) { Text("Quay lại nhập màu") }
            }
        }
        return
    }

    val moves = solveResult.moves
    val totalSteps = moves.size

    // stepIndex = 0..totalSteps (0 là trước bước 1, totalSteps là đã hoàn thành tất cả bước)
    var currentStep by remember(initialCube, solveResult) { mutableIntStateOf(0) }
    var isAutoPlaying by remember(initialCube, solveResult) { mutableStateOf(false) }
    var showNotationHelp by remember { mutableStateOf(false) }

    val animProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Tính trước toàn bộ các trạng thái qua từng bước để tua tới/lui tức thì
    val statesByStep = remember(initialCube, moves) {
        val list = ArrayList<CubeState>(moves.size + 1)
        var cur: CubeState = initialCube
        list += cur
        for (m in moves) {
            cur = cur.applyMove(m)
            list += cur
        }
        list
    }

    val currentMove: Move? = if (currentStep < totalSteps) moves[currentStep] else null
    val displayedCubeState = statesByStep[currentStep.coerceIn(0, totalSteps)]
    val remainingSteps = (totalSteps - currentStep).coerceAtLeast(0)

    fun animateAdvanceOneStep(onFinished: () -> Unit = {}) {
        if (currentStep >= totalSteps || animProgress.isRunning) return
        scope.launch {
            val baseDuration = if (isEasyMode) 750 else 520
            val durationMs = (baseDuration / playbackSpeed.coerceIn(0.4f, 2.5f)).toInt()
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
            )
            currentStep = (currentStep + 1).coerceAtMost(totalSteps)
            animProgress.snapTo(0f)
            onFinished()
        }
    }

    // Tự động phát từng bước khi người dùng bật Phát tự động
    LaunchedEffect(isAutoPlaying, currentStep, playbackSpeed) {
        if (isAutoPlaying) {
            if (currentStep >= totalSteps) {
                isAutoPlaying = false
            } else {
                val baseDuration = if (isEasyMode) 750 else 520
                val durationMs = (baseDuration / playbackSpeed.coerceIn(0.4f, 2.5f)).toInt()
                animProgress.snapTo(0f)
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
                )
                currentStep = (currentStep + 1).coerceAtMost(totalSteps)
                animProgress.snapTo(0f)
                delay((280 / playbackSpeed).toLong().coerceAtLeast(80L))
            }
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
            // Thanh thông tin lời giải + chuyển đổi Easy Mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (totalSteps == 0) "Khối đã hoàn chỉnh!" else "Lời giải $totalSteps bước",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        if (solveResult.verified) {
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = "Đã kiểm chứng",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "Tính trong ${solveResult.computeTimeMs} ms • Còn lại: $remainingSteps bước",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Bật/tắt Easy Mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChildCare,
                        contentDescription = null,
                        tint = if (isEasyMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Dễ", style = MaterialTheme.typography.labelLarge)
                    Switch(
                        checked = isEasyMode,
                        onCheckedChange = {
                            isAutoPlaying = false
                            onToggleEasyMode(it)
                        },
                        modifier = Modifier.testTag("guide_easy_mode_switch")
                    )
                }
            }

            // Thanh tiến trình hoàn thành
            val progressFraction = if (totalSteps == 0) 1f else currentStep / totalSteps.toFloat()
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Mô hình Rubik 3D tương tác (vuốt để xoay góc nhìn)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RubikCube3D(
                        cubeState = displayedCubeState,
                        activeMove = currentMove,
                        moveProgress = animProgress.value,
                        highlightFace = currentMove?.face,
                        modifier = Modifier.fillMaxSize()
                    )

                    Text(
                        text = "Vuốt để xoay góc nhìn 3D",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    )
                }
            }

            // Thông báo động viên theo cột mốc cho trẻ em / người mới
            val encouragement = when {
                totalSteps == 0 || currentStep >= totalSteps -> "Xuất sắc! Khối Rubik của bạn đã về trạng thái 6 mặt đồng màu hoàn chỉnh!"
                isEasyMode && currentStep >= (totalSteps * 3) / 4 && totalSteps >= 4 -> "Sắp xong rồi! Chỉ còn vài thao tác cuối cùng thôi!"
                isEasyMode && currentStep >= totalSteps / 2 && totalSteps >= 4 -> "Tuyệt vời! Bạn đã hoàn thành hơn một nửa chặng đường rồi!"
                isEasyMode && currentStep >= 1 -> "Làm tốt lắm! Cứ bình tĩnh xoay từng bước một nhé."
                else -> null
            }

            if (encouragement != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (currentStep >= totalSteps) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.tertiaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Celebration,
                            contentDescription = null,
                            tint = if (currentStep >= totalSteps) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = encouragement,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (currentStep >= totalSteps) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Thẻ hướng dẫn bước hiện tại
            if (currentMove != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(currentMove.face.centerColor.colorHex))
                                        .border(1.5.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isEasyMode) "${currentStep + 1}" else currentMove.notation,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(currentMove.face.centerColor.onColorHex)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "BƯỚC ${currentStep + 1} / $totalSteps",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Mặt ${currentMove.face.shortVi} (tâm màu ${currentMove.face.centerColor.displayNameVi})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FilledTonalIconButton(onClick = { showNotationHelp = true }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = "Giải thích ký hiệu Rubik"
                                )
                            }
                        }

                        Text(
                            text = if (isEasyMode) currentMove.viEasyDesc else currentMove.viStandardDesc,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (isEasyMode) {
                            // Nút lớn cho trẻ em xác nhận sau khi xoay xong trên khối thật
                            Button(
                                onClick = {
                                    isAutoPlaying = false
                                    animateAdvanceOneStep()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("easy_mode_done_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "TÔI ĐÃ LÀM XONG",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Chuỗi công thức (hiển thị đầy đủ ở chế độ Chuẩn, hoặc thu gọn ở Easy Mode)
            if (!isEasyMode && moves.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Chuỗi công thức (${moves.size} bước):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            itemsIndexed(moves) { idx, move ->
                                val isCurrent = idx == currentStep
                                val isDone = idx < currentStep
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            isAutoPlaying = false
                                            currentStep = idx
                                        },
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        isDone -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = move.notation,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isCurrent -> MaterialTheme.colorScheme.onPrimary
                                            isDone -> MaterialTheme.colorScheme.onSecondaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Các nút điều khiển: Bước trước, Phát tự động / Tạm dừng, Bước tiếp, Làm lại, Tốc độ
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                isAutoPlaying = false
                                if (currentStep > 0) currentStep--
                            },
                            enabled = currentStep > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("prev_step_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null)
                            Text("Trước")
                        }

                        Button(
                            onClick = {
                                if (currentStep >= totalSteps) {
                                    currentStep = 0
                                    isAutoPlaying = true
                                } else {
                                    isAutoPlaying = !isAutoPlaying
                                }
                            },
                            enabled = totalSteps > 0,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAutoPlaying) "Tạm dừng" else "Phát tự động")
                        }

                        OutlinedButton(
                            onClick = {
                                isAutoPlaying = false
                                animateAdvanceOneStep()
                            },
                            enabled = currentStep < totalSteps,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("next_step_button")
                        ) {
                            Text("Tiếp")
                            Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Tốc độ ${String.format("%.1fx", playbackSpeed)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = playbackSpeed,
                            onValueChange = onSpeedChange,
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                isAutoPlaying = false
                                currentStep = 0
                            },
                            modifier = Modifier.testTag("restart_guide_button")
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Làm lại")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showNotationHelp) {
        AlertDialog(
            onDismissRequest = { showNotationHelp = false },
            title = { Text("Giải thích ký hiệu Rubik cơ bản") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• U (Up): Mặt Trên (Trắng)   • D (Down): Mặt Dưới (Vàng)")
                    Text("• R (Right): Mặt Phải (Đỏ)   • L (Left): Mặt Trái (Cam)")
                    Text("• F (Front): Mặt Trước (Xanh lá) • B (Back): Mặt Sau (Xanh dương)")
                    Spacer(Modifier.height(4.dp))
                    Text("• Chữ đứng một mình (ví dụ R): Xoay theo chiều kim đồng hồ 90°.")
                    Text("• Có dấu phẩy (ví dụ R'): Xoay ngược chiều kim đồng hồ 90°.")
                    Text("• Có số 2 (ví dụ R2): Xoay 2 lần liên tiếp (180°).")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Mẹo: Khi bật Chế độ Trẻ Em (Easy Mode), bạn không cần nhớ các ký hiệu này!",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotationHelp = false }) { Text("Đã hiểu") }
            }
        )
    }
}
