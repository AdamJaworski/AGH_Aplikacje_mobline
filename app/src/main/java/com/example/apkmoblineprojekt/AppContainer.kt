package com.example.apkmoblineprojekt

import android.content.Context
import com.example.apkmoblineprojekt.ai.AiAssistant
import com.example.apkmoblineprojekt.ai.FakeAiAssistant
import com.example.apkmoblineprojekt.data.CalendarSyncingTaskRepository
import com.example.apkmoblineprojekt.data.FakePlaceSearchRepository
import com.example.apkmoblineprojekt.data.DataStoreSettingsRepository
import com.example.apkmoblineprojekt.data.NoteRepository
import com.example.apkmoblineprojekt.data.PlaceCategoryRepository
import com.example.apkmoblineprojekt.data.PlaceRepository
import com.example.apkmoblineprojekt.data.PlaceSearchRepository
import com.example.apkmoblineprojekt.data.RoomNoteRepository
import com.example.apkmoblineprojekt.data.RoomPlaceCategoryRepository
import com.example.apkmoblineprojekt.data.RoomPlaceRepository
import com.example.apkmoblineprojekt.data.RoomTaskRepository
import com.example.apkmoblineprojekt.data.SettingsRepository
import com.example.apkmoblineprojekt.data.SharedPrefsDeletedEventStore
import com.example.apkmoblineprojekt.data.TaskRepository
import com.example.apkmoblineprojekt.data.db.AppDatabase
import com.example.apkmoblineprojekt.location.GeocodingRepository
import com.example.apkmoblineprojekt.location.GeofenceHelper
import com.example.apkmoblineprojekt.location.GeofenceStore
import com.example.apkmoblineprojekt.location.GeofencingTaskRepository
import com.example.apkmoblineprojekt.system.AndroidDeviceCalendar
import com.example.apkmoblineprojekt.system.AndroidPermissionChecker
import com.example.apkmoblineprojekt.system.DeviceCalendar
import com.example.apkmoblineprojekt.system.PermissionChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Ręczne DI (HLD §4). Ekrany znają tylko interfejsy – żeby podpiąć prawdziwą funkcję,
 * wystarczy podmienić implementację tutaj:
 * - zadania, notatki, miejsca (z etykietami), własne kategorie: już w Room ([AppDatabase]),
 * - ustawienia: już w DataStore,
 * - wyszukiwanie miejsc: dane przykładowe → Overpass API,
 * - AI: reguły na słowach kluczowych → AiClient (LLM).
 *
 * Kalendarz telefonu (CalendarContract) jest już prawdziwy: [taskRepository] to dekorator,
 * który synchronizuje zadania z wydarzeniami w telefonie, a na zewnątrz – dekorator
 * rejestrujący strefy geofence dla zadań z miejscem (HLD §5).
 */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase = AppDatabase.create(context.applicationContext)
    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(context.applicationContext)
    val deviceCalendar: DeviceCalendar = AndroidDeviceCalendar(context.applicationContext)
    val placeRepository: PlaceRepository = RoomPlaceRepository(database.placeDao())
    val placeCategoryRepository: PlaceCategoryRepository = RoomPlaceCategoryRepository(database.customCategoryDao())
    val geocodingRepository = GeocodingRepository(context.applicationContext)
    val geofenceStore = GeofenceStore(context.applicationContext)
    val geofenceHelper = GeofenceHelper(context.applicationContext, geofenceStore)
    val taskRepository: TaskRepository = GeofencingTaskRepository(
        delegate = CalendarSyncingTaskRepository(
            local = RoomTaskRepository(database.taskDao()),
            deviceCalendar = deviceCalendar,
            settingsRepository = settingsRepository,
            deletedEvents = SharedPrefsDeletedEventStore(context.applicationContext),
        ).also { it.start(appScope) },
        placeRepository = placeRepository,
        geocodingRepository = geocodingRepository,
        store = geofenceStore,
        helper = geofenceHelper,
    )
    val noteRepository: NoteRepository = RoomNoteRepository(database.noteDao())
    val placeSearchRepository: PlaceSearchRepository = FakePlaceSearchRepository()
    val aiAssistant: AiAssistant = FakeAiAssistant()
    val permissionChecker: PermissionChecker = AndroidPermissionChecker(context.applicationContext)
}
