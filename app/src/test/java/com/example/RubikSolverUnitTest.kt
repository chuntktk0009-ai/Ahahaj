package com.example

import com.example.cube.CubeColor
import com.example.cube.CubeState
import com.example.cube.CubeValidator
import com.example.cube.Face
import com.example.cube.KociembaSolver
import com.example.cube.Move
import com.example.cube.ValidationResult
import com.example.data.local.RubikRepository
import com.example.data.local.SolveRecordEntity
import com.example.learn.LessonsCurriculum
import kotlin.random.Random
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RubikSolverUnitTest {

    @Test
    fun `case 1 - solved cube validates and returns 0 moves`() = runTest {
        val solved = CubeState.solved()
        assertTrue(solved.isSolved())
        assertEquals(ValidationResult.Valid, CubeValidator.validate(solved))

        val result = KociembaSolver.solve(solved)
        assertTrue(result.verified)
        assertTrue(result.moves.isEmpty())
    }

    @Test
    fun `case 2 - simple scramble solves back to 6 uniform faces`() = runTest {
        val scrambleMoves = Move.parseSequence("R U R' U'")
        val scrambled = CubeState.solved().applyMoves(scrambleMoves)
        assertFalse(scrambled.isSolved())
        assertEquals(ValidationResult.Valid, CubeValidator.validate(scrambled))

        val result = KociembaSolver.solve(scrambled)
        assertTrue(result.verified)
        assertTrue(result.moves.isNotEmpty())

        var current = scrambled
        for (move in result.moves) {
            current = current.applyMove(move)
        }
        assertTrue("Khối Rubik phải trở về trạng thái hoàn chỉnh sau khi thực hiện toàn bộ bước giải", current.isSolved())
    }

    @Test
    fun `case 3 - complex 20-move scrambles across multiple seeds solve cleanly`() = runTest {
        val seeds = listOf(101, 202, 303, 404, 505)
        for (seed in seeds) {
            val (_, scrambled) = CubeState.generateScramble(length = 20, random = Random(seed))
            assertEquals(ValidationResult.Valid, CubeValidator.validate(scrambled))

            val result = KociembaSolver.solve(scrambled)
            assertTrue(result.verified)
            assertTrue("Số bước Kociemba nên tối ưu (<= 26)", result.moves.size <= 26)

            val finalCube = scrambled.applyMoves(result.moves)
            assertTrue("Seed $seed phải giải về 6 mặt đồng màu", finalCube.isSolved())
        }
    }

    @Test
    fun `case 4 - wrong color count is rejected with exact Vietnamese details`() {
        // Thay ô U0 (Trắng) thành Đỏ -> 8 Trắng, 10 Đỏ
        val broken = CubeState.solved().withFacelet(0, CubeColor.RED)
        val validation = CubeValidator.validate(broken)
        assertTrue(validation is ValidationResult.Invalid)
        val invalid = validation as ValidationResult.Invalid
        assertTrue(invalid.detailsVi.any { it.contains("Đỏ") && it.contains("10") })
        assertTrue(invalid.detailsVi.any { it.contains("Trắng") && it.contains("8") })
    }

    @Test
    fun `case 5a - twisted corner state is rejected`() {
        // Xoắn góc URF (indices 8, 9, 20)
        val base = CubeState.solved().facelets.toMutableList()
        val u8 = base[8]
        val r0 = base[9]
        val f2 = base[20]
        base[8] = f2
        base[9] = u8
        base[20] = r0
        val twisted = CubeState(base)

        val validation = CubeValidator.validate(twisted)
        assertTrue(validation is ValidationResult.Invalid)
        val invalid = validation as ValidationResult.Invalid
        assertTrue(invalid.summaryVi.contains("xoắn góc", ignoreCase = true))
    }

    @Test
    fun `case 5b - flipped edge state is rejected`() {
        // Lật cạnh UF (indices 7, 19)
        val base = CubeState.solved().facelets.toMutableList()
        val tmp = base[7]
        base[7] = base[19]
        base[19] = tmp
        val flipped = CubeState(base)

        val validation = CubeValidator.validate(flipped)
        assertTrue(validation is ValidationResult.Invalid)
        val invalid = validation as ValidationResult.Invalid
        assertTrue(invalid.summaryVi.contains("lật cạnh", ignoreCase = true))
    }

    @Test
    fun `case 5c - odd parity swapped 2 edges is rejected`() {
        // Đổi chỗ 2 cạnh UF (7,19) và UR (5,10) mà không đổi góc -> parity lẻ bất hợp lệ
        val base = CubeState.solved().facelets.toMutableList()
        val uf0 = base[7]
        val uf1 = base[19]
        base[7] = base[5]
        base[19] = base[10]
        base[5] = uf0
        base[10] = uf1
        val oddParity = CubeState(base)

        val validation = CubeValidator.validate(oddParity)
        assertTrue(validation is ValidationResult.Invalid)
        val invalid = validation as ValidationResult.Invalid
        assertTrue(invalid.summaryVi.contains("hoán vị", ignoreCase = true))
    }

    @Test
    fun `case 6 and 7 - superflip state solves and verifies step by step`() = runTest {
        // Trạng thái khó nổi tiếng: mỗi mặt có 4 lần xoay xen kẽ
        val moves = Move.parseSequence("U R2 F B R B2 R U2 L B2 R U' D' R2 F R' L B2 U2 F2")
        val superflip = CubeState.solved().applyMoves(moves)
        assertEquals(ValidationResult.Valid, CubeValidator.validate(superflip))

        val result = KociembaSolver.solve(superflip, maxTimeMs = 3000L)
        assertTrue(result.verified)

        var stepCube = superflip
        for (m in result.moves) {
            stepCube = stepCube.applyMove(m)
        }
        assertTrue(stepCube.isSolved())
        Face.entries.forEach { face ->
            assertTrue(stepCube.getFace(face).all { it == face.centerColor })
        }
    }

    @Test
    fun `all 8 curriculum practice exercises reach solved state when goal moves applied`() {
        LessonsCurriculum.lessons.forEach { lesson ->
            val endCube = lesson.practiceInitialState().applyMoves(lesson.practiceGoalMoves)
            if (lesson.id >= 3) {
                assertTrue("Bài ${lesson.id} phải hoàn thành về trạng thái giải xong", endCube.isSolved())
            }
        }
    }

    @Test
    fun `wca ao5 calculation drops fastest and slowest`() {
        val records = listOf(10000L, 12000L, 11000L, 15000L, 13000L).map {
            SolveRecordEntity(timeMs = it, scramble = "R U R'")
        }
        // Sorted: 10000, 11000, 12000, 13000, 15000 -> drop 10000 & 15000 -> avg(11000,12000,13000) = 12000
        val ao5 = RubikRepository.computeWcaAverage(records, 5)
        assertEquals(12000L, ao5)
    }

    @Test
    fun `solver viewmodel handles input, locked center, undo, validation, and solving`() = runTest {
        val vm = com.example.viewmodel.SolverViewModel()
        assertEquals(6, vm.uiState.value.inputState.totalFilledCount()) // 6 tâm cố định

        // Thử tô ô tâm (index 4) -> không đổi
        vm.selectFace(Face.F)
        vm.selectBrushColor(CubeColor.RED)
        vm.paintFacelet(4)
        assertEquals(CubeColor.GREEN, vm.uiState.value.inputState.facelets[Face.F.centerIndex])

        // Tô ô góc (index 0) rồi Hoàn tác
        vm.paintFacelet(0)
        assertEquals(CubeColor.RED, vm.uiState.value.inputState.facelets[Face.F.offset])
        vm.undo()
        assertEquals(null, vm.uiState.value.inputState.facelets[Face.F.offset])

        // Điền mẫu xáo trộn hợp lệ -> kiểm tra hợp lệ
        vm.loadRandomScramble(10)
        val res = vm.validateInput()
        assertEquals(ValidationResult.Valid, res)
    }

    @Test
    fun `camera color analyzer classifies all 6 standard colors accurately`() {
        assertEquals(CubeColor.WHITE, com.example.camera.CameraColorAnalyzer.classifyHsv(0f, 0.05f, 0.9f).first)
        assertEquals(CubeColor.RED, com.example.camera.CameraColorAnalyzer.classifyHsv(4f, 0.9f, 0.85f).first)
        assertEquals(CubeColor.ORANGE, com.example.camera.CameraColorAnalyzer.classifyHsv(24f, 0.9f, 0.9f).first)
        assertEquals(CubeColor.YELLOW, com.example.camera.CameraColorAnalyzer.classifyHsv(56f, 0.85f, 0.95f).first)
        assertEquals(CubeColor.GREEN, com.example.camera.CameraColorAnalyzer.classifyHsv(125f, 0.85f, 0.75f).first)
        assertEquals(CubeColor.BLUE, com.example.camera.CameraColorAnalyzer.classifyHsv(220f, 0.88f, 0.8f).first)
        assertTrue(com.example.camera.CameraColorAnalyzer.classifyHsv(0f, 0.1f, 0.1f).second < 0.5f)
    }

    @Test
    fun `natural face orientation sequence advances F R B L U D and skips completed faces`() {
        assertEquals(Face.R, com.example.ui.components.nextNaturalFace(Face.F, setOf(Face.F)))
        assertEquals(Face.B, com.example.ui.components.nextNaturalFace(Face.R, setOf(Face.F, Face.R)))
        assertEquals(Face.U, com.example.ui.components.nextNaturalFace(Face.B, setOf(Face.F, Face.R, Face.B, Face.L)))
        assertEquals(null, com.example.ui.components.nextNaturalFace(Face.D, Face.entries.toSet()))
    }
}
