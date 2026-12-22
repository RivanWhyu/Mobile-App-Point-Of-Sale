package com.example.storeapp

import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.room.withTransaction
import com.example.storeapp.database.AppDatabase
import com.example.storeapp.database.DetailTransaksiEntity
import com.example.storeapp.database.ProdukEntity
import com.example.storeapp.database.TransaksiEntity
import com.example.storeapp.databinding.FragmentKasirBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import android.view.ViewGroup

class KasirFragment : Fragment(R.layout.fragment_kasir) {

    private var _binding: FragmentKasirBinding? = null
    private val binding get() = _binding!!

    private lateinit var database: AppDatabase
    private lateinit var adapter: ProdukKasirAdapter
    private lateinit var keranjangAdapter: KeranjangAdapter

    private var semuaProduk = listOf<ProdukEntity>()
    private val daftarKeranjang = mutableListOf<ItemKeranjang>()

    private var daftarKategori = listOf<String>()
    private var kategoriAktif = "Semua"
    private var kataKunci = ""
    private var sedangMemproses = false

    private var modalKeranjangDialog: BottomSheetDialog? = null
    private var txtTotalModalKeranjang: TextView? = null

    private val formatRupiah = NumberFormat.getCurrencyInstance(
        Locale("id", "ID")
    ).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    private class StokTidakCukupException(
        message: String
    ) : Exception(message)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        _binding = FragmentKasirBinding.bind(view)

        database = AppDatabase.getDatabase(requireContext())

        setupRecyclerView()
        setupKeranjang()
        setupSearch()
        setupKategori()
        amatiKategoriDatabase()

        binding.btnProsesPembayaran.setOnClickListener {
            if (daftarKeranjang.isNotEmpty() && !sedangMemproses) {
                tampilkanKonfirmasiPembayaran()
            }
        }

