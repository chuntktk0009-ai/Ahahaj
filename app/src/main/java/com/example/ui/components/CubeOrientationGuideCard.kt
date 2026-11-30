package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cube.CubeState
import com.example.cube.Face

/**
 * Thứ tự xoay tự nhiên khi cầm khối Rubik trên tay để nhập hoặc quét camera 6 mặt:
 * Trước (F) -> Phải (R) -> Sau (B) -> Trái (L) -> Trên (U) -> Dưới (D).
 */
val NATURAL_FACE_SEQUENCE: List<Face> = listOf(
    Face.F, Face.R, Face.B, Face.L, Face.U, Face.D
)

fun nextNaturalFace(current: Face, completedFaces: Set<Face>): Face? {
    val idx = NATURAL_FACE_SEQUENCE.indexOf(current).coerceAtLeast(0)
    for (offset in 1..NATURAL_FACE_SEQUENCE.size) {
        val candidate = NATURAL_FACE_SEQUENCE[(idx + offset) % NATURAL_FACE_SEQUENCE.size]
        if (candidate !in completedFaces) return candidate
    }
    return null
}

private fun faceCameraAngles(face: Face): Pair<Float, Float> = when (face) {
    Face.F -> -16f to 14f
    Face.R -> -106f to 14f
    Face.B -> -196f to 14f
    Face.L -> -286f to 14f
    Face.U -> -16f to 78f
    Face.D -> -16f to -78f
}

private fun transitionInstructionVi(
    fromFace: Face?,
    toFace: Face,
    isCameraMode: Boolean
): Pair<String, WholeCubeTurnArrow?> {
    val actionVerb = if (isCameraMode) "đưa vào khung camera" else "nhập màu"
    if (fromFace == null || fromFace == toFace) {
        return when (toFace) {
            Face.F -> "Cầm Mặt Trước (tâm Xanh lá) hướng thẳng về phía bạn, tâm Trắng ở trên để $actionVerb." to null
            Face.R -> "Xoay cả khối sang TRÁI 90° để $actionVerb Mặt Phải (tâm Đỏ)." to WholeCubeTurnArrow.TURN_LEFT
            Face.B -> "Xoay khối 180° ra mặt sau đối diện Xanh lá để $actionVerb Mặt Sau (tâm Xanh dương)." to WholeCubeTurnArrow.TURN_LEFT
            Face.L -> "Xoay cả khối sang PHẢI 90° để $actionVerb Mặt Trái (tâm Cam)." to WholeCubeTurnArrow.TURN_RIGHT
            Face.U -> "Ngửa khối XUỐNG 90° (từ mặt Xanh lá) để $actionVerb Mặt Trên (tâm Trắng)." to WholeCubeTurnArrow.TILT_DOWN
            Face.D -> "Lật khối LÊN 90° (từ mặt Xanh lá) để $actionVerb Mặt Dưới (tâm Vàng)." to WholeCubeTurnArrow.TILT_UP
        }
    }

    return when (fromFace to toFace) {
        Face.F to Face.R ->
            "Xong ${fromFace.shortVi}! Xoay cả khối sang TRÁI 90° theo mũi tên để $actionVerb Mặt Phải (tâm Đỏ)." to WholeCubeTurnArrow.TURN_LEFT
        Face.R to Face.B ->
            "Xong ${fromFace.shortVi}! Tiếp tục xoay sang TRÁI 90° theo mũi tên để $actionVerb Mặt Sau (tâm Xanh dương)." to WholeCubeTurnArrow.TURN_LEFT
        Face.B to Face.L ->
            "Xong ${fromFace.shortVi}! Tiếp tục xoay sang TRÁI 90° theo mũi tên để $actionVerb Mặt Trái (tâm Cam)." to WholeCubeTurnArrow.TURN_LEFT
        Face.L to Face.U ->
            "Xong ${fromFace.shortVi}! Xoay về mặt Xanh lá rồi ngửa khối XUỐNG 90° để $actionVerb Mặt Trên (tâm Trắng)." to WholeCubeTurnArrow.TILT_DOWN
        Face.U to Face.D ->
            "Xong ${fromFace.shortVi}! Lật khối LÊN 180° (qua mặt Xanh lá) để $actionVerb Mặt Dưới (tâm Vàng)." to WholeCubeTurnArrow.TILT_UP
        else -> when (toFace) {
            Face.F -> "Xoay khối về lại Mặt Trước (tâm Xanh lá, tâm Trắng ở trên)." to WholeCubeTurnArrow.TURN_RIGHT
            Face.R -> "Xoay cả khối sang TRÁI để nhìn Mặt Phải (tâm Đỏ)." to WholeCubeTurnArrow.TURN_LEFT
            Face.B -> "Xoay khối ra phía sau để nhìn Mặt Sau (tâm Xanh dương)." to WholeCubeTurnArrow.TURN_LEFT
            Face.L -> "Xoay cả khối sang PHẢI để nhìn Mặt Trái (tâm Cam)." to WholeCubeTurnArrow.TURN_RIGHT
            Face.U -> "Ngửa khối XUỐNG 90° để nhìn Mặt Trên (tâm Trắng)." to WholeCubeTurnArrow.TILT_DOWN
            Face.D -> "Lật khối LÊN 90° để nhìn Mặt Dưới (tâm Vàng)." to WholeCubeTurnArrow.TILT_UP
        }
    }
}

