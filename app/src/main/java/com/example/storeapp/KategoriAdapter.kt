package com.example.storeapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.storeapp.database.KategoriDenganJumlahProduk
import com.example.storeapp.databinding.ItemKategoriBinding

class KategoriAdapter(
    private val onLihat: (KategoriDenganJumlahProduk) -> Unit,
    private val onEdit: (KategoriDenganJumlahProduk) -> Unit,
    private val onHapus: (KategoriDenganJumlahProduk) -> Unit
) : RecyclerView.Adapter<KategoriAdapter.KategoriViewHolder>() {

    private val daftarKategori =
        mutableListOf<KategoriDenganJumlahProduk>()

    inner class KategoriViewHolder(
        val binding: ItemKategoriBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): KategoriViewHolder {
        val binding = ItemKategoriBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return KategoriViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: KategoriViewHolder,
        position: Int
    ) {
        val kategori = daftarKategori[position]

        with(holder.binding) {
            txtNamaKategori.text = kategori.namaKategori
            txtJumlahProdukKategori.text =
                "${kategori.jumlahProduk} produk"

            btnLihatKategori.setOnClickListener {
                onLihat(kategori)
            }

            btnEditKategori.setOnClickListener {
                onEdit(kategori)
            }

            btnHapusKategori.setOnClickListener {
                onHapus(kategori)
            }
        }
    }

    override fun getItemCount(): Int = daftarKategori.size

    fun submitList(data: List<KategoriDenganJumlahProduk>) {
        daftarKategori.clear()
        daftarKategori.addAll(data)
        notifyDataSetChanged()
    }
}