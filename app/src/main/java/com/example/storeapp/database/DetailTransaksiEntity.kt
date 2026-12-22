package com.example.storeapp.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Embedded
import androidx.room.Relation

@Entity(
    tableName = "detail_transaksi",
    foreignKeys = [
        ForeignKey(
            entity = TransaksiEntity::class,
            parentColumns = ["id"],
            childColumns = ["transaksiId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProdukEntity::class,
            parentColumns = ["id"],
            childColumns = ["produkId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("transaksiId"),
        Index("produkId")
    ]
)
data class DetailTransaksiEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val transaksiId: Int,

    val produkId: Int?,

    val namaProduk: String,

    val harga: Double,

    val jumlah: Int,

    val subtotal: Double
)

data class TransaksiDenganDetail(

    @Embedded
    val transaksi: TransaksiEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "transaksiId"
    )
    val detail: List<DetailTransaksiEntity>
)
