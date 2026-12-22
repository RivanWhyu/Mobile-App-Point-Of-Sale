package com.example.storeapp.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "kategori",
    indices = [
        Index(value = ["namaKategori"], unique = true)
    ]
)
data class KategoriEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val namaKategori: String
)