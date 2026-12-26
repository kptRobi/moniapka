package pl.moniapka.planer

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import pl.moniapka.engine.Category
import pl.moniapka.engine.ItemKind
import pl.moniapka.engine.Medication
import pl.moniapka.engine.PlanItem
import pl.moniapka.engine.formatMinute
import pl.moniapka.engine.hm
import pl.moniapka.engine.medicationsFor
import pl.moniapka.planer.data.DayData

class MainActivity : ComponentActivity() {
    private val vm: TodayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val day by vm.day.collectAsStateWithLifecycle()
                val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
                val data = day
                var aiEnabled by remember { mutableStateOf(AppModules.llmConfig(this@MainActivity) != null) }
                val translator = remember(aiEnabled) { AppModules.translator(this@MainActivity) }
                var shot by remember { mutableStateOf<ByteArray?>(null) }
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                    // Obraz czytamy do pamięci i nigdzie nie zapisujemy; limit chroni przed ogromnymi plikami.
                    shot = uri?.let { u ->
                        contentResolver.openInputStream(u)?.use { it.readBytes() }?.takeIf { it.size <= 20_000_000 }
                    }
                }
                val screen = remember(aiEnabled, shot) {
                    pl.moniapka.planer.screen.ScreenInput(
                        shot, { picker.launch("image/*") }, { shot = null },
                        AppModules.recognizerFactory(), AppModules.imageTranslator(this@MainActivity),
                    )
                }
                if (data != null) {
                    AppScreen(
                        data = data,
                        translator = translator,
                        screen = screen,
                        aiEnabled = aiEnabled,
                        onSaveAiKey = { cfg ->
                            val store = AppModules.secrets(this@MainActivity)
                            if (cfg == null) store.clear() else store.put(cfg.encode())
                            aiEnabled = cfg != null
                        },
                        exactAlarmsAllowed = vm.canScheduleExact(),
                        onDone = vm::setDone,
                        onSaveMedication = {
                            if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            vm.saveMedication(it)
                        },
                        onDeleteMedication = vm::deleteMedication,
                        onPropose = vm::propose,
                        onApprove = vm::approve,
                        onReject = vm::reject,
                        newMedicationId = vm::newMedicationId,
                        onAllowExactAlarms = {
                            if (Build.VERSION.SDK_INT >= 31) {
                                startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")),
                                )
                            }
                        },
                        today = vm.today,
                    )
                }
            }
        }
    }
}

@Composable
private fun AiSettingsDialog(
    enabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (pl.moniapka.planer.llm.LlmConfig?) -> Unit,
) {
    var provider by remember { mutableStateOf(pl.moniapka.planer.llm.LlmProvider.GEMINI) }
    var model by remember { mutableStateOf(provider.defaultModel) }
    var key by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tryb zaawansowany: własny model AI") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Domyślnie wszystko dzieje się na telefonie. Po wpisaniu własnego klucza wysyłamy do wybranego dostawcy " +
                        "tylko wpisany tekst, w którym nazwy leków i wizyt są zastąpione znacznikami (np. LEK_1). " +
                        "Zdjęć i ekranów nie wysyłamy. Warunki dostawcy (np. wykorzystanie danych przy darmowym kluczu) " +
                        "sprawdź u niego.",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pl.moniapka.planer.llm.LlmProvider.entries.forEach { p ->
                        FilterChip(
                            p == provider, { provider = p; model = p.defaultModel }, { Text(p.label) },
                            Modifier.testTag("ai-provider-${p.name}"),
                        )
                    }
                }
                OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth().testTag("ai-model"), label = { Text("Model") }, singleLine = true)
                OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth().testTag("ai-key"), label = { Text("Klucz API") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(consent, { consent = it }, Modifier.testTag("ai-consent"))
                    Text("Rozumiem i zgadzam się na wysyłanie takiego tekstu do wybranego dostawcy")
                }
            }
        },
        confirmButton = {
            TextButton(
                { onSave(pl.moniapka.planer.llm.LlmConfig(provider, key.trim(), model.trim().ifBlank { provider.defaultModel })) },
                Modifier.testTag("ai-save"), enabled = consent && key.isNotBlank(),
            ) { Text("Włącz") }
        },
        dismissButton = {
            if (enabled) TextButton({ onSave(null) }, Modifier.testTag("ai-off")) { Text("Wyłącz i usuń klucz") }
            else TextButton(onDismiss) { Text("Anuluj") }
        },
    )
}

