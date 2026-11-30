package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.cube.CubeColor
import com.example.cube.CubeState
import com.example.cube.Face
import com.example.cube.Move
import com.example.ui.theme.CubePlasticDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z)
        return if (len < 1e-6f) Vec3(0f, 0f, 1f) else Vec3(x / len, y / len, z / len)
    }
}

private data class RenderQuad(
    val p0: Vec3,
    val p1: Vec3,
    val p2: Vec3,
    val p3: Vec3,
    val color: Color,
    val avgZ: Float,
    val highlight: Boolean
)

enum class WholeCubeTurnArrow {
    TURN_LEFT,
    TURN_RIGHT,
    TILT_DOWN,
    TILT_UP
}

/**
 * Mô hình Rubik 3x3 3D tương tác bằng Compose Canvas:
 * - Xoay tự do bằng thao tác vuốt (drag) trên màn hình.
 * - Mô phỏng xoay tầng thực tế (activeMove + moveProgress 0f..1f).
 * - Hỗ trợ xoay tự động toàn khối hướng dẫn người dùng lật sang mặt tiếp theo.
 * - Làm nổi bật mặt đang chọn và vẽ mũi tên 3D chỉ hướng xoay rõ ràng.
 */
@Composable
fun RubikCube3D(
    cubeState: CubeState,
    modifier: Modifier = Modifier,
    activeMove: Move? = null,
    moveProgress: Float = 0f,
    highlightFace: Face? = activeMove?.face,
    showResetButton: Boolean = true,
    initialYawDeg: Float = -34f,
    initialPitchDeg: Float = 24f,
    guidedYawDeg: Float? = null,
    guidedPitchDeg: Float? = null,
    guideStartYawDeg: Float? = null,
    guideStartPitchDeg: Float? = null,
    guideAnimationNonce: Int = 0,
    wholeCubeArrow: WholeCubeTurnArrow? = null
) {
    var yawDeg by remember { mutableFloatStateOf(guidedYawDeg ?: initialYawDeg) }
    var pitchDeg by remember { mutableFloatStateOf(guidedPitchDeg ?: initialPitchDeg) }
    var isAnimatingGuide by remember { mutableStateOf(false) }

    val animYaw = remember { Animatable(guidedYawDeg ?: initialYawDeg) }
    val animPitch = remember { Animatable(guidedPitchDeg ?: initialPitchDeg) }

    LaunchedEffect(guidedYawDeg, guidedPitchDeg, guideAnimationNonce) {
        if (guidedYawDeg != null && guidedPitchDeg != null) {
            isAnimatingGuide = true
            val startY = guideStartYawDeg ?: yawDeg
            val startP = guideStartPitchDeg ?: pitchDeg
            animYaw.snapTo(startY)
            animPitch.snapTo(startP)

            val steps = 36
            val totalMs = 820L
            for (i in 1..steps) {
                val t = FastOutSlowInEasing.transform(i / steps.toFloat())
                yawDeg = startY + (guidedYawDeg - startY) * t
                pitchDeg = startP + (guidedPitchDeg - startP) * t
                kotlinx.coroutines.delay(totalMs / steps)
            }
            yawDeg = guidedYawDeg
            pitchDeg = guidedPitchDeg
            isAnimatingGuide = false
        }
    }

    val highlightAccent = MaterialTheme.colorScheme.tertiary
    val uncoloredGray = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("rubik_cube_3d_canvas")
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        isAnimatingGuide = false
                        yawDeg = (yawDeg + dragAmount.x * 0.42f) % 360f
                        pitchDeg = (pitchDeg + dragAmount.y * 0.42f).coerceIn(-82f, 82f)
                    }
                }
        ) {
            val minDim = min(size.width, size.height)
            val scale = minDim * 0.175f
            val cameraDist = 7.5f
            val center = Offset(size.width / 2f, size.height / 2f)

            val yawRad = (yawDeg * PI / 180.0).toFloat()
            val pitchRad = (pitchDeg * PI / 180.0).toFloat()
            val cosY = cos(yawRad)
            val sinY = sin(yawRad)
            val cosP = cos(pitchRad)
            val sinP = sin(pitchRad)

            fun toCamera(v: Vec3): Vec3 {
                // Xoay quanh trục Y (yaw), sau đó trục X (pitch)
                val x1 = v.x * cosY + v.z * sinY
                val z1 = -v.x * sinY + v.z * cosY
                val y2 = v.y * cosP - z1 * sinP
                val z2 = v.y * sinP + z1 * cosP
                return Vec3(x1, y2, z2)
            }

            fun project(cam: Vec3): Offset {
                val factor = cameraDist / (cameraDist - cam.z).coerceAtLeast(1.2f)
                return Offset(
                    x = center.x + cam.x * scale * factor,
                    y = center.y - cam.y * scale * factor
                )
            }

            val lightDir = Vec3(-0.35f, 0.72f, 0.6f).normalized()
            val quads = ArrayList<RenderQuad>(220)

            val moveAngleRad = if (activeMove != null && moveProgress > 0f) {
                val q = if (activeMove.quarterTurns == 3) -1 else activeMove.quarterTurns
                (-q * (PI / 2.0) * moveProgress).toFloat()
            } else 0f

            // Duyệt toàn bộ 26 viên (bỏ lõi trung tâm 0,0,0)
            for (cx in -1..1) {
                for (cy in -1..1) {
                    for (cz in -1..1) {
                        if (cx == 0 && cy == 0 && cz == 0) continue

                        val inRotatingLayer = activeMove != null && isCubieInFace(cx, cy, cz, activeMove.face)
                        val isFaceHighlighted = highlightFace != null && isCubieInFace(cx, cy, cz, highlightFace)

                        fun transformVertex(local: Vec3): Vec3 {
                            val world = Vec3(cx + local.x, cy + local.y, cz + local.z)
                            val rotated = if (inRotatingLayer && moveAngleRad != 0f) {
                                rotateAroundFaceAxis(world, activeMove!!.face, moveAngleRad)
                            } else world
                            return toCamera(rotated)
                        }

                        // 6 mặt của từng viên cubie
                        val half = 0.475f
                        val stickerHalf = 0.395f
                        val stickerOff = 0.482f

                        Face.entries.forEach { face ->
                            val (uAxis, vAxis, nAxis) = faceBasis(face)
                            val p0 = transformVertex(nAxis * half - uAxis * half - vAxis * half)
                            val p1 = transformVertex(nAxis * half + uAxis * half - vAxis * half)
                            val p2 = transformVertex(nAxis * half + uAxis * half + vAxis * half)
                            val p3 = transformVertex(nAxis * half - uAxis * half + vAxis * half)

                            val camNormal = (p1 - p0).cross(p3 - p0).normalized()
                            val faceCenter = (p0 + p2) * 0.5f
                            val viewVec = Vec3(0f, 0f, cameraDist) - faceCenter
                            if (camNormal.dot(viewVec) <= 0f) return@forEach // Backface culling

                            val shade = (0.78f + 0.25f * camNormal.dot(lightDir)).coerceIn(0.65f, 1.08f)
                            val bodyColor = shadeColor(CubePlasticDark, shade)
                            val avgZ = (p0.z + p1.z + p2.z + p3.z) * 0.25f

                            quads += RenderQuad(
                                p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                                color = bodyColor,
                                avgZ = avgZ,
                                highlight = false
                            )

                            // Nếu là mặt ngoài của khối Rubik, vẽ miếng dán màu (sticker)
                            val stickerIdx = faceletIndexForCubie(cx, cy, cz, face)
                            if (stickerIdx != null) {
                                val sp0 = transformVertex(nAxis * stickerOff - uAxis * stickerHalf - vAxis * stickerHalf)
                                val sp1 = transformVertex(nAxis * stickerOff + uAxis * stickerHalf - vAxis * stickerHalf)
                                val sp2 = transformVertex(nAxis * stickerOff + uAxis * stickerHalf + vAxis * stickerHalf)
                                val sp3 = transformVertex(nAxis * stickerOff - uAxis * stickerHalf + vAxis * stickerHalf)

                                val cubeColor = cubeState.facelets[stickerIdx]
                                val baseColor = if (cubeColor != null) Color(cubeColor.colorHex) else uncoloredGray
                                val stickerShade = (0.86f + 0.18f * camNormal.dot(lightDir)).coerceIn(0.75f, 1.05f)
                                val finalColor = shadeColor(baseColor, stickerShade)

                                quads += RenderQuad(
                                    p0 = sp0, p1 = sp1, p2 = sp2, p3 = sp3,
                                    color = finalColor,
                                    avgZ = avgZ + 0.008f,
                                    highlight = isFaceHighlighted && face == highlightFace
                                )
                            }
                        }
                    }
                }
            }

            // Sắp xếp theo chiều sâu (Painter's algorithm: xa vẽ trước, gần vẽ sau)
            quads.sortBy { it.avgZ }

            val path = Path()
            for (q in quads) {
                val o0 = project(q.p0)
                val o1 = project(q.p1)
                val o2 = project(q.p2)
                val o3 = project(q.p3)

                path.reset()
                path.moveTo(o0.x, o0.y)
                path.lineTo(o1.x, o1.y)
                path.lineTo(o2.x, o2.y)
                path.lineTo(o3.x, o3.y)
                path.close()

                drawPath(path = path, color = q.color, style = Fill)
                if (q.highlight) {
                    drawPath(
                        path = path,
                        color = highlightAccent,
                        style = Stroke(width = 3.2f, join = StrokeJoin.Round)
                    )
                }
            }

            // Vẽ mũi tên 3D chỉ hướng xoay cho bước hiện tại
            if (activeMove != null) {
                draw3DRotationArrow(
                    move = activeMove,
                    toCamera = ::toCamera,
                    project = ::project,
                    arrowColor = highlightAccent
                )
            } else if (wholeCubeArrow != null) {
                drawWholeCubeGuideArrow(
                    arrow = wholeCubeArrow,
                    arrowColor = highlightAccent
                )
            }
        }

        if (showResetButton) {
            FilledTonalIconButton(
                onClick = {
                    yawDeg = guidedYawDeg ?: initialYawDeg
                    pitchDeg = guidedPitchDeg ?: initialPitchDeg
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(40.dp)
                    .testTag("reset_3d_camera_button"),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Đặt lại góc nhìn 3D"
                )
            }
        }
    }
}

