package com.example.cube

import kotlin.random.Random

/**
 * 6 màu tiêu chuẩn của khối Rubik 3x3 (WCA: Trắng trên, Xanh lá trước, Đỏ phải).
 */
enum class CubeColor(
    val code: Char,
    val displayNameVi: String,
    val shortLabelVi: String,
    val colorHex: Long,
    val onColorHex: Long
) {
    WHITE('W', "Trắng", "Trắng", 0xFFF8FAFC, 0xFF0F172A),
    RED('R', "Đỏ", "Đỏ", 0xFFE11D48, 0xFFFFFFFF),
    GREEN('G', "Xanh lá", "X.Lá", 0xFF16A34A, 0xFFFFFFFF),
    YELLOW('Y', "Vàng", "Vàng", 0xFFFACC15, 0xFF0F172A),
    ORANGE('O', "Cam", "Cam", 0xFFF97316, 0xFFFFFFFF),
    BLUE('B', "Xanh dương", "X.Dương", 0xFF2563EB, 0xFFFFFFFF);

    companion object {
        fun fromCode(code: Char): CubeColor? = entries.firstOrNull { it.code == code }
    }
}

/**
 * 6 mặt của khối Rubik theo thứ tự Kociemba chuẩn: U, R, F, D, L, B.
 */
enum class Face(
    val index: Int,
    val code: Char,
    val titleVi: String,
    val shortVi: String,
    val centerColor: CubeColor,
    val orientationHintVi: String
) {
    U(0, 'U', "Mặt Trên (U)", "Trên", CubeColor.WHITE, "Cầm mặt Xanh lá hướng về bạn, nhìn lên trên (tâm Trắng)"),
    R(1, 'R', "Mặt Phải (R)", "Phải", CubeColor.RED, "Từ mặt Xanh lá, xoay khối sang trái để nhìn mặt bên phải (tâm Đỏ)"),
    F(2, 'F', "Mặt Trước (F)", "Trước", CubeColor.GREEN, "Giữ tâm Trắng ở trên, nhìn thẳng vào mặt tâm Xanh lá"),
    D(3, 'D', "Mặt Dưới (D)", "Dưới", CubeColor.YELLOW, "Từ mặt Xanh lá, lật khối lên để nhìn mặt đáy (tâm Vàng)"),
    L(4, 'L', "Mặt Trái (L)", "Trái", CubeColor.ORANGE, "Từ mặt Xanh lá, xoay khối sang phải để nhìn mặt bên trái (tâm Cam)"),
    B(5, 'B', "Mặt Sau (B)", "Sau", CubeColor.BLUE, "Xoay vòng ra mặt phía sau đối diện Xanh lá (tâm Xanh dương)");

    val offset: Int get() = index * 9
    val centerIndex: Int get() = offset + 4

    companion object {
        fun fromColor(color: CubeColor): Face = entries.first { it.centerColor == color }
    }
}

/**
 * 18 phép xoay cơ bản của Rubik 3x3 (90° thuận, 180°, 90° ngược).
 */
