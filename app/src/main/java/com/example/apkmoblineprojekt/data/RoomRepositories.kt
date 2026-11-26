package com.example.apkmoblineprojekt.data

import com.example.apkmoblineprojekt.data.db.CustomCategoryDao
import com.example.apkmoblineprojekt.data.db.CustomCategoryEntity
import com.example.apkmoblineprojekt.data.db.NoteDao
import com.example.apkmoblineprojekt.data.db.NoteEntity
import com.example.apkmoblineprojekt.data.db.PlaceDao
import com.example.apkmoblineprojekt.data.db.PlaceEntity
import com.example.apkmoblineprojekt.data.db.PlaceWithLabels
import com.example.apkmoblineprojekt.data.db.SubtaskEntity
import com.example.apkmoblineprojekt.data.db.TaskDao
import com.example.apkmoblineprojekt.data.db.TaskEntity
import com.example.apkmoblineprojekt.data.db.TaskWithSubtasks
import com.example.apkmoblineprojekt.data.model.CUSTOM_CATEGORY_MAX_LENGTH
import com.example.apkmoblineprojekt.data.model.DEFAULT_RADIUS_METERS
import com.example.apkmoblineprojekt.data.model.Note
import com.example.apkmoblineprojekt.data.model.Place
import com.example.apkmoblineprojekt.data.model.Subtask
import com.example.apkmoblineprojekt.data.model.Task
import com.example.apkmoblineprojekt.data.model.TaskLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Repozytoria na bazie Room – dane przetrwają zamknięcie aplikacji i restart telefonu.

class RoomTaskRepository(private val dao: TaskDao) : TaskRepository {
    override fun observeTasks(): Flow<List<Task>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun getTask(id: Long): Task? = dao.get(id)?.toModel()

    override suspend fun saveTask(task: Task): Long =
        dao.save(task.toEntity(), task.subtasks.map { SubtaskEntity(taskId = task.id, position = 0, title = it.title, done = it.done) })

    override suspend fun setDone(id: Long, done: Boolean) = dao.setDone(id, done)

    override suspend fun deleteTask(id: Long) = dao.delete(id)
}

class RoomNoteRepository(private val dao: NoteDao) : NoteRepository {
    override fun observeNotes(): Flow<List<Note>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun saveNote(note: Note): Long = dao.save(note.toEntity())

    override suspend fun setPinned(id: Long, pinned: Boolean) = dao.setPinned(id, pinned)

    override suspend fun deleteNote(id: Long) = dao.delete(id)
}

class RoomPlaceRepository(private val dao: PlaceDao) : PlaceRepository {
    override fun observePlaces(): Flow<List<Place>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun savePlace(place: Place): Long = dao.save(
        PlaceEntity(
            id = place.id,
            name = place.name,
            address = place.address,
            kind = place.kind,
            latitude = place.latitude,
            longitude = place.longitude,
        ),
        labels = place.labels.map(String::trim).filter(String::isNotEmpty).distinctBy { it.lowercase() },
    )

    override suspend fun deletePlace(id: Long) = dao.delete(id)
}

class RoomPlaceCategoryRepository(
    private val dao: CustomCategoryDao,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : PlaceCategoryRepository {
    override fun observeCustomCategories(): Flow<List<String>> = dao.observeNames()

    override suspend fun addCustomCategory(name: String): String {
        val trimmed = name.trim().take(CUSTOM_CATEGORY_MAX_LENGTH)
        require(trimmed.isNotEmpty()) { "Pusta nazwa kategorii" }
        dao.find(trimmed)?.let { return it }
        dao.insert(CustomCategoryEntity(trimmed, nowMillis()))
        return trimmed
    }

    override suspend fun deleteCustomCategory(name: String) = dao.delete(name)
}

// --- Mapowanie encja ↔ model ---

private fun TaskWithSubtasks.toModel(): Task {
    val e = task
    val locationType = e.locationType
    return Task(
        id = e.id,
        title = e.title,
        description = e.description,
        date = e.date,
        time = e.time,
        remindMinutesBefore = e.remindMinutesBefore,
        location = locationType?.let {
            TaskLocation(
                type = it,
                name = e.locationName.orEmpty(),
                category = e.locationCategory,
                placeId = e.locationPlaceId,
                radiusMeters = e.locationRadiusMeters ?: DEFAULT_RADIUS_METERS,
                address = e.locationAddress,
                latitude = e.locationLatitude,
                longitude = e.locationLongitude,
            )
        },
        subtasks = subtasks.sortedBy { it.position }.map { Subtask(it.id, it.title, it.done) },
        done = e.done,
        color = e.color,
        calendarEventId = e.calendarEventId,
        uid = e.uid,
    )
}

private fun Task.toEntity() = TaskEntity(
    id = id,
    uid = uid,
    title = title,
    description = description,
    date = date,
    time = time,
    remindMinutesBefore = remindMinutesBefore,
    done = done,
    color = color,
    calendarEventId = calendarEventId,
    locationType = location?.type,
    locationName = location?.name,
    locationCategory = location?.category,
    locationPlaceId = location?.placeId,
    locationRadiusMeters = location?.radiusMeters,
    locationAddress = location?.address,
    locationLatitude = location?.latitude,
    locationLongitude = location?.longitude,
)

private fun NoteEntity.toModel() = Note(id, title, content, pinned, updatedAt, taskId)

private fun Note.toEntity() = NoteEntity(id, title, content, pinned, updatedAt, taskId)

private fun PlaceWithLabels.toModel() = Place(
    id = place.id,
    name = place.name,
    address = place.address,
    kind = place.kind,
    latitude = place.latitude,
    longitude = place.longitude,
    labels = labels.sortedBy { it.position }.map { it.label },
)