private fun DrawScope.draw3DRotationArrow(
    move: Move,
    toCamera: (Vec3) -> Vec3,
    project: (Vec3) -> Offset,
    arrowColor: Color
) {
    val (uAxis, vAxis, nAxis) = faceBasis(move.face)
    val distFromCenter = 1.66f
    val radius = 0.88f

    // Chiều xoay quanh outward normal (nAxis):
    // Lưu ý uAxis x vAxis = nAxis, nên khi nhìn từ +nAxis xuống mặt:
    // +angle đi từ uAxis -> vAxis (ngược chiều KĐH nếu hệ thuận!)
    // Hãy kiểm tra: với F (n=+Z, u=+X, v=+Y): u x v = +Z. Góc dương đi từ +X -> +Y (CCW!).
    // Do đó CW (quarterTurns == 1) tương ứng với góc âm, CCW (quarterTurns == 3) tương ứng với góc dương!
    val q = if (move.quarterTurns == 3) -1 else move.quarterTurns
    val startDeg = 135f
    val sweepDeg = -q * 145f // 1 -> -145°, 2 -> -240° (capped), -1 -> +145°
    val clampedSweep = sweepDeg.coerceIn(-230f, 230f)

    val steps = 24
    val pts = (0..steps).map { i ->
        val angleRad = ((startDeg + clampedSweep * (i / steps.toFloat())) * PI / 180.0).toFloat()
        val worldPt = nAxis * distFromCenter + uAxis * (radius * cos(angleRad)) + vAxis * (radius * sin(angleRad))
        project(toCamera(worldPt))
    }

    val arcPath = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) {
            lineTo(pts[i].x, pts[i].y)
        }
    }

    // Viền tối giúp mũi tên nổi bật trên mọi màu Rubik (kể cả Trắng & Vàng)
    drawPath(
        path = arcPath,
        color = Color.Black.copy(alpha = 0.55f),
        style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = arcPath,
        color = arrowColor,
        style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Đầu mũi tên ở cuối cung
    val tip = pts.last()
    val prev = pts[pts.size - 3]
    val dx = tip.x - prev.x
    val dy = tip.y - prev.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux
    val headLen = 22f
    val headWidth = 14f

    val headPath = Path().apply {
        moveTo(tip.x + ux * 6f, tip.y + uy * 6f)
        lineTo(tip.x - ux * headLen + px * headWidth, tip.y - uy * headLen + py * headWidth)
        lineTo(tip.x - ux * headLen - px * headWidth, tip.y - uy * headLen - py * headWidth)
        close()
    }
    drawPath(path = headPath, color = Color.Black.copy(alpha = 0.55f), style = Stroke(width = 4f))
    drawPath(path = headPath, color = arrowColor, style = Fill)
}

