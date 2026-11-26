package com.example.apkmoblineprojekt.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Lokalna baza aplikacji – zadania, podzadania, notatki, miejsca i własne kategorie przetrwają zamknięcie aplikacji
 * i restart telefonu. Ustawienia są osobno, w DataStore (HLD §7).
 *
 * Przy KAŻDEJ zmianie schematu (nowa tabela/kolumna): podbić `version` i dodać migrację w [create] –
 * inaczej aplikacja z istniejącą bazą wywróci się przy starcie.
 */
@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        NoteEntity::class,
        PlaceEntity::class,
        PlaceLabelEntity::class,
        CustomCategoryEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun noteDao(): NoteDao
    abstract fun placeDao(): PlaceDao
    abstract fun customCategoryDao(): CustomCategoryDao

    companion object {
        private const val NAME = "blisko.db"

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                .addCallback(SeedCallback)
                .addMigrations(MIGRATION_1_2)
                .build()

        /** v2: tabela własnych kategorii miejsc. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_categories` " +
                        "(`name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`name`))",
                )
            }
        }
    }

    /** Przy pierwszym uruchomieniu zakłada miejsca DOM i PRACA, do których odwołują się zadania. */
    private object SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL("INSERT INTO places (name, address, kind) VALUES ('Dom', '', 'HOME'), ('Praca', '', 'WORK')")
        }
    }
}

/** Daty i godziny zapisujemy jako tekst ISO-8601 (np. `2026-11-26`, `14:30`). */
class Converters {
    @TypeConverter fun fromDate(value: LocalDate?): String? = value?.toString()
    @TypeConverter fun toDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter fun fromTime(value: LocalTime?): String? = value?.toString()
    @TypeConverter fun toTime(value: String?): LocalTime? = value?.let(LocalTime::parse)

    @TypeConverter fun fromDateTime(value: LocalDateTime?): String? = value?.toString()
    @TypeConverter fun toDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)
}
