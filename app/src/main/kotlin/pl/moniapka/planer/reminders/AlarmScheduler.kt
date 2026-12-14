package pl.moniapka.planer.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime
import java.time.ZoneId
import pl.moniapka.engine.Medication
import pl.moniapka.engine.MedicationReminders

/** Planuje jeden alarm na lek: zawsze na najbliższą dawkę; po odpaleniu odbiornik planuje następną. */
class AlarmScheduler(private val context: Context) : MedicationReminders {
    private val alarms get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Od Androida 12 zgoda na dokładne alarmy może być wyłączona; wtedy alarm będzie przybliżony. */
    override fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    override fun schedule(med: Medication) = schedule(med, LocalDateTime.now())

    fun schedule(med: Medication, now: LocalDateTime) {
        val next = med.nextDose(now)
        if (next == null) {
            cancel(med.id)
            return
        }
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = pendingIntent(med.id, med.name)
        if (canScheduleExact()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    override fun cancel(medId: String) {
        alarms.cancel(pendingIntent(medId, ""))
    }

    override fun rescheduleAll(meds: List<Medication>) = rescheduleAll(meds, LocalDateTime.now())

    fun rescheduleAll(meds: List<Medication>, now: LocalDateTime) = meds.forEach { schedule(it, now) }

    private fun pendingIntent(medId: String, name: String): PendingIntent {
        val intent = Intent(context, MedicationReceiver::class.java)
            .setAction(MedicationReceiver.ACTION)
            .putExtra(MedicationReceiver.EXTRA_ID, medId)
            .putExtra(MedicationReceiver.EXTRA_NAME, name)
        return PendingIntent.getBroadcast(
            context, medId.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
