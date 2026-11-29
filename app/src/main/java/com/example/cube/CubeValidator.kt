package com.example.cube

/**
 * Kết quả kiểm tra tính hợp lệ toán học của trạng thái Rubik 3x3.
 */
sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(
        val summaryVi: String,
        val detailsVi: List<String>,
        val problemFacelets: Set<Int> = emptySet()
    ) : ValidationResult()
}

/**
 * Bộ kiểm tra tính hợp lệ nghiêm ngặt cho Rubik 3x3:
 * 1. Đủ 54 ô và đúng 6 tâm cố định.
 * 2. Đúng 9 ô cho mỗi màu (Trắng, Đỏ, Xanh lá, Vàng, Cam, Xanh dương).
 * 3. Đúng 8 viên góc & 12 viên cạnh hợp lệ (không trùng, không ghép màu đối diện).
 * 4. Tổng độ xoắn góc % 3 == 0, tổng độ lật cạnh % 2 == 0, và chẵn lẻ hoán vị góc == cạnh.
 */
object CubeValidator {

    // 8 vị trí góc (U=0, R=1, F=2, D=3, L=4, B=5)
    internal val CORNER_FACELETS = arrayOf(
        intArrayOf(8, 9, 20),    // URF: U8, R0, F2
        intArrayOf(6, 18, 38),   // UFL: U6, F0, L2
        intArrayOf(0, 36, 47),   // ULB: U0, L0, B2
        intArrayOf(2, 45, 11),   // UBR: U2, B0, R2
        intArrayOf(29, 26, 15),  // DFR: D2, F8, R6
        intArrayOf(27, 44, 24),  // DLF: D0, L8, F6
        intArrayOf(33, 53, 42),  // DBL: D6, B8, L6
        intArrayOf(35, 17, 51)   // DRB: D8, R8, B6
    )

    internal val CORNER_NAMES_VI = arrayOf(
        "Góc Trên-Phải-Trước (U-R-F)",
        "Góc Trên-Trước-Trái (U-F-L)",
        "Góc Trên-Trái-Sau (U-L-B)",
        "Góc Trên-Sau-Phải (U-B-R)",
        "Góc Dưới-Trước-Phải (D-F-R)",
        "Góc Dưới-Trái-Trước (D-L-F)",
        "Góc Dưới-Sau-Trái (D-B-L)",
        "Góc Dưới-Phải-Sau (D-R-B)"
    )

    internal val CORNER_COLORS = arrayOf(
        arrayOf(CubeColor.WHITE, CubeColor.RED, CubeColor.GREEN),      // URF
        arrayOf(CubeColor.WHITE, CubeColor.GREEN, CubeColor.ORANGE),   // UFL
        arrayOf(CubeColor.WHITE, CubeColor.ORANGE, CubeColor.BLUE),    // ULB
        arrayOf(CubeColor.WHITE, CubeColor.BLUE, CubeColor.RED),       // UBR
        arrayOf(CubeColor.YELLOW, CubeColor.GREEN, CubeColor.RED),     // DFR
        arrayOf(CubeColor.YELLOW, CubeColor.ORANGE, CubeColor.GREEN),  // DLF
        arrayOf(CubeColor.YELLOW, CubeColor.BLUE, CubeColor.ORANGE),   // DBL
        arrayOf(CubeColor.YELLOW, CubeColor.RED, CubeColor.BLUE)       // DRB
    )

    // 12 vị trí cạnh
    internal val EDGE_FACELETS = arrayOf(
        intArrayOf(5, 10),   // UR: U5, R1
        intArrayOf(7, 19),   // UF: U7, F1
        intArrayOf(3, 37),   // UL: U3, L1
        intArrayOf(1, 46),   // UB: U1, B1
        intArrayOf(32, 16),  // DR: D5, R7
        intArrayOf(28, 25),  // DF: D1, F7
        intArrayOf(30, 43),  // DL: D3, L7
        intArrayOf(34, 52),  // DB: D7, B7
        intArrayOf(23, 12),  // FR: F5, R3
        intArrayOf(21, 41),  // FL: F3, L5
        intArrayOf(50, 39),  // BL: B5, L3
        intArrayOf(48, 14)   // BR: B3, R5
    )

    internal val EDGE_NAMES_VI = arrayOf(
        "Cạnh Trên-Phải (U-R)",
        "Cạnh Trên-Trước (U-F)",
        "Cạnh Trên-Trái (U-L)",
        "Cạnh Trên-Sau (U-B)",
        "Cạnh Dưới-Phải (D-R)",
        "Cạnh Dưới-Trước (D-F)",
        "Cạnh Dưới-Trái (D-L)",
        "Cạnh Dưới-Sau (D-B)",
        "Cạnh Trước-Phải (F-R)",
        "Cạnh Trước-Trái (F-L)",
        "Cạnh Sau-Trái (B-L)",
        "Cạnh Sau-Phải (B-R)"
    )

