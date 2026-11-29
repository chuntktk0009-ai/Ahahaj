package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cube.Move
import com.example.data.local.LessonProgressEntity
import com.example.learn.LessonsCurriculum
import com.example.learn.RubikLesson
import com.example.ui.components.RubikCube3D
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LearnScreen(
    progressMap: Map<Int, LessonProgressEntity>,
    onRecordLessonProgress: (lessonId: Int, quizPassed: Boolean, practicePassed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLesson by remember { mutableStateOf<RubikLesson?>(null) }

    if (selectedLesson != null) {
        BackHandler { selectedLesson = null }
        LessonDetailView(
            lesson = selectedLesson!!,
            progress = progressMap[selectedLesson!!.id],
            onBack = { selectedLesson = null },
            onSaveProgress = { quizOk, practiceOk ->
                onRecordLessonProgress(selectedLesson!!.id, quizOk, practiceOk)
            },
            modifier = modifier
        )
        return
    }

    val lessons = LessonsCurriculum.lessons
    val completedCount = lessons.count { progressMap[it.id]?.isCompleted == true }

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
            Text("Học giải Rubik từ A–Z", style = MaterialTheme.typography.headlineSmall)

            // Hero banner minh họa
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_learn_banner),
                        contentDescription = "Hình minh họa học giải Rubik 3D",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp),
                        contentScale = ContentScale.Crop
                    )
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Lộ trình 8 bài cơ bản đến hoàn thành",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$completedCount/${lessons.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completedCount / lessons.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            lessons.forEach { lesson ->
                val prog = progressMap[lesson.id]
                val isDone = prog?.isCompleted == true
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lesson_card_${lesson.id}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedLesson = lesson }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDone) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Đã hoàn thành",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            } else {
                                Text(
                                    text = "${lesson.id}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.titleVi,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lesson.subtitleVi,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = lesson.levelBadgeVi,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonDetailView(
    lesson: RubikLesson,
    progress: LessonProgressEntity?,
    onBack: () -> Unit,
    onSaveProgress: (quizPassed: Boolean, practicePassed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    // Demo 3D animation state
    var demoStep by remember(lesson.id) { mutableIntStateOf(0) }
    var isDemoPlaying by remember(lesson.id) { mutableStateOf(false) }
    val demoProgress = remember { Animatable(0f) }

    val demoStates = remember(lesson.id) {
        val list = mutableListOf(lesson.demoInitialState())
        var cur = list.first()
        for (m in lesson.formulaMoves) {
            cur = cur.applyMove(m)
            list += cur
        }
        list
    }

    LaunchedEffect(isDemoPlaying, demoStep, lesson.id) {
        if (isDemoPlaying) {
            if (demoStep >= lesson.formulaMoves.size) {
                isDemoPlaying = false
            } else {
                demoProgress.snapTo(0f)
                demoProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
                demoStep++
                demoProgress.snapTo(0f)
                delay(240)
            }
        }
    }

    // Practice state: người học tự bấm từng bước để kiểm tra kết quả
    var practiceStepIndex by remember(lesson.id) { mutableIntStateOf(0) }
    var practiceCube by remember(lesson.id) { mutableStateOf(lesson.practiceInitialState()) }
    var practiceFeedback by remember(lesson.id) { mutableStateOf<String?>(null) }
    var practicePassed by remember(lesson.id) { mutableStateOf(progress?.practicePassed == true) }
    val practiceAnim = remember { Animatable(0f) }
    var practiceAnimMove by remember { mutableStateOf<Move?>(null) }

    // Quiz state
    var selectedQuizOption by remember(lesson.id) { mutableIntStateOf(-1) }
    var quizFeedback by remember(lesson.id) { mutableStateOf<String?>(null) }
    var quizPassed by remember(lesson.id) { mutableStateOf(progress?.quizPassed == true) }

    fun performPracticeMove(move: Move) {
        if (practiceAnimMove != null) return
        val expected = lesson.practiceGoalMoves.getOrNull(practiceStepIndex)
        scope.launch {
            practiceAnimMove = move
            practiceAnim.snapTo(0f)
            practiceAnim.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            practiceCube = practiceCube.applyMove(move)
            practiceAnimMove = null
            practiceAnim.snapTo(0f)

            if (expected != null && move == expected) {
                practiceStepIndex++
                if (practiceStepIndex >= lesson.practiceGoalMoves.size) {
                    practicePassed = true
                    practiceFeedback = "Chính xác! Bạn đã hoàn thành bài tập thực hành!"
                    onSaveProgress(quizPassed, true)
                } else {
                    practiceFeedback = "Đúng rồi! Tiếp tục bước ${practiceStepIndex + 1}/${lesson.practiceGoalMoves.size}."
                }
            } else {
                practiceFeedback = "Chưa khớp công thức mục tiêu (cần ${expected?.notation ?: "xong"}). Nhấn Làm lại để thử lại!"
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại danh sách bài học")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.titleVi, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(lesson.subtitleVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // 1. Giải thích dễ hiểu
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Kiến thức trọng tâm", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    lesson.explanationVi.forEach { para ->
                        Text("• $para", style = MaterialTheme.typography.bodyMedium)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Công thức cần nhớ:", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = lesson.formulaNotation,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // 2. Mô hình 3D minh họa công thức
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Mô hình 3D minh họa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        val activeDemoMove = lesson.formulaMoves.getOrNull(demoStep)
                        RubikCube3D(
                            cubeState = demoStates[demoStep.coerceIn(0, demoStates.lastIndex)],
                            activeMove = activeDemoMove,
                            moveProgress = demoProgress.value,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (demoStep >= lesson.formulaMoves.size) demoStep = 0
                                isDemoPlaying = !isDemoPlaying
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isDemoPlaying) "Đang chạy..." else "Chạy minh họa 3D")
                        }
                        OutlinedButton(
                            onClick = {
                                isDemoPlaying = false
                                demoStep = 0
                            }
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Đặt lại")
                        }
                    }
                }
            }

            // 3. Bài tập thực hành tương tác
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Thực hành trực tiếp", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (practicePassed) {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                                Text(
                                    "Đã đạt ✓",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(lesson.practicePromptVi, style = MaterialTheme.typography.bodyMedium)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        val expectedMove = lesson.practiceGoalMoves.getOrNull(practiceStepIndex)
                        RubikCube3D(
                            cubeState = practiceCube,
                            activeMove = practiceAnimMove ?: expectedMove,
                            moveProgress = if (practiceAnimMove != null) practiceAnim.value else 0f,
                            highlightFace = expectedMove?.face,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    val quickMoves = remember(lesson.id) {
                        (lesson.practiceGoalMoves + listOf(Move.U, Move.U_PRIME, Move.R, Move.R_PRIME, Move.F, Move.F_PRIME))
                            .distinct()
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickMoves.forEach { mv ->
                            FilledTonalButton(
                                onClick = { performPracticeMove(mv) },
                                enabled = practiceStepIndex < lesson.practiceGoalMoves.size
                            ) {
                                Text(mv.notation, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(onClick = {
                            practiceCube = lesson.practiceInitialState()
                            practiceStepIndex = 0
                            practiceFeedback = null
                        }) {
                            Text("Làm lại")
                        }
                    }

                    practiceFeedback?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (practicePassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // 4. Kiểm tra kiến thức (Quiz)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text("Kiểm tra nhanh", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(lesson.quiz.questionVi, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)

                    lesson.quiz.optionsVi.forEachIndexed { idx, opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    if (selectedQuizOption == idx) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedQuizOption = idx }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedQuizOption == idx,
                                onClick = { selectedQuizOption = idx }
                            )
                            Text(opt, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Button(
                        onClick = {
                            if (selectedQuizOption == lesson.quiz.correctIndex) {
                                quizPassed = true
                                quizFeedback = "Chính xác! ${lesson.quiz.explanationVi}"
                                onSaveProgress(true, practicePassed)
                            } else {
                                quizFeedback = "Chưa đúng rồi, hãy đọc lại phần kiến thức và chọn lại nhé!"
                            }
                        },
                        enabled = selectedQuizOption >= 0,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kiểm tra đáp án")
                    }

                    quizFeedback?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (quizPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
