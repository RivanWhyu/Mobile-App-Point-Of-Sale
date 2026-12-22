package com.example.storeapp

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.storeapp.database.ProdukEntity
import com.example.storeapp.databinding.ItemKasirProdukBinding
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class ProdukKasirAdapter(
    private val onAddClick: (ProdukEntity) -> Unit
) : RecyclerView.Adapter<ProdukKasirAdapter.ProdukViewHolder>() {

    private val daftarProduk = mutableListOf<ProdukEntity>()

    inner class ProdukViewHolder(
        private val binding: ItemKasirProdukBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(produk: ProdukEntity) {
            // Memuat foto produk jika tersedia
            val imagePath = produk.imagePath
            if (!imagePath.isNullOrBlank()) {
                val file = File(imagePath)
                if (file.exists()) {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap != null) {
                        binding.imgProdukKasir.setImageBitmap(bitmap)
                        binding.imgProdukKasir.scaleType = ImageView.ScaleType.CENTER_CROP
                        binding.imgProdukKasir.visibility = View.VISIBLE
                        binding.txtGambarProduk.visibility = View.GONE
                    } else {
                        tampilkanDefaultEmoji()
                    }
                } else {
                    tampilkanDefaultEmoji()
                }
            } else {
                tampilkanDefaultEmoji()
            }

            binding.txtNamaProduk.text = produk.nama
            binding.txtHargaProduk.text = "Rp ${formatHarga(produk.harga)}"
            binding.txtStokProduk.text = "Stok: ${produk.stok}"

            binding.btnTambahProduk.isEnabled = produk.stok > 0
            binding.btnTambahProduk.alpha = if (produk.stok > 0) 1f else 0.4f

            binding.btnTambahProduk.setOnClickListener {
                if (produk.stok > 0) {
                    onAddClick(produk)
                }
            }
        }

        private fun tampilkanDefaultEmoji() {
            binding.imgProdukKasir.visibility = View.GONE
            binding.txtGambarProduk.visibility = View.VISIBLE
            binding.txtGambarProduk.text = "📦"
        }

        private fun formatHarga(harga: Double): String {
            val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            return DecimalFormat("#,##0", symbols).format(harga)
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ProdukViewHolder {
        val binding = ItemKasirProdukBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProdukViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ProdukViewHolder,
        position: Int
    ) {
        holder.bind(daftarProduk[position])
    }

    override fun getItemCount(): Int = daftarProduk.size

    fun submitList(data: List<ProdukEntity>) {
        daftarProduk.clear()
        daftarProduk.addAll(data)
        notifyDataSetChanged()
    }
}