/** Dwie zakładki: Dziś i Tydzień. */
@Composable
fun AppScreen(
    data: DayData,
    today: java.time.LocalDate,
    exactAlarmsAllowed: Boolean = true,
    onDone: (String, Boolean) -> Unit = { _, _ -> },
    onSaveMedication: (Medication) -> Unit = {},
    onDeleteMedication: (Medication) -> Unit = {},
    newMedicationId: () -> String = { java.util.UUID.randomUUID().toString() },
    onAllowExactAlarms: () -> Unit = {},
    onPropose: (List<pl.moniapka.engine.Change>) -> Unit = {},
    onApprove: (String, Set<String>) -> Unit = { _, _ -> },
    onReject: (String) -> Unit = {},
    translator: pl.moniapka.engine.TextTranslator = remember { pl.moniapka.engine.RuleTranslator() },
    aiEnabled: Boolean = false,
    onSaveAiKey: (pl.moniapka.planer.llm.LlmConfig?) -> Unit = {},
    screen: pl.moniapka.planer.screen.ScreenInput? = null,
) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        androidx.compose.material3.TabRow(tab) {
            androidx.compose.material3.Tab(tab == 0, { tab = 0 }, Modifier.testTag("tab-today")) { Text("Dziś", Modifier.padding(12.dp)) }
            androidx.compose.material3.Tab(tab == 1, { tab = 1 }, Modifier.testTag("tab-week")) { Text("Tydzień", Modifier.padding(12.dp)) }
        }
        Box(Modifier.weight(1f)) {
            if (tab == 0) {
                TodayScreen(
                    data, today, exactAlarmsAllowed, onDone, onSaveMedication, onDeleteMedication,
                    newMedicationId, onAllowExactAlarms, onPropose, onApprove, onReject, translator, aiEnabled, onSaveAiKey, screen,
                )
            } else {
                WeekScreen(data, today, onPropose, newMedicationId)
            }
        }
    }
}

@Composable
fun WeekScreen(
    data: DayData,
    today: java.time.LocalDate,
    onPropose: (List<pl.moniapka.engine.Change>) -> Unit = {},
    newId: () -> String = { java.util.UUID.randomUUID().toString() },
) {
    var wizard by remember { mutableStateOf(false) }
    val days = remember(data) { (0L..6L).map { data.plan.weekStart.plusDays(it) } }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Button({ wizard = true }, Modifier.testTag("plan-week")) { Text("Zaplanuj tydzień") } }
        items(days, key = { it.toString() }) { d ->
            val rows = data.plan.forDay(d)
            Column(Modifier.testTag("week-day-$d")) {
                val name = d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("pl"))
                Text(
                    "${name.replaceFirstChar { it.uppercase() }} ${d.dayOfMonth}.${d.monthValue}" + if (d == today) " (dziś)" else "",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (rows.isEmpty()) Text("Wolny dzień")
                rows.forEach { Text("${formatMinute(it.start)}–${formatMinute(it.end)}  ${it.title}") }
            }
        }
    }
    if (wizard) {
        var shopping by remember { mutableStateOf(setOf<java.time.DayOfWeek>()) }
        var cooking by remember { mutableStateOf(setOf<java.time.DayOfWeek>()) }
        AlertDialog(
            onDismissRequest = { wizard = false },
            title = { Text("Zaplanuj tydzień") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dni zakupów")
                    DayChips("shop", shopping) { shopping = it }
                    Text("Dni gotowania")
                    DayChips("cook", cooking) { cooking = it }
                    Text("Resztę (cele, sprzątanie) ułoży planer. Dostaniesz propozycję do zatwierdzenia.")
                }
            },
            confirmButton = {
                TextButton({
                    val changes = pl.moniapka.engine.weekWizardChanges(data.plan.weekStart, shopping, cooking, newId)
                    if (changes.isNotEmpty()) onPropose(changes)
                    wizard = false
                }, Modifier.testTag("wizard-save")) { Text("Zaproponuj") }
            },
            dismissButton = { TextButton({ wizard = false }) { Text("Anuluj") } },
        )
    }
}

