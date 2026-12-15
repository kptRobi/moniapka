package pl.moniapka.planer.screen

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.moniapka.engine.Change
import pl.moniapka.engine.ImageTranslator
import pl.moniapka.engine.LineTranslator
import pl.moniapka.engine.Redactor
import pl.moniapka.engine.RuleTranslator
import pl.moniapka.engine.TextRecognizer
import pl.moniapka.engine.TextTranslator

/** Wszystko, czego okno zrzutu potrzebuje; obraz żyje tylko w pamięci i znika po zamknięciu okna. */
class ScreenInput(
    val image: ByteArray?,
    val onPick: () -> Unit,
    val onClear: () -> Unit,
    val recognizer: TextRecognizer,
    /** Null, gdy użytkownik nie włączył własnego dostawcy: wtedy ścieżka chmurowa w ogóle się nie pokazuje. */
    val imageTranslator: ImageTranslator?,
)

private enum class Path { OFFLINE, CLOUD }

@Composable
fun ScreenshotDialog(
    input: ScreenInput,
    image: ByteArray,
    today: LocalDate,
    redactor: Redactor,
    aiTranslator: TextTranslator?,
    onPropose: (List<Change>) -> Unit,
) {
    val bitmap = remember(image) { Images.decode(image) }
    var path by remember { mutableStateOf(Path.OFFLINE) }
    var text by remember { mutableStateOf<String?>(null) } // null = OCR jeszcze trwa
    var problem by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var rects by remember { mutableStateOf(listOf<Blackout>()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(image) {
        text = withContext(Dispatchers.Default) { runCatching { input.recognizer.recognize(image) }.getOrDefault("") }
        if (text.isNullOrBlank()) problem = "Nie udało się odczytać tekstu ze zrzutu. Dodaj wydarzenia ręcznie."
    }

    fun finish(changes: List<Change>, p: String?) {
        busy = false
        if (changes.isEmpty()) { problem = p; return }
        onPropose(changes)
        input.onClear()
    }

    AlertDialog(
        onDismissRequest = input.onClear,
        title = { Text("Zrzut ekranu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Zrzut nie jest nigdzie zapisywany: istnieje tylko, dopóki to okno jest otwarte.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(path == Path.OFFLINE, { path = Path.OFFLINE; problem = null }, { Text("Offline (na telefonie)") }, Modifier.testTag("shot-offline"))
                    if (input.imageTranslator != null) {
                        FilterChip(path == Path.CLOUD, { path = Path.CLOUD; problem = null }, { Text("Chmura (AI)") }, Modifier.testTag("shot-cloud"))
                    }
                }
                if (path == Path.OFFLINE) {
                    Text("Tekst odczytujemy lokalnie. Nic nie wychodzi z telefonu. Popraw odczyt, jeśli trzeba.")
                    OutlinedTextField(
                        text ?: "Odczytuję…", { text = it; problem = null },
                        Modifier.fillMaxWidth().height(180.dp).testTag("shot-text"),
                        label = { Text("Odczytany tekst (jedna linia = jedno wydarzenie)") },
                        enabled = text != null,
                    )
                } else if (bitmap != null) {
                    Text(
                        "Uwaga: cały obraz zostanie wysłany do chmury wybranego dostawcy. Zrzut może zawierać dane osobowe " +
                            "i nazwy leków, których nie da się wykryć automatycznie. Zaczerń przeciągnięciem palca wszystko, " +
                            "co ma nie wyjść z telefonu.",
                        Modifier.testTag("shot-cloud-warning"), color = MaterialTheme.colorScheme.error,
                    )
                    BlackoutEditor(bitmap, rects) { rects = it }
                    TextButton({ rects = rects.dropLast(1) }, enabled = rects.isNotEmpty(), modifier = Modifier.testTag("shot-undo")) { Text("Cofnij ostatnie zaczernienie") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(consent, { consent = it }, Modifier.testTag("shot-consent"))
                        Text("Rozumiem i zgadzam się na wysłanie tego obrazu do chmury")
                    }
                }
                problem?.let { Text(it, Modifier.testTag("shot-problem"), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Row {
                if (path == Path.OFFLINE) {
                    if (aiTranslator != null) {
                        TextButton(
                            {
                                busy = true
                                val t = text.orEmpty()
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) { aiTranslator.translate(t, today, redactor) { java.util.UUID.randomUUID().toString() } }
                                    finish(r.changes, r.problem)
                                }
                            },
                            Modifier.testTag("shot-ai-text"), enabled = !busy && !text.isNullOrBlank(),
                        ) { Text("Przez AI (tekst do chmury)") }
                    }
                    TextButton(
                        {
                            busy = true
                            val t = text.orEmpty()
                            scope.launch {
                                val r = withContext(Dispatchers.Default) {
                                    LineTranslator(RuleTranslator()).translate(t, today, redactor) { java.util.UUID.randomUUID().toString() }
                                }
                                finish(r.changes, r.problem)
                            }
                        },
                        Modifier.testTag("shot-propose"), enabled = !busy && !text.isNullOrBlank(),
                    ) { Text("Zaproponuj") }
                } else {
                    TextButton(
                        {
                            val translator = input.imageTranslator ?: return@TextButton
                            val src = bitmap ?: return@TextButton
                            busy = true
                            scope.launch {
                                val r = withContext(Dispatchers.IO) {
                                    val bytes = Images.jpeg(Images.blackOut(src, rects))
                                    translator.translate(bytes, "image/jpeg", today, redactor) { java.util.UUID.randomUUID().toString() }
                                }
                                finish(r.changes, r.problem)
                            }
                        },
                        Modifier.testTag("shot-send"), enabled = consent && !busy && bitmap != null,
                    ) { Text(if (busy) "Wysyłam…" else "Wyślij do AI") }
                }
            }
        },
        dismissButton = { TextButton(input.onClear, Modifier.testTag("shot-cancel")) { Text("Anuluj") } },
    )
}

/** Podgląd obrazu, na którym palcem rysuje się czarne prostokąty (zapisywane w ułamkach rozmiaru obrazu). */
@Composable
private fun BlackoutEditor(bitmap: Bitmap, rects: List<Blackout>, onChange: (List<Blackout>) -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var drag by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    Box(
        Modifier.fillMaxWidth().clipToBounds().testTag("blackout-area")
            .onSizeChanged { size = it }
            .pointerInput(rects, size) {
                detectDragGestures(
                    onDragStart = { drag = it to it },
                    onDrag = { change, _ -> drag = drag?.let { d -> d.first to change.position } },
                    onDragEnd = {
                        drag?.let { (a, b) ->
                            if (size.width > 0 && size.height > 0) {
                                val l = (minOf(a.x, b.x) / size.width).coerceIn(0f, 1f)
                                val r = (maxOf(a.x, b.x) / size.width).coerceIn(0f, 1f)
                                val t = (minOf(a.y, b.y) / size.height).coerceIn(0f, 1f)
                                val bt = (maxOf(a.y, b.y) / size.height).coerceIn(0f, 1f)
                                if (r - l > 0.01f && bt - t > 0.005f) onChange(rects + Blackout(l, t, r, bt))
                            }
                        }
                        drag = null
                    },
                    onDragCancel = { drag = null },
                )
            },
    ) {
        Image(bitmap.asImageBitmap(), "Podgląd zrzutu", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
        Canvas(Modifier.matchParentSize()) {
            rects.forEach {
                drawRect(Color.Black, Offset(it.left * size.width, it.top * size.height), Size((it.right - it.left) * size.width, (it.bottom - it.top) * size.height))
            }
            drag?.let { (a, b) ->
                drawRect(Color.Black.copy(alpha = 0.6f), Offset(minOf(a.x, b.x), minOf(a.y, b.y)), Size(kotlin.math.abs(a.x - b.x), kotlin.math.abs(a.y - b.y)))
            }
        }
    }
}
