package com.example.storeapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.storeapp.database.TransaksiDenganDetail
import com.example.storeapp.databinding.ItemRiwayatBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RiwayatAdapter(
    private val onClick: (TransaksiDenganDetail) -> Unit
) : RecyclerView.Adapter<RiwayatAdapter.ViewHolder>() {

    private val daftarTransaksi =
        mutableListOf<TransaksiDenganDetail>()

    private val rupiah = NumberFormat.getCurrencyInstance(
        Locale("id", "ID")
    ).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    private val formatTanggal = SimpleDateFormat(
        "dd MMMM yyyy, HH:mm",
        Locale("id", "ID")
    )

    fun submitList(data: List<TransaksiDenganDetail>) {
        daftarTransaksi.clear()
        daftarTransaksi.addAll(data)
        notifyDataSetChanged()
    }

    inner class ViewHolder(
        private val binding: ItemRiwayatBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TransaksiDenganDetail) {
            val transaksi = item.transaksi

            binding.txtIdTransaksi.text =
                "Transaksi #${transaksi.id}"

            binding.txtMetodePembayaran.text =
                transaksi.metodePembayaran

            binding.txtTanggalTransaksi.text =
                formatTanggal.format(Date(transaksi.tanggal))

            binding.txtTotalTransaksi.text =
                rupiah.format(transaksi.total)

            binding.root.setOnClickListener {
                onClick(item)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {
        val binding = ItemRiwayatBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return ViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {
        holder.bind(daftarTransaksi[position])
    }

    override fun getItemCount(): Int =
        daftarTransaksi.size
}