@Composable
private fun DayChips(prefix: String, selected: Set<java.time.DayOfWeek>, onChange: (Set<java.time.DayOfWeek>) -> Unit) {
    java.time.DayOfWeek.entries.chunked(4).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { d ->
                FilterChip(
                    d in selected, { onChange(if (d in selected) selected - d else selected + d) },
                    { Text(d.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale("pl"))) },
                    Modifier.testTag("$prefix-${d.value}"),
                )
            }
        }
    }
}

fun doneKey(item: PlanItem) = "${item.sourceId}-${item.start}"
fun doneKey(med: Medication) = "med:${med.id}"

@Composable
fun TodayScreen(
    data: DayData,
    today: java.time.LocalDate,
    exactAlarmsAllowed: Boolean = true,
    onDone: (String, Boolean) -> Unit = { _, _ -> },
    onSaveMedication: (Medication) -> Unit = {},
    onDeleteMedication: (Medication) -> Unit = {},
    newMedicationId: () -> String = { java.util.UUID.randomUUID().toString() },
    onAllowExactAlarms: () -> Unit = {},
    onPropose: (List<pl.moniapka.engine.Change>) -> Unit = {},
    onApprove: (String, Set<String>) -> Unit = { _, _ -> },
    onReject: (String) -> Unit = {},
    translator: pl.moniapka.engine.TextTranslator = remember { pl.moniapka.engine.RuleTranslator() },
    aiEnabled: Boolean = false,
    onSaveAiKey: (pl.moniapka.planer.llm.LlmConfig?) -> Unit = {},
    screen: pl.moniapka.planer.screen.ScreenInput? = null,
) {
    val items = remember(data, today) { data.plan.forDay(today) }
    val meds = remember(data, today) { medicationsFor(today, data.medications) }
    var showAdd by remember { mutableStateOf(false) }
    var showAddEvent by remember { mutableStateOf(false) }
    var editingMed by remember { mutableStateOf<Medication?>(null) }
    var editing by remember { mutableStateOf<PlanItem?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Dziś", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("title")) }
        if (!exactAlarmsAllowed) {
            item {
                Column(Modifier.testTag("exact-warning")) {
                    Text("Przypomnienia o lekach mogą się spóźniać: brak zgody na dokładne alarmy.")
                    TextButton(onAllowExactAlarms) { Text("Zezwól w ustawieniach") }
                }
            }
        }
        item {
            var text by remember { mutableStateOf("") }
            var problem by remember { mutableStateOf<String?>(null) }
            var busy by remember { mutableStateOf(false) }
            var showAi by remember { mutableStateOf(false) }
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    text, { text = it; problem = null }, Modifier.fillMaxWidth().testTag("nl-input"),
                    label = { Text("Napisz, co dodać (np. jutro o 15 wizyta u dentysty)") },
                    isError = problem != null, supportingText = { problem?.let { Text(it, Modifier.testTag("nl-problem")) } },
                )
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Button(
                        {
                            val input = text
                            val redactor = pl.moniapka.engine.redactorFor(data.medications, data.state.events, data.state.weekly)
                            busy = true
                            scope.launch {
                                val r = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    translator.translate(input, today, redactor) { java.util.UUID.randomUUID().toString() }
                                }
                                busy = false
                                if (r.changes.isEmpty()) problem = r.problem else { onPropose(r.changes); text = ""; problem = r.problem }
                            }
                        },
                        Modifier.testTag("nl-send"), enabled = !busy,
                    ) { Text(if (busy) "Myślę…" else "Zaproponuj zmiany") }
                    if (screen != null) TextButton({ screen.onPick() }, Modifier.testTag("pick-screenshot")) { Text("Zrzut ekranu") }
                    TextButton({ showAi = true }, Modifier.testTag("ai-settings")) { Text(if (aiEnabled) "AI: włączone" else "AI: wyłączone") }
                }
                if (aiEnabled) {
                    Text(
                        "Uwaga: AI włączone. Tekst wpisany powyżej, także nazwa leku, trafia do chmury wybranego dostawcy. " +
                            "Aby nic nie wychodziło z telefonu, użyj przycisku „Dodaj lek (offline, bez AI)”.",
                        Modifier.testTag("cloud-notice"), style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (screen != null && screen.image != null) {
                    pl.moniapka.planer.screen.ScreenshotDialog(
                        screen, screen.image, today,
                        pl.moniapka.engine.redactorFor(data.medications, data.state.events, data.state.weekly),
                        if (aiEnabled) translator else null, onPropose,
                    )
                }
                if (showAi) AiSettingsDialog(aiEnabled, { showAi = false }) { onSaveAiKey(it); showAi = false }
            }
        }
        item {
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ showAddEvent = true }, Modifier.testTag("add-event")) { Text("Dodaj wydarzenie") }
                Button({ showAdd = true }, Modifier.testTag("add-med")) { Text("Dodaj lek (offline, bez AI)") }
            }
        }
        items(data.proposals, key = { it.id }) { p ->
            ProposalCard(p, data.state, onApprove, onReject)
        }
        if (meds.isNotEmpty()) {
            item { Text("Leki i suplementy", style = MaterialTheme.typography.titleMedium) }
            items(meds, key = { it.id }) { med ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        doneKey(med) in data.done, { onDone(doneKey(med), it) },
                        Modifier.testTag("check-${med.id}"),
                    )
                    Text("${formatMinute(med.time)}  ${med.name}", Modifier.weight(1f))
                    TextButton({ editingMed = med }, Modifier.testTag("edit-med-${med.id}")) { Text("Edytuj") }
                    TextButton({ onDeleteMedication(med) }, Modifier.testTag("delete-${med.id}")) { Text("Usuń") }
                }
            }
        }
        item { Text("Plan", style = MaterialTheme.typography.titleMedium) }
        items(items, key = { doneKey(it) }) { item ->
            PlanRow(
                item, doneKey(item) in data.done, recurring = data.state.weekly.any { it.id == item.sourceId },
                onEdit = { editing = item },
            ) { onDone(doneKey(item), it) }
        }
    }
    if (showAddEvent) {
        AddEventDialog(
            today = today,
            onDismiss = { showAddEvent = false },
            onSave = { onPropose(listOf(it)); showAddEvent = false },
            newId = newMedicationId,
        )
    }
    editing?.let { item ->
        EditEventDialog(
            item, recurring = data.state.weekly.any { it.id == item.sourceId },
            onDismiss = { editing = null },
            onSave = { onPropose(it); editing = null },
            newId = newMedicationId,
        )
    }
    if (showAdd) {
        AddMedicationDialog(
            initial = null,
            onDismiss = { showAdd = false },
            onSave = { name, time, days, category ->
                onSaveMedication(Medication(newMedicationId(), name, category, time, days))
                showAdd = false
            },
        )
    }
    editingMed?.let { m ->
        AddMedicationDialog(
            initial = m,
            onDismiss = { editingMed = null },
            onSave = { name, time, days, category ->
                onSaveMedication(m.copy(name = name, time = time, days = days, category = category))
                editingMed = null
            },
        )
    }
}

