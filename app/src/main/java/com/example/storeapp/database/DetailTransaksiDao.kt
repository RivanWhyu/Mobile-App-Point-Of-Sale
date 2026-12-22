package com.example.storeapp.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DetailTransaksiDao {

    @Insert
    suspend fun insert(detail: DetailTransaksiEntity): Long

    @Insert
    suspend fun insertAll(
        details: List<DetailTransaksiEntity>
    )

    @Query("""
        SELECT * FROM detail_transaksi
        WHERE transaksiId = :transaksiId
    """)
    fun getDetailByTransaksi(
        transaksiId: Int
    ): Flow<List<DetailTransaksiEntity>>

    @Query("""
        SELECT 
            produkId,
            namaProduk,
            SUM(jumlah) AS totalTerjual,
            SUM(subtotal) AS totalPendapatan
        FROM detail_transaksi
        GROUP BY produkId, namaProduk
        ORDER BY totalTerjual DESC
        LIMIT 5
    """)
    fun getProdukTerlaris(): Flow<List<ProdukTerlaris>>

    @Delete
    suspend fun delete(detail: DetailTransaksiEntity)
}

data class ProdukTerlaris(
    val produkId: Int?,
    val namaProduk: String,
    val totalTerjual: Int,
    val totalPendapatan: Double
)
