package com.example.storeapp

import android.app.DatePickerDialog
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.storeapp.database.AppDatabase
import com.example.storeapp.database.TransaksiDenganDetail
import com.example.storeapp.databinding.FragmentRiwayatBinding
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class RiwayatFragment : Fragment() {

    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!

    private lateinit var database: AppDatabase
    private lateinit var adapter: RiwayatAdapter

    private var semuaTransaksi = listOf<TransaksiDenganDetail>()

    enum class ModeFilterPeriode { SEMUA, HARI_INI, BULAN_INI, CUSTOM_TANGGAL }

    private var modeFilterAktif = ModeFilterPeriode.SEMUA
    private var tanggalCustomDipilih: Long? = null
    private var kataKunci = ""

    private val rupiah = NumberFormat.getCurrencyInstance(
        Locale("id", "ID")
    ).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    private val formatTanggal = SimpleDateFormat(
        "dd MMMM yyyy",
        Locale("id", "ID")
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatBinding.inflate(
            inflater,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        database = AppDatabase.getDatabase(requireContext())

        setupRecyclerView()
        setupPencarian()
        setupFilterTanggal()
        amatiTransaksi()
    }

    // =========================
    // RECYCLERVIEW
    // =========================

    private fun setupRecyclerView() {
        adapter = RiwayatAdapter { transaksi ->
            tampilkanDetailTransaksi(transaksi)
        }

        binding.rvRiwayatTransaksi.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@RiwayatFragment.adapter
            isNestedScrollingEnabled = false
        }
    }

    // =========================
    // AMATI DATABASE
    // =========================

    private fun amatiTransaksi() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                database.transaksiDao()
                    .getTransaksiDenganDetail()
                    .collectLatest { data ->
                        semuaTransaksi = data
                        tampilkanTransaksi()
                    }
            }
        }
    }

    // =========================
    // PENCARIAN
    // =========================

    private fun setupPencarian() {
        binding.edtCariRiwayat.addTextChangedListener { teks ->
            kataKunci = teks.toString()
            tampilkanTransaksi()
        }
    }

    // =========================
    // FILTER PERIODE WAKTU
    // =========================

    private fun setupFilterTanggal() {
        binding.btnFilterSemua.setOnClickListener {
            modeFilterAktif = ModeFilterPeriode.SEMUA
            perbaruiTampilanFilterChip()
            tampilkanTransaksi()
        }

        binding.btnFilterHariIni.setOnClickListener {
            modeFilterAktif = ModeFilterPeriode.HARI_INI
            perbaruiTampilanFilterChip()
            tampilkanTransaksi()
        }

        binding.btnFilterBulanIni.setOnClickListener {
            modeFilterAktif = ModeFilterPeriode.BULAN_INI
            perbaruiTampilanFilterChip()
            tampilkanTransaksi()
        }

        binding.btnFilterPilihTanggal.setOnClickListener {
            pilihTanggalCustom()
        }

        perbaruiTampilanFilterChip()
    }

    private fun perbaruiTampilanFilterChip() {
        val isSemua = modeFilterAktif == ModeFilterPeriode.SEMUA
        val isHariIni = modeFilterAktif == ModeFilterPeriode.HARI_INI
        val isBulanIni = modeFilterAktif == ModeFilterPeriode.BULAN_INI
        val isCustom = modeFilterAktif == ModeFilterPeriode.CUSTOM_TANGGAL

        binding.btnFilterSemua.setBackgroundResource(
            if (isSemua) R.drawable.bg_kasir_chip_active else R.drawable.bg_kasir_chip
        )
        binding.btnFilterSemua.setTextColor(
            if (isSemua) Color.WHITE else Color.parseColor("#64748B")
        )

        binding.btnFilterHariIni.setBackgroundResource(
            if (isHariIni) R.drawable.bg_kasir_chip_active else R.drawable.bg_kasir_chip
        )
        binding.btnFilterHariIni.setTextColor(
            if (isHariIni) Color.WHITE else Color.parseColor("#64748B")
        )

        binding.btnFilterBulanIni.setBackgroundResource(
            if (isBulanIni) R.drawable.bg_kasir_chip_active else R.drawable.bg_kasir_chip
        )
        binding.btnFilterBulanIni.setTextColor(
            if (isBulanIni) Color.WHITE else Color.parseColor("#64748B")
        )

        binding.btnFilterPilihTanggal.setBackgroundResource(
            if (isCustom) R.drawable.bg_kasir_chip_active else R.drawable.bg_kasir_chip
        )
        binding.txtLabelPilihTanggal.setTextColor(
            if (isCustom) Color.WHITE else Color.parseColor("#64748B")
        )
        binding.imgIconCalendar.imageTintList = ColorStateList.valueOf(
            if (isCustom) Color.WHITE else Color.parseColor("#64748B")
        )

        binding.txtStatusPeriodeAktif.text = when (modeFilterAktif) {
            ModeFilterPeriode.SEMUA -> "Semua Riwayat"
            ModeFilterPeriode.HARI_INI -> "Hari Ini"
            ModeFilterPeriode.BULAN_INI -> "Bulan Ini"
            ModeFilterPeriode.CUSTOM_TANGGAL -> {
                tanggalCustomDipilih?.let {
                    SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date(it))
                } ?: "Filter Tanggal"
            }
        }
    }

    private fun pilihTanggalCustom() {
        val kalender = Calendar.getInstance()

        DatePickerDialog(
            requireContext(),
            { _, tahun, bulan, hari ->
                val tanggalDipilih = Calendar.getInstance().apply {
                    set(Calendar.YEAR, tahun)
                    set(Calendar.MONTH, bulan)
                    set(Calendar.DAY_OF_MONTH, hari)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                tanggalCustomDipilih = tanggalDipilih.timeInMillis
                modeFilterAktif = ModeFilterPeriode.CUSTOM_TANGGAL

                val labelTanggal = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date(tanggalDipilih.timeInMillis))
                binding.txtLabelPilihTanggal.text = labelTanggal

                perbaruiTampilanFilterChip()
                tampilkanTransaksi()

                Toast.makeText(
                    requireContext(),
                    "Filter: $labelTanggal",
                    Toast.LENGTH_SHORT
                ).show()
            },
            kalender.get(Calendar.YEAR),
            kalender.get(Calendar.MONTH),
            kalender.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // =========================
    // TAMPILKAN TRANSAKSI
    // =========================

    private fun tampilkanTransaksi() {

        val (awalPeriode, akhirPeriode) = when (modeFilterAktif) {
            ModeFilterPeriode.SEMUA -> Pair(null, null)

            ModeFilterPeriode.HARI_INI -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val awal = cal.timeInMillis
                cal.add(Calendar.DAY_OF_MONTH, 1)
                Pair(awal, cal.timeInMillis)
            }

            ModeFilterPeriode.BULAN_INI -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val awal = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                Pair(awal, cal.timeInMillis)
            }

            ModeFilterPeriode.CUSTOM_TANGGAL -> {
                tanggalCustomDipilih?.let { awal ->
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = awal
                    }
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                    Pair(awal, cal.timeInMillis)
                } ?: Pair(null, null)
            }
        }

        val hasilFilter = semuaTransaksi.filter { item ->
            val transaksi = item.transaksi

            val cocokPencarian =
                kataKunci.isBlank() ||
                        transaksi.id.toString().contains(kataKunci) ||
                        transaksi.metodePembayaran.contains(
                            kataKunci,
                            ignoreCase = true
                        ) ||
                        item.detail.any {
                            it.namaProduk.contains(
                                kataKunci,
                                ignoreCase = true
                            )
                        }

            val cocokPeriode = if (awalPeriode != null && akhirPeriode != null) {
                transaksi.tanggal >= awalPeriode && transaksi.tanggal < akhirPeriode
            } else true

            cocokPencarian && cocokPeriode
        }

        adapter.submitList(hasilFilter)

        binding.txtRiwayatKosong.visibility =
            if (hasilFilter.isEmpty()) View.VISIBLE
            else View.GONE

        binding.rvRiwayatTransaksi.visibility =
            if (hasilFilter.isEmpty()) View.GONE
            else View.VISIBLE

        binding.txtRiwayatKosong.text =
            if (semuaTransaksi.isEmpty()) {
                "Belum ada transaksi"
            } else {
                "Transaksi tidak ditemukan"
            }
    }

    // =========================
    // DETAIL TRANSAKSI
    // =========================

    private fun tampilkanDetailTransaksi(
        item: TransaksiDenganDetail
    ) {
        val transaksi = item.transaksi

        val dialogView = layoutInflater.inflate(R.layout.dialog_detail_transaksi, null)
        val dialog = Dialog(requireContext(), android.R.style.Theme_Light_NoTitleBar_Fullscreen)
        dialog.setContentView(dialogView)

        val btnClose = dialogView.findViewById<ImageView>(R.id.btnCloseDetailTransaksi)
        val txtIdTransaksi = dialogView.findViewById<TextView>(R.id.txtDetailIdTransaksi)
        val txtTanggalTransaksi = dialogView.findViewById<TextView>(R.id.txtDetailTanggalTransaksi)
        val txtJamTransaksi = dialogView.findViewById<TextView>(R.id.txtDetailJamTransaksi)
        val containerItems = dialogView.findViewById<LinearLayout>(R.id.containerDetailProdukItems)

        val txtTotalHargaProduk = dialogView.findViewById<TextView>(R.id.txtTotalHargaProduk)
        val txtUangDibayar = dialogView.findViewById<TextView>(R.id.txtUangDibayar)
        val txtKembalian = dialogView.findViewById<TextView>(R.id.txtKembalian)

        // 1. Tampilkan ID Transaksi
        txtIdTransaksi.text = "#${transaksi.id}"

        // 2. Format Tanggal & Jam (Contoh: 15 Des 2026, 10:58)
        val formatTgl = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
        val formatJam = SimpleDateFormat("HH:mm", Locale("id", "ID"))
        val date = Date(transaksi.tanggal)

        txtTanggalTransaksi.text = formatTgl.format(date)
        txtJamTransaksi.text = formatJam.format(date)

        // 3. Tampilkan Rincian Produk
        containerItems.removeAllViews()

        viewLifecycleOwner.lifecycleScope.launch {
            item.detail.forEachIndexed { index, detail ->
                val itemView = layoutInflater.inflate(R.layout.item_detail_transaksi_produk, containerItems, false)

                val imgFoto = itemView.findViewById<ImageView>(R.id.imgDetailProdukFoto)
                val txtNama = itemView.findViewById<TextView>(R.id.txtDetailNamaProduk)
                val txtRincian = itemView.findViewById<TextView>(R.id.txtDetailRincianJumlahHarga)
                val txtSubtotal = itemView.findViewById<TextView>(R.id.txtDetailSubtotalProduk)

                txtNama.text = detail.namaProduk
                txtRincian.text = "${detail.jumlah} x ${rupiah.format(detail.harga)}"
                txtSubtotal.text = rupiah.format(detail.subtotal)

                // Muat foto produk jika ada
                val idProd = detail.produkId
                val produk = if (idProd != null) {
                    withContext(Dispatchers.IO) {
                        database.produkDao().getProdukById(idProd)
                    }
                } else null

                val imagePath = produk?.imagePath
                if (!imagePath.isNullOrBlank()) {
                    val file = File(imagePath)
                    if (file.exists()) {
                        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                        if (bitmap != null) {
                            imgFoto.setImageBitmap(bitmap)
                            imgFoto.scaleType = ImageView.ScaleType.CENTER_CROP
                            imgFoto.imageTintList = null
                        } else {
                            imgFoto.setImageResource(R.drawable.outline_deployed_code_24)
                        }
                    } else {
                        imgFoto.setImageResource(R.drawable.outline_deployed_code_24)
                    }
                } else {
                    imgFoto.setImageResource(R.drawable.outline_deployed_code_24)
                }

                containerItems.addView(itemView)

                if (index < item.detail.lastIndex) {
                    val divider = View(requireContext()).apply {
                        setBackgroundColor(Color.parseColor("#F1F5F9"))
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (resources.displayMetrics.density * 1).toInt()
                        )
                    }
                    containerItems.addView(divider)
                }
            }
        }

        // 4. Ringkasan Pembayaran
        val totalHarga = transaksi.total
        txtTotalHargaProduk.text = rupiah.format(totalHarga)

        // Penanganan Transaksi Lama (jika uangDibayar <= 0.0)
        val nominalDibayar = if (transaksi.uangDibayar > 0.0) transaksi.uangDibayar else totalHarga
        val nominalKembalian = if (transaksi.uangDibayar > 0.0) transaksi.kembalian else 0.0

        txtUangDibayar.text = rupiah.format(nominalDibayar)
        txtKembalian.text = rupiah.format(nominalKembalian)

        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