@Composable
private fun PlanRow(
    item: PlanItem,
    checked: Boolean,
    recurring: Boolean,
    onEdit: () -> Unit,
    onChecked: (Boolean) -> Unit,
) {
    val editable = item.kind == ItemKind.FIXED
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = if (editable) Modifier.testTag("edit-${item.sourceId}").clickable(onClick = onEdit) else Modifier,
    ) {
        if (item.kind == ItemKind.FIXED) {
            Spacer(Modifier.width(48.dp))
        } else {
            Checkbox(checked, onChecked, Modifier.testTag("check-${item.sourceId}"))
        }
        Text("${formatMinute(item.start)}–${formatMinute(item.end)}  ${item.title}" + if (recurring) " ⟳" else "", Modifier.weight(1f))
        if (editable) TextButton(onEdit, Modifier.testTag("edit-btn-${item.sourceId}")) { Text("Edytuj") }
    }
}

/** Parsuje datę RRRR-MM-DD; null dla błędnej. */
fun parseDate(text: String): java.time.LocalDate? = try { java.time.LocalDate.parse(text.trim()) } catch (e: Exception) { null }

private fun dayNameShort(d: DayOfWeek) = d.getDisplayName(TextStyle.SHORT, Locale("pl"))

/**
 * Wybór dnia: pole z datą (RRRR-MM-DD) i skróty na najbliższe 14 dni (dwa tygodnie od [from]).
 * Chipy są w wierszach po 4, bo FlowRow nie działa w AlertDialog.
 */
