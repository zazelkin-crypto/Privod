package ru.tictactoe.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class GameViewModel : ViewModel() {
    // Настройки на экране меню
    var mode by mutableStateOf(Mode.COMPUTER)
    var difficulty by mutableStateOf(Difficulty.MEDIUM)
    var humanMark by mutableStateOf(Mark.X)

    var inGame by mutableStateOf(false)
        private set

    var board by mutableStateOf<List<Mark?>>(List(9) { null })
        private set
    var current by mutableStateOf(Mark.X)
        private set
    var result by mutableStateOf<Result?>(null)
        private set
    var draw by mutableStateOf(false)
        private set
    var thinking by mutableStateOf(false)
        private set

    var scoreX by mutableIntStateOf(0)
        private set
    var scoreO by mutableIntStateOf(0)
        private set
    var draws by mutableIntStateOf(0)
        private set

    private var starter = Mark.X
    private var job: Job? = null

    val isOver: Boolean get() = result != null || draw

    fun startGame() {
        scoreX = 0
        scoreO = 0
        draws = 0
        starter = Mark.X
        inGame = true
        resetBoard()
    }

    fun nextRound() {
        starter = starter.other
        resetBoard()
    }

    fun backToMenu() {
        job?.cancel()
        thinking = false
        inGame = false
    }

    fun onCellClick(index: Int) {
        if (isOver || thinking || board[index] != null) return
        if (mode == Mode.COMPUTER && current != humanMark) return
        place(index)
    }

    private fun resetBoard() {
        job?.cancel()
        board = List(9) { null }
        current = starter
        result = null
        draw = false
        thinking = false
        maybeComputerMove()
    }

    private fun place(index: Int) {
        val newBoard = board.toMutableList().also { it[index] = current }
        board = newBoard

        val win = findWinner(newBoard)
        when {
            win != null -> {
                result = win
                if (win.winner == Mark.X) scoreX++ else scoreO++
            }
            isFull(newBoard) -> {
                draw = true
                draws++
            }
            else -> {
                current = current.other
                maybeComputerMove()
            }
        }
    }

    private fun maybeComputerMove() {
        if (mode != Mode.COMPUTER || current == humanMark || isOver) return
        thinking = true
        job = viewModelScope.launch {
            delay(450)
            val move = chooseMove(board, current, difficulty)
            thinking = false
            place(move)
        }
    }
}
