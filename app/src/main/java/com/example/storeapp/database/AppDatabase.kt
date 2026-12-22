package com.example.storeapp.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProdukEntity::class,
        TransaksiEntity::class,
        DetailTransaksiEntity::class,
        KategoriEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun produkDao(): ProdukDao

    abstract fun transaksiDao(): TransaksiDao

    abstract fun detailTransaksiDao(): DetailTransaksiDao

    abstract fun kategoriDao(): KategoriDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migration versi 1 ke 2
        private val MIGRATION_1_2 =
            object : Migration(1, 2) {

                override fun migrate(
                    database: SupportSQLiteDatabase
                ) {
                    database.execSQL(
                        """
                        ALTER TABLE produk
                        ADD COLUMN kategori TEXT
                        NOT NULL DEFAULT 'Lainnya'
                        """.trimIndent()
                    )
                }
            }

        // Migration versi 2 ke 3
        private val MIGRATION_2_3 =
            object : Migration(2, 3) {

                override fun migrate(
                    database: SupportSQLiteDatabase
                ) {

                    // Membuat tabel kategori
                    database.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS kategori (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            namaKategori TEXT NOT NULL
                        )
                        """.trimIndent()
                    )

                    // Membuat indeks unik
                    database.execSQL(
                        """
                        CREATE UNIQUE INDEX IF NOT EXISTS
                        index_kategori_namaKategori
                        ON kategori(namaKategori)
                        """.trimIndent()
                    )

                    // Memasukkan kategori bawaan
                    database.execSQL(
                        """
                        INSERT OR IGNORE INTO kategori (namaKategori)
                        VALUES
                        ('Elektronik'),
                        ('Makanan'),
                        ('Minuman')
                        """.trimIndent()
                    )

                    // Mengambil kategori yang sudah digunakan
                    // oleh produk lama agar tidak hilang
                    database.execSQL(
                        """
                        INSERT OR IGNORE INTO kategori (namaKategori)
                        SELECT DISTINCT kategori
                        FROM produk
                        WHERE kategori IS NOT NULL
                        AND TRIM(kategori) != ''
                        AND kategori != 'Lainnya'
                        """.trimIndent()
                    )
                }
            }

        // Migration versi 3 ke 4 (Menambahkan kolom uangDibayar dan kembalian)
        private val MIGRATION_3_4 =
            object : Migration(3, 4) {

                override fun migrate(
                    database: SupportSQLiteDatabase
                ) {
                    database.execSQL(
                        """
                        ALTER TABLE transaksi
                        ADD COLUMN uangDibayar REAL
                        NOT NULL DEFAULT 0.0
                        """.trimIndent()
                    )
                    database.execSQL(
                        """
                        ALTER TABLE transaksi
                        ADD COLUMN kembalian REAL
                        NOT NULL DEFAULT 0.0
                        """.trimIndent()
                    )
                }
            }

        fun getDatabase(context: Context): AppDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "storeapp_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4
                    )
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.execSQL("DELETE FROM kategori WHERE namaKategori = 'Lainnya'")
                        }
                    })
                    .build()

                INSTANCE = instance

                instance
            }
        }
    }
}