@Composable
private fun DatePicker(from: java.time.LocalDate, value: String, onChange: (String) -> Unit, tag: String) {
    val chosen = parseDate(value)
    OutlinedTextField(
        value, onChange, label = { Text("Data (RRRR-MM-DD)") }, isError = chosen == null,
        singleLine = true, modifier = Modifier.testTag(tag),
    )
    (0L..13L).map { from.plusDays(it) }.chunked(4).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.forEach { d ->
                FilterChip(
                    chosen == d, { onChange(d.toString()) },
                    { Text("${dayNameShort(d.dayOfWeek)} ${d.dayOfMonth}.${d.monthValue}") },
                    Modifier.testTag("$tag-$d"),
                )
            }
        }
    }
}

/** Parsuje „8:30" lub „08:30"; zwraca null dla błędnej godziny. */
fun parseTime(text: String): Int? {
    val parts = text.trim().split(':')
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    return if (h in 0..23 && m in 0..59) hm(h, m) else null
}

@Composable
private fun AddMedicationDialog(
    initial: Medication?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Set<DayOfWeek>, Category) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var time by remember { mutableStateOf(initial?.let { formatMinute(it.time) } ?: "08:00") }
    var days by remember { mutableStateOf(initial?.days ?: DayOfWeek.entries.toSet()) }
    var supplement by remember { mutableStateOf(initial?.category == Category.SUPLEMENTY) }
    val parsed = parseTime(time)
    val valid = name.isNotBlank() && parsed != null && days.isNotEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nowy lek lub suplement" else "Edytuj lek lub suplement") },
        text = {
            Column(
                Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Nazwa") }, modifier = Modifier.testTag("med-name"))
                OutlinedTextField(
                    time, { time = it }, label = { Text("Godzina (GG:MM)") },
                    isError = parsed == null, modifier = Modifier.testTag("med-time"),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(supplement, { supplement = it }, Modifier.testTag("med-supplement"))
                    Text("To suplement (nie lek)")
                }
                // Dwa wiersze zamiast FlowRow: FlowRow nie działa w AlertDialog (brak pomiarów wewnętrznych).
                DayOfWeek.entries.chunked(4).forEach { rowDays ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowDays.forEach { d ->
                            FilterChip(
                                selected = d in days,
                                onClick = { days = if (d in days) days - d else days + d },
                                label = { Text(d.getDisplayName(TextStyle.SHORT, Locale("pl"))) },
                                modifier = Modifier.testTag("day-${d.value}"),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                { onSave(name.trim(), parsed!!, days, if (supplement) Category.SUPLEMENTY else Category.LEKI) },
                enabled = valid, modifier = Modifier.testTag("med-save"),
            ) { Text("Zapisz") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Anuluj") } },
    )
}

@Composable
fun ProposalCard(
    proposal: pl.moniapka.engine.Proposal,
    state: pl.moniapka.engine.PlannerState,
    onApprove: (String, Set<String>) -> Unit,
    onReject: (String) -> Unit,
) {
    var accepted by remember(proposal.id) { mutableStateOf(proposal.changes.map { it.id }.toSet()) }
    androidx.compose.material3.Card(Modifier.fillMaxWidth().testTag("proposal-${proposal.id}")) {
        Column(Modifier.padding(12.dp)) {
            Text("Propozycja: ${proposal.source}", style = MaterialTheme.typography.titleMedium)
            proposal.changes.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        c.id in accepted, { accepted = if (it) accepted + c.id else accepted - c.id },
                        Modifier.testTag("accept-${c.id}"),
                    )
                    Text(pl.moniapka.engine.describe(c, state))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ onApprove(proposal.id, accepted) }, Modifier.testTag("approve-${proposal.id}")) {
                    Text("Zatwierdź wybrane")
                }
                TextButton({ onReject(proposal.id) }, Modifier.testTag("reject-${proposal.id}")) { Text("Odrzuć") }
            }
        }
    }
}

