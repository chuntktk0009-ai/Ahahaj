package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cube.CubeState
import com.example.cube.Move
import com.example.ui.components.RubikCube3D
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeScreen(
    onSolveThisCube: (CubeState) -> Unit,
    onPracticeWithTimer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var scrambleLength by remember { mutableIntStateOf(12) }
    var scramblePair by remember { mutableStateOf(CubeState.generateScramble(12)) }
    var cubeState by remember(scramblePair) { mutableStateOf(scramblePair.second) }
    var userMovesCount by remember(scramblePair) { mutableIntStateOf(0) }

    val animProgress = remember { Animatable(0f) }
    var animatingMove by remember { mutableStateOf<Move?>(null) }
    val scope = rememberCoroutineScope()

    fun regenerate(len: Int) {
        scrambleLength = len
        scramblePair = CubeState.generateScramble(len)
    }

    fun applyUserTurn(move: Move) {
        if (animatingMove != null) return
        scope.launch {
            animatingMove = move
            animProgress.snapTo(0f)
            animProgress.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            cubeState = cubeState.applyMove(move)
            userMovesCount++
            animatingMove = null
            animProgress.snapTo(0f)
        }
    }

    val scrambleText = remember(scramblePair) {
        scramblePair.first.joinToString(" ") { it.notation }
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
            Text("Luyện tập Rubik ngẫu nhiên", style = MaterialTheme.typography.headlineSmall)

            // Chọn độ khó xáo trộn
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(6 to "Dễ (6 bước)", 12 to "Vừa (12 bước)", 20 to "Chuẩn WCA (20)").forEach { (len, label) ->
                    FilterChip(
                        selected = scrambleLength == len,
                        onClick = { regenerate(len) },
                        label = { Text(label) }
                    )
                }
            }

            // Công thức xáo trộn
            Card(
                shape = RoundedCornerShape(18.dp),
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
                        Text("Công thức xáo trộn:", style = MaterialTheme.typography.labelLarge)
                        Text("Đã xoay: $userMovesCount bước", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = scrambleText,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { regenerate(scrambleLength) },
                            modifier = Modifier.testTag("practice_new_scramble_button")
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Xáo trộn mới")
                        }
                        OutlinedButton(onClick = {
                            cubeState = scramblePair.second
                            userMovesCount = 0
                        }) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Đặt lại")
                        }
                    }
                }
            }

            if (cubeState.isSolved()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Celebration, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(
                            text = "Tuyệt vời! Bạn đã giải xong khối Rubik luyện tập trong $userMovesCount bước!",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Mô hình 3D tự xoay thử
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                RubikCube3D(
                    cubeState = cubeState,
                    activeMove = animatingMove,
                    moveProgress = animProgress.value,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Các nút xoay mặt trực tiếp trên khối 3D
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
                    Text("Chạm để tự xoay khối 3D:", style = MaterialTheme.typography.labelLarge)
                    val turnButtons = listOf(
                        Move.U, Move.U_PRIME, Move.R, Move.R_PRIME, Move.F, Move.F_PRIME,
                        Move.D, Move.D_PRIME, Move.L, Move.L_PRIME, Move.B, Move.B_PRIME
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        turnButtons.forEach { move ->
                            FilledTonalButton(
                                onClick = { applyUserTurn(move) },
                                modifier = Modifier.width(64.dp)
                            ) {
                                Text(move.notation, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Chuyển sang Đồng hồ hoặc xem gợi ý lời giải
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onPracticeWithTimer(scrambleText) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bấm giờ")
                }
                Button(
                    onClick = { onSolveThisCube(cubeState) },
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("practice_solve_hint_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Xem lời giải 3D")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