private fun isCubieInFace(cx: Int, cy: Int, cz: Int, face: Face): Boolean = when (face) {
    Face.U -> cy == 1
    Face.D -> cy == -1
    Face.R -> cx == 1
    Face.L -> cx == -1
    Face.F -> cz == 1
    Face.B -> cz == -1
}

private fun rotateAroundFaceAxis(v: Vec3, face: Face, angleRad: Float): Vec3 {
    val c = cos(angleRad)
    val s = sin(angleRad)
    return when (face) {
        Face.U -> Vec3(v.z * s + v.x * c, v.y, v.z * c - v.x * s)       // quanh +Y
        Face.D -> Vec3(-v.z * s + v.x * c, v.y, v.z * c + v.x * s)      // quanh -Y
        Face.R -> Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c)       // quanh +X
        Face.L -> Vec3(v.x, v.y * c + v.z * s, -v.y * s + v.z * c)      // quanh -X
        Face.F -> Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z)       // quanh +Z
        Face.B -> Vec3(v.x * c + v.y * s, -v.x * s + v.y * c, v.z)      // quanh -Z
    }
}

/**
 * Hệ trục cục bộ (uAxis phải, vAxis trên, nAxis pháp tuyến ngoài) sao cho u x v = n.
 */
private fun faceBasis(face: Face): Triple<Vec3, Vec3, Vec3> = when (face) {
    Face.U -> Triple(Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f))
    Face.D -> Triple(Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, -1f, 0f))
    Face.F -> Triple(Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, 1f))
    Face.B -> Triple(Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, -1f))
    Face.R -> Triple(Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f))
    Face.L -> Triple(Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f), Vec3(-1f, 0f, 0f))
}