        amatiProdukDatabase()
        tampilkanKeranjang()
    }

    // =========================
    // DAFTAR PRODUK KASIR
    // =========================

    private fun setupRecyclerView() {
        adapter = ProdukKasirAdapter { produk ->
            tambahKeKeranjang(produk)
        }

        binding.rvProdukKasir.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = this@KasirFragment.adapter
        }
    }

    private fun amatiProdukDatabase() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                database.produkDao().getAllProduk().collectLatest { produk ->

                    semuaProduk = produk

                    // Perbarui data produk yang sudah ada di keranjang.
                    daftarKeranjang.indices.forEach { index ->
                        val item = daftarKeranjang[index]
                        val produkTerbaru = produk.find {
                            it.id == item.produk.id
                        }

                        if (produkTerbaru != null) {
                            daftarKeranjang[index] = item.copy(
                                produk = produkTerbaru
                            )
                        }
                    }

                    tampilkanProduk()
                    tampilkanKeranjang()
                }
            }
        }
    }

    private fun tampilkanProduk() {
        val hasilFilter = semuaProduk.filter { produk ->

            val cocokNama = produk.nama.contains(
                kataKunci,
                ignoreCase = true
            )

            val cocokKategori =
                kategoriAktif == "Semua" ||
                        produk.kategori.equals(
                            kategoriAktif,
                            ignoreCase = true
                        )

            cocokNama && cocokKategori
        }

        adapter.submitList(hasilFilter)
    }

    // =========================
    // PENCARIAN
    // =========================

    private fun setupSearch() {
        binding.edtCariProdukKasir.addTextChangedListener { teks ->
            kataKunci = teks.toString()
            tampilkanProduk()
        }
    }

    // =========================
    // FILTER KATEGORI
    // =========================

    private fun setupKategori() {
        binding.btnKategoriSemua.setOnClickListener {
            pilihKategori("Semua")
        }

        perbaruiTampilanKategori()
    }

    private fun amatiKategoriDatabase() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                database.kategoriDao()
                    .getAllKategori()
                    .collectLatest { kategoriDatabase ->

                        daftarKategori = kategoriDatabase.map {
                            it.namaKategori
                        }

                        // Jika kategori aktif sudah dihapus,
                        // kembalikan filter ke Semua.
                        if (
                            kategoriAktif != "Semua" &&
                            kategoriAktif !in daftarKategori
                        ) {
                            kategoriAktif = "Semua"
                        }

                        perbaruiTampilanKategori()
                        tampilkanProduk()
                    }
            }
        }
    }

    private fun pilihKategori(kategori: String) {
        kategoriAktif = kategori
        perbaruiTampilanKategori()
        tampilkanProduk()
    }

    private fun perbaruiTampilanKategori() {
        // Perbarui tampilan tombol Semua.
        val semuaAktif = kategoriAktif == "Semua"

        binding.btnKategoriSemua.setBackgroundResource(
            if (semuaAktif) {
                R.drawable.bg_kasir_chip_active
            } else {
                R.drawable.bg_kasir_chip
            }
        )

        binding.btnKategoriSemua.setTextColor(
            if (semuaAktif) {
                Color.WHITE
            } else {
                Color.parseColor("#344F80")
            }
        )

        // Bersihkan chip kategori sebelumnya.
        binding.containerKategori.removeAllViews()

        // Buat chip dari kategori yang tersimpan di Room.
        daftarKategori.forEach { namaKategori ->

            val chip = TextView(requireContext()).apply {
                text = namaKategori
                textSize = 13f
                gravity = android.view.Gravity.CENTER
                setPadding(dp(16), 0, dp(16), 0)

                isClickable = true
                isFocusable = true

                val aktif = kategoriAktif == namaKategori

                setBackgroundResource(
                    if (aktif) {
                        R.drawable.bg_kasir_chip_active
                    } else {
                        R.drawable.bg_kasir_chip
                    }
                )

                setTextColor(
                    if (aktif) {
                        Color.WHITE
                    } else {
                        Color.parseColor("#344F80")
                    }
                )

                setOnClickListener {
                    pilihKategori(namaKategori)
                }
            }

            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(34)
            ).apply {
                marginStart = dp(8)
            }

            binding.containerKategori.addView(chip, params)
        }
    }

    // =========================
    // KERANJANG
    // =========================

    private fun setupKeranjang() {
        keranjangAdapter = KeranjangAdapter(
            onTambah = { item ->
                tambahJumlah(item)
            },
            onKurang = { item ->
                kurangiJumlah(item)
            },
            onHapus = { item ->
                hapusDariKeranjang(item)
            }
        )

        // Buka Modal Keranjang saat mengklik bagian kiri/tengah Floating Cart
        val listenerBukaModal = View.OnClickListener {
            if (daftarKeranjang.isNotEmpty() && !sedangMemproses) {
                tampilkanModalKeranjang()
            }
        }

        binding.btnBukaKeranjangIcon.setOnClickListener(listenerBukaModal)
        binding.btnBukaKeranjangInfo.setOnClickListener(listenerBukaModal)
    }

    private fun tampilkanModalKeranjang() {
        if (daftarKeranjang.isEmpty() || sedangMemproses) return

        val dialog = BottomSheetDialog(requireContext())
        modalKeranjangDialog = dialog

        val dialogView = layoutInflater.inflate(R.layout.dialog_keranjang_belanja, null)
        dialog.setContentView(dialogView)

        val rvKeranjangModal = dialogView.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvKeranjangModal)
        val btnClose = dialogView.findViewById<ImageView>(R.id.btnCloseDialogKeranjang)
        val btnKosongkan = dialogView.findViewById<MaterialButton>(R.id.btnKosongkanKeranjang)
        val btnLanjutPembayaran = dialogView.findViewById<MaterialButton>(R.id.btnLanjutPembayaran)
        txtTotalModalKeranjang = dialogView.findViewById(R.id.txtTotalModalKeranjang)

        rvKeranjangModal.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = keranjangAdapter
        }

        val totalBelanja = daftarKeranjang.sumOf { it.subtotal }
        txtTotalModalKeranjang?.text = formatRupiah.format(totalBelanja)

        btnClose.setOnClickListener { dialog.dismiss() }

        btnKosongkan.setOnClickListener {
            daftarKeranjang.clear()
            tampilkanKeranjang()
            dialog.dismiss()
            Toast.makeText(
                requireContext(),
                "Keranjang berhasil dikosongkan",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnLanjutPembayaran.setOnClickListener {
            dialog.dismiss()
            tampilkanKonfirmasiPembayaran()
        }

        dialog.setOnDismissListener {
            modalKeranjangDialog = null
            txtTotalModalKeranjang = null
        }

        dialog.show()
    }

    private fun tambahKeKeranjang(produk: ProdukEntity) {
        if (sedangMemproses) return

        if (produk.stok <= 0) {
            Toast.makeText(
                requireContext(),
                "Stok produk habis",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val index = daftarKeranjang.indexOfFirst {
            it.produk.id == produk.id
        }

        if (index >= 0) {
            val itemLama = daftarKeranjang[index]

            if (itemLama.jumlah >= produk.stok) {
                Toast.makeText(
                    requireContext(),
                    "Jumlah pembelian sudah mencapai stok tersedia",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            daftarKeranjang[index] = itemLama.copy(
                produk = produk,
                jumlah = itemLama.jumlah + 1
            )
        } else {
            daftarKeranjang.add(
                ItemKeranjang(
                    produk = produk,
                    jumlah = 1
                )
            )
        }

        tampilkanKeranjang()
    }

    private fun tambahJumlah(item: ItemKeranjang) {
        if (sedangMemproses) return

        val index = daftarKeranjang.indexOfFirst {
            it.produk.id == item.produk.id
        }

        if (index == -1) return

        val itemLama = daftarKeranjang[index]

        if (itemLama.jumlah >= itemLama.produk.stok) {
            Toast.makeText(
                requireContext(),
                "Jumlah melebihi stok tersedia",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        daftarKeranjang[index] = itemLama.copy(
            jumlah = itemLama.jumlah + 1
        )

        tampilkanKeranjang()
    }

    private fun kurangiJumlah(item: ItemKeranjang) {
        if (sedangMemproses) return

        val index = daftarKeranjang.indexOfFirst {
            it.produk.id == item.produk.id
        }

        if (index == -1) return

        val itemLama = daftarKeranjang[index]

        if (itemLama.jumlah <= 1) {
            daftarKeranjang.removeAt(index)
        } else {
            daftarKeranjang[index] = itemLama.copy(
                jumlah = itemLama.jumlah - 1
            )
        }

        tampilkanKeranjang()
    }

    private fun hapusDariKeranjang(item: ItemKeranjang) {
        if (sedangMemproses) return

        daftarKeranjang.removeAll {
            it.produk.id == item.produk.id
        }

        tampilkanKeranjang()
    }

    private fun tampilkanKeranjang() {
        keranjangAdapter.submitList(daftarKeranjang.toList())

        val jumlahItem = daftarKeranjang.sumOf { it.jumlah }
        val totalBelanja = daftarKeranjang.sumOf { it.subtotal }

        if (daftarKeranjang.isNotEmpty()) {
            binding.cardFloatingKeranjang.visibility = View.VISIBLE
            binding.txtBadgeJumlahKeranjang.text = "$jumlahItem"
            binding.txtTotalKeranjang.text = formatRupiah.format(totalBelanja)
            txtTotalModalKeranjang?.text = formatRupiah.format(totalBelanja)
        } else {
            binding.cardFloatingKeranjang.visibility = View.GONE
            modalKeranjangDialog?.dismiss()
        }
    }

    // =========================
    // KONFIRMASI PEMBAYARAN
    // =========================

    private fun tampilkanKonfirmasiPembayaran() {
        if (daftarKeranjang.isEmpty() || sedangMemproses) return

        val dialogView = layoutInflater.inflate(R.layout.dialog_konfirmasi_pembayaran, null)
        val dialog = Dialog(requireContext(), android.R.style.Theme_Light_NoTitleBar_Fullscreen)
        dialog.setContentView(dialogView)

        val btnKembali = dialogView.findViewById<ImageView>(R.id.btnKembaliKonfirmasi)
        val btnBatal = dialogView.findViewById<MaterialButton>(R.id.btnBatalKonfirmasi)
        val btnKonfirmasi = dialogView.findViewById<MaterialButton>(R.id.btnKonfirmasiPembelian)
        val containerItems = dialogView.findViewById<LinearLayout>(R.id.containerItemKonfirmasi)
        val txtTotalKonfirmasi = dialogView.findViewById<TextView>(R.id.txtTotalKonfirmasi)
        val txtTotalJenisItem = dialogView.findViewById<TextView>(R.id.txtTotalJenisItem)

        containerItems.removeAllViews()

        val totalPcs = daftarKeranjang.sumOf { it.jumlah }
        val totalJenis = daftarKeranjang.size
        txtTotalJenisItem.text = "$totalPcs pcs • $totalJenis jenis"

        val totalHarga = daftarKeranjang.sumOf { it.subtotal }
        txtTotalKonfirmasi.text = formatRupiah.format(totalHarga)

        daftarKeranjang.forEach { item ->
            val itemView = layoutInflater.inflate(R.layout.item_konfirmasi_produk, containerItems, false)

            val img = itemView.findViewById<ImageView>(R.id.imgKonfirmasiProduk)
            val txtNama = itemView.findViewById<TextView>(R.id.txtNamaKonfirmasi)
            val txtKategori = itemView.findViewById<TextView>(R.id.txtKategoriKonfirmasi)
            val txtRincian = itemView.findViewById<TextView>(R.id.txtRincianJumlahHarga)
            val txtSubtotal = itemView.findViewById<TextView>(R.id.txtSubtotalKonfirmasi)

            txtNama.text = item.produk.nama
            txtKategori.text = item.produk.kategori
            txtRincian.text = "${item.jumlah} x Rp ${formatNominalSimple(item.produk.harga)}"
            txtSubtotal.text = "Rp ${formatNominalSimple(item.subtotal)}"

            if (!item.produk.imagePath.isNullOrBlank()) {
                val file = File(item.produk.imagePath)
                if (file.exists()) {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap != null) {
                        img.setImageBitmap(bitmap)
                        img.scaleType = ImageView.ScaleType.CENTER_CROP
                        img.imageTintList = null
                    } else {
                        img.setImageResource(R.drawable.outline_deployed_code_24)
                    }
                } else {
                    img.setImageResource(R.drawable.outline_deployed_code_24)
                }
            } else {
                img.setImageResource(R.drawable.outline_deployed_code_24)
            }

            containerItems.addView(itemView)
        }

        val batalkanDialog = View.OnClickListener {
            dialog.dismiss()
        }

        btnKembali.setOnClickListener(batalkanDialog)
        btnBatal.setOnClickListener(batalkanDialog)

        // Binding Views untuk Input Uang Diterima, Uang Cepat & Kembalian
        val edtUangDiterima = dialogView.findViewById<EditText>(R.id.edtUangDiterima)

        val btnUangPas = dialogView.findViewById<TextView>(R.id.btnUangPas)
        val btnUang5rb = dialogView.findViewById<TextView>(R.id.btnUang5rb)
        val btnUang10rb = dialogView.findViewById<TextView>(R.id.btnUang10rb)
        val btnUang20rb = dialogView.findViewById<TextView>(R.id.btnUang20rb)
        val btnUang50rb = dialogView.findViewById<TextView>(R.id.btnUang50rb)
        val btnUang100rb = dialogView.findViewById<TextView>(R.id.btnUang100rb)

        val cardKembalian = dialogView.findViewById<MaterialCardView>(R.id.cardKembalian)
        val txtLabelKembalian = dialogView.findViewById<TextView>(R.id.txtLabelKembalian)
        val txtNominalKembalian = dialogView.findViewById<TextView>(R.id.txtNominalKembalian)

        fun hitungKembalian() {
            val inputClean = edtUangDiterima.text.toString().replace("[^0-9]".toRegex(), "")

            if (inputClean.isBlank()) {
                cardKembalian.visibility = View.GONE
                btnKonfirmasi.isEnabled = false
                return
            }

            val nominalDiterima = inputClean.toDoubleOrNull() ?: 0.0

            cardKembalian.visibility = View.VISIBLE
            if (nominalDiterima >= totalHarga) {
                val kembalian = nominalDiterima - totalHarga
                cardKembalian.setCardBackgroundColor(Color.parseColor("#ECFDF5"))
                cardKembalian.strokeColor = Color.parseColor("#10B981")
                txtLabelKembalian.text = "KEMBALIAN"
                txtLabelKembalian.setTextColor(Color.parseColor("#047857"))
                txtNominalKembalian.text = formatRupiah.format(kembalian)
                txtNominalKembalian.setTextColor(Color.parseColor("#047857"))
                btnKonfirmasi.isEnabled = true
            } else {
                val kurang = totalHarga - nominalDiterima
                cardKembalian.setCardBackgroundColor(Color.parseColor("#FEF2F2"))
                cardKembalian.strokeColor = Color.parseColor("#EF4444")
                txtLabelKembalian.text = "UANG KURANG"
                txtLabelKembalian.setTextColor(Color.parseColor("#DC2626"))
                txtNominalKembalian.text = formatRupiah.format(kurang)
                txtNominalKembalian.setTextColor(Color.parseColor("#DC2626"))
                btnKonfirmasi.isEnabled = false
            }
        }

        // Format Otomatis Titik Ribuan pada Uang Diterima
        edtUangDiterima.addTextChangedListener(object : TextWatcher {
            private var currentText = ""

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val inputString = s.toString()
                if (inputString == currentText) return

                edtUangDiterima.removeTextChangedListener(this)

                val cleanString = inputString.replace("[^0-9]".toRegex(), "")

                if (cleanString.isNotEmpty()) {
                    var parsed = cleanString.toLongOrNull() ?: 0L
                    if (parsed > 999_999_999L) parsed = 999_999_999L

                    val formatted = DecimalFormat("#,###", DecimalFormatSymbols(Locale("id", "ID"))).format(parsed)

                    currentText = formatted
                    edtUangDiterima.setText(formatted)
                    edtUangDiterima.setSelection(formatted.length)
                } else {
                    currentText = ""
                    edtUangDiterima.setText("")
                }

                edtUangDiterima.addTextChangedListener(this)
                hitungKembalian()
            }
        })

        // Listener Pilihan Uang Cepat
        fun setUangDiterimaNominal(nominal: Long) {
            val formatted = DecimalFormat("#,###", DecimalFormatSymbols(Locale("id", "ID"))).format(nominal)
            edtUangDiterima.setText(formatted)
        }

        btnUangPas.setOnClickListener { setUangDiterimaNominal(totalHarga.toLong()) }
        btnUang5rb.setOnClickListener { setUangDiterimaNominal(5000L) }
        btnUang10rb.setOnClickListener { setUangDiterimaNominal(10000L) }
        btnUang20rb.setOnClickListener { setUangDiterimaNominal(20000L) }
        btnUang50rb.setOnClickListener { setUangDiterimaNominal(50000L) }
        btnUang100rb.setOnClickListener { setUangDiterimaNominal(100000L) }

        // Trigger awal (kartu kembalian tersembunyi sampai input terisi)
        hitungKembalian()

        btnKonfirmasi.setOnClickListener {
            btnKonfirmasi.isEnabled = false
            btnBatal.isEnabled = false
            btnKembali.isEnabled = false

            val inputClean = edtUangDiterima.text.toString().replace("[^0-9]".toRegex(), "")
            val uangDiterimaNominal = inputClean.toDoubleOrNull() ?: totalHarga

            prosesPembayaranDirect(dialog, btnKonfirmasi, "Tunai", uangDiterimaNominal)
        }

        dialog.show()
    }

    private fun prosesPembayaranDirect(
        dialog: Dialog,
        btnKonfirmasi: MaterialButton,
        metodePembayaran: String,
        uangDiterima: Double
    ) {
        if (daftarKeranjang.isEmpty() || sedangMemproses) return

        sedangMemproses = true
        tampilkanKeranjang()

        val keranjangUntukDiproses = daftarKeranjang.toList()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasilTransaksi = database.withTransaction {
                    val produkTerbaru = mutableListOf<Pair<ProdukEntity, Int>>()

                    // 1. Validasi stok ulang dari Room DB
                    for (item in keranjangUntukDiproses) {
                        val produk = database.produkDao().getProdukById(item.produk.id)
                            ?: throw StokTidakCukupException("Produk ${item.produk.nama} sudah tidak tersedia.")

                        if (produk.stok < item.jumlah) {
                            throw StokTidakCukupException(
                                "Stok ${produk.nama} tidak mencukupi.\nStok tersedia: ${produk.stok}"
                            )
                        }

                        produkTerbaru.add(produk to item.jumlah)
                    }

                    // 2. Hitung total berdasarkan harga terbaru
                    val totalTransaksi = produkTerbaru.sumOf { (produk, jumlah) ->
                        produk.harga * jumlah
                    }

                    val hitungKembalian = if (uangDiterima >= totalTransaksi) uangDiterima - totalTransaksi else 0.0

                    // 3. Simpan transaksi utama
                    val transaksiBaru = TransaksiEntity(
                        tanggal = System.currentTimeMillis(),
                        total = totalTransaksi,
                        metodePembayaran = metodePembayaran,
                        uangDibayar = uangDiterima,
                        kembalian = hitungKembalian
                    )

                    val idTransaksi = database.transaksiDao().insert(transaksiBaru)

                    // 4. Kurangi stok dan buat detail transaksi
                    val daftarDetail = produkTerbaru.map { (produk, jumlah) ->
                        val stokBerhasilDikurangi = database.produkDao().kurangiStok(
                            produkId = produk.id,
                            jumlah = jumlah
                        )

                        if (stokBerhasilDikurangi != 1) {
                            throw StokTidakCukupException("Stok ${produk.nama} berubah. Silakan periksa keranjang.")
                        }

                        DetailTransaksiEntity(
                            transaksiId = idTransaksi.toInt(),
                            produkId = produk.id,
                            namaProduk = produk.nama,
                            harga = produk.harga,
                            jumlah = jumlah,
                            subtotal = produk.harga * jumlah
                        )
                    }

                    // 5. Simpan semua detail transaksi secara atomik
                    database.detailTransaksiDao().insertAll(daftarDetail)

                    Pair(idTransaksi, totalTransaksi)
                }

                // 6. Bersihkan keranjang hanya setelah transaksi berhasil
                daftarKeranjang.clear()
                tampilkanKeranjang()
                dialog.dismiss()

                if (_binding != null && isAdded) {
                    val kembalian = if (uangDiterima > hasilTransaksi.second) uangDiterima - hasilTransaksi.second else 0.0
                    val pesanRincian = if (metodePembayaran == "Tunai") {
                        "Metode Pembayaran: Tunai (Cash)\n" +
                                "Total Tagihan: ${formatRupiah.format(hasilTransaksi.second)}\n" +
                                "Uang Diterima: ${formatRupiah.format(uangDiterima)}\n" +
                                "Kembalian: ${formatRupiah.format(kembalian)}"
                    } else {
                        "Metode Pembayaran: QRIS Toko\n" +
                                "Total Tagihan: ${formatRupiah.format(hasilTransaksi.second)}"
                    }

                    AlertDialog.Builder(requireContext())
                        .setTitle("Pembayaran Berhasil")
                        .setMessage(
                            "Transaksi berhasil dicatat ke database.\n\n" +
                                    "ID Transaksi: #${hasilTransaksi.first}\n\n" +
                                    pesanRincian
                        )
                        .setPositiveButton("OK", null)
                        .show()
                }

            } catch (e: StokTidakCukupException) {
                btnKonfirmasi.isEnabled = true
                if (_binding != null && isAdded) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Transaksi Gagal")
                        .setMessage(e.message ?: "Stok produk tidak mencukupi.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            } catch (e: Exception) {
                btnKonfirmasi.isEnabled = true
                if (_binding != null && isAdded) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Terjadi Kesalahan")
                        .setMessage(e.message ?: "Gagal menyimpan transaksi.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            } finally {
                sedangMemproses = false
                if (_binding != null) {
                    tampilkanKeranjang()
                }
            }
        }
    }

    private fun formatNominalSimple(nilai: Double): String {
        val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        return DecimalFormat("#,##0", symbols).format(nilai)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
