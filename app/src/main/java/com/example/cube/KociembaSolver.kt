package com.example.cube

import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SolveResult(
    val moves: List<Move>,
    val computeTimeMs: Long,
    val verified: Boolean
)

/**
 * Bộ giải Rubik 3x3 thực sự sử dụng thuật toán Kociemba Hai Pha (Two-Phase Algorithm).
 * - Pha 1: Đưa khối về nhóm con G1 = <U, D, R2, L2, F2, B2> (twist = 0, flip = 0, UD-slice = 0).
 * - Pha 2: Giải hoàn chỉnh trong G1 (cornerPerm = 0, udEdgePerm = 0, slicePerm = 0).
 * Đảm bảo kiểm chứng lại trạng thái cuối sau khi tìm thấy lời giải.
 */
object KociembaSolver {

    private class CubieCube(
        val cp: IntArray = IntArray(8) { it },
        val co: IntArray = IntArray(8) { 0 },
        val ep: IntArray = IntArray(12) { it },
        val eo: IntArray = IntArray(12) { 0 }
    ) {
        fun copy(): CubieCube = CubieCube(cp.copyOf(), co.copyOf(), ep.copyOf(), eo.copyOf())

        fun multiply(b: CubieCube): CubieCube {
            val res = CubieCube()
            multiplyInto(b, res)
            return res
        }

        fun multiplyInto(b: CubieCube, res: CubieCube) {
            for (c in 0 until 8) {
                res.cp[c] = cp[b.cp[c]]
                res.co[c] = (co[b.cp[c]] + b.co[c]) % 3
            }
            for (e in 0 until 12) {
                res.ep[e] = ep[b.ep[e]]
                res.eo[e] = (eo[b.ep[e]] + b.eo[e]) % 2
            }
        }

        // Tọa độ Pha 1
        fun getTwist(): Int {
            var ret = 0
            for (i in 0 until 7) ret = 3 * ret + co[i]
            return ret
        }

        fun setTwist(twist: Int) {
            var t = twist
            var parity = 0
            for (i in 6 downTo 0) {
                val c = t % 3
                co[i] = c
                parity += c
                t /= 3
            }
            co[7] = (3 - parity % 3) % 3
        }

        fun getFlip(): Int {
            var ret = 0
            for (i in 0 until 11) ret = 2 * ret + eo[i]
            return ret
        }

        fun setFlip(flip: Int) {
            var f = flip
            var parity = 0
            for (i in 10 downTo 0) {
                val e = f and 1
                eo[i] = e
                parity += e
                f = f ushr 1
            }
            eo[11] = (2 - parity % 2) % 2
        }

        fun getUdSlice(): Int {
            var s = 0
            var x = 0
            for (j in 11 downTo 0) {
                if (ep[j] in 8..11) {
                    s += cnk(11 - j, x + 1)
                    x++
                }
            }
            return s
        }

        fun setUdSlice(slice: Int) {
            var a = slice
            val sliceEdge = intArrayOf(8, 9, 10, 11)
            val otherEdge = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7)
            ep.fill(-1)
            var x = 4
            for (j in 0 until 12) {
                if (a - cnk(11 - j, x) >= 0) {
                    ep[j] = sliceEdge[4 - x]
                    a -= cnk(11 - j, x--)
                }
            }
            x = 0
            for (j in 0 until 12) {
                if (ep[j] == -1) ep[j] = otherEdge[x++]
            }
        }

        // Tọa độ Pha 2
        fun getCornerPerm(): Int = encodePerm(cp, 8)
        fun setCornerPerm(idx: Int) = decodePerm(idx, cp, 8, 0)

        fun getUdEdgePerm(): Int {
            val ud = IntArray(8) { ep[it] }
            return encodePerm(ud, 8)
        }

        fun setUdEdgePerm(idx: Int) {
            val ud = IntArray(8)
            decodePerm(idx, ud, 8, 0)
            for (i in 0 until 8) ep[i] = ud[i]
            for (i in 8 until 12) ep[i] = i
        }

        fun getSlicePerm(): Int {
            val sp = IntArray(4) { ep[it + 8] - 8 }
            return encodePerm(sp, 4)
        }