@Composable
private fun AddEventDialog(
    today: java.time.LocalDate,
    onDismiss: () -> Unit,
    onSave: (pl.moniapka.engine.Change) -> Unit,
    newId: () -> String,
) {
    var title by remember { mutableStateOf("") }
    var start by remember { mutableStateOf("09:00") }
    var end by remember { mutableStateOf("10:00") }
    var weekly by remember { mutableStateOf(false) }
    var dateText by remember { mutableStateOf(today.toString()) }
    val date = parseDate(dateText)
    val s = parseTime(start)
    val e = parseTime(end)
    val valid = title.isNotBlank() && s != null && e != null && s < e && date != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nowe wydarzenie") },
        text = {
            Column(
                Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Nazwa") }, modifier = Modifier.testTag("ev-title"))
                DatePicker(today, dateText, { dateText = it }, "ev-date")
                OutlinedTextField(start, { start = it }, label = { Text("Od (GG:MM)") }, isError = s == null, modifier = Modifier.testTag("ev-start"))
                OutlinedTextField(end, { end = it }, label = { Text("Do (GG:MM)") }, isError = e == null || (s != null && s >= e), modifier = Modifier.testTag("ev-end"))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(weekly, { weekly = it }, Modifier.testTag("ev-weekly"))
                    Text(if (date != null) "Powtarzaj co tydzień (${dayNameShort(date.dayOfWeek)})" else "Powtarzaj co tydzień")
                }
            }
        },
        confirmButton = {
            TextButton(
                {
                    val id = "ev-" + newId()
                    onSave(
                        if (weekly) pl.moniapka.engine.Change.AddWeekly(
                            "chg-$id", pl.moniapka.engine.WeeklyEvent(id, title.trim(), Category.PRYWATNE, date!!.dayOfWeek, s!!, e!!),
                        ) else pl.moniapka.engine.Change.AddEvent(
                            "chg-$id", pl.moniapka.engine.FixedEvent(id, title.trim(), Category.PRYWATNE, date!!, s!!, e!!),
                        ),
                    )
                },
                enabled = valid, modifier = Modifier.testTag("ev-save"),
            ) { Text("Zaproponuj") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Anuluj") } },
    )
}

/** Edycja i usuwanie istniejącego wydarzenia; wynik to lista zmian do zatwierdzenia, nie zapis wprost. */
@Composable
private fun EditEventDialog(
    item: PlanItem,
    recurring: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<pl.moniapka.engine.Change>) -> Unit,
    newId: () -> String,
) {
    var title by remember { mutableStateOf(item.title) }
    var start by remember { mutableStateOf(formatMinute(item.start)) }
    var end by remember { mutableStateOf(formatMinute(item.end)) }
    var dateText by remember { mutableStateOf(item.date.toString()) }
    val date = parseDate(dateText)
    val s = parseTime(start)
    val e = parseTime(end)
    val valid = title.isNotBlank() && s != null && e != null && s < e && date != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (recurring) "Edytuj (dotyczy każdego tygodnia)" else "Edytuj wydarzenie") },
        text = {
            Column(
                Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Nazwa") }, modifier = Modifier.testTag("edit-title"))
                DatePicker(item.date, dateText, { dateText = it }, "edit-date")
                if (recurring) Text("Dla zajęcia cyklicznego liczy się dzień tygodnia wybranej daty.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(start, { start = it }, label = { Text("Od (GG:MM)") }, isError = s == null, modifier = Modifier.testTag("edit-start"))
                OutlinedTextField(end, { end = it }, label = { Text("Do (GG:MM)") }, isError = e == null || (s != null && s >= e), modifier = Modifier.testTag("edit-end"))
            }
        },
        confirmButton = {
            TextButton(
                {
                    val changes = buildList<pl.moniapka.engine.Change> {
                        if (title.trim() != item.title) add(pl.moniapka.engine.Change.RenameEvent("chg-" + newId(), item.sourceId, title.trim()))
                        if (s != item.start || e != item.end || date != item.date) add(pl.moniapka.engine.Change.MoveEvent("chg-" + newId(), item.sourceId, date!!, s!!, e!!))
                    }
                    onSave(changes)
                },
                enabled = valid, modifier = Modifier.testTag("edit-save"),
            ) { Text("Zaproponuj zmianę") }
        },
        dismissButton = {
            Row {
                TextButton(
                    { onSave(listOf(pl.moniapka.engine.Change.RemoveEvent("chg-" + newId(), item.sourceId))) },
                    modifier = Modifier.testTag("edit-delete"),
                ) { Text("Usuń") }
                TextButton(onDismiss) { Text("Anuluj") }
            }
        },
    )
}