enum class Move(
    val notation: String,
    val face: Face,
    val quarterTurns: Int, // 1 = 90° CW, 2 = 180°, 3 = 90° CCW
    val viStandardDesc: String,
    val viEasyDesc: String
) {
    U("U", Face.U, 1, "Xoay mặt Trên (U) theo chiều kim đồng hồ 90°", "Dùng tay xoay tầng trên cùng (mặt Trắng) sang bên trái 1 lần"),
    U2("U2", Face.U, 2, "Xoay mặt Trên (U) 180° (2 lần)", "Xoay tầng trên cùng (mặt Trắng) 2 lần liên tiếp (nửa vòng)"),
    U_PRIME("U'", Face.U, 3, "Xoay mặt Trên (U) ngược chiều kim đồng hồ 90°", "Dùng tay xoay tầng trên cùng (mặt Trắng) sang bên phải 1 lần"),

    R("R", Face.R, 1, "Xoay mặt Phải (R) theo chiều kim đồng hồ 90°", "Dùng tay xoay cột bên phải (mặt Đỏ) đẩy lên trên 1 lần"),
    R2("R2", Face.R, 2, "Xoay mặt Phải (R) 180° (2 lần)", "Xoay cột bên phải (mặt Đỏ) 2 lần liên tiếp (nửa vòng)"),
    R_PRIME("R'", Face.R, 3, "Xoay mặt Phải (R) ngược chiều kim đồng hồ 90°", "Dùng tay xoay cột bên phải (mặt Đỏ) kéo xuống dưới 1 lần"),

    F("F", Face.F, 1, "Xoay mặt Trước (F) theo chiều kim đồng hồ 90°", "Dùng tay xoay mặt trước mặt (mặt Xanh lá) theo chiều kim đồng hồ 1 lần"),
    F2("F2", Face.F, 2, "Xoay mặt Trước (F) 180° (2 lần)", "Xoay mặt trước mặt (mặt Xanh lá) 2 lần liên tiếp (nửa vòng)"),
    F_PRIME("F'", Face.F, 3, "Xoay mặt Trước (F) ngược chiều kim đồng hồ 90°", "Dùng tay xoay mặt trước mặt (mặt Xanh lá) ngược chiều kim đồng hồ 1 lần"),

    D("D", Face.D, 1, "Xoay mặt Dưới (D) theo chiều kim đồng hồ 90°", "Dùng tay xoay tầng dưới cùng (mặt Vàng) sang bên phải 1 lần"),
    D2("D2", Face.D, 2, "Xoay mặt Dưới (D) 180° (2 lần)", "Xoay tầng dưới cùng (mặt Vàng) 2 lần liên tiếp (nửa vòng)"),
    D_PRIME("D'", Face.D, 3, "Xoay mặt Dưới (D) ngược chiều kim đồng hồ 90°", "Dùng tay xoay tầng dưới cùng (mặt Vàng) sang bên trái 1 lần"),

    L("L", Face.L, 1, "Xoay mặt Trái (L) theo chiều kim đồng hồ 90°", "Dùng tay xoay cột bên trái (mặt Cam) kéo xuống dưới 1 lần"),
    L2("L2", Face.L, 2, "Xoay mặt Trái (L) 180° (2 lần)", "Xoay cột bên trái (mặt Cam) 2 lần liên tiếp (nửa vòng)"),
    L_PRIME("L'", Face.L, 3, "Xoay mặt Trái (L) ngược chiều kim đồng hồ 90°", "Dùng tay xoay cột bên trái (mặt Cam) đẩy lên trên 1 lần"),

    B("B", Face.B, 1, "Xoay mặt Sau (B) theo chiều kim đồng hồ 90°", "Nhìn mặt sau (mặt Xanh dương), xoay theo chiều kim đồng hồ 1 lần (sang trái)"),
    B2("B2", Face.B, 2, "Xoay mặt Sau (B) 180° (2 lần)", "Xoay mặt phía sau (mặt Xanh dương) 2 lần liên tiếp (nửa vòng)"),
    B_PRIME("B'", Face.B, 3, "Xoay mặt Sau (B) ngược chiều kim đồng hồ 90°", "Nhìn mặt sau (mặt Xanh dương), xoay ngược chiều kim đồng hồ 1 lần (sang phải)");

    fun inverse(): Move = when (quarterTurns) {
        1 -> entries.first { it.face == face && it.quarterTurns == 3 }
        3 -> entries.first { it.face == face && it.quarterTurns == 1 }
        else -> this
    }

    companion object {
        fun of(face: Face, quarterTurns: Int): Move {
            val normalized = ((quarterTurns % 4) + 4) % 4
            require(normalized in 1..3) { "quarterTurns must be 1, 2, or 3" }
            return entries.first { it.face == face && it.quarterTurns == normalized }
        }

        fun fromNotation(token: String): Move? = entries.firstOrNull { it.notation == token.trim() }

        fun parseSequence(sequence: String): List<Move> =
            sequence.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.mapNotNull { fromNotation(it) }
    }
}

/**
 * Biểu diễn trạng thái 54 ô màu của khối Rubik 3x3.
 * Thứ tự chỉ số: U(0..8), R(9..17), F(18..26), D(27..35), L(36..44), B(45..53).
 */
data class CubeState(val facelets: List<CubeColor?>) {
    init {
        require(facelets.size == 54) { "CubeState phải có đúng 54 ô màu" }
    }

    fun getFace(face: Face): List<CubeColor?> = facelets.subList(face.offset, face.offset + 9)

    fun faceFilledCount(face: Face): Int = getFace(face).count { it != null }

    fun isFaceComplete(face: Face): Boolean = faceFilledCount(face) == 9

    fun totalFilledCount(): Int = facelets.count { it != null }

    fun isComplete(): Boolean = facelets.none { it == null }

    fun withFacelet(index: Int, color: CubeColor?): CubeState {
        if (index in Face.entries.map { it.centerIndex }) return this // Tâm cố định
        val copy = facelets.toMutableList()
        copy[index] = color
        return CubeState(copy)
    }

    fun withFaceColors(face: Face, colors9: List<CubeColor?>): CubeState {
        require(colors9.size == 9)
        val copy = facelets.toMutableList()
        for (i in 0 until 9) {
            copy[face.offset + i] = if (i == 4) face.centerColor else colors9[i]
        }
        return CubeState(copy)
    }

    fun isSolved(): Boolean {
        if (!isComplete()) return false
        return Face.entries.all { face ->
            val expected = face.centerColor
            (0 until 9).all { i -> facelets[face.offset + i] == expected }
        }
    }

    fun applyMove(move: Move): CubeState {
        var current = this
        repeat(move.quarterTurns) {
            current = current.rotateFaceClockwise(move.face)
        }
        return current
    }

    fun applyMoves(moves: List<Move>): CubeState {
        var current = this
        for (move in moves) {
            current = current.applyMove(move)
        }
        return current
    }

