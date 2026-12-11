@file:OptIn(ExperimentalSerializationApi::class)

package com.yashj.bifrost.domain

import androidx.compose.runtime.Immutable
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

// The saved document: web schema v2 (src/domain/schema.ts), field for field and with the same JSON names, so a web
// backup restores straight in and native backups open in the web app. Unused fields (ritual, pinSeen, pinAreaIds,
// identityId, lastPinnedOn) are kept so files round-trip. Text limits are not checked here (TECH-DESIGN §3.4).

/** 'YYYY-MM-DD' in the phone's time zone; the day starts at settings.dayStartHour. */
typealias DayKey = String
typealias Id = String

/** Thought, Choice, Behavior, Feeling. Always 4 entries. */
typealias Ticks = List<Boolean>

const val CURRENT_SCHEMA = 2

@Immutable @Serializable
data class AppState(
    val schemaVersion: Int,
    val createdAt: String,
    val areas: List<Area>,
    val steps: List<Step>,
    val routines: List<Routine>,
    val routineLog: Map<Id, List<DayKey>>,
    val identities: List<Identity>,
    val checkins: Map<Id, Map<DayKey, Ticks>>,
    val priorities: List<Priority>,
    val folders: List<Folder>,
    val cards: List<Card>,
    val dump: List<DumpItem>,
    val dailyPlan: List<PlanDay>,
    val pinSeen: Map<Id, DayKey>,
    val ritual: Ritual,
    val settings: Settings,
)

@Immutable @Serializable
data class Area(
    val id: Id,
    val name: String,
    val color: String,
    val icon: String,
    val keywords: List<String>,
    val archived: Boolean,
    val createdAt: String,
)

@Serializable
enum class StepOrigin { @SerialName("leftNote") LeftNote, @SerialName("smaller") Smaller }

@Immutable @Serializable
data class Step(
    val id: Id,
    val areaId: Id,
    val text: String,
    /** Lower = earlier. Can be fractional. */
    val order: Double,
    /** null = open. */
    val doneOn: DayKey?,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val origin: StepOrigin? = null,
    /** Hidden from NEXT until this day. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val activeFrom: DayKey? = null,
)

@Immutable @Serializable
data class Routine(
    val id: Id,
    val name: String,
    val color: String,
    /** 0 = Sunday … 6 = Saturday. */
    val days: List<Int>,
    val order: Double,
    val archived: Boolean,
    val createdAt: String,
)

@Immutable @Serializable
data class Lists(
    val thought: List<String>,
    val choice: List<String>,
    val behavior: List<String>,
    val feel: List<String>,
    val drop: List<String>,
)

@Immutable @Serializable
data class Identity(
    val id: Id,
    val name: String,
    val areaId: Id,
    val color: String,
    val iam: String,
    val lists: Lists,
    val photoId: Id?,
    val onHome: Boolean,
    val order: Double,
    val archived: Boolean,
    val createdAt: String,
    /** N8: the identity's own free-text note (hold the ring to open it). Files from before N8 have none: "". Not written when empty, so the file stays web-identical. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val note: String = "",
)

@Serializable
enum class Section { @SerialName("overview") Overview, @SerialName("playbook") Playbook }

@Serializable
enum class FolderKind { @SerialName("notes") Notes, @SerialName("priorities") Priorities, @SerialName("cards") Cards }

@Immutable @Serializable
data class Folder(
    val id: Id,
    val section: Section,
    val name: String,
    val color: String,
    val icon: String,
    val kind: FolderKind,
    val order: Double,
    /** The folder it sits inside, or null at the top of its section (schema 2). */
    val parentId: Id?,
)

/** Playbook "Before you start" pins (cut from the UI, kept in the data): every area, or a list. */
@Serializable(with = PinAreasSerializer::class)
sealed interface PinAreas {
    data object All : PinAreas
    data class Some(val ids: List<Id>) : PinAreas
}

object PinAreasSerializer : KSerializer<PinAreas> {
    private val list = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = list.descriptor

    override fun serialize(encoder: Encoder, value: PinAreas) {
        val json = encoder as JsonEncoder
        when (value) {
            PinAreas.All -> json.encodeJsonElement(JsonPrimitive("all"))
            is PinAreas.Some -> json.encodeSerializableValue(list, value.ids)
        }
    }

    override fun deserialize(decoder: Decoder): PinAreas {
        val e = (decoder as JsonDecoder).decodeJsonElement()
        return if (e is JsonPrimitive && e.isString && e.content == "all") PinAreas.All
        else PinAreas.Some(e.jsonArray.map { it.jsonPrimitive.content })
    }
}

@Immutable @Serializable
data class Card(
    val id: Id,
    val folderId: Id,
    /** The first line is the "main line" shown in lists. */
    val text: String,
    val identityId: Id?,
    val pinAreaIds: PinAreas,
    val lastPinnedOn: DayKey?,
    val lastPlannedOn: DayKey?,
    val order: Double,
    val createdAt: String,
)

@Serializable
enum class DumpType { Task, Idea, Worry, Note, Question }

@Immutable @Serializable
data class DumpItem(val id: Id, val text: String, val type: DumpType, val createdAt: String)

@Immutable @Serializable
data class Priority(val areaId: Id, val line: String)

@Immutable @Serializable
data class PlanDay(val day: DayKey, val cardIds: List<Id>)

@Immutable @Serializable
data class Ritual(val doneOn: DayKey?, val day: DayKey?, val areaIds: List<Id>)

@Immutable @Serializable
data class Reminders(
    val morning: String?,
    val night: String?,
    /** N9: "HH:MM", null = off. Web files have none: "14:00". Not written while unchanged, so the file stays web-identical. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val afternoon: String? = "14:00",
)

@Serializable
enum class TodoTab { @SerialName("areas") Areas, @SerialName("dump") Dump }

@Serializable
enum class StreakMode { @SerialName("dots") Dots, @SerialName("flowers") Flowers }

@Immutable @Serializable
data class Settings(
    val sound: Boolean,
    /** 0–1. */
    val volume: Double,
    val vibration: Boolean,
    val dayStartHour: Int,
    /** 1–4. */
    val streakMinTicks: Int,
    val dailyCount: Int,
    val ritualUntilHour: Int,
    val reminders: Reminders,
    val autoBackup: Boolean,
    val lastBackupAt: String?,
    val todoTab: TodoTab,
    val streakMode: StreakMode,
)

val DEFAULT_SETTINGS = Settings(
    sound = true,
    volume = 0.9,
    vibration = true,
    dayStartHour = 4,
    streakMinTicks = 1,
    dailyCount = 3,
    ritualUntilHour = 12,
    reminders = Reminders("08:00", "21:30"),
    autoBackup = true,
    lastBackupAt = null,
    todoTab = TodoTab.Areas,
    streakMode = StreakMode.Flowers,
)
