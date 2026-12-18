package ru.privody.app

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.privody.app.data.AppDatabase
import ru.privody.app.data.Privod
import ru.privody.app.data.Status
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

fun formatDate(ms: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale("ru")).format(ms)

/** Возвращает null, если дата записана неверно. Формат: дд.мм.гггг */
fun parseDate(text: String): Long? = runCatching {
    SimpleDateFormat("dd.MM.yyyy", Locale("ru")).apply { isLenient = false }
        .parse(text.trim())?.time
}.getOrNull()

class PrivodViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()

    val query = MutableStateFlow("")
    val statusFilter = MutableStateFlow<Status?>(null)

    val items: StateFlow<List<Privod>> = combine(
        dao.observeAll(), query, statusFilter
    ) { list, q, filter ->
        list.filter { p ->
            (filter == null || p.status == filter.name) &&
                (q.isBlank() || listOf(p.fio, p.court, p.caseNumber, p.address)
                    .any { it.contains(q.trim(), ignoreCase = true) })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(p: Privod) {
        viewModelScope.launch { dao.upsert(p) }
    }

    fun delete(p: Privod) {
        viewModelScope.launch { dao.delete(p) }
    }

    /** Выгружает все записи в CSV (открывается в Excel) и возвращает Uri для отправки. */
    suspend fun exportCsv(): Uri = withContext(Dispatchers.IO) {
        val ctx = getApplication<Application>()
        val rows = dao.getAll()
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "privody.csv")

        fun esc(s: String) = "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\""

        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF") // BOM, чтобы Excel правильно прочитал кириллицу
            w.write("№;Дата получения;ФИО;Суд;Дело;Адрес;Дата заседания;Статус;Примечание\n")
            rows.forEachIndexed { i, p ->
                w.write(
                    listOf(
                        (i + 1).toString(),
                        formatDate(p.receivedDate),
                        esc(p.fio),
                        esc(p.court),
                        esc(p.caseNumber),
                        esc(p.address),
                        p.hearingDate?.let(::formatDate) ?: "",
                        Status.from(p.status).label,
                        esc(p.note)
                    ).joinToString(";") + "\n"
                )
            }
        }
        FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    }
}
