package com.example.storeapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.storeapp.databinding.ItemKeranjangBinding
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class KeranjangAdapter(
    private val onTambah: (ItemKeranjang) -> Unit,
    private val onKurang: (ItemKeranjang) -> Unit,
    private val onHapus: (ItemKeranjang) -> Unit
) : RecyclerView.Adapter<KeranjangAdapter.KeranjangViewHolder>() {

    private val daftarItem = mutableListOf<ItemKeranjang>()

    inner class KeranjangViewHolder(
        private val binding: ItemKeranjangBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ItemKeranjang) {
            binding.txtNamaItemKeranjang.text = item.produk.nama

            binding.txtHargaItemKeranjang.text =
                "Rp ${formatNominal(item.produk.harga)} / pcs"

            binding.txtSubtotalItemKeranjang.text =
                "Rp ${formatNominal(item.subtotal)}"

            binding.txtJumlahItemKeranjang.text =
                "${item.jumlah} pcs"

            binding.btnTambahJumlah.isEnabled = item.jumlah < item.produk.stok
            binding.btnTambahJumlah.alpha = if (item.jumlah < item.produk.stok) 1f else 0.4f

            binding.btnTambahJumlah.setOnClickListener { onTambah(item) }
            binding.btnKurangiJumlah.setOnClickListener { onKurang(item) }
            binding.btnHapusItem.setOnClickListener { onHapus(item) }
        }

        private fun formatNominal(nilai: Double): String {
            val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            return DecimalFormat("#,##0", symbols).format(nilai)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): KeranjangViewHolder {
        val binding = ItemKeranjangBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return KeranjangViewHolder(binding)
    }

    override fun onBindViewHolder(holder: KeranjangViewHolder, position: Int) {
        holder.bind(daftarItem[position])
    }

    override fun getItemCount(): Int = daftarItem.size

    fun submitList(data: List<ItemKeranjang>) {
        daftarItem.clear()
        daftarItem.addAll(data)
        notifyDataSetChanged()
    }
}
