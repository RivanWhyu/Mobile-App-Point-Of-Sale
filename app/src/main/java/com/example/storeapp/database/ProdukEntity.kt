package com.example.storeapp.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "produk")
data class ProdukEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val nama: String,

    val harga: Double,

    val stok: Int,

    val imagePath: String? = null,

    @ColumnInfo(defaultValue = "'Lainnya'")
    val kategori: String = "Lainnya"
)
