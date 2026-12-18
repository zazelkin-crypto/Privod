package ru.tictactoe.app

enum class Mark {
    X, O;

    val other: Mark get() = if (this == X) O else X
}

enum class Mode { COMPUTER, TWO_PLAYERS }

enum class Difficulty(val label: String) {
    EASY("Лёгкий"),
    MEDIUM("Средний"),
    HARD("Сложный")
}

data class Result(val winner: Mark, val line: List<Int>)

private val LINES = listOf(
    listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
    listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
    listOf(0, 4, 8), listOf(2, 4, 6)
)

fun findWinner(b: List<Mark?>): Result? {
    for (l in LINES) {
        val m = b[l[0]]
        if (m != null && m == b[l[1]] && m == b[l[2]]) return Result(m, l)
    }
    return null
}

fun isFull(b: List<Mark?>): Boolean = b.none { it == null }

/** Клетка, которой [mark] выигрывает прямо сейчас, или null. */
private fun immediateWin(board: List<Mark?>, mark: Mark): Int? {
    val b = board.toMutableList()
    for (i in b.indices) {
        if (b[i] != null) continue
        b[i] = mark
        val wins = findWinner(b)?.winner == mark
        b[i] = null
        if (wins) return i
    }
    return null
}

private fun minimax(b: MutableList<Mark?>, turn: Mark, ai: Mark, depth: Int): Int {
    findWinner(b)?.let { return if (it.winner == ai) 10 - depth else depth - 10 }
    if (isFull(b)) return 0

    var best = if (turn == ai) Int.MIN_VALUE else Int.MAX_VALUE
    for (i in b.indices) {
        if (b[i] != null) continue
        b[i] = turn
        val score = minimax(b, turn.other, ai, depth + 1)
        b[i] = null
        best = if (turn == ai) maxOf(best, score) else minOf(best, score)
    }
    return best
}

/** Выбирает ход компьютера за [ai]. */
fun chooseMove(board: List<Mark?>, ai: Mark, difficulty: Difficulty): Int {
    val free = board.indices.filter { board[it] == null }

    when (difficulty) {
        Difficulty.EASY -> return free.random()

        Difficulty.MEDIUM -> {
            immediateWin(board, ai)?.let { return it }
            immediateWin(board, ai.other)?.let { return it }
            return free.random()
        }

        Difficulty.HARD -> {
            val b = board.toMutableList()
            var bestScore = Int.MIN_VALUE
            val bestMoves = mutableListOf<Int>()
            for (i in free) {
                b[i] = ai
                val score = minimax(b, ai.other, ai, 1)
                b[i] = null
                if (score > bestScore) {
                    bestScore = score
                    bestMoves.clear()
                }
                if (score == bestScore) bestMoves.add(i)
            }
            return bestMoves.random()
        }
    }
}
