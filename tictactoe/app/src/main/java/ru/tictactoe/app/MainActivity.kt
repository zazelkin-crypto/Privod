package ru.tictactoe.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

private val ColorX = Color(0xFF1E88E5)
private val ColorO = Color(0xFFE53935)

private fun Mark.color() = if (this == Mark.X) ColorX else ColorO

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val vm: GameViewModel = viewModel()
                    if (vm.inGame) GameScreen(vm) else MenuScreen(vm)
                }
            }
        }
    }
}

@Composable
fun MenuScreen(vm: GameViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Крестики-нолики", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))

        Text("Режим", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = vm.mode == Mode.COMPUTER,
                onClick = { vm.mode = Mode.COMPUTER },
                label = { Text("С компьютером") }
            )
            FilterChip(
                selected = vm.mode == Mode.TWO_PLAYERS,
                onClick = { vm.mode = Mode.TWO_PLAYERS },
                label = { Text("Два игрока") }
            )
        }

        if (vm.mode == Mode.COMPUTER) {
            Spacer(Modifier.height(24.dp))
            Text("Сложность", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Difficulty.entries.forEach { d ->
                    FilterChip(
                        selected = vm.difficulty == d,
                        onClick = { vm.difficulty = d },
                        label = { Text(d.label) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Text("Вы играете за", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = vm.humanMark == Mark.X,
                    onClick = { vm.humanMark = Mark.X },
                    label = { Text("X (ходите первым)") }
                )
                FilterChip(
                    selected = vm.humanMark == Mark.O,
                    onClick = { vm.humanMark = Mark.O },
                    label = { Text("O") }
                )
            }
        }

        Spacer(Modifier.height(40.dp))
        Button(
            onClick = vm::startGame,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Начать игру", fontSize = 18.sp) }
    }
}

@Composable
fun GameScreen(vm: GameViewModel) {
    BackHandler { vm.backToMenu() }

    val vsComputer = vm.mode == Mode.COMPUTER
    val nameX = if (vsComputer) (if (vm.humanMark == Mark.X) "Вы (X)" else "Компьютер (X)") else "Игрок X"
    val nameO = if (vsComputer) (if (vm.humanMark == Mark.O) "Вы (O)" else "Компьютер (O)") else "Игрок O"

    val status = when {
        vm.result != null -> {
            val w = vm.result!!.winner
            if (vsComputer) {
                if (w == vm.humanMark) "Вы победили!" else "Компьютер победил"
            } else "Победил игрок $w"
        }
        vm.draw -> "Ничья"
        vm.thinking -> "Компьютер думает…"
        vsComputer -> "Ваш ход"
        else -> "Ход: игрок ${vm.current}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ScoreBox(nameX, vm.scoreX, ColorX)
            ScoreBox("Ничьи", vm.draws, MaterialTheme.colorScheme.onSurface)
            ScoreBox(nameO, vm.scoreO, ColorO)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            status,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = if (!vm.isOver && !vm.thinking) vm.current.color()
            else MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(16.dp))

        Board(vm)

        Spacer(Modifier.height(24.dp))
        Button(onClick = vm::nextRound, modifier = Modifier.fillMaxWidth()) {
            Text("Новый раунд")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = vm::backToMenu, modifier = Modifier.fillMaxWidth()) {
            Text("В меню")
        }
    }
}

@Composable
fun ScoreBox(title: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.bodySmall)
        Text(value.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun Board(vm: GameViewModel) {
    val winLine = vm.result?.line ?: emptyList()
    Column(
        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (r in 0..2) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (c in 0..2) {
                    val i = r * 3 + c
                    Cell(
                        mark = vm.board[i],
                        highlight = i in winLine,
                        onClick = { vm.onCellClick(i) }
                    )
                }
            }
        }
    }
}

@Composable
fun RowScope.Cell(mark: Mark?, highlight: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlight) Color(0xFFFFE082).copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (mark != null) {
            Text(
                text = mark.name,
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = mark.color()
            )
        }
    }
}
