package com.example.storeapp.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transaksi")
data class TransaksiEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val tanggal: Long,

    val total: Double,

    val metodePembayaran: String,

    val uangDibayar: Double = 0.0,

    val kembalian: Double = 0.0
)
