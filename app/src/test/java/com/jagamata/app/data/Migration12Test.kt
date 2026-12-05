package com.jagamata.app.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Uji migrasi Room v1 → v2 (poin #10) dengan skema v1 BERTIPE sungguhan —
 * bukan kolom tanpa tipe yang pernah membuat validasi Room gagal palsu.
 *
 * Kontrak:
 * - MIGRATION_1_2 menambahkan `verifiedAtMs` tanpa membuang baris lama.
 * - Migrasi idempoten: kolom yang sudah ada tidak membuat ALTER kedua gagal.
 * - getInstance() membuka DB (migrasi dievaluasi saat buka, bukan query tertunda).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration12Test {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(AppDatabase.DB_NAME)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(AppDatabase.DB_NAME)
    }

    /** Buat file DB persis skema Room v1 (typed) + baris contoh. */
    private fun createTypedV1Database() {
        val config =
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(AppDatabase.DB_NAME)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            // Skema identik hasil generate Room untuk entitas v1
                            // (tanpa verifiedAtMs) — tipe NOT NULL/REAL/TEXT/INTEGER.
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `check_snapshots` (" +
                                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "`timestampMs` INTEGER NOT NULL, " +
                                    "`cycleDurationMs` INTEGER NOT NULL, " +
                                    "`sampleCount` INTEGER NOT NULL, " +
                                    "`noFaceCount` INTEGER NOT NULL, " +
                                    "`minDistanceCm` REAL, `avgDistanceCm` REAL, " +
                                    "`maxDistanceCm` REAL, `avgLux` REAL, `maxPitchDeg` REAL, " +
                                    "`violations` TEXT NOT NULL, `dayEpoch` INTEGER NOT NULL)",
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `violation_logs` (" +
                                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "`timestampMs` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                                    "`distanceCm` REAL, `lux` REAL, `pitchDeg` REAL)",
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `daily_stats` (" +
                                    "`dayEpoch` INTEGER NOT NULL, " +
                                    "`closeViolations` INTEGER NOT NULL, " +
                                    "`darkMinutes` INTEGER NOT NULL, " +
                                    "`postureViolations` INTEGER NOT NULL, " +
                                    "`totalCycles` INTEGER NOT NULL, " +
                                    "PRIMARY KEY(`dayEpoch`))",
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `app_settings` (" +
                                    "`id` INTEGER NOT NULL, " +
                                    "`closeThresholdCm` REAL NOT NULL, " +
                                    "`luxThreshold` REAL NOT NULL, " +
                                    "`pitchThresholdDeg` REAL NOT NULL, " +
                                    "`lightModeEnabled` INTEGER NOT NULL, " +
                                    "`safeBannerEnabled` INTEGER NOT NULL, " +
                                    "`focalPx` REAL NOT NULL, " +
                                    "`updatedAtMs` INTEGER NOT NULL, " +
                                    "PRIMARY KEY(`id`))",
                            )
                            db.execSQL(
                                "INSERT INTO check_snapshots (" +
                                    "timestampMs, cycleDurationMs, sampleCount, noFaceCount, " +
                                    "minDistanceCm, avgDistanceCm, maxDistanceCm, avgLux, " +
                                    "maxPitchDeg, violations, dayEpoch) " +
                                    "VALUES (1000, 60000, 5, 0, 25.0, 40.0, 60.0, 300.0, 10.0, '', 1)",
                            )
                        }

                        override fun onUpgrade(
                            db: SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int,
                        ) = Unit
                    },
                )
                .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        helper.writableDatabase.use { /* buat skema v1 */ }
        helper.close()
    }

    @Test
    fun migrasi12MenambahKolomTanpaMenghapusData() =
        runTest {
            createTypedV1Database()

            // Buka lewat jalur produksi (addMigrations + recovery).
            val db = AppDatabase.getInstance(context)
            try {
                val rows = db.snapshotDao().getAll()
                assertEquals(1, rows.size)
                assertEquals(1000L, rows.first().timestampMs)
                // Kolom baru terisi null untuk baris lama.
                assertEquals(null, rows.first().verifiedAtMs)

                // Insert baru memakai kolom verifiedAtMs.
                db.snapshotDao().insert(
                    com.jagamata.app.data.entity.CheckSnapshot(
                        timestampMs = 2000,
                        cycleDurationMs = 60_000,
                        sampleCount = 3,
                        noFaceCount = 0,
                        minDistanceCm = 30f,
                        avgDistanceCm = 45f,
                        maxDistanceCm = 60f,
                        avgLux = 200f,
                        maxPitchDeg = 5f,
                        violations = "",
                        dayEpoch = 1,
                        verifiedAtMs = 2000L,
                    ),
                )
                assertEquals(2, db.snapshotDao().count())
            } finally {
                AppDatabase.resetInstanceForTest()
            }
        }

    @Test
    fun migrasiIdempotenKolomSudahAdaTidakGagal() {
        createTypedV1Database()
        // Paksa kolom sudah ada sebelum migrasi Room (simulasi proses terpotong).
        val config =
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(AppDatabase.DB_NAME)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) = Unit

                        override fun onUpgrade(
                            db: SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int,
                        ) = Unit
                    },
                )
                .build()
        FrameworkSQLiteOpenHelperFactory().create(config).use { helper ->
            helper.writableDatabase.execSQL(
                "ALTER TABLE check_snapshots ADD COLUMN verifiedAtMs INTEGER",
            )
        }

        val db = AppDatabase.getInstance(context)
        try {
            runTest {
                assertTrue(db.snapshotDao().count() >= 1)
            }
        } finally {
            AppDatabase.resetInstanceForTest()
        }
    }

    @Test
    fun migrasiIdempotenPanggilanUlangTidakMelempar() {
        val config =
            SupportSQLiteOpenHelper.Configuration.builder(context)
                // null = in-memory (Android tidak menerima ":memory:" sebagai path).
                .name(null)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `check_snapshots` (" +
                                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "`timestampMs` INTEGER NOT NULL, " +
                                    "`cycleDurationMs` INTEGER NOT NULL, " +
                                    "`sampleCount` INTEGER NOT NULL, " +
                                    "`noFaceCount` INTEGER NOT NULL, " +
                                    "`minDistanceCm` REAL, `avgDistanceCm` REAL, " +
                                    "`maxDistanceCm` REAL, `avgLux` REAL, `maxPitchDeg` REAL, " +
                                    "`violations` TEXT NOT NULL, `dayEpoch` INTEGER NOT NULL)",
                            )
                        }

                        override fun onUpgrade(
                            db: SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int,
                        ) = Unit
                    },
                )
                .build()
        FrameworkSQLiteOpenHelperFactory().create(config).use { helper ->
            val db = helper.writableDatabase
            AppDatabase.MIGRATION_1_2.migrate(db)
            // Panggilan kedua: kolom sudah ada — tidak boleh throw.
            AppDatabase.MIGRATION_1_2.migrate(db)
            db.query("PRAGMA table_info(check_snapshots)").use { cursor ->
                val names =
                    buildList {
                        val idx = cursor.getColumnIndex("name")
                        while (cursor.moveToNext()) add(cursor.getString(idx))
                    }
                assertTrue("verifiedAtMs harus ada", names.contains("verifiedAtMs"))
            }
        }
    }
}