    internal val EDGE_COLORS = arrayOf(
        arrayOf(CubeColor.WHITE, CubeColor.RED),     // UR
        arrayOf(CubeColor.WHITE, CubeColor.GREEN),   // UF
        arrayOf(CubeColor.WHITE, CubeColor.ORANGE),  // UL
        arrayOf(CubeColor.WHITE, CubeColor.BLUE),    // UB
        arrayOf(CubeColor.YELLOW, CubeColor.RED),    // DR
        arrayOf(CubeColor.YELLOW, CubeColor.GREEN),  // DF
        arrayOf(CubeColor.YELLOW, CubeColor.ORANGE), // DL
        arrayOf(CubeColor.YELLOW, CubeColor.BLUE),   // DB
        arrayOf(CubeColor.GREEN, CubeColor.RED),     // FR
        arrayOf(CubeColor.GREEN, CubeColor.ORANGE),  // FL
        arrayOf(CubeColor.BLUE, CubeColor.ORANGE),   // BL
        arrayOf(CubeColor.BLUE, CubeColor.RED)       // BR
    )

    fun validate(state: CubeState): ValidationResult {
        // 1. Kiểm tra ô còn trống
        val emptyIndices = state.facelets.mapIndexedNotNull { idx, c -> if (c == null) idx else null }
        if (emptyIndices.isNotEmpty()) {
            val missingFaces = Face.entries.mapNotNull { face ->
                val missing = 9 - state.faceFilledCount(face)
                if (missing > 0) "${face.titleVi}: thiếu $missing ô" else null
            }
            return ValidationResult.Invalid(
                summaryVi = "Còn ${emptyIndices.size} ô màu chưa được nhập",
                detailsVi = missingFaces,
                problemFacelets = emptyIndices.toSet()
            )
        }

        // 2. Kiểm tra 6 tâm cố định
        val wrongCenters = Face.entries.filter { state.facelets[it.centerIndex] != it.centerColor }
        if (wrongCenters.isNotEmpty()) {
            return ValidationResult.Invalid(
                summaryVi = "Ô trung tâm không khớp màu chuẩn",
                detailsVi = wrongCenters.map { "${it.titleVi} phải có tâm màu ${it.centerColor.displayNameVi}" },
                problemFacelets = wrongCenters.map { it.centerIndex }.toSet()
            )
        }

        // 3. Kiểm tra đúng 9 ô cho mỗi màu
        val counts = CubeColor.entries.associateWith { color ->
            state.facelets.count { it == color }
        }
        val countErrors = counts.filterValues { it != 9 }
        if (countErrors.isNotEmpty()) {
            val problemIndices = mutableSetOf<Int>()
            val details = countErrors.entries.map { (color, count) ->
                if (count > 9) {
                    state.facelets.forEachIndexed { idx, c ->
                        if (c == color && idx % 9 != 4) problemIndices.add(idx)
                    }
                    "Màu ${color.displayNameVi}: đang có $count ô (dư ${count - 9} ô, cần đúng 9 ô)"
                } else {
                    "Màu ${color.displayNameVi}: đang có $count ô (thiếu ${9 - count} ô, cần đúng 9 ô)"
                }
            }
            return ValidationResult.Invalid(
                summaryVi = "Số lượng các màu chưa đúng (mỗi màu phải có đúng 9 ô)",
                detailsVi = details,
                problemFacelets = problemIndices
            )
        }

        // 4. Chuyển sang CubieCube để kiểm tra cấu trúc viên góc & cạnh
        val cp = IntArray(8)
        val co = IntArray(8)
        val seenCorners = HashMap<Int, Int>()
        val cornerProblems = mutableSetOf<Int>()
        val cornerDetails = mutableListOf<String>()

        for (i in 0 until 8) {
            val fIdx = CORNER_FACELETS[i]
            val c0 = state.facelets[fIdx[0]]!!
            val c1 = state.facelets[fIdx[1]]!!
            val c2 = state.facelets[fIdx[2]]!!

            // Tìm vị trí mặt U/D (Trắng hoặc Vàng) để xác định orientation
            var ori = -1
            val rotatedColors = when {
                c0 == CubeColor.WHITE || c0 == CubeColor.YELLOW -> { ori = 0; arrayOf(c0, c1, c2) }
                c1 == CubeColor.WHITE || c1 == CubeColor.YELLOW -> { ori = 1; arrayOf(c1, c2, c0) }
                c2 == CubeColor.WHITE || c2 == CubeColor.YELLOW -> { ori = 2; arrayOf(c2, c0, c1) }
                else -> null
            }

            if (rotatedColors == null) {
                cornerProblems.addAll(fIdx.toList())
                cornerDetails += "${CORNER_NAMES_VI[i]} thiếu màu Trắng hoặc Vàng."
                continue
            }

            val matchedCorner = (0 until 8).firstOrNull { j ->
                CORNER_COLORS[j][0] == rotatedColors[0] &&
                    CORNER_COLORS[j][1] == rotatedColors[1] &&
                    CORNER_COLORS[j][2] == rotatedColors[2]
            }

            if (matchedCorner == null) {
                cornerProblems.addAll(fIdx.toList())
                cornerDetails += "${CORNER_NAMES_VI[i]} có bộ 3 màu (${c0.displayNameVi} - ${c1.displayNameVi} - ${c2.displayNameVi}) không thể tồn tại trên khối Rubik chuẩn."
            } else {
                val prev = seenCorners.putIfAbsent(matchedCorner, i)
                if (prev != null) {
                    cornerProblems.addAll(fIdx.toList())
                    cornerProblems.addAll(CORNER_FACELETS[prev].toList())
                    cornerDetails += "Viên góc tại ${CORNER_NAMES_VI[i]} bị trùng với ${CORNER_NAMES_VI[prev]}."
                }
                cp[i] = matchedCorner
                co[i] = ori
            }
        }

        if (cornerDetails.isNotEmpty()) {
            return ValidationResult.Invalid(
                summaryVi = "Phát hiện viên góc không hợp lệ",
                detailsVi = cornerDetails,
                problemFacelets = cornerProblems
            )
        }

        val ep = IntArray(12)
        val eo = IntArray(12)
        val seenEdges = HashMap<Int, Int>()
        val edgeProblems = mutableSetOf<Int>()
        val edgeDetails = mutableListOf<String>()

        for (i in 0 until 12) {
            val fIdx = EDGE_FACELETS[i]
            val c0 = state.facelets[fIdx[0]]!!
            val c1 = state.facelets[fIdx[1]]!!

            var matchedEdge = -1
            var ori = 0
            for (j in 0 until 12) {
                if (EDGE_COLORS[j][0] == c0 && EDGE_COLORS[j][1] == c1) {
                    matchedEdge = j
                    ori = 0
                    break
                }
                if (EDGE_COLORS[j][0] == c1 && EDGE_COLORS[j][1] == c0) {
                    matchedEdge = j
                    ori = 1
                    break
                }
            }

            if (matchedEdge == -1) {
                edgeProblems.addAll(fIdx.toList())
                edgeDetails += "${EDGE_NAMES_VI[i]} có cặp màu (${c0.displayNameVi} - ${c1.displayNameVi}) không hợp lệ."
            } else {
                val prev = seenEdges.putIfAbsent(matchedEdge, i)
                if (prev != null) {
                    edgeProblems.addAll(fIdx.toList())
                    edgeProblems.addAll(EDGE_FACELETS[prev].toList())
                    edgeDetails += "Viên cạnh tại ${EDGE_NAMES_VI[i]} bị trùng với ${EDGE_NAMES_VI[prev]}."
                }
                ep[i] = matchedEdge
                eo[i] = ori
            }
        }

        if (edgeDetails.isNotEmpty()) {
            return ValidationResult.Invalid(
                summaryVi = "Phát hiện viên cạnh không hợp lệ",
                detailsVi = edgeDetails,
                problemFacelets = edgeProblems
            )
        }

        // 5. Kiểm tra 3 định luật bất biến của nhóm Rubik 3x3
        val twistSum = co.sum() % 3
        if (twistSum != 0) {
            val allCornerIndices = CORNER_FACELETS.flatMap { it.toList() }.toSet()
            return ValidationResult.Invalid(
                summaryVi = "Lỗi xoắn góc (không thể giải bằng phép xoay thông thường)",
                detailsVi = listOf(
                    "Tổng hướng xoắn của 8 viên góc bị lệch (có 1 viên góc bị xoay sai 120° hoặc 240°).",
                    "Hãy kiểm tra lại màu 3 mặt của các viên góc trên khối Rubik của bạn."
                ),
                problemFacelets = allCornerIndices
            )
        }

        val flipSum = eo.sum() % 2
        if (flipSum != 0) {
            val allEdgeIndices = EDGE_FACELETS.flatMap { it.toList() }.toSet()
            return ValidationResult.Invalid(
                summaryVi = "Lỗi lật cạnh (không thể giải bằng phép xoay thông thường)",
                detailsVi = listOf(
                    "Có 1 viên cạnh đang bị lật ngược màu so với trạng thái chuẩn.",
                    "Hãy kiểm tra lại 2 màu của các viên cạnh trên khối Rubik."
                ),
                problemFacelets = allEdgeIndices
            )
        }

        val cornerParity = parityOf(cp)
        val edgeParity = parityOf(ep)
        if (cornerParity != edgeParity) {
            return ValidationResult.Invalid(
                summaryVi = "Lỗi chẵn-lẻ hoán vị (2 viên bị đổi chỗ bất hợp lệ)",
                detailsVi = listOf(
                    "Trạng thái hiện tại tương đương với việc tháo lắp tráo đổi đúng 2 viên góc hoặc 2 viên cạnh.",
                    "Hãy rà soát lại vị trí các viên góc và cạnh vừa nhập."
                ),
                problemFacelets = emptySet()
            )
        }

        return ValidationResult.Valid
    }

    internal fun parityOf(perm: IntArray): Int {
        var inversions = 0
        for (i in perm.indices) {
            for (j in i + 1 until perm.size) {
                if (perm[i] > perm[j]) inversions++
            }
        }
        return inversions % 2
    }
}
