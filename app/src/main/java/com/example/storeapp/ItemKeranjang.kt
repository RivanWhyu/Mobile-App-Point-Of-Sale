package com.example.storeapp

import com.example.storeapp.database.ProdukEntity

data class ItemKeranjang(
    val produk: ProdukEntity,
    val jumlah: Int
) {
    val subtotal: Double
        get() = produk.harga * jumlah
}
