package pl.moniapka.planer

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import pl.moniapka.engine.Category
import pl.moniapka.engine.Medication
import pl.moniapka.engine.hm
import pl.moniapka.planer.data.PlannerDatabase
import pl.moniapka.planer.data.PlannerRepository
import pl.moniapka.planer.reminders.AlarmScheduler
import pl.moniapka.planer.reminders.BootReceiver
import pl.moniapka.planer.reminders.MedicationReceiver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderTest {
    private val ctx: Application = ApplicationProvider.getApplicationContext()
    private val alarmManager get() = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val monday8 = LocalDateTime.of(2026, 12, 14, 7, 0)
    private val med = Medication("m1", "Lek", Category.LEKI, hm(8), setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))

    @org.junit.Before fun inMemoryDb() {
        AppModules.resetDatabaseForTests()
        AppModules.databaseFactory = {
            androidx.room.Room.inMemoryDatabaseBuilder(it, PlannerDatabase::class.java).allowMainThreadQueries().build()
        }
    }

    @org.junit.After fun closeDb() = AppModules.resetDatabaseForTests()

    private fun millis(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test fun planujeAlarmNaNajblizszaDawke() {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        AlarmScheduler(ctx).schedule(med, monday8)
        val alarm = shadowOf(alarmManager).nextScheduledAlarm
        assertNotNull(alarm)
        assertEquals(millis(LocalDateTime.of(2026, 12, 14, 8, 0)), alarm!!.triggerAtMs)
    }

    @Test fun poGodzinieDawkiAlarmPrzechodziNaNastepnyDzien() {
        AlarmScheduler(ctx).schedule(med, LocalDateTime.of(2026, 12, 14, 9, 0))
        assertEquals(
            millis(LocalDateTime.of(2026, 12, 17, 8, 0)),
            shadowOf(alarmManager).nextScheduledAlarm!!.triggerAtMs,
        )
    }

    @Test fun bezZgodyNaDokladneAlarmyUzywaPrzyblizonego() {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val scheduler = AlarmScheduler(ctx)
        assertEquals(false, scheduler.canScheduleExact())
        scheduler.schedule(med, monday8)
        assertNotNull(shadowOf(alarmManager).nextScheduledAlarm) // nadal coś zaplanowane
    }

    @Test fun wylaczenieLekuAnulujeAlarm() {
        val scheduler = AlarmScheduler(ctx)
        scheduler.schedule(med, monday8)
        scheduler.schedule(med.copy(enabled = false), monday8)
        assertNull(shadowOf(alarmManager).nextScheduledAlarm)
    }

    @Test fun usuniecieLekuAnulujeAlarm() {
        val scheduler = AlarmScheduler(ctx)
        scheduler.schedule(med, monday8)
        scheduler.cancel(med.id)
        assertNull(shadowOf(alarmManager).nextScheduledAlarm)
    }

    @Test fun odbiornikPokazujePowiadomienie() {
        shadowOf(ctx).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val intent = Intent(MedicationReceiver.ACTION)
            .putExtra(MedicationReceiver.EXTRA_ID, "m1").putExtra(MedicationReceiver.EXTRA_NAME, "Lek")
        MedicationReceiver().onReceive(ctx, intent)
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shown = shadowOf(nm).allNotifications
        assertEquals(1, shown.size)
        assertEquals("Czas na: Lek", shown[0].extras.getString("android.title"))
    }

    @Test fun poRestarcieAlarmyWracaja() = runBlocking {
        val repo = AppModules.repository(ctx)
        repo.saveMedication(med)
        BootReceiver.rescheduleAll(ctx)
        assertNotNull(shadowOf(alarmManager).nextScheduledAlarm)
    }
}