        fun setSlicePerm(idx: Int) {
            val sp = IntArray(4)
            decodePerm(idx, sp, 4, 8)
            for (i in 0 until 8) ep[i] = i
            for (i in 0 until 4) ep[i + 8] = sp[i]
        }

        companion object {
            fun fromCubeState(state: CubeState): CubieCube {
                val cc = CubieCube()
                for (i in 0 until 8) {
                    val fIdx = CubeValidator.CORNER_FACELETS[i]
                    val c0 = state.facelets[fIdx[0]]!!
                    val c1 = state.facelets[fIdx[1]]!!
                    val c2 = state.facelets[fIdx[2]]!!
                    var ori = 0
                    val rot = when {
                        c0 == CubeColor.WHITE || c0 == CubeColor.YELLOW -> { ori = 0; arrayOf(c0, c1, c2) }
                        c1 == CubeColor.WHITE || c1 == CubeColor.YELLOW -> { ori = 1; arrayOf(c1, c2, c0) }
                        else -> { ori = 2; arrayOf(c2, c0, c1) }
                    }
                    val cornerId = (0 until 8).first { j ->
                        CubeValidator.CORNER_COLORS[j][0] == rot[0] &&
                            CubeValidator.CORNER_COLORS[j][1] == rot[1] &&
                            CubeValidator.CORNER_COLORS[j][2] == rot[2]
                    }
                    cc.cp[i] = cornerId
                    cc.co[i] = ori
                }
                for (i in 0 until 12) {
                    val fIdx = CubeValidator.EDGE_FACELETS[i]
                    val c0 = state.facelets[fIdx[0]]!!
                    val c1 = state.facelets[fIdx[1]]!!
                    for (j in 0 until 12) {
                        if (CubeValidator.EDGE_COLORS[j][0] == c0 && CubeValidator.EDGE_COLORS[j][1] == c1) {
                            cc.ep[i] = j
                            cc.eo[i] = 0
                            break
                        }
                        if (CubeValidator.EDGE_COLORS[j][0] == c1 && CubeValidator.EDGE_COLORS[j][1] == c0) {
                            cc.ep[i] = j
                            cc.eo[i] = 1
                            break
                        }
                    }
                }
                return cc
            }
        }
    }

    private const val N_TWIST = 2187
    private const val N_FLIP = 2048
    private const val N_SLICE = 495
    private const val N_CP = 40320
    private const val N_EP8 = 40320
    private const val N_SP = 24

    // Thứ tự 18 phép xoay: U(0,1,2), R(3,4,5), F(6,7,8), D(9,10,11), L(12,13,14), B(15,16,17)
    private val ALL_MOVES: List<Move> = listOf(
        Move.U, Move.U2, Move.U_PRIME,
        Move.R, Move.R2, Move.R_PRIME,
        Move.F, Move.F2, Move.F_PRIME,
        Move.D, Move.D2, Move.D_PRIME,
        Move.L, Move.L2, Move.L_PRIME,
        Move.B, Move.B2, Move.B_PRIME
    )

    // 10 phép xoay hợp lệ trong Pha 2: U, U2, U', R2, F2, D, D2, D', L2, B2
    private val PHASE2_MOVE_INDICES = intArrayOf(0, 1, 2, 4, 7, 9, 10, 11, 13, 16)

    private val initMutex = Mutex()
    @Volatile
    private var tablesReady = false

    private lateinit var moveCubie18: Array<CubieCube>
    private lateinit var twistMove: Array<ShortArray>
    private lateinit var flipMove: Array<ShortArray>
    private lateinit var sliceMove: Array<ShortArray>

    private lateinit var cpMove: Array<IntArray>
    private lateinit var ep8Move: Array<IntArray>
    private lateinit var spMove: Array<ShortArray>

    private lateinit var twistSlicePrune: ByteArray
    private lateinit var flipSlicePrune: ByteArray
    private lateinit var cpSpPrune: ByteArray
    private lateinit var ep8SpPrune: ByteArray

    private suspend fun ensureTablesInitialized() {
        if (tablesReady) return
        initMutex.withLock {
            if (tablesReady) return
            withContext(Dispatchers.Default) {
                buildTables()
                tablesReady = true
            }
        }
    }

    private fun buildTables() {
        // Tạo 6 CubieCube cơ bản trực tiếp từ CubeState.applyMove để đồng bộ 100%
        val base6 = Array(6) { fIdx ->
            val face = Face.entries[fIdx]
            val moved = CubeState.solved().applyMove(Move.of(face, 1))
            CubieCube.fromCubeState(moved)
        }
        moveCubie18 = Array(18) { mIdx ->
            val f = mIdx / 3
            val q = (mIdx % 3) + 1
            var c = CubieCube()
            repeat(q) { c = c.multiply(base6[f]) }
            c
        }

        // Move tables Phase 1
        twistMove = Array(N_TWIST) { ShortArray(18) }
        val a = CubieCube()
        val tmp = CubieCube()
        for (i in 0 until N_TWIST) {
            a.setTwist(i)
            for (m in 0 until 18) {
                a.multiplyInto(moveCubie18[m], tmp)
                twistMove[i][m] = tmp.getTwist().toShort()
            }
        }

        flipMove = Array(N_FLIP) { ShortArray(18) }
        for (i in 0 until N_FLIP) {
            a.setFlip(i)
            for (m in 0 until 18) {
                a.multiplyInto(moveCubie18[m], tmp)
                flipMove[i][m] = tmp.getFlip().toShort()
            }
        }

        sliceMove = Array(N_SLICE) { ShortArray(18) }
        for (i in 0 until N_SLICE) {
            a.setUdSlice(i)
            for (m in 0 until 18) {
                a.multiplyInto(moveCubie18[m], tmp)
                sliceMove[i][m] = tmp.getUdSlice().toShort()
            }
        }

        // Move tables Phase 2 (10 moves)
        cpMove = Array(N_CP) { IntArray(10) }
        for (i in 0 until N_CP) {
            a.setCornerPerm(i)
            for (p in 0 until 10) {
                a.multiplyInto(moveCubie18[PHASE2_MOVE_INDICES[p]], tmp)
                cpMove[i][p] = tmp.getCornerPerm()
            }
        }

        ep8Move = Array(N_EP8) { IntArray(10) }
        for (i in 0 until N_EP8) {
            a.setUdEdgePerm(i)
            for (p in 0 until 10) {
                a.multiplyInto(moveCubie18[PHASE2_MOVE_INDICES[p]], tmp)
                ep8Move[i][p] = tmp.getUdEdgePerm()
            }
        }

        spMove = Array(N_SP) { ShortArray(10) }
        for (i in 0 until N_SP) {
            a.setSlicePerm(i)
            for (p in 0 until 10) {
                a.multiplyInto(moveCubie18[PHASE2_MOVE_INDICES[p]], tmp)
                spMove[i][p] = tmp.getSlicePerm().toShort()
            }
        }

        // Pruning tables (BFS)
        twistSlicePrune = buildBfsPrune(
            size1 = N_TWIST,
            size2 = N_SLICE,
            moveCount = 18
        ) { idx1, idx2, m ->
            twistMove[idx1][m].toInt() * N_SLICE + sliceMove[idx2][m].toInt()
        }

        flipSlicePrune = buildBfsPrune(
            size1 = N_FLIP,
            size2 = N_SLICE,
            moveCount = 18
        ) { idx1, idx2, m ->
            flipMove[idx1][m].toInt() * N_SLICE + sliceMove[idx2][m].toInt()
        }

        cpSpPrune = buildBfsPrune(
            size1 = N_CP,
            size2 = N_SP,
            moveCount = 10
        ) { idx1, idx2, m ->
            cpMove[idx1][m] * N_SP + spMove[idx2][m].toInt()
        }

        ep8SpPrune = buildBfsPrune(
            size1 = N_EP8,
            size2 = N_SP,
            moveCount = 10
        ) { idx1, idx2, m ->
            ep8Move[idx1][m] * N_SP + spMove[idx2][m].toInt()
        }
    }

    private inline fun buildBfsPrune(
        size1: Int,
        size2: Int,
        moveCount: Int,
        nextCombined: (Int, Int, Int) -> Int
    ): ByteArray {
        val total = size1 * size2
        val table = ByteArray(total) { -1 }
        val queue = IntArray(total)
        var head = 0
        var tail = 0
        table[0] = 0
        queue[tail++] = 0

        while (head < tail) {
            val cur = queue[head++]
            val d = (table[cur].toInt() and 0xFF) + 1
            val i1 = cur / size2
            val i2 = cur % size2
            for (m in 0 until moveCount) {
                val nxt = nextCombined(i1, i2, m)
                if (table[nxt].toInt() == -1) {
                    table[nxt] = d.toByte()
                    queue[tail++] = nxt
                }
            }
        }
        return table
    }

    suspend fun solve(state: CubeState, maxTimeMs: Long = 1500L): SolveResult {
        val startNs = System.nanoTime()
        if (state.isSolved()) {
            return SolveResult(emptyList(), 0L, true)
        }
        ensureTablesInitialized()

        return withContext(Dispatchers.Default) {
            val cc = CubieCube.fromCubeState(state)
            val deadlineNs = System.nanoTime() + maxTimeMs * 1_000_000L

            val twist0 = cc.getTwist()
            val flip0 = cc.getFlip()
            val slice0 = cc.getUdSlice()

            val moveSeq = IntArray(32)
            var bestSolution: List<Move>? = null
            var maxTotalDepth = 26

            var depth1 = max(
                twistSlicePrune[twist0 * N_SLICE + slice0].toInt() and 0xFF,
                flipSlicePrune[flip0 * N_SLICE + slice0].toInt() and 0xFF
            )

            while (depth1 <= maxTotalDepth - 0 && depth1 <= 12) {
                if (bestSolution != null && (System.nanoTime() >= deadlineNs || bestSolution!!.size <= 20)) {
                    break
                }
                val found = searchPhase1(
                    cc = cc,
                    twist = twist0,
                    flip = flip0,
                    slice = slice0,
                    depthLeft = depth1,
                    lastFace = -1,
                    secondLastFace = -1,
                    moveSeq = moveSeq,
                    seqIdx = 0,
                    maxTotalDepth = maxTotalDepth,
                    deadlineNs = deadlineNs,
                    hasSolution = { bestSolution != null }
                ) { sol ->
                    if (bestSolution == null || sol.size < bestSolution!!.size) {
                        bestSolution = sol
                        maxTotalDepth = sol.size - 1
                    }
                }
                if (found && bestSolution != null && bestSolution!!.size <= 20) break
                depth1++
            }

            val moves = bestSolution ?: error("Không tìm thấy lời giải hợp lệ trong thời gian cho phép")
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            val verified = state.applyMoves(moves).isSolved()
            check(verified) { "Lỗi kiểm chứng: chuỗi bước giải không đưa khối về trạng thái hoàn chỉnh!" }
            SolveResult(moves = moves, computeTimeMs = elapsedMs, verified = verified)
        }
    }

    private fun searchPhase1(
        cc: CubieCube,
        twist: Int,
        flip: Int,
        slice: Int,
        depthLeft: Int,
        lastFace: Int,
        secondLastFace: Int,
        moveSeq: IntArray,
        seqIdx: Int,
        maxTotalDepth: Int,
        deadlineNs: Long,
        hasSolution: () -> Boolean,
        onSolution: (List<Move>) -> Unit
    ): Boolean {
        if (hasSolution() && System.nanoTime() >= deadlineNs) return true

        val h = max(
            twistSlicePrune[twist * N_SLICE + slice].toInt() and 0xFF,
            flipSlicePrune[flip * N_SLICE + slice].toInt() and 0xFF
        )
        if (h > depthLeft) return false

        if (depthLeft == 0) {
            if (twist == 0 && flip == 0 && slice == 0) {
                var stateG1 = cc.copy()
                for (i in 0 until seqIdx) {
                    stateG1 = stateG1.multiply(moveCubie18[moveSeq[i]])
                }
                val cp0 = stateG1.getCornerPerm()
                val ep80 = stateG1.getUdEdgePerm()
                val sp0 = stateG1.getSlicePerm()
                val maxDepth2 = (maxTotalDepth - seqIdx).coerceAtMost(18)
                val h2 = max(
                    cpSpPrune[cp0 * N_SP + sp0].toInt() and 0xFF,
                    ep8SpPrune[ep80 * N_SP + sp0].toInt() and 0xFF
                )
                if (h2 <= maxDepth2) {
                    for (d2 in h2..maxDepth2) {
                        if (searchPhase2(
                                cp = cp0,
                                ep8 = ep80,
                                sp = sp0,
                                depthLeft = d2,
                                lastFace = lastFace,
                                secondLastFace = secondLastFace,
                                moveSeq = moveSeq,
                                seqIdx = seqIdx
                            )
                        ) {
                            val totalMoves = (0 until seqIdx + d2).map { ALL_MOVES[moveSeq[it]] }
                            onSolution(totalMoves)
                            return true
                        }
                    }
                }
            }
            return false
        }

        for (m in 0 until 18) {
            val face = m / 3
            if (face == lastFace) continue
            if (secondLastFace != -1 && areOpposite(face, lastFace) && face == secondLastFace) continue

            moveSeq[seqIdx] = m
            val solved = searchPhase1(
                cc = cc,
                twist = twistMove[twist][m].toInt(),
                flip = flipMove[flip][m].toInt(),
                slice = sliceMove[slice][m].toInt(),
                depthLeft = depthLeft - 1,
                lastFace = face,
                secondLastFace = lastFace,
                moveSeq = moveSeq,
                seqIdx = seqIdx + 1,
                maxTotalDepth = maxTotalDepth,
                deadlineNs = deadlineNs,
                hasSolution = hasSolution,
                onSolution = onSolution
            )
            if (solved && hasSolution() && System.nanoTime() >= deadlineNs) return true
        }
        return false
    }

    private fun searchPhase2(
        cp: Int,
        ep8: Int,
        sp: Int,
        depthLeft: Int,
        lastFace: Int,
        secondLastFace: Int,
        moveSeq: IntArray,
        seqIdx: Int
    ): Boolean {
        val h = max(
            cpSpPrune[cp * N_SP + sp].toInt() and 0xFF,
            ep8SpPrune[ep8 * N_SP + sp].toInt() and 0xFF
        )
        if (h > depthLeft) return false
        if (depthLeft == 0) {
            return cp == 0 && ep8 == 0 && sp == 0
        }

        for (p in 0 until 10) {
            val m = PHASE2_MOVE_INDICES[p]
            val face = m / 3
            if (face == lastFace) continue
            if (secondLastFace != -1 && areOpposite(face, lastFace) && face == secondLastFace) continue

            moveSeq[seqIdx] = m
            if (searchPhase2(
                    cp = cpMove[cp][p],
                    ep8 = ep8Move[ep8][p],
                    sp = spMove[sp][p].toInt(),
                    depthLeft = depthLeft - 1,
                    lastFace = face,
                    secondLastFace = lastFace,
                    moveSeq = moveSeq,
                    seqIdx = seqIdx + 1
                )
            ) {
                return true
            }
        }
        return false
    }

    private fun areOpposite(f1: Int, f2: Int): Boolean =
        (f1 == 0 && f2 == 3) || (f1 == 3 && f2 == 0) ||
            (f1 == 1 && f2 == 4) || (f1 == 4 && f2 == 1) ||
            (f1 == 2 && f2 == 5) || (f1 == 5 && f2 == 2)

    private fun cnk(n: Int, k: Int): Int {
        if (n < k) return 0
        val kk = if (k > n / 2) n - k else k
        var s = 1
        var i = n
        var j = 1
        while (i != n - kk) {
            s *= i
            s /= j
            i--
            j++
        }
        return s
    }

    private fun encodePerm(perm: IntArray, n: Int): Int {
        var idx = 0
        for (i in n - 1 downTo 1) {
            var s = 0
            for (j in i - 1 downTo 0) {
                if (perm[j] > perm[i]) s++
            }
            idx = (idx + s) * i
        }
        return idx
    }

    private fun decodePerm(idx: Int, out: IntArray, n: Int, offset: Int) {
        val used = BooleanArray(n)
        val order = IntArray(n)
        var x = idx
        for (i in 1 until n) {
            order[i] = x % (i + 1)
            x /= (i + 1)
        }
        for (i in n - 1 downTo 0) {
            var count = order[i]
            var v = n - 1
            while (v >= 0) {
                if (!used[v]) {
                    if (count == 0) break
                    count--
                }
                v--
            }
            used[v] = true
            out[i] = v + offset
        }
    }
}