/**
 * Ánh xạ từ tọa độ cubie (cx, cy, cz) và mặt ngoài -> chỉ số facelet 0..53 trong CubeState.
 */
private fun faceletIndexForCubie(cx: Int, cy: Int, cz: Int, face: Face): Int? = when (face) {
    Face.U -> if (cy == 1) {
        val r = cz + 1
        val c = cx + 1
        Face.U.offset + r * 3 + c
    } else null
    Face.D -> if (cy == -1) {
        val r = 1 - cz
        val c = cx + 1
        Face.D.offset + r * 3 + c
    } else null
    Face.F -> if (cz == 1) {
        val r = 1 - cy
        val c = cx + 1
        Face.F.offset + r * 3 + c
    } else null
    Face.B -> if (cz == -1) {
        val r = 1 - cy
        val c = 1 - cx
        Face.B.offset + r * 3 + c
    } else null
    Face.R -> if (cx == 1) {
        val r = 1 - cy
        val c = 1 - cz
        Face.R.offset + r * 3 + c
    } else null
    Face.L -> if (cx == -1) {
        val r = 1 - cy
        val c = cz + 1
        Face.L.offset + r * 3 + c
    } else null
}

private fun shadeColor(color: Color, factor: Float): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha
)

private fun DrawScope.drawWholeCubeGuideArrow(
    arrow: WholeCubeTurnArrow,
    arrowColor: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = min(w, h) * 0.40f

    val pts: List<Offset> = when (arrow) {
        WholeCubeTurnArrow.TURN_LEFT -> (0..18).map { i ->
            val t = i / 18f
            val x = cx + r * 0.72f - r * 1.44f * t
            val arcLift = sin(t * PI).toFloat() * r * 0.18f
            Offset(x, cy + r * 0.88f - arcLift)
        }
        WholeCubeTurnArrow.TURN_RIGHT -> (0..18).map { i ->
            val t = i / 18f
            val x = cx - r * 0.72f + r * 1.44f * t
            val arcLift = sin(t * PI).toFloat() * r * 0.18f
            Offset(x, cy + r * 0.88f - arcLift)
        }
        WholeCubeTurnArrow.TILT_DOWN -> (0..18).map { i ->
            val t = i / 18f
            val y = cy - r * 0.72f + r * 1.44f * t
            val arcSide = sin(t * PI).toFloat() * r * 0.22f
            Offset(cx + r * 0.92f + arcSide, y)
        }
        WholeCubeTurnArrow.TILT_UP -> (0..18).map { i ->
            val t = i / 18f
            val y = cy + r * 0.72f - r * 1.44f * t
            val arcSide = sin(t * PI).toFloat() * r * 0.22f
            Offset(cx + r * 0.92f + arcSide, y)
        }
    }

    val path = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    }

    drawPath(
        path = path,
        color = Color.Black.copy(alpha = 0.45f),
        style = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = arrowColor,
        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    val tip = pts.last()
    val prev = pts[pts.size - 3]
    val dx = tip.x - prev.x
    val dy = tip.y - prev.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux

    val headPath = Path().apply {
        moveTo(tip.x + ux * 6f, tip.y + uy * 6f)
        lineTo(tip.x - ux * 18f + px * 12f, tip.y - uy * 18f + py * 12f)
        lineTo(tip.x - ux * 18f - px * 12f, tip.y - uy * 18f - py * 12f)
        close()
    }
    drawPath(path = headPath, color = Color.Black.copy(alpha = 0.45f), style = Stroke(width = 3f))
    drawPath(path = headPath, color = arrowColor, style = Fill)
}

