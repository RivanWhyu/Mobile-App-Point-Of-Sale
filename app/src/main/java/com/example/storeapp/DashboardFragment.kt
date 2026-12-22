package com.example.storeapp

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storeapp.database.AppDatabase
import com.example.storeapp.database.ProdukEntity
import com.example.storeapp.database.ProdukTerlaris
import com.example.storeapp.databinding.FragmentDashboardBinding
import kotlinx.coroutines.launch
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var database: AppDatabase

    // Batas stok untuk rekomendasi restok.
    private val batasStokRendah = 10

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentDashboardBinding.inflate(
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

        // Tampilkan logo & nama toko yang sudah disimpan.
        tampilkanIdentitasToko()

        // MENU KASIR
        binding.btnMenuKasir.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.frame_layout, KasirFragment())
                .addToBackStack(null)
                .commit()
        }

        // MENU PRODUK
        binding.btnMenuProduk.setOnClickListener {
            bukaMenu(R.id.produk)
        }

        // MENU RIWAYAT
        binding.btnMenuRiwayat.setOnClickListener {
            bukaMenu(R.id.riwayat)
        }

        // LIHAT SEMUA PRODUK
        binding.btnLihatSemua.setOnClickListener {
            bukaMenu(R.id.produk)
        }

        // Mulai mengamati database.
        amatiDataDashboard()
    }

    // ==========================================
    // MENAMPILKAN IDENTITAS TOKO (NAMA & LOGO)
    // ==========================================

    private fun tampilkanIdentitasToko() {

        val prefs = requireContext().getSharedPreferences(
            "profile_settings",
            Context.MODE_PRIVATE
        )

        val namaToko = prefs.getString("nama_toko", "Kasir Toko") ?: "Kasir Toko"
        binding.txtNamaTokoHeader.text = namaToko

        val pathLogo = prefs.getString("logo_toko_path", null)
        if (!pathLogo.isNullOrBlank()) {
            val fileLogo = File(pathLogo)
            if (fileLogo.exists()) {
                val bitmap = BitmapFactory.decodeFile(fileLogo.absolutePath)
                if (bitmap != null) {
                    binding.imgStore.apply {
                        setImageBitmap(bitmap)
                        imageTintList = null
                        setPadding(0, 0, 0, 0)
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                    return
                }
            }
        }

        // Tampilan default (apabila logo belum diunggah)
        binding.imgStore.apply {
            setImageResource(R.drawable.outline_deployed_code_24)
            imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.primary_blue)
            )
            val pad = (8 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
    }

    // ==========================================
    // NAVIGASI MENU
    // ==========================================

    private fun bukaMenu(menuId: Int) {

        (requireActivity() as MainActivity)
            .findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(
                R.id.bottomNavigationView
            )
            .selectedItemId = menuId
    }

    // ==========================================
    // MENGAMATI DATA DASHBOARD
    // ==========================================

    private fun amatiDataDashboard() {

        viewLifecycleOwner.lifecycleScope.launch {

            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {

                // 1. OMZET HARI INI
                launch {

                    val (awalHari, akhirHari) = getRentangHariIni()

                    database.transaksiDao()
                        .getOmzetPeriode(awalHari, akhirHari)
                        .collect { omzet ->

                            binding.txtTotalOmset.text =
                                "Rp ${formatRupiah(omzet)}"
                        }
                }

                // 2. LIMA PRODUK TERLARIS SEPANJANG WAKTU
                launch {

                    database.detailTransaksiDao()
                        .getProdukTerlaris()
                        .collect { daftar ->

                            tampilkanProdukTerlaris(daftar)
                        }
                }

                // 3. REKOMENDASI RESTOK
                launch {

                    database.produkDao()
                        .getProdukStokRendah(batasStokRendah)
                        .collect { daftar ->

                            tampilkanRekomendasiRestok(daftar)
                        }
                }

                // 4. METRIK INVENTORY (JENIS PRODUK, TOTAL STOK, NILAI BARANG)
                launch {

                    database.produkDao()
                        .getAllProduk()
                        .collect { daftarProduk ->

                            val jenisProduk = daftarProduk.size
                            val totalStok = daftarProduk.sumOf { it.stok }
                            val nilaiBarang = daftarProduk.sumOf { it.harga * it.stok }

                            binding.txtJumlahJenisProduk.text = "$jenisProduk"
                            binding.txtTotalStokBarang.text = "$totalStok Pcs"
                            binding.txtTotalNilaiBarang.text = "Rp ${formatRupiah(nilaiBarang)}"
                        }
                }
            }
        }
    }

    // ==========================================
    // RENTANG WAKTU HARI INI
    // ==========================================

    private fun getRentangHariIni(): Pair<Long, Long> {

        val kalender = Calendar.getInstance()

        kalender.set(Calendar.HOUR_OF_DAY, 0)
        kalender.set(Calendar.MINUTE, 0)
        kalender.set(Calendar.SECOND, 0)
        kalender.set(Calendar.MILLISECOND, 0)

        val awalHari = kalender.timeInMillis

        kalender.add(Calendar.DAY_OF_MONTH, 1)

        val akhirHari = kalender.timeInMillis

        return Pair(awalHari, akhirHari)
    }

    // ==========================================
    // PRODUK TERLARIS
    // ==========================================

    private fun tampilkanProdukTerlaris(
        daftar: List<ProdukTerlaris>
    ) {

        val container = binding.containerProdukTerlaris
        container.removeAllViews()

        if (daftar.isEmpty()) {
            container.addView(
                buatPesanKosong(
                    "Belum ada transaksi penjualan."
                )
            )
            return
        }

        daftar.take(5).forEachIndexed { index, produk ->

            val baris = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(10), dp(4), dp(10))
            }

            val nomor = TextView(requireContext()).apply {
                text = "${index + 1}"
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(resources.getColor(R.color.dashboard_blue, null))
                setTypeface(null, android.graphics.Typeface.BOLD)
                background = ResourcesCompat.getDrawable(resources, R.drawable.bg_pill_blue, null)
            }

            val informasi = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), 0, dp(8), 0)
            }

            val nama = TextView(requireContext()).apply {
                text = produk.namaProduk
                textSize = 14f
                setTextColor(
                    resources.getColor(R.color.dashboard_text, null)
                )
                setTypeface(null, android.graphics.Typeface.BOLD)
                maxLines = 2
            }

            val jumlah = TextView(requireContext()).apply {
                text = "${produk.totalTerjual} pcs terjual"
                textSize = 12f
                setTextColor(
                    resources.getColor(R.color.dashboard_gray, null)
                )
            }

            informasi.addView(nama)
            informasi.addView(jumlah)

            val pendapatan = TextView(requireContext()).apply {
                text = "Rp ${formatRupiah(produk.totalPendapatan)}"
                textSize = 13f
                setTextColor(
                    resources.getColor(R.color.dashboard_blue, null)
                )
                setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = Gravity.END
            }

            baris.addView(
                nomor,
                LinearLayout.LayoutParams(
                    dp(26),
                    dp(26)
                )
            )

            baris.addView(
                informasi,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            baris.addView(
                pendapatan,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            container.addView(baris)

            if (index < daftar.take(5).lastIndex) {
                container.addView(buatPemisah())
            }
        }
    }

    // ==========================================
    // REKOMENDASI RESTOK
    // ==========================================

    private fun tampilkanRekomendasiRestok(
        daftar: List<ProdukEntity>
    ) {

        val container = binding.containerRekomendasiRestok
        container.removeAllViews()

        if (daftar.isEmpty()) {
            container.addView(
                buatPesanKosong(
                    "Semua stok produk masih mencukupi."
                )
            )
            return
        }

        daftar.forEachIndexed { index, produk ->

            val baris = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(10), dp(4), dp(10))
            }

            val informasi = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
            }

            val nama = TextView(requireContext()).apply {
                text = produk.nama
                textSize = 14f
                setTextColor(
                    resources.getColor(R.color.dashboard_text, null)
                )
                setTypeface(null, android.graphics.Typeface.BOLD)
                maxLines = 2
            }

            val keterangan = TextView(requireContext()).apply {
                text = "Stok menipis, segera restok"
                textSize = 12f
                setTextColor(
                    resources.getColor(R.color.dashboard_gray, null)
                )
            }

            informasi.addView(nama)
            informasi.addView(keterangan)

            val stok = TextView(requireContext()).apply {
                text = "Sisa ${produk.stok} pcs"
                textSize = 12f
                setTextColor(
                    resources.getColor(R.color.dashboard_red, null)
                )
                setTypeface(null, android.graphics.Typeface.BOLD)
                background = ResourcesCompat.getDrawable(resources, R.drawable.bg_pill_orange, null)
                setPadding(dp(10), dp(4), dp(10), dp(4))
            }

            baris.addView(
                informasi,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            baris.addView(
                stok,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            container.addView(baris)

            if (index < daftar.lastIndex) {
                container.addView(buatPemisah())
            }
        }
    }

    // ==========================================
    // PESAN KOSONG
    // ==========================================

    private fun buatPesanKosong(pesan: String): TextView {

        return TextView(requireContext()).apply {
            text = pesan
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(
                resources.getColor(R.color.dashboard_gray, null)
            )
            setPadding(dp(8), dp(20), dp(8), dp(20))
        }
    }

    // ==========================================
    // PEMISAH
    // ==========================================

    private fun buatPemisah(): View {

        return View(requireContext()).apply {
            setBackgroundColor(
                resources.getColor(R.color.dashboard_border, null)
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
            )
        }
    }

    // ==========================================
    // FORMAT RUPIAH
    // ==========================================

    private fun formatRupiah(nilai: Double): String {

        val simbol = DecimalFormatSymbols(
            Locale("id", "ID")
        ).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }

        return DecimalFormat("#,##0", simbol).format(nilai)
    }

    // ==========================================
    // KONVERSI DP
    // ==========================================

    private fun dp(nilai: Int): Int {

        return (
                nilai * resources.displayMetrics.density
                ).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
