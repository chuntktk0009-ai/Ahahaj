package com.example.learn

import com.example.cube.CubeState
import com.example.cube.Move

data class LessonQuiz(
    val questionVi: String,
    val optionsVi: List<String>,
    val correctIndex: Int,
    val explanationVi: String
)

data class RubikLesson(
    val id: Int,
    val titleVi: String,
    val subtitleVi: String,
    val levelBadgeVi: String,
    val explanationVi: List<String>,
    val formulaNotation: String,
    val formulaMoves: List<Move>,
    val demoStartMoves: List<Move>,
    val practicePromptVi: String,
    val practiceStartMoves: List<Move>,
    val practiceGoalMoves: List<Move>,
    val quiz: LessonQuiz
) {
    fun demoInitialState(): CubeState = CubeState.solved().applyMoves(demoStartMoves)
    fun practiceInitialState(): CubeState = CubeState.solved().applyMoves(practiceStartMoves)
}

object LessonsCurriculum {
    val lessons: List<RubikLesson> = listOf(
        RubikLesson(
            id = 1,
            titleVi = "Bài 1: Làm quen với Rubik 3x3",
            subtitleVi = "Ký hiệu xoay & cách cầm khối đúng",
            levelBadgeVi = "Cơ bản",
            explanationVi = listOf(
                "Một khối Rubik 3x3 chuẩn có 6 mặt màu cố định: Trắng đối diện Vàng, Đỏ đối diện Cam, Xanh lá đối diện Xanh dương.",
                "Trong hướng dẫn chuẩn, ta giữ mặt Trắng ở trên (U) và mặt Xanh lá ở phía trước (F).",
                "Chữ cái đứng một mình (như R, U, F) nghĩa là xoay mặt đó 90° theo chiều kim đồng hồ. Có dấu phẩy (R', U') là xoay ngược chiều kim đồng hồ. Có số 2 (R2) là xoay 2 lần (180°)."
            ),
            formulaNotation = "R  U  R'  U'",
            formulaMoves = Move.parseSequence("R U R' U'"),
            demoStartMoves = emptyList(),
            practicePromptVi = "Hãy thực hiện chuỗi xoay 'tay phải' (Sexy Move) theo thứ tự: R -> U -> R' -> U' để làm quen nhịp xoay!",
            practiceStartMoves = emptyList(),
            practiceGoalMoves = Move.parseSequence("R U R' U'"),
            quiz = LessonQuiz(
                questionVi = "Ký hiệu R' (R phẩy) có nghĩa là gì?",
                optionsVi = listOf(
                    "Xoay mặt bên phải ngược chiều kim đồng hồ 90°",
                    "Xoay mặt bên phải theo chiều kim đồng hồ 90°",
                    "Xoay mặt bên trái 180°"
                ),
                correctIndex = 0,
                explanationVi = "Dấu nháy đơn (') luôn biểu thị xoay 90° ngược chiều kim đồng hồ khi nhìn thẳng vào mặt đó."
            )
        ),
        RubikLesson(
            id = 2,
            titleVi = "Bài 2: Hiểu cấu tạo và các mặt Rubik",
            subtitleVi = "Viên tâm, viên cạnh và viên góc",
            levelBadgeVi = "Cơ bản",
            explanationVi = listOf(
                "Rubik 3x3 gồm 3 loại mảnh ghép: 6 viên Tâm (1 màu, đứng cố định ở giữa mỗi mặt), 12 viên Cạnh (2 màu) và 8 viên Góc (3 màu).",
                "Viên tâm quyết định màu sắc cuối cùng của cả mặt đó! Dù bạn xoay thế nào, tâm Trắng luôn đối diện tâm Vàng.",
                "Khi giải Rubik, chúng ta đưa từng viên cạnh và viên góc về đúng nhà dựa theo màu của 6 viên tâm."
            ),
            formulaNotation = "U  R  F  L",
            formulaMoves = Move.parseSequence("U R F L"),
            demoStartMoves = emptyList(),
            practicePromptVi = "Thử xoay mặt Trên (U) rồi mặt Phải (R) và quan sát 6 viên tâm vẫn giữ nguyên vị trí đối diện nhau!",
            practiceStartMoves = emptyList(),
            practiceGoalMoves = Move.parseSequence("U R"),
            quiz = LessonQuiz(
                questionVi = "Loại mảnh ghép nào có 3 màu trên khối Rubik 3x3?",
                optionsVi = listOf(
                    "Viên tâm",
                    "Viên cạnh",
                    "Viên góc"
                ),
                correctIndex = 2,
                explanationVi = "8 viên nằm ở 8 đỉnh của khối lập phương gọi là viên góc và mỗi viên có đúng 3 mặt màu."
            )
        ),
        RubikLesson(
            id = 3,
            titleVi = "Bài 3: Tạo dấu cộng trắng",
            subtitleVi = "Đưa 4 viên cạnh Trắng lên tầng trên",
            levelBadgeVi = "Tầng 1",
            explanationVi = listOf(
                "Bước đầu tiên khi giải Rubik là tạo hình dấu cộng (+) màu Trắng xung quanh tâm Trắng.",
                "Mẹo cho trẻ em & người mới: Hãy tạo 'Bông hoa cúc' bằng cách đưa 4 viên cạnh Trắng vây quanh tâm Vàng, sau đó khớp màu phụ với tâm mặt bên rồi xoay 180° (F2/R2) lên mặt Trắng.",
                "Đảm bảo màu thứ hai của mỗi cạnh Trắng phải trùng khớp với viên tâm của mặt bên cạnh."
            ),
            formulaNotation = "F2  R2  U'  F'",
            formulaMoves = Move.parseSequence("F  U'  R  U"),
            demoStartMoves = Move.parseSequence("U' R' U F'"),
            practicePromptVi = "Từ trạng thái đang lệch 1 cạnh Trắng-Đỏ và Trắng-Xanh lá, hãy thực hiện các bước F -> U' -> R -> U để hoàn thành dấu cộng trắng!",
            practiceStartMoves = Move.parseSequence("U' R' U F'"),
            practiceGoalMoves = Move.parseSequence("F U' R U"),
            quiz = LessonQuiz(
                questionVi = "Dấu cộng trắng được coi là hoàn chỉnh khi nào?",
                optionsVi = listOf(
                    "Chỉ cần 4 ô Trắng tạo hình chữ thập",
                    "4 cạnh tạo dấu cộng Trắng VÀ màu còn lại của chúng khớp với tâm các mặt bên",
                    "Cả 9 ô mặt Trắng đều có màu Trắng"
                ),
                correctIndex = 1,
                explanationVi = "Nếu màu bên cạnh không khớp tâm mặt bên, tầng 1 sẽ bị sai khi bạn lắp tiếp 4 viên góc."
            )
        ),
        RubikLesson(
            id = 4,
            titleVi = "Bài 4: Hoàn thành tầng thứ nhất",
            subtitleVi = "Đưa 4 viên góc Trắng vào đúng vị trí",
            levelBadgeVi = "Tầng 1",
            explanationVi = listOf(
                "Sau khi có dấu cộng trắng đúng màu, ta đưa 4 viên góc có chứa màu Trắng vào 4 góc tầng trên.",
                "Đặt viên góc cần chèn ngay dưới vị trí đích, rồi lặp lại công thức tay phải: R' D' R D (hoặc khi lật mặt Trắng xuống đáy: R U R' U') cho đến khi góc vào khớp.",
                "Khi xong, toàn bộ mặt Trắng và dải viền 3 ô trên cùng của 4 mặt bên sẽ đồng màu."
            ),
            formulaNotation = "R'  D'  R  D",
            formulaMoves = Move.parseSequence("R' D' R D"),
            demoStartMoves = Move.parseSequence("D' R' D R"),
            practicePromptVi = "Viên góc Trắng-Đỏ-Xanh lá đang nằm ở dưới. Hãy xoay công thức R' -> D' -> R -> D để đưa nó về tầng 1 hoàn chỉnh!",
            practiceStartMoves = Move.parseSequence("D' R' D R"),
            practiceGoalMoves = Move.parseSequence("R' D' R D"),
            quiz = LessonQuiz(
                questionVi = "Công thức cơ bản nào thường lặp lại để lắp viên góc tầng 1?",
                optionsVi = listOf(
                    "R' D' R D",
                    "F2 B2 R2",
                    "U U D D"
                ),
                correctIndex = 0,
                explanationVi = "Chuỗi 4 bước R' D' R D (lặp 1, 3 hoặc 5 lần) sẽ đưa viên góc xuống đúng vị trí và đúng hướng."
            )
        ),
        RubikLesson(
            id = 5,
            titleVi = "Bài 5: Giải tầng giữa (F2L cơ bản)",
            subtitleVi = "Chèn 4 viên cạnh không có màu Vàng",
            levelBadgeVi = "Tầng 2",
            explanationVi = listOf(
                "Lật ngược khối Rubik sao cho mặt Trắng (đã xong) nằm ở dưới đáy, mặt Vàng ở trên.",
                "Tìm ở tầng trên viên cạnh KHÔNG chứa màu Vàng. Xoay tầng trên để màu mặt trước khớp với tâm tạo thành chữ T ngược.",
                "Nếu cần đưa sang PHẢI: U R U' R' U' F' U F. Nếu cần đưa sang TRÁI: U' L' U L U F U' F'."
            ),
            formulaNotation = "U  R  U'  R'  U'  F'  U  F",
            formulaMoves = Move.parseSequence("U R U' R' U' F' U F"),
            demoStartMoves = Move.parseSequence("F' U' F U R U R' U'"),
            practicePromptVi = "Thực hành công thức chèn cạnh sang phải: U -> R -> U' -> R' -> U' -> F' -> U -> F để hoàn thiện tầng giữa!",
            practiceStartMoves = Move.parseSequence("F' U' F U R U R' U'"),
            practiceGoalMoves = Move.parseSequence("U R U' R' U' F' U F"),
            quiz = LessonQuiz(
                questionVi = "Ở bước giải tầng giữa, ta chọn viên cạnh nào trên tầng trên?",
                optionsVi = listOf(
                    "Viên cạnh có màu Trắng",
                    "Viên cạnh KHÔNG có màu Vàng",
                    "Viên góc bất kỳ"
                ),
                correctIndex = 1,
                explanationVi = "4 viên cạnh tầng giữa nằm giữa 4 mặt bên nên không bao giờ chứa màu mặt trên (Vàng) hoặc mặt đáy (Trắng)."
            )
        ),
        RubikLesson(
            id = 6,
            titleVi = "Bài 6: Tạo dấu cộng vàng",
            subtitleVi = "Lật các cạnh tầng trên (OLL bước 1)",
            levelBadgeVi = "Tầng 3",
            explanationVi = listOf(
                "Khi tầng 1 và tầng 2 đã xong, nhìn mặt Vàng trên đỉnh sẽ thấy một trong các hình: Dấu chấm, Chữ L ngược, Đường thẳng ngang, hoặc Dấu cộng.",
                "Áp dụng công thức kinh điển: F  R  U  R'  U'  F'.",
                "Nếu chưa ra dấu cộng vàng ngay, đặt thanh ngang nằm ngang (hoặc chữ L ở góc 9 giờ) rồi lặp lại F R U R' U' F'."
            ),
            formulaNotation = "F  R  U  R'  U'  F'",
            formulaMoves = Move.parseSequence("F R U R' U' F'"),
            demoStartMoves = Move.parseSequence("F U R U' R' F'"),
            practicePromptVi = "Hãy xoay công thức tạo dấu cộng vàng: F -> R -> U -> R' -> U' -> F' để đưa các cạnh Vàng ngửa lên!",
            practiceStartMoves = Move.parseSequence("F U R U' R' F'"),
            practiceGoalMoves = Move.parseSequence("F R U R' U' F'"),
            quiz = LessonQuiz(
                questionVi = "Khi mặt Vàng có hình đường thẳng 3 ô, bạn cần đặt đường thẳng đó như thế nào trước khi làm F R U R' U' F'?",
                optionsVi = listOf(
                    "Đặt nằm ngang (trái - phải)",
                    "Đặt nằm dọc (hướng thẳng vào người)",
                    "Đặt thế nào cũng được"
                ),
                correctIndex = 0,
                explanationVi = "Đặt đường thẳng nằm ngang giúp công thức F R U R' U' F' chuyển thẳng sang dấu cộng vàng chỉ trong 1 lần."
            )
        ),
        RubikLesson(
            id = 7,
            titleVi = "Bài 7: Hoàn thành mặt vàng",
            subtitleVi = "Công thức con cá Sune (OLL bước 2)",
            levelBadgeVi = "Tầng 3",
            explanationVi = listOf(
                "Sau khi có dấu cộng vàng, ta cần làm cho cả 4 viên góc trên cùng đều ngửa màu Vàng.",
                "Sử dụng công thức Sune cực kỳ dễ nhớ: R  U  R'  U  R  U2  R'.",
                "Mẹo: Khi thấy hình 'con cá' (dấu cộng + đúng 1 góc Vàng), hãy xoay đầu con cá hướng về góc dưới-trái trước khi áp dụng Sune!"
            ),
            formulaNotation = "R  U  R'  U  R  U2  R'",
            formulaMoves = Move.parseSequence("R U R' U R U2 R'"),
            demoStartMoves = Move.parseSequence("R U2 R' U' R U' R'"),
            practicePromptVi = "Áp dụng công thức Sune: R -> U -> R' -> U -> R -> U2 -> R' để hoàn chỉnh mặt Vàng!",
            practiceStartMoves = Move.parseSequence("R U2 R' U' R U' R'"),
            practiceGoalMoves = Move.parseSequence("R U R' U R U2 R'"),
            quiz = LessonQuiz(
                questionVi = "Công thức Sune gồm chuỗi xoay nào sau đây?",
                optionsVi = listOf(
                    "R U R' U R U2 R'",
                    "F R U R' U' F'",
                    "L D L' D'"
                ),
                correctIndex = 0,
                explanationVi = "R U R' U R U2 R' là công thức Sune giúp xoay đồng loạt 3 viên góc tầng trên."
            )
        ),
        RubikLesson(
            id = 8,
            titleVi = "Bài 8: Hoàn thành các góc & cạnh cuối cùng",
            subtitleVi = "Hoán vị tầng 3 (PLL) về đích!",
            levelBadgeVi = "Hoàn thành",
            explanationVi = listOf(
                "Chỉ còn bước cuối! Sau khi mặt Vàng đã kín, ta sắp xếp lại vị trí 4 viên góc bằng công thức chữ A / đèn pha, rồi hoán vị 3 viên cạnh cuối.",
                "Công thức hoán vị 3 cạnh (Ua-Perm): R  U'  R  U  R  U  R  U'  R'  U'  R2.",
                "Nếu có 1 mặt đã hoàn thiện cả viền trên, xoay mặt đó ra phía sau (B) trước khi thực hiện công thức cạnh!"
            ),
            formulaNotation = "R  U'  R  U  R  U  R  U'  R'  U'  R2",
            formulaMoves = Move.parseSequence("R U' R U R U R U' R' U' R2"),
            demoStartMoves = Move.parseSequence("R2 U R U R' U' R' U' R' U R'"),
            practicePromptVi = "Hoàn tất cú nước rút cuối cùng với chuỗi Ua-Perm: R -> U' -> R -> U -> R -> U -> R -> U' -> R' -> U' -> R2!",
            practiceStartMoves = Move.parseSequence("R2 U R U R' U' R' U' R' U R'"),
            practiceGoalMoves = Move.parseSequence("R U' R U R U R U' R' U' R2"),
            quiz = LessonQuiz(
                questionVi = "Khi còn 3 cạnh tầng cuối bị lệch vòng tròn và 1 mặt đã giải xong, ta đặt mặt đã giải xong ở đâu?",
                optionsVi = listOf(
                    "Ở phía trước (F)",
                    "Ở phía sau (B)",
                    "Ở dưới đáy (D)"
                ),
                correctIndex = 1,
                explanationVi = "Đặt mặt hoàn chỉnh ở phía sau (B) để công thức U-Perm giữ nguyên mặt đó và xoay 3 cạnh còn lại."
            )
        )
    )
}
