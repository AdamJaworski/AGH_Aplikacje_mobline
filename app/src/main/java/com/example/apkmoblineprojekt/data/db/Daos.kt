package com.example.apkmoblineprojekt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY id")
    abstract fun observeAll(): Flow<List<TaskWithSubtasks>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    abstract suspend fun get(id: Long): TaskWithSubtasks?

    @Insert
    abstract suspend fun insert(task: TaskEntity): Long

    @Update
    abstract suspend fun update(task: TaskEntity): Int

    @Insert
    abstract suspend fun insertSubtasks(subtasks: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    abstract suspend fun deleteSubtasks(taskId: Long)

    @Query("UPDATE tasks SET done = :done WHERE id = :id")
    abstract suspend fun setDone(id: Long, done: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    abstract suspend fun delete(id: Long)

    /** Wstawia (`id == 0` albo brak wiersza) lub nadpisuje zadanie razem z podzadaniami. Zwraca id. */
    @Transaction
    open suspend fun save(task: TaskEntity, subtasks: List<SubtaskEntity>): Long {
        val id = when {
            task.id == 0L -> insert(task)
            update(task) == 0 -> insert(task)
            else -> task.id
        }
        deleteSubtasks(id)
        insertSubtasks(subtasks.mapIndexed { index, subtask -> subtask.copy(id = 0, taskId = id, position = index) })
        return id
    }
}

@Dao
abstract class NoteDao {
    @Query("SELECT * FROM notes ORDER BY id")
    abstract fun observeAll(): Flow<List<NoteEntity>>

    @Insert
    abstract suspend fun insert(note: NoteEntity): Long

    @Update
    abstract suspend fun update(note: NoteEntity): Int

    @Query("UPDATE notes SET pinned = :pinned WHERE id = :id")
    abstract suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM notes WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Transaction
    open suspend fun save(note: NoteEntity): Long = when {
        note.id == 0L -> insert(note)
        update(note) == 0 -> insert(note)
        else -> note.id
    }
}

@Dao
abstract class PlaceDao {
    @Transaction
    @Query("SELECT * FROM places ORDER BY id")
    abstract fun observeAll(): Flow<List<PlaceWithLabels>>

    @Insert
    abstract suspend fun insert(place: PlaceEntity): Long

    @Update
    abstract suspend fun update(place: PlaceEntity): Int

    @Insert
    abstract suspend fun insertLabels(labels: List<PlaceLabelEntity>)

    @Query("DELETE FROM place_labels WHERE placeId = :placeId")
    abstract suspend fun deleteLabels(placeId: Long)

    @Query("DELETE FROM places WHERE id = :id")
    abstract suspend fun delete(id: Long)

    /** Zapisuje miejsce i podmienia jego etykiety. Zwraca id. */
    @Transaction
    open suspend fun save(place: PlaceEntity, labels: List<String>): Long {
        val id = when {
            place.id == 0L -> insert(place)
            update(place) == 0 -> insert(place)
            else -> place.id
        }
        deleteLabels(id)
        insertLabels(labels.mapIndexed { index, label -> PlaceLabelEntity(id, label, index) })
        return id
    }
}

@Dao
abstract class CustomCategoryDao {
    @Query("SELECT name FROM custom_categories ORDER BY name COLLATE NOCASE")
    abstract fun observeNames(): Flow<List<String>>

    /** Istniejąca kategoria (także inną wielkością liter) zostaje bez zmian. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(category: CustomCategoryEntity)

    @Query("SELECT name FROM custom_categories WHERE name = :name COLLATE NOCASE LIMIT 1")
    abstract suspend fun find(name: String): String?

    @Query("DELETE FROM custom_categories WHERE name = :name")
    abstract suspend fun delete(name: String)
}
