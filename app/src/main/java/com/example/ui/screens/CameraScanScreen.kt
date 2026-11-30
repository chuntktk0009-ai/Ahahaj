package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.CameraColorAnalyzer
import com.example.camera.FaceScanSample
import com.example.camera.WhiteBalancePreset
import com.example.cube.CubeColor
import com.example.cube.Face
import com.example.ui.components.CubeOrientationGuideCard
import com.example.ui.components.NATURAL_FACE_SEQUENCE
import com.example.ui.components.nextNaturalFace
import com.example.viewmodel.SolverUiState
import java.util.concurrent.Executors
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CameraScanScreen(
    uiState: SolverUiState,
    onCommitScannedFace: (Face, List<CubeColor>) -> Unit,
    onGoToManualInput: () -> Unit,
    onSolveAllScanned: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var currentFace by remember { mutableStateOf(Face.F) }
    var whiteBalance by remember { mutableStateOf(WhiteBalancePreset.AUTO) }
    var exposureFraction by remember { mutableFloatStateOf(0.5f) }
    var torchEnabled by remember { mutableStateOf(false) }

    var liveSample by remember { mutableStateOf<FaceScanSample?>(null) }
    var capturedColors by remember { mutableStateOf<List<CubeColor>?>(null) }
    var activeEditBrush by remember { mutableStateOf(CubeColor.GREEN) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val scannedFaces = uiState.scannedFacesDone

    // Áp dụng độ sáng (Exposure Compensation) và Đèn Flash khi thay đổi
    LaunchedEffect(boundCamera, exposureFraction, torchEnabled) {
        val cam = boundCamera ?: return@LaunchedEffect
        runCatching {
            val range = cam.cameraInfo.exposureState.exposureCompensationRange
            val idx = (range.lower + (range.upper - range.lower) * exposureFraction).roundToInt()
                .coerceIn(range.lower, range.upper)
            cam.cameraControl.setExposureCompensationIndex(idx)
            if (cam.cameraInfo.hasFlashUnit()) {
                cam.cameraControl.enableTorch(torchEnabled)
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quét Rubik bằng Camera", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Đã quét ${scannedFaces.size}/6 mặt • Đang chọn: ${currentFace.titleVi}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onGoToManualInput,
                    modifier = Modifier.testTag("scan_fallback_manual_button")
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nhập tay")
                }
            }

            // Chọn mặt cần quét theo thứ tự xoay tự nhiên
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NATURAL_FACE_SEQUENCE.forEach { face ->
                    val isDone = face in scannedFaces
                    val isSelected = face == currentFace
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            currentFace = face
                            capturedColors = null
                        },
                        label = { Text(face.shortVi) },
                        leadingIcon = {
                            if (isDone) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(face.centerColor.colorHex))
                                        .border(1.dp, Color.Black.copy(alpha = 0.2f), CircleShape)
                                )
                            }
                        }
                    )
                }
            }

            // Mô hình 3D chuyển động hướng dẫn xoay khối đưa mặt tiếp theo vào camera
            CubeOrientationGuideCard(
                cubeState = uiState.inputState,
                currentFace = currentFace,
                completedFaces = scannedFaces,
                isCameraMode = true,
                onSelectNextFace = { next ->
                    currentFace = next
                    capturedColors = null
                }
            )

            if (!hasCameraPermission) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Cần quyền Camera để quét màu Rubik",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Ứng dụng chỉ phân tích màu trực tiếp trên thiết bị, không lưu hay gửi ảnh đi đâu. Bạn cũng có thể nhập màu thủ công nếu thiết bị không có camera.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.testTag("grant_camera_button")
                            ) {
                                Text("Cấp quyền Camera")
                            }
                            OutlinedButton(onClick = onGoToManualInput) {
                                Text("Nhập màu thủ công")
                            }
                        }
                    }
                }
            } else if (capturedColors == null) {
                // Khung Camera trực tiếp + Lưới 3x3
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                        val latestWhiteBalance by rememberUpdatedState(whiteBalance)
                        val previewView = remember {
                            PreviewView(context).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        }

                        DisposableEffect(lifecycleOwner) {
                            val providerFuture = ProcessCameraProvider.getInstance(context)
                            val listener = Runnable {
                                runCatching {
                                    val provider = providerFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also { imageAnalysis ->
                                            imageAnalysis.setAnalyzer(analysisExecutor) { proxy ->
                                                val sample = CameraColorAnalyzer.analyzeCenterGrid(proxy, latestWhiteBalance)
                                                liveSample = sample
                                                proxy.close()
                                            }
                                        }
                                    provider.unbindAll()
                                    boundCamera = provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                    cameraError = null
                                }.onFailure { err ->
                                    cameraError = "Không mở được camera trên thiết bị này (${err.localizedMessage ?: "lỗi phần cứng"})."
                                }
                            }
                            providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))
                            onDispose {
                                runCatching { providerFuture.get().unbindAll() }
                                boundCamera = null
                                analysisExecutor.shutdown()
                            }
                        }

                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Lưới hướng dẫn 3x3 và chấm preview màu nhận diện
                        val sample = liveSample
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val boxSide = min(size.width, size.height) * 0.60f
                            val left = (size.width - boxSide) / 2f
                            val top = (size.height - boxSide) / 2f
                            val cell = boxSide / 3f

                            // Viền ngoài khung quét
                            drawRoundRect(
                                color = if (sample?.isClearEnough == true) Color(0xFF22C55E) else Color.White,
                                topLeft = Offset(left, top),
                                size = Size(boxSide, boxSide),
                                cornerRadius = CornerRadius(18f, 18f),
                                style = Stroke(width = 6f)
                            )

                            for (r in 0 until 3) {
                                for (c in 0 until 3) {
                                    val x = left + c * cell
                                    val y = top + r * cell
                                    drawRect(
                                        color = Color.White.copy(alpha = 0.65f),
                                        topLeft = Offset(x, y),
                                        size = Size(cell, cell),
                                        style = Stroke(width = 2.5f)
                                    )
                                    val detectedColor = sample?.colors?.getOrNull(r * 3 + c)
                                    if (detectedColor != null) {
                                        drawCircle(
                                            color = Color(detectedColor.colorHex),
                                            radius = cell * 0.17f,
                                            center = Offset(x + cell / 2f, y + cell / 2f)
                                        )
                                        drawCircle(
                                            color = Color.Black.copy(alpha = 0.6f),
                                            radius = cell * 0.17f,
                                            center = Offset(x + cell / 2f, y + cell / 2f),
                                            style = Stroke(width = 2f)
                                        )
                                    }
                                }
                            }
                        }

                        // Nút bật/tắt đèn Flash
                        IconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "Bật/tắt đèn flash",
                                tint = Color.White
                            )
                        }

                        // Chỉ báo độ rõ màu sắc (không tự xác nhận khi chưa rõ)
                        val statusText = when {
                            cameraError != null -> cameraError!!
                            sample == null -> "Đang khởi động nhận diện màu..."
                            sample.isClearEnough -> "Màu rõ nét — Nhấn Chụp mặt này để kiểm tra"
                            else -> "Ánh sáng yếu hoặc màu chưa rõ — Chỉnh độ sáng / cân bằng trắng"
                        }
                        Surface(
                            color = if (sample?.isClearEnough == true) Color(0xCC16A34A) else Color(0xCC1E293B),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Điều chỉnh cân bằng trắng & độ sáng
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Độ sáng & Cân bằng trắng:", style = MaterialTheme.typography.labelLarge)
                        }
                        Slider(
                            value = exposureFraction,
                            onValueChange = { exposureFraction = it },
                            valueRange = 0f..1f
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WhiteBalancePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = whiteBalance == preset,
                                    onClick = { whiteBalance = preset },
                                    label = { Text(preset.labelVi) }
                                )
                            }
                        }
                    }
                }

                // Nút chụp mặt hiện tại
                Button(
                    onClick = {
                        val detected = liveSample?.colors?.toMutableList()
                            ?: MutableList(9) { currentFace.centerColor }
                        detected[4] = currentFace.centerColor // Cố định tâm
                        capturedColors = detected
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("capture_face_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("CHỤP & KIỂM TRA ${currentFace.shortVi.uppercase()}", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                // Màn hình kiểm tra & chỉnh sửa kết quả 9 ô sau khi chụp
                val colors = capturedColors!!
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Kiểm tra kết quả ${currentFace.titleVi}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (liveSample?.isClearEnough == false) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null)
                                    Text(
                                        "Một số ô có độ sáng chưa đều. Hãy chạm vào ô sai màu để chỉnh sửa lại nếu cần.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .widthIn(max = 220.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (r in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (c in 0 until 3) {
                                        val idx = r * 3 + c
                                        val col = colors[idx]
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(col.colorHex))
                                                .border(1.5.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                                .then(
                                                    if (idx != 4) Modifier.clickable {
                                                        val updated = colors.toMutableList()
                                                        updated[idx] = activeEditBrush
                                                        capturedColors = updated
                                                    } else Modifier
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        Text("Chọn màu sửa nhanh (nếu camera nhận nhầm):", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CubeColor.entries.forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(color.colorHex))
                                        .border(
                                            width = if (activeEditBrush == color) 3.dp else 1.dp,
                                            color = if (activeEditBrush == color) MaterialTheme.colorScheme.primary
                                            else Color.Black.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { activeEditBrush = color }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { capturedColors = null },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Quét lại")
                            }
                            Button(
                                onClick = {
                                    onCommitScannedFace(currentFace, colors)
                                    capturedColors = null
                                    val nextFace = nextNaturalFace(currentFace, scannedFaces + currentFace)
                                    if (nextFace != null) {
                                        currentFace = nextFace
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("confirm_scanned_face_button")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Xác nhận mặt này")
                            }
                        }
                    }
                }
            }

            // Nút hoàn tất 6 mặt -> Kiểm tra & Giải Rubik
            if (scannedFaces.size == 6) {
                Button(
                    onClick = onSolveAllScanned,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("solve_from_scan_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ĐÃ ĐỦ 6 MẶT — KIỂM TRA & GIẢI RUBIK", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
