package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cube.CubeState
import com.example.cube.Face

/**
 * Sơ đồ trải phẳng 2D (Unfolded Net) của 6 mặt Rubik.
 * Cho phép nhìn nhanh mặt nào đã nhập/chưa nhập và chạm vào từng mặt để chuyển mặt đang nhập.
 */
@Composable
fun CubeNet2D(
    cubeState: CubeState,
    selectedFace: Face? = null,
    problemFacelets: Set<Int> = emptySet(),
    onFaceClick: ((Face) -> Unit)? = null,
    cellSize: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val faceSize = cellSize * 3 + 6.dp
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Hàng 1: Mặt U
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(faceSize))
            MiniFaceGrid(cubeState, Face.U, selectedFace == Face.U, problemFacelets, cellSize, onFaceClick)
            Box(Modifier.size(faceSize))
            Box(Modifier.size(faceSize))
        }
        // Hàng 2: L, F, R, B
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MiniFaceGrid(cubeState, Face.L, selectedFace == Face.L, problemFacelets, cellSize, onFaceClick)
            MiniFaceGrid(cubeState, Face.F, selectedFace == Face.F, problemFacelets, cellSize, onFaceClick)
            MiniFaceGrid(cubeState, Face.R, selectedFace == Face.R, problemFacelets, cellSize, onFaceClick)
            MiniFaceGrid(cubeState, Face.B, selectedFace == Face.B, problemFacelets, cellSize, onFaceClick)
        }
        // Hàng 3: Mặt D
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(faceSize))
            MiniFaceGrid(cubeState, Face.D, selectedFace == Face.D, problemFacelets, cellSize, onFaceClick)
            Box(Modifier.size(faceSize))
            Box(Modifier.size(faceSize))
        }
    }
}

@Composable
private fun MiniFaceGrid(
    cubeState: CubeState,
    face: Face,
    isSelected: Boolean,
    problemFacelets: Set<Int>,
    cellSize: Dp,
    onFaceClick: ((Face) -> Unit)?
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .border(borderWidth, borderColor, RoundedCornerShape(6.dp))
            .then(
                if (onFaceClick != null) Modifier.clickable { onFaceClick(face) } else Modifier
            )
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        for (r in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
                for (c in 0 until 3) {
                    val idx = face.offset + r * 3 + c
                    val color = cubeState.facelets[idx]
                    val hasProblem = idx in problemFacelets
                    Box(
                        modifier = Modifier
                            .size(cellSize)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (color != null) Color(color.colorHex)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                            )
                            .then(
                                if (hasProblem) Modifier.border(1.5.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(2.dp))
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (r == 1 && c == 1) {
                            Text(
                                text = face.code.toString(),
                                fontSize = (cellSize.value * 0.62f).sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(face.centerColor.onColorHex)
                            )
                        }
                    }
                }
            }
        }
    }
}
