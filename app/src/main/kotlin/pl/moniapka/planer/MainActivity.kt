package pl.moniapka.planer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import pl.moniapka.engine.ItemKind
import pl.moniapka.engine.PlanItem
import pl.moniapka.engine.formatMinute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.create(applicationContext).completionDao()
        setContent { MaterialTheme { TodayRoute(LocalDate.now(), dao) } }
    }
}

/** Łączy ekran z bazą: odhaczenia przeżywają restart aplikacji. */
@Composable
fun TodayRoute(today: LocalDate, dao: CompletionDao) {
    val keys by dao.observeKeys().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    TodayScreen(today, keys.toSet()) { key, checked ->
        scope.launch { if (checked) dao.insert(CompletionEntity(key)) else dao.delete(key) }
    }
}

fun completionKey(today: LocalDate, item: PlanItem) = "$today|${item.sourceId}|${item.start}"

@Composable
fun TodayScreen(today: LocalDate, doneKeys: Set<String>, onToggle: (String, Boolean) -> Unit) {
    val items = remember(today) { SampleData.plan(today).forDay(today) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Dziś", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("title")) }
        items(items, key = { "${it.sourceId}-${it.start}" }) { item ->
            PlanRow(item, completionKey(today, item) in doneKeys) { onToggle(completionKey(today, item), it) }
        }
    }
}

@Composable
private fun PlanRow(item: PlanItem, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (item.kind == ItemKind.FIXED) {
            Spacer(Modifier.width(48.dp))
        } else {
            Checkbox(checked, onChecked, Modifier.testTag("check-${item.sourceId}"))
        }
        Text("${formatMinute(item.start)}–${formatMinute(item.end)}  ${item.title}")
    }
}
