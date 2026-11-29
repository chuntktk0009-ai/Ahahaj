package com.example.camera

import android.graphics.Color as AndroidColor
import androidx.camera.core.ImageProxy
import com.example.cube.CubeColor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class WhiteBalancePreset(val labelVi: String, val rGain: Float, val gGain: Float, val bGain: Float) {
    AUTO("Tự động", 1.0f, 1.0f, 1.0f),
    WARM_INDOOR("Đèn vàng (ấm)", 0.86f, 0.98f, 1.22f),
    COOL_LED("Đèn trắng (lạnh)", 1.08f, 1.0f, 0.90f),
    OUTDOOR("Ngoài trời", 0.98f, 1.0f, 1.02f)
}

data class FaceScanSample(
    val colors: List<CubeColor>,
    val confidences: List<Float>,
    val avgBrightness: Float,
    val isClearEnough: Boolean
)

/**
 * Phân tích 9 vùng màu trong khung 3x3 ở chính giữa ImageProxy (YUV_420_888)
 * có bù cân bằng trắng và đánh giá độ rõ nét để không tự ý xác nhận khi màu mơ hồ.
 */
object CameraColorAnalyzer {

    fun analyzeCenterGrid(
        image: ImageProxy,
        preset: WhiteBalancePreset
    ): FaceScanSample {
        val width = image.width
        val height = image.height
        val rotation = image.imageInfo.rotationDegrees

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        val uvRowStride = uPlane.rowStride
        val uvPixelStride = uPlane.pixelStride

        // Khung 3x3 nằm ở giữa theo hướng hiển thị sau xoay
        val dispW = if (rotation == 90 || rotation == 270) height else width
        val dispH = if (rotation == 90 || rotation == 270) width else height
        val boxSize = min(dispW, dispH) * 0.56f
        val startX = (dispW - boxSize) / 2f
        val startY = (dispH - boxSize) / 2f
        val step = boxSize / 3f

        val colors = ArrayList<CubeColor>(9)
        val confidences = ArrayList<Float>(9)
        var brightnessSum = 0f

        for (r in 0 until 3) {
            for (c in 0 until 3) {
                val centerDispX = startX + step * (c + 0.5f)
                val centerDispY = startY + step * (r + 0.5f)

                var rSum = 0f
                var gSum = 0f
                var bSum = 0f
                var count = 0

                val patchRadius = (step * 0.14f).toInt().coerceIn(2, 10)
                val sampleStride = max(1, patchRadius / 2)

                for (dy in -patchRadius..patchRadius step sampleStride) {
                    for (dx in -patchRadius..patchRadius step sampleStride) {
                        val sx = (centerDispX + dx).toInt().coerceIn(0, dispW - 1)
                        val sy = (centerDispY + dy).toInt().coerceIn(0, dispH - 1)

                        val (ix, iy) = mapDisplayToImage(sx, sy, width, height, rotation)
                        val yIndex = iy * yRowStride + ix * yPixelStride
                        val uvIndex = (iy / 2) * uvRowStride + (ix / 2) * uvPixelStride

                        if (yIndex in 0 until yBuf.limit() &&
                            uvIndex in 0 until uBuf.limit() &&
                            uvIndex in 0 until vBuf.limit()
                        ) {
                            val yVal = (yBuf.get(yIndex).toInt() and 0xFF).toFloat()
                            val uVal = (uBuf.get(uvIndex).toInt() and 0xFF) - 128f
                            val vVal = (vBuf.get(uvIndex).toInt() and 0xFF) - 128f

                            val rRaw = (yVal + 1.370705f * vVal) * preset.rGain
                            val gRaw = (yVal - 0.337633f * uVal - 0.698001f * vVal) * preset.gGain
                            val bRaw = (yVal + 1.732446f * uVal) * preset.bGain

                            rSum += rRaw.coerceIn(0f, 255f)
                            gSum += gRaw.coerceIn(0f, 255f)
                            bSum += bRaw.coerceIn(0f, 255f)
                            count++
                        }
                    }
                }

                if (count == 0) {
                    colors += CubeColor.WHITE
                    confidences += 0f
                } else {
                    val rAvg = (rSum / count).toInt().coerceIn(0, 255)
                    val gAvg = (gSum / count).toInt().coerceIn(0, 255)
                    val bAvg = (bSum / count).toInt().coerceIn(0, 255)

                    val hsv = FloatArray(3)
                    AndroidColor.RGBToHSV(rAvg, gAvg, bAvg, hsv)
                    brightnessSum += hsv[2]

                    val (classified, conf) = classifyHsv(hsv[0], hsv[1], hsv[2])
                    colors += classified
                    confidences += conf
                }
            }
        }

        val avgBrightness = brightnessSum / 9f
        val minConf = confidences.minOrNull() ?: 0f
        val clear = avgBrightness >= 0.24f && minConf >= 0.55f

        return FaceScanSample(
            colors = colors,
            confidences = confidences,
            avgBrightness = avgBrightness,
            isClearEnough = clear
        )
    }

