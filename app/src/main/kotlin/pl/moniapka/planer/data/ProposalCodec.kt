package pl.moniapka.planer.data

import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import pl.moniapka.engine.Change
import pl.moniapka.engine.Proposal

/** Zapis zmian propozycji jako JSON w jednej kolumnie; dzięki temu nowe rodzaje zmian nie wymagają migracji. */
object ProposalCodec {
    fun encode(changes: List<Change>): String = JSONArray().apply {
        changes.forEach { c ->
            put(
                JSONObject().apply {
                    put("id", c.id)
                    when (c) {
                        is Change.AddEvent -> {
                            put("t", "addEvent")
                            put("event", JSONObject(c.event.toEntity().let {
                                mapOf("id" to it.id, "title" to it.title, "category" to it.category,
                                    "date" to it.date, "start" to it.start, "end" to it.end)
                            }))
                        }
                        is Change.MoveEvent -> {
                            put("t", "moveEvent"); put("eventId", c.eventId)
                            put("date", c.date.toString()); put("start", c.start); put("end", c.end)
                        }
                        is Change.RemoveEvent -> { put("t", "removeEvent"); put("eventId", c.eventId) }
                        is Change.RenameEvent -> { put("t", "renameEvent"); put("eventId", c.eventId); put("title", c.title) }
                        is Change.AddWeekly -> {
                            put("t", "addWeekly")
                            put("event", JSONObject(c.event.toEntity().let {
                                mapOf("id" to it.id, "title" to it.title, "category" to it.category,
                                    "day" to it.day, "start" to it.start, "end" to it.end)
                            }))
                        }
                        is Change.AddGoal -> {
                            put("t", "addGoal")
                            put("goal", JSONObject(c.goal.toEntity().let {
                                mapOf("id" to it.id, "title" to it.title, "category" to it.category,
                                    "sessionsPerWeek" to it.sessionsPerWeek, "targetMinutes" to it.targetMinutes,
                                    "minMinutes" to it.minMinutes)
                            }))
                        }
                        is Change.RemoveGoal -> { put("t", "removeGoal"); put("goalId", c.goalId) }
                        is Change.AddMedication -> {
                            put("t", "addMedication")
                            put("med", JSONObject(c.medication.toEntity().let {
                                mapOf("id" to it.id, "name" to it.name, "category" to it.category,
                                    "time" to it.time, "daysMask" to it.daysMask, "enabled" to it.enabled)
                            }))
                        }
                    }
                },
            )
        }
    }.toString()

    fun decode(json: String): List<Change> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            when (val t = o.getString("t")) {
                "addEvent" -> o.getJSONObject("event").let {
                    Change.AddEvent(id, FixedEventEntity(
                        it.getString("id"), it.getString("title"), it.getString("category"),
                        it.getString("date"), it.getInt("start"), it.getInt("end"),
                    ).toModel())
                }
                "moveEvent" -> Change.MoveEvent(
                    id, o.getString("eventId"), LocalDate.parse(o.getString("date")), o.getInt("start"), o.getInt("end"),
                )
                "removeEvent" -> Change.RemoveEvent(id, o.getString("eventId"))
                "renameEvent" -> Change.RenameEvent(id, o.getString("eventId"), o.getString("title"))
                "addWeekly" -> o.getJSONObject("event").let {
                    Change.AddWeekly(id, WeeklyEventEntity(
                        it.getString("id"), it.getString("title"), it.getString("category"),
                        it.getInt("day"), it.getInt("start"), it.getInt("end"),
                    ).toModel())
                }
                "addGoal" -> o.getJSONObject("goal").let {
                    Change.AddGoal(id, GoalEntity(
                        it.getString("id"), it.getString("title"), it.getString("category"),
                        it.getInt("sessionsPerWeek"), it.getInt("targetMinutes"), it.getInt("minMinutes"),
                    ).toModel())
                }
                "addMedication" -> o.getJSONObject("med").let {
                    Change.AddMedication(id, MedicationEntity(
                        it.getString("id"), it.getString("name"), it.getString("category"),
                        it.getInt("time"), it.getInt("daysMask"), it.getBoolean("enabled"),
                    ).toModel())
                }
                "removeGoal" -> Change.RemoveGoal(id, o.getString("goalId"))
                else -> error("Nieznany rodzaj zmiany: $t")
            }
        }
    }
}

@androidx.room.Entity(tableName = "proposal")
data class ProposalEntity(
    @androidx.room.PrimaryKey val id: String,
    val source: String,
    val createdAt: Long,
    val payload: String,
) {
    fun toModel() = Proposal(id, source, ProposalCodec.decode(payload))
}

fun Proposal.toEntity(now: Long = System.currentTimeMillis()) = ProposalEntity(id, source, now, ProposalCodec.encode(changes))
