package com.example.storeapp

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.storeapp.database.ProdukEntity
import com.example.storeapp.databinding.ItemProdukKategoriBinding
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class DetailKategoriAdapter(
    private val onKeluarkan: (ProdukEntity) -> Unit
) : RecyclerView.Adapter<DetailKategoriAdapter.ViewHolder>() {

    private val daftarProduk = mutableListOf<ProdukEntity>()

    inner class ViewHolder(
        private val binding: ItemProdukKategoriBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(produk: ProdukEntity) {
            binding.txtNamaProdukKategori.text = produk.nama
            binding.txtHargaProdukKategori.text = "Rp ${formatHarga(produk.harga)}"
            binding.txtStokProdukKategori.text = "Stok: ${produk.stok}"

            // Memuat foto produk jika ada
            val path = produk.imagePath
            if (!path.isNullOrBlank()) {
                val file = File(path)
                if (file.exists()) {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap != null) {
                        binding.imgProdukKategori.setImageBitmap(bitmap)
                        binding.imgProdukKategori.scaleType = ImageView.ScaleType.CENTER_CROP
                        binding.imgProdukKategori.imageTintList = null
                    } else {
                        binding.imgProdukKategori.setImageResource(R.drawable.outline_deployed_code_24)
                    }
                } else {
                    binding.imgProdukKategori.setImageResource(R.drawable.outline_deployed_code_24)
                }
            } else {
                binding.imgProdukKategori.setImageResource(R.drawable.outline_deployed_code_24)
            }

            binding.btnKeluarkanProduk.setOnClickListener {
                onKeluarkan(produk)
            }
        }

        private fun formatHarga(harga: Double): String {
            val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            return DecimalFormat("#,##0", symbols).format(harga)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProdukKategoriBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(daftarProduk[position])
    }

    override fun getItemCount(): Int = daftarProduk.size

    fun submitList(data: List<ProdukEntity>) {
        daftarProduk.clear()
        daftarProduk.addAll(data)
        notifyDataSetChanged()
    }
}
