package com.example.storeapp.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KategoriDao {

    // Mengambil seluruh kategori
    @Query("""
        SELECT * FROM kategori
        ORDER BY namaKategori COLLATE NOCASE ASC
    """)
    fun getAllKategori(): Flow<List<KategoriEntity>>

    // Menghitung jumlah kategori
    @Query("SELECT COUNT(*) FROM kategori")
    fun getTotalKategori(): Flow<Int>

    // Menghitung jumlah produk dalam kategori
    @Query("""
        SELECT COUNT(*) FROM produk
        WHERE kategori = :namaKategori
    """)
    fun getJumlahProdukKategori(
        namaKategori: String
    ): Flow<Int>

    // Mengambil produk berdasarkan kategori
    @Query("""
        SELECT * FROM produk
        WHERE kategori = :namaKategori
        ORDER BY nama ASC
    """)
    fun getProdukByKategori(
        namaKategori: String
    ): Flow<List<ProdukEntity>>

    // Memeriksa apakah kategori sudah tersedia
    @Query("""
        SELECT * FROM kategori
        WHERE namaKategori = :namaKategori
        LIMIT 1
    """)
    suspend fun getKategoriByNama(
        namaKategori: String
    ): KategoriEntity?

    // Menambahkan kategori
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKategori(
        kategori: KategoriEntity
    ): Long

    // Mengubah nama kategori
    @Query("""
        UPDATE kategori
        SET namaKategori = :namaBaru
        WHERE namaKategori = :namaLama
    """)
    suspend fun updateKategori(
        namaLama: String,
        namaBaru: String
    ): Int

    // Memperbarui kategori pada seluruh produk
    @Query("""
        UPDATE produk
        SET kategori = :namaBaru
        WHERE kategori = :namaLama
    """)
    suspend fun updateKategoriProduk(
        namaLama: String,
        namaBaru: String
    ): Int

    // Menghapus kategori pada produk ketika kategori dihapus
    @Query("""
        UPDATE produk
        SET kategori = 'Umum'
        WHERE kategori = :namaKategori
    """)
    suspend fun pindahkanProdukKeLainnya(
        namaKategori: String
    ): Int

    // Menghapus kategori
    @Query("""
        DELETE FROM kategori
        WHERE namaKategori = :namaKategori
    """)
    suspend fun deleteKategori(
        namaKategori: String
    ): Int

    // Data kategori beserta jumlah produknya
    @Query("""
    SELECT
        k.id,
        k.namaKategori,
        COUNT(p.id) AS jumlahProduk
    FROM kategori k
    LEFT JOIN produk p
        ON p.kategori = k.namaKategori
    GROUP BY k.id, k.namaKategori
    ORDER BY k.namaKategori COLLATE NOCASE ASC
""")
    fun getKategoriDenganJumlahProduk():
            Flow<List<KategoriDenganJumlahProduk>>

    // Menghitung seluruh produk
    @Query("SELECT COUNT(*) FROM produk")
    fun getTotalProduk(): Flow<Int>

    // Mengambil rincian produk untuk halaman detail
    @Query("""
    SELECT * FROM produk
    WHERE kategori = :namaKategori
    ORDER BY nama ASC
""")
    suspend fun ambilProdukKategori(
        namaKategori: String
    ): List<ProdukEntity>

    // Mengubah nama kategori sekaligus nama kategori pada produk
    @androidx.room.Transaction
    suspend fun renameKategori(
        namaLama: String,
        namaBaru: String
    ) {
        updateKategoriProduk(namaLama, namaBaru)
        updateKategori(namaLama, namaBaru)
    }

    // Memindahkan produk ke Lainnya sebelum menghapus kategori
    @androidx.room.Transaction
    suspend fun hapusKategoriDanPindahkanProduk(
        namaKategori: String
    ) {
        pindahkanProdukKeLainnya(namaKategori)
        deleteKategori(namaKategori)
    }
}
data class KategoriDenganJumlahProduk(
    val id: Int,
    val namaKategori: String,
    val jumlahProduk: Int
)