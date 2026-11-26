package com.example.apkmoblineprojekt.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.apkmoblineprojekt.data.model.LocationType
import com.example.apkmoblineprojekt.data.model.PlaceCategory
import com.example.apkmoblineprojekt.data.model.PlaceKind
import com.example.apkmoblineprojekt.data.model.TaskColor
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Tabele Room (HLD §7). Modele domenowe z `data/model` nie znają Room – mapowanie w RoomRepositories.kt.

/**
 * Zadanie. Miejsce ([com.example.apkmoblineprojekt.data.model.TaskLocation]) jest spłaszczone do
 * kolumn `location*` – wszystkie są `null`, gdy zadanie nie ma miejsca.
 */
@Entity(tableName = "tasks", indices = [Index("uid")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uid: String,
    val title: String,
    val description: String,
    val date: LocalDate?,
    val time: LocalTime?,
    val remindMinutesBefore: Int?,
    val done: Boolean,
    val color: TaskColor,
    val calendarEventId: Long?,
    val locationType: LocationType?,
    val locationName: String?,
    val locationCategory: PlaceCategory?,
    val locationPlaceId: Long?,
    val locationRadiusMeters: Int?,
    val locationAddress: String?,
    val locationLatitude: Double?,
    val locationLongitude: Double?,
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId")],
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    /** Kolejność na liście podzadań. */
    val position: Int,
    val title: String,
    val done: Boolean,
)

data class TaskWithSubtasks(
    @Embedded val task: TaskEntity,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val subtasks: List<SubtaskEntity>,
)

/** Notatka. `taskId` bez klucza obcego – usunięcie zadania nie usuwa notatki. */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val pinned: Boolean,
    val updatedAt: LocalDateTime,
    val taskId: Long?,
)

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String,
    val kind: PlaceKind,
    val latitude: Double?,
    val longitude: Double?,
)

/** Etykieta przypisana do miejsca (np. „Rodzina”, „Sport” albo własna). */
@Entity(
    tableName = "place_labels",
    primaryKeys = ["placeId", "label"],
    foreignKeys = [
        ForeignKey(
            entity = PlaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["placeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("label")],
)
data class PlaceLabelEntity(
    val placeId: Long,
    val label: String,
    /** Kolejność wyświetlania etykiet miejsca. */
    val position: Int,
)

data class PlaceWithLabels(
    @Embedded val place: PlaceEntity,
    @Relation(parentColumn = "id", entityColumn = "placeId")
    val labels: List<PlaceLabelEntity>,
)

/** Własna kategoria miejsca dodana przez użytkownika (wbudowane są w [com.example.apkmoblineprojekt.data.model.PlaceCategory]). */
@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey val name: String,
    val createdAt: Long,
)
