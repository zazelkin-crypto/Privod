package ru.privody.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.privody.app.data.Privod
import ru.privody.app.data.Status

class MainActivity : ComponentActivity() {
    private val vm: PrivodViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            ) {
                App(vm)
            }
        }
    }
}

@Composable
fun App(vm: PrivodViewModel) {
    var editing by remember { mutableStateOf<Privod?>(null) }
    var creating by remember { mutableStateOf(false) }
    val showEditor = creating || editing != null

    fun close() {
        creating = false
        editing = null
    }

    BackHandler(enabled = showEditor) { close() }

    if (showEditor) {
        EditScreen(
            initial = editing,
            onSave = { vm.save(it); close() },
            onDelete = { vm.delete(it); close() },
            onBack = ::close
        )
    } else {
        ListScreen(vm, onAdd = { creating = true }, onOpen = { editing = it })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(vm: PrivodViewModel, onAdd: () -> Unit, onOpen: (Privod) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val items by vm.items.collectAsState()
    val query by vm.query.collectAsState()
    val filter by vm.statusFilter.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Учёт приводов") },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val uri = vm.exportCsv()
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, "Отправить таблицу"))
                        }
                    }) { Icon(Icons.Default.Share, contentDescription = "Экспорт в Excel") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Добавить привод")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { vm.query.value = it },
                label = { Text("Поиск: ФИО, суд, дело, адрес") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter == null,
                        onClick = { vm.statusFilter.value = null },
                        label = { Text("Все") }
                    )
                }
                items(Status.entries.toList()) { s ->
                    FilterChip(
                        selected = filter == s,
                        onClick = { vm.statusFilter.value = if (filter == s) null else s },
                        label = { Text(s.label) }
                    )
                }
            }
            if (items.isEmpty()) {
                Text(
                    "Записей нет. Нажмите «+», чтобы добавить привод.",
                    modifier = Modifier.padding(24.dp)
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.id }) { p -> PrivodCard(p) { onOpen(p) } }
            }
        }
    }
}

@Composable
fun PrivodCard(p: Privod, onClick: () -> Unit) {
    val status = Status.from(p.status)
    val today = System.currentTimeMillis()
    val overdue = status.isOpen && p.hearingDate != null && p.hearingDate < today - 86_400_000L

    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(p.fio, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    status.label,
                    color = when (status) {
                        Status.DONE -> Color(0xFF2E7D32)
                        Status.FAILED -> Color(0xFFC62828)
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }
            val meta = listOf(p.court, p.caseNumber).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotEmpty()) Text(meta)
            if (p.address.isNotBlank()) Text(p.address, style = MaterialTheme.typography.bodySmall)
            Text(
                "Получен: ${formatDate(p.receivedDate)}" +
                    (p.hearingDate?.let { "  ·  Заседание: ${formatDate(it)}" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = if (overdue) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (overdue) {
                Text("Срок заседания прошёл", color = Color(0xFFC62828),
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    initial: Privod?,
    onSave: (Privod) -> Unit,
    onDelete: (Privod) -> Unit,
    onBack: () -> Unit
) {
    var fio by rememberSaveable { mutableStateOf(initial?.fio ?: "") }
    var court by rememberSaveable { mutableStateOf(initial?.court ?: "") }
    var caseNumber by rememberSaveable { mutableStateOf(initial?.caseNumber ?: "") }
    var address by rememberSaveable { mutableStateOf(initial?.address ?: "") }
    var received by rememberSaveable {
        mutableStateOf(formatDate(initial?.receivedDate ?: System.currentTimeMillis()))
    }
    var hearing by rememberSaveable {
        mutableStateOf(initial?.hearingDate?.let(::formatDate) ?: "")
    }
    var status by rememberSaveable { mutableStateOf(initial?.status ?: Status.RECEIVED.name) }
    var note by rememberSaveable { mutableStateOf(initial?.note ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val receivedMs = parseDate(received)
    val hearingMs = if (hearing.isBlank()) null else parseDate(hearing)
    val hearingOk = hearing.isBlank() || hearingMs != null
    val canSave = fio.isNotBlank() && receivedMs != null && hearingOk

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial == null) "Новый привод" else "Привод") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (initial != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить")
                        }
                    }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(fio, { fio = it }, label = { Text("ФИО привозимого *") },
                isError = fio.isBlank(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(court, { court = it }, label = { Text("Суд / судебный участок") },
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(caseNumber, { caseNumber = it }, label = { Text("Номер дела") },
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text("Адрес") },
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(received, { received = it },
                label = { Text("Дата получения (дд.мм.гггг)") },
                isError = receivedMs == null, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hearing, { hearing = it },
                label = { Text("Дата заседания (дд.мм.гггг)") },
                isError = !hearingOk, singleLine = true,
                modifier = Modifier.fillMaxWidth())

            Text("Статус", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Status.entries.toList()) { s ->
                    FilterChip(
                        selected = status == s.name,
                        onClick = { status = s.name },
                        label = { Text(s.label) }
                    )
                }
            }

            OutlinedTextField(note, { note = it }, label = { Text("Примечание") },
                minLines = 3, modifier = Modifier.fillMaxWidth())

            Button(
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onSave(
                        Privod(
                            id = initial?.id ?: 0,
                            fio = fio.trim(),
                            court = court.trim(),
                            caseNumber = caseNumber.trim(),
                            address = address.trim(),
                            receivedDate = receivedMs!!,
                            hearingDate = hearingMs,
                            status = status,
                            note = note.trim()
                        )
                    )
                }
            ) { Text("Сохранить") }
        }
    }

    if (confirmDelete && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить запись?") },
            text = { Text(initial.fio) },
            confirmButton = {
                TextButton(onClick = { onDelete(initial) }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            }
        )
    }
}