/**
 * Thẻ mô hình 3D chuyển động hướng dẫn người dùng xoay khối Rubik trên tay
 * sang mặt tiếp theo khi nhập màu thủ công hoặc quét camera.
 */
@Composable
fun CubeOrientationGuideCard(
    cubeState: CubeState,
    currentFace: Face,
    completedFaces: Set<Face>,
    isCameraMode: Boolean,
    onSelectNextFace: (Face) -> Unit,
    modifier: Modifier = Modifier
) {
    var previousFace by remember { mutableStateOf<Face?>(null) }
    var lastObservedFace by remember { mutableStateOf(currentFace) }
    var replayNonce by remember { mutableIntStateOf(0) }

    if (lastObservedFace != currentFace) {
        previousFace = lastObservedFace
        lastObservedFace = currentFace
    }

    val (targetYaw, targetPitch) = faceCameraAngles(currentFace)
    val startAngles = remember(previousFace, currentFace, replayNonce) {
        val prev = previousFace
        if (prev == null || prev == currentFace) {
            null
        } else {
            val (sy, sp) = faceCameraAngles(prev)
            // Xoay mượt cùng chiều từ L (-286°) -> U (-376° tức -16°)
            val adjustedTarget = if (prev == Face.L && currentFace == Face.U) -376f else targetYaw
            Triple(sy, sp, adjustedTarget)
        }
    }

    val (guideText, guideArrow) = transitionInstructionVi(previousFace, currentFace, isCameraMode)
    val nextSuggestion = remember(currentFace, completedFaces) {
        nextNaturalFace(currentFace, completedFaces + currentFace)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cube_orientation_guide_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    RubikCube3D(
                        cubeState = cubeState,
                        highlightFace = currentFace,
                        showResetButton = false,
                        guidedYawDeg = startAngles?.third ?: targetYaw,
                        guidedPitchDeg = targetPitch,
                        guideStartYawDeg = startAngles?.first,
                        guideStartPitchDeg = startAngles?.second,
                        guideAnimationNonce = replayNonce,
                        wholeCubeArrow = guideArrow,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Autorenew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Hướng dẫn xoay 3D",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(currentFace.centerColor.colorHex))
                                .border(1.dp, Color.Black.copy(alpha = 0.3f), CircleShape)
                        )
                        Text(
                            text = currentFace.titleVi,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = guideText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (previousFace != null && previousFace != currentFace) {
                    OutlinedButton(
                        onClick = { replayNonce++ },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("replay_orientation_button")
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Xem lại xoay 3D")
                    }
                }
                if (nextSuggestion != null) {
                    FilledTonalButton(
                        onClick = { onSelectNextFace(nextSuggestion) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("next_face_guide_button")
                    ) {
                        Text("Tiếp: ${nextSuggestion.shortVi} (${nextSuggestion.centerColor.shortLabelVi})")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Đã hoàn thành cả 6 mặt! Bạn có thể kiểm tra và giải Rubik ngay.",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
