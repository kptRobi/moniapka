package pl.moniapka.planer.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pl.moniapka.planer.AppModules

/** Alarmy znikają po restarcie telefonu (i zmianie strefy czasowej), więc planujemy je od nowa. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                rescheduleAll(context)
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        suspend fun rescheduleAll(context: Context) {
            val repo = AppModules.repository(context)
            AppModules.reminders(context).rescheduleAll(repo.allMedications())
        }
    }
}
