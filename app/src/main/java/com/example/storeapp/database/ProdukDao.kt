package com.example.storeapp.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProdukDao {

    @Insert
    suspend fun insert(produk: ProdukEntity): Long

    @Update
    suspend fun update(produk: ProdukEntity)

    @Delete
    suspend fun delete(produk: ProdukEntity)

    @Query("SELECT * FROM produk ORDER BY id DESC")
    fun getAllProduk(): Flow<List<ProdukEntity>>

    @Query("SELECT * FROM produk WHERE id = :id LIMIT 1")
    suspend fun getProdukById(id: Int): ProdukEntity?

    @Query("""
        SELECT * FROM produk
        WHERE nama LIKE '%' || :keyword || '%'
        ORDER BY nama ASC
    """)
    fun searchProduk(keyword: String): Flow<List<ProdukEntity>>

    @Query("SELECT COUNT(*) FROM produk")
    fun getJumlahProduk(): Flow<Int>

    @Query("SELECT COALESCE(SUM(stok), 0) FROM produk")
    fun getTotalStok(): Flow<Int>

    @Query("""
    SELECT * FROM produk
    WHERE stok <= :batas
    ORDER BY stok ASC, nama ASC
    """)
    fun getProdukStokRendah(batas: Int): Flow<List<ProdukEntity>>

    @Query("""
    UPDATE produk
    SET stok = stok - :jumlah
    WHERE id = :produkId AND stok >= :jumlah
    """)
    suspend fun kurangiStok(produkId: Int, jumlah: Int): Int

    @Query("""
    UPDATE produk
    SET kategori = :kategoriBaru
    WHERE id = :produkId
    """)
    suspend fun updateKategoriProdukSingle(produkId: Int, kategoriBaru: String): Int
}