    private fun mapDisplayToImage(
        dx: Int,
        dy: Int,
        imgW: Int,
        imgH: Int,
        rotation: Int
    ): Pair<Int, Int> {
        return when (rotation) {
            90 -> dy.coerceIn(0, imgW - 1) to (imgH - 1 - dx).coerceIn(0, imgH - 1)
            180 -> (imgW - 1 - dx).coerceIn(0, imgW - 1) to (imgH - 1 - dy).coerceIn(0, imgH - 1)
            270 -> (imgW - 1 - dy).coerceIn(0, imgW - 1) to dx.coerceIn(0, imgH - 1)
            else -> dx.coerceIn(0, imgW - 1) to dy.coerceIn(0, imgH - 1)
        }
    }

    internal fun classifyHsv(hue: Float, sat: Float, value: Float): Pair<CubeColor, Float> {
        if (value < 0.18f) {
            return CubeColor.BLUE to 0.2f // Quá tối, độ tin cậy thấp
        }

        // Màu Trắng: độ bão hòa thấp và độ sáng cao
        if (sat < 0.24f && value > 0.48f) {
            val conf = ((0.28f - sat) / 0.28f * 0.7f + value * 0.3f).coerceIn(0.45f, 0.98f)
            return CubeColor.WHITE to conf
        }
        if (sat < 0.22f) {
            return CubeColor.WHITE to 0.38f // Hơi xám/mờ
        }

        // Phân loại theo Hue chuẩn Rubik (0..360)
        return when {
            hue < 13f || hue >= 332f -> {
                val distFromBoundary = if (hue < 13f) 13f - hue else hue - 332f
                val conf = (0.58f + min(1f, distFromBoundary / 15f) * 0.35f).coerceIn(0.45f, 0.96f)
                CubeColor.RED to conf
            }
            hue in 13f..38f -> {
                val centerDist = abs(hue - 24f)
                val conf = (0.92f - centerDist / 25f).coerceIn(0.50f, 0.95f)
                CubeColor.ORANGE to conf
            }
            hue in 38f..76f -> {
                val centerDist = abs(hue - 56f)
                val conf = (0.94f - centerDist / 30f).coerceIn(0.52f, 0.97f)
                CubeColor.YELLOW to conf
            }
            hue in 76f..168f -> {
                val centerDist = abs(hue - 125f)
                val conf = (0.95f - centerDist / 60f).coerceIn(0.55f, 0.98f)
                CubeColor.GREEN to conf
            }
            hue in 168f..275f -> {
                val centerDist = abs(hue - 218f)
                val conf = (0.95f - centerDist / 65f).coerceIn(0.55f, 0.98f)
                CubeColor.BLUE to conf
            }
            else -> {
                CubeColor.RED to 0.42f
            }
        }
    }
}