    private fun rotateFaceClockwise(face: Face): CubeState {
        val next = facelets.toMutableList()
        val o = face.offset
        // Xoay 9 ô trên chính mặt đó theo chiều kim đồng hồ
        next[o + 0] = facelets[o + 6]
        next[o + 1] = facelets[o + 3]
        next[o + 2] = facelets[o + 0]
        next[o + 3] = facelets[o + 7]
        next[o + 4] = facelets[o + 4]
        next[o + 5] = facelets[o + 1]
        next[o + 6] = facelets[o + 8]
        next[o + 7] = facelets[o + 5]
        next[o + 8] = facelets[o + 2]

        // Xoay 4 dải cạnh liền kề (a -> b -> c -> d -> a)
        fun cycle(a: Int, b: Int, c: Int, d: Int) {
            next[b] = facelets[a]
            next[c] = facelets[b]
            next[d] = facelets[c]
            next[a] = facelets[d]
        }

        when (face) {
            Face.U -> {
                cycle(18, 36, 45, 9)   // F0 -> L0 -> B0 -> R0 -> F0
                cycle(19, 37, 46, 10)  // F1 -> L1 -> B1 -> R1 -> F1
                cycle(20, 38, 47, 11)  // F2 -> L2 -> B2 -> R2 -> F2
            }
            Face.D -> {
                cycle(24, 15, 51, 42)  // F6 -> R6 -> B6 -> L6 -> F6
                cycle(25, 16, 52, 43)  // F7 -> R7 -> B7 -> L7 -> F7
                cycle(26, 17, 53, 44)  // F8 -> R8 -> B8 -> L8 -> F8
            }
            Face.R -> {
                cycle(20, 2, 51, 29)   // F2 -> U2 -> B6 -> D2 -> F2
                cycle(23, 5, 48, 32)   // F5 -> U5 -> B3 -> D5 -> F5
                cycle(26, 8, 45, 35)   // F8 -> U8 -> B0 -> D8 -> F8
            }
            Face.L -> {
                cycle(0, 18, 27, 53)   // U0 -> F0 -> D0 -> B8 -> U0
                cycle(3, 21, 30, 50)   // U3 -> F3 -> D3 -> B5 -> U3
                cycle(6, 24, 33, 47)   // U6 -> F6 -> D6 -> B2 -> U6
            }
            Face.F -> {
                cycle(6, 9, 29, 44)    // U6 -> R0 -> D2 -> L8 -> U6
                cycle(7, 12, 28, 41)   // U7 -> R3 -> D1 -> L5 -> U7
                cycle(8, 15, 27, 38)   // U8 -> R6 -> D0 -> L2 -> U8
            }
            Face.B -> {
                cycle(2, 36, 33, 17)   // U2 -> L0 -> D6 -> R8 -> U2
                cycle(1, 39, 34, 14)   // U1 -> L3 -> D7 -> R5 -> U1
                cycle(0, 42, 35, 11)   // U0 -> L6 -> D8 -> R2 -> U0
            }
        }
        return CubeState(next)
    }

    fun toFaceletCodeString(): String =
        facelets.joinToString("") { color ->
            when (color) {
                CubeColor.WHITE -> "U"
                CubeColor.RED -> "R"
                CubeColor.GREEN -> "F"
                CubeColor.YELLOW -> "D"
                CubeColor.ORANGE -> "L"
                CubeColor.BLUE -> "B"
                null -> "?"
            }
        }

    companion object {
        fun solved(): CubeState {
            val list = MutableList<CubeColor?>(54) { idx ->
                Face.entries[idx / 9].centerColor
            }
            return CubeState(list)
        }

        fun emptyWithFixedCenters(): CubeState {
            val list = MutableList<CubeColor?>(54) { idx ->
                val local = idx % 9
                if (local == 4) Face.entries[idx / 9].centerColor else null
            }
            return CubeState(list)
        }

        /**
         * Sinh chuỗi xáo trộn WCA ngẫu nhiên (không lặp mặt liên tiếp hoặc đối diện thừa).
         */
        fun generateScramble(length: Int = 20, random: Random = Random.Default): Pair<List<Move>, CubeState> {
            val moves = mutableListOf<Move>()
            var lastFace: Face? = null
            var secondLastFace: Face? = null
            val faces = Face.entries
            while (moves.size < length) {
                val candidateFace = faces[random.nextInt(faces.size)]
                if (candidateFace == lastFace) continue
                if (secondLastFace != null && areOpposite(candidateFace, lastFace!!) && candidateFace == secondLastFace) {
                    continue
                }
                val turns = random.nextInt(1, 4)
                moves += Move.of(candidateFace, turns)
                secondLastFace = lastFace
                lastFace = candidateFace
            }
            return moves to solved().applyMoves(moves)
        }

        private fun areOpposite(a: Face, b: Face): Boolean =
            (a == Face.U && b == Face.D) || (a == Face.D && b == Face.U) ||
                (a == Face.R && b == Face.L) || (a == Face.L && b == Face.R) ||
                (a == Face.F && b == Face.B) || (a == Face.B && b == Face.F)
    }
}
