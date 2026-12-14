package pl.moniapka.planer.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate
import pl.moniapka.engine.Category
import pl.moniapka.engine.Chore
import pl.moniapka.engine.ChoreSchedule
import pl.moniapka.engine.FixedEvent
import pl.moniapka.engine.Goal
import pl.moniapka.engine.Medication
import pl.moniapka.engine.WeeklyEvent

@Entity(tableName = "fixed_event")
data class FixedEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val date: String,
    val start: Int,
    val end: Int,
) {
    fun toModel() = FixedEvent(id, title, Category.valueOf(category), LocalDate.parse(date), start, end)
}

fun FixedEvent.toEntity() = FixedEventEntity(id, title, category.name, date.toString(), start, end)

@Entity(tableName = "goal")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val sessionsPerWeek: Int,
    val targetMinutes: Int,
    val minMinutes: Int,
) {
    fun toModel() = Goal(id, title, Category.valueOf(category), sessionsPerWeek, targetMinutes, minMinutes)
}

fun Goal.toEntity() = GoalEntity(id, title, category.name, sessionsPerWeek, targetMinutes, minMinutes)

/** Harmonogram obowiązku w płaskiej postaci: DAILY, EVERY_N (minGap/maxGap) albo DATES (daty po przecinku). */
@Entity(tableName = "chore")
data class ChoreEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val minutes: Int,
    val scheduleType: String,
    val minGapDays: Int = 0,
    val maxGapDays: Int = 0,
    val dates: String = "",
) {
    fun toModel(): Chore {
        val schedule = when (scheduleType) {
            "DAILY" -> ChoreSchedule.Daily
            "EVERY_N" -> ChoreSchedule.EveryNDays(minGapDays, maxGapDays)
            "DATES" -> ChoreSchedule.OnDates(
                dates.split(',').filter { it.isNotBlank() }.map(LocalDate::parse).toSet(),
            )
            else -> error("Nieznany harmonogram: $scheduleType")
        }
        return Chore(id, title, Category.valueOf(category), minutes, schedule)
    }
}

fun Chore.toEntity(): ChoreEntity = when (val s = schedule) {
    is ChoreSchedule.Daily -> ChoreEntity(id, title, category.name, minutes, "DAILY")
    is ChoreSchedule.EveryNDays ->
        ChoreEntity(id, title, category.name, minutes, "EVERY_N", s.minGapDays, s.maxGapDays)
    is ChoreSchedule.OnDates ->
        ChoreEntity(id, title, category.name, minutes, "DATES", dates = s.dates.sorted().joinToString(","))
}

/** Dni tygodnia jako maska bitowa: bit 0 = poniedziałek ... bit 6 = niedziela. */
@Entity(tableName = "medication")
data class MedicationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val time: Int,
    val daysMask: Int,
    val enabled: Boolean,
) {
    fun toModel() = Medication(id, name, Category.valueOf(category), time, daysFromMask(daysMask), enabled)
}

fun Medication.toEntity() = MedicationEntity(id, name, category.name, time, daysToMask(days), enabled)

fun daysToMask(days: Set<DayOfWeek>): Int = days.fold(0) { acc, d -> acc or (1 shl (d.value - 1)) }

fun daysFromMask(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

/** Odhaczenie pozycji planu lub dawki w danym dniu; [key] to np. "sprzatanie-540" albo "med:id". */
@Entity(tableName = "completion", primaryKeys = ["key", "date"])
data class CompletionEntity(val key: String, val date: String)

@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val name: String, val value: String)

@Entity(tableName = "weekly_event")
data class WeeklyEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val day: Int,
    val start: Int,
    val end: Int,
) {
    fun toModel() = WeeklyEvent(id, title, Category.valueOf(category), DayOfWeek.of(day), start, end)
}

fun WeeklyEvent.toEntity() = WeeklyEventEntity(id, title, category.name, day.value, start, end)
