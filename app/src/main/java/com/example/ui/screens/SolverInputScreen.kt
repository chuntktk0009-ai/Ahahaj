package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cube.CubeColor
import com.example.cube.Face
import com.example.cube.ValidationResult
import com.example.ui.components.CubeNet2D
import com.example.ui.components.CubeOrientationGuideCard
import com.example.ui.components.NATURAL_FACE_SEQUENCE
import com.example.ui.components.nextNaturalFace
import com.example.viewmodel.SolverUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolverInputScreen(
    uiState: SolverUiState,
    onSelectFace: (Face) -> Unit,
    onSelectBrushColor: (CubeColor) -> Unit,
    onPaintFacelet: (Int) -> Unit,
    onUndo: () -> Unit,
    onClearFace: () -> Unit,
    onResetAll: () -> Unit,
    onLoadScrambleSample: () -> Unit,
    onValidate: () -> Unit,
    onSolve: () -> Unit,
    onOpenCameraScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedFace = uiState.selectedFace
    val inputState = uiState.inputState
    val problemSet = (uiState.validationResult as? ValidationResult.Invalid)?.problemFacelets ?: emptySet()

    val completedFaces = remember(inputState) {
        Face.entries.filter { inputState.isFaceComplete(it) }.toSet()
    }
    val currentFilledCount = inputState.faceFilledCount(selectedFace)
    var prevFaceForAutoAdvance by remember { mutableStateOf(selectedFace) }
    var prevFilledForAutoAdvance by remember { mutableIntStateOf(currentFilledCount) }

    // Khi hoàn thành đủ 9/9 ô của mặt đang nhập, chờ 450ms rồi tự động chuyển + xoay mô hình 3D sang mặt tiếp theo
    LaunchedEffect(selectedFace, currentFilledCount) {
        val isSameFace = prevFaceForAutoAdvance == selectedFace
        val justCompleted = isSameFace && prevFilledForAutoAdvance < 9 && currentFilledCount == 9
        prevFaceForAutoAdvance = selectedFace
        prevFilledForAutoAdvance = currentFilledCount
        if (justCompleted) {
            val next = nextNaturalFace(selectedFace, completedFaces)
            if (next != null) {
                delay(450L)
                onSelectFace(next)
            }
        }
    }

    val colorCounts = CubeColor.entries.associateWith { c ->
        inputState.facelets.count { it == c }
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
            // Tiêu đề & tiến độ 54 ô
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nhập màu Rubik 3x3",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Đã nhập ${inputState.totalFilledCount()}/54 ô màu",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onOpenCameraScan,
                    modifier = Modifier.testTag("input_open_camera_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quét Camera")
                }
            }

            // Mô hình 3D chuyển động hướng dẫn xoay khối sang mặt tiếp theo
            CubeOrientationGuideCard(
                cubeState = inputState,
                currentFace = selectedFace,
                completedFaces = completedFaces,
                isCameraMode = false,
                onSelectNextFace = onSelectFace
            )

            // Sơ đồ trải phẳng 6 mặt để kiểm tra tổng thể
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CubeNet2D(
                        cubeState = inputState,
                        selectedFace = selectedFace,
                        problemFacelets = problemSet,
                        onFaceClick = onSelectFace,
                        cellSize = 10.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Bản đồ 6 mặt (${completedFaces.size}/6 xong)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Chạm vào bất kỳ mặt nào trên bản đồ hoặc nút bên dưới để chỉnh sửa.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 6 nút chuyển đổi mặt theo thứ tự xoay tự nhiên
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NATURAL_FACE_SEQUENCE.forEach { face ->
                    val filled = inputState.faceFilledCount(face)
                    val isDone = filled == 9
                    val isSelected = face == selectedFace
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectFace(face) }
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("face_tab_${face.code}"),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(face.centerColor.colorHex))
                                    .border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                            )
                            Text(
                                text = "${face.shortVi} ($filled/9)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Đã xong mặt ${face.shortVi}",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bảng nhập 9 ô lớn của mặt đang chọn (ô giữa cố định)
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
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Chạm vào từng ô để tô màu đang chọn (ô tâm cố định)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Column(
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (r in 0 until 3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (c in 0 until 3) {
                                    val localIdx = r * 3 + c
                                    val globalIdx = selectedFace.offset + localIdx
                                    val isCenter = localIdx == 4
                                    val cellColor = inputState.facelets[globalIdx]
                                    val hasError = globalIdx in problemSet

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (cellColor != null) Color(cellColor.colorHex)
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .border(
                                                width = if (hasError) 3.dp else 1.5.dp,
                                                color = if (hasError) MaterialTheme.colorScheme.error
                                                else Color.Black.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .then(
                                                if (!isCenter) {
                                                    Modifier.clickable { onPaintFacelet(localIdx) }
                                                } else Modifier
                                            )
                                            .testTag("sticker_cell_${selectedFace.code}_$localIdx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCenter) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Ô trung tâm cố định",
                                                tint = Color(selectedFace.centerColor.onColorHex).copy(alpha = 0.75f),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else if (cellColor == null) {
                                            Text(
                                                text = "?",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bảng 6 màu tiêu chuẩn kèm bộ đếm số lượng (x/9)
                    Text(
                        text = "Chọn màu tô:",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CubeColor.entries.forEach { color ->
                            val count = colorCounts[color] ?: 0
                            val isSelected = uiState.selectedBrushColor == color
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectBrushColor(color) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("palette_color_${color.code}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(color.colorHex))
                                        .border(1.5.dp, Color.Black.copy(alpha = 0.28f), CircleShape)
                                )
                                Text(
                                    text = color.shortLabelVi,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$count/9",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        count > 9 -> MaterialTheme.colorScheme.error
                                        count == 9 -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Hàng công cụ: Hoàn tác, Xóa mặt, Nhập lại, Thử mẫu ngẫu nhiên
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = uiState.undoStack.isNotEmpty(),
                    modifier = Modifier.testTag("undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hoàn tác")
                }
                OutlinedButton(
                    onClick = onClearFace,
                    modifier = Modifier.testTag("clear_face_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Xóa mặt này")
                }
                OutlinedButton(
                    onClick = onResetAll,
                    modifier = Modifier.testTag("reset_all_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nhập lại")
                }
                OutlinedButton(
                    onClick = onLoadScrambleSample,
                    modifier = Modifier.testTag("random_fill_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Điền mẫu xáo trộn")
                }
            }

            // Thẻ thông báo kết quả kiểm tra tính hợp lệ
            when (val validation = uiState.validationResult) {
                is ValidationResult.Valid -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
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
                                Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Trạng thái Rubik hoàn toàn hợp lệ! Nhấn nút Giải Rubik bên dưới để xem hướng dẫn 3D.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                is ValidationResult.Invalid -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("validation_error_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = validation.summaryVi,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            validation.detailsVi.forEach { detail ->
                                Text(
                                    text = "• $detail",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
                null -> Unit
            }

            uiState.solveError?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Nút Tự động kiểm tra + Xác nhận hoàn tất & Giải Rubik
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onValidate,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("validate_cube_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Kiểm tra màu", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onSolve,
                    enabled = !uiState.isSolving,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(54.dp)
                        .testTag("solve_cube_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    if (uiState.isSolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Đang tính...")
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Xác nhận & Giải", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
