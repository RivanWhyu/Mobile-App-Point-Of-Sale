package com.example.storeapp.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface   TransaksiDao {

    @Insert
    suspend fun insert(transaksi: TransaksiEntity): Long

    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    fun getAllTransaksi(): Flow<List<TransaksiEntity>>

    @Query("SELECT * FROM transaksi WHERE id = :id LIMIT 1")
    suspend fun getTransaksiById(id: Int): TransaksiEntity?

    @Transaction
    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    fun getTransaksiDenganDetail(): Flow<List<TransaksiDenganDetail>>

    @Query("SELECT COALESCE(SUM(total), 0) FROM transaksi")
    fun getTotalOmzet(): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(total), 0)
        FROM transaksi
        WHERE tanggal >= :awal AND tanggal < :akhir
    """)
    fun getOmzetPeriode(
        awal: Long,
        akhir: Long
    ): Flow<Double>

    @Delete
    suspend fun delete(transaksi: TransaksiEntity)
}
