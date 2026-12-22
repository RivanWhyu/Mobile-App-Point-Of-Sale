package com.example.storeapp

import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storeapp.database.AppDatabase
import com.example.storeapp.database.ProdukEntity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalCoroutinesApi::class)
class ProdukFragment : Fragment() {

    private lateinit var containerProduk: LinearLayout
    private lateinit var edtCariProduk: EditText
    private lateinit var database: AppDatabase

    private val keywordProduk = MutableStateFlow("")

    private var imagePathSementara: String? = null
    private var onImagePickedCallback: ((String?) -> Unit)? = null

    private val pilihGambarLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                val path = simpanGambarKeInternal(uri)
                imagePathSementara = path
                onImagePickedCallback?.invoke(path)
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_produk,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        database = AppDatabase.getDatabase(requireContext())

        containerProduk = view.findViewById(R.id.containerProduk)
        edtCariProduk = view.findViewById(R.id.edtCariProduk)

        // Mengamati perubahan data produk dari Room.
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                keywordProduk
                    .flatMapLatest { keyword ->
                        database.produkDao().searchProduk(keyword)
                    }
                    .collectLatest { daftarProduk ->
                        tampilkanProduk(daftarProduk)
                    }
            }
        }

        view.findViewById<View>(R.id.btnManajemenKategori)?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(
                    R.id.frame_layout,
                    KategoriManagementFragment()
                )
                .addToBackStack("manajemen_kategori")
                .commit()
        }

        // Pencarian produk.
        edtCariProduk.addTextChangedListener(
            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    keywordProduk.value =
                        s?.toString()?.trim() ?: ""
                }

                override fun afterTextChanged(s: Editable?) {}
            }
        )

        // Tombol tambah produk.
        view.findViewById<View>(R.id.btnTambahProduk)
            .setOnClickListener {
                tampilkanDialogProduk()
            }
    }

    // Menampilkan daftar produk dari database.
    private fun tampilkanProduk(data: List<ProdukEntity>) {

        containerProduk.removeAllViews()

        if (data.isEmpty()) {

            val emptyView = TextView(requireContext()).apply {

                text = if (keywordProduk.value.isBlank()) {
                    "Belum ada produk.\nTekan tombol Tambah untuk memasukkan produk."
                } else {
                    "Produk tidak ditemukan"
                }

                textSize = 14f

                setTextColor(
                    resources.getColor(
                        R.color.dashboard_gray,
                        null
                    )
                )

                gravity = Gravity.CENTER

                setPadding(
                    dp(10),
                    dp(35),
                    dp(10),
                    dp(35)
                )
            }

            containerProduk.addView(emptyView)
            return
        }

        data.forEach { produk ->

            val itemView = layoutInflater.inflate(
                R.layout.item_produk,
                containerProduk,
                false
            )

            val imgProduk = itemView.findViewById<ImageView>(R.id.imgProduk)
            val txtNama = itemView.findViewById<TextView>(R.id.txtNamaProduk)
            val txtHarga = itemView.findViewById<TextView>(R.id.txtHargaProduk)
            val txtStok = itemView.findViewById<TextView>(R.id.txtStokProduk)
            val btnEdit = itemView.findViewById<View>(R.id.btnEditProduk)
            val btnHapus = itemView.findViewById<View>(R.id.btnHapusProduk)

            // Memuat foto produk jika tersedia
            if (!produk.imagePath.isNullOrBlank()) {
                val file = File(produk.imagePath)
                if (file.exists()) {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    if (bitmap != null) {
                        imgProduk.setImageBitmap(bitmap)
                        imgProduk.scaleType = ImageView.ScaleType.CENTER_CROP
                        imgProduk.imageTintList = null
                        imgProduk.setPadding(0, 0, 0, 0)
                    } else {
                        tampilkanDefaultIcon(imgProduk)
                    }
                } else {
                    tampilkanDefaultIcon(imgProduk)
                }
            } else {
                tampilkanDefaultIcon(imgProduk)
            }

            txtNama.text = produk.nama
            txtHarga.text = "Rp ${formatHarga(produk.harga)}"
            txtStok.text = "Stok: ${produk.stok} pcs"

            btnEdit.setOnClickListener {
                tampilkanDialogProduk(produk)
            }

            btnHapus.setOnClickListener {
                konfirmasiHapus(produk)
            }

            containerProduk.addView(itemView)
        }
    }

    private fun tampilkanDefaultIcon(imgProduk: ImageView) {
        imgProduk.setImageResource(R.drawable.outline_deployed_code_24)
        imgProduk.scaleType = ImageView.ScaleType.FIT_CENTER
        imgProduk.imageTintList = ColorStateList.valueOf(Color.parseColor("#1652F0"))
        val p = dp(10)
        imgProduk.setPadding(p, p, p, p)
    }

    // Dialog kustom Tambah & Edit Produk sesuai referensi desain
    private fun tampilkanDialogProduk(produkLama: ProdukEntity? = null) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_tambah_produk, null)

        val dialog = Dialog(requireContext(), android.R.style.Theme_Light_NoTitleBar_Fullscreen)
        dialog.setContentView(dialogView)

        // Binding Views dari dialog
        val btnKembali = dialogView.findViewById<ImageView>(R.id.btnKembali)
        val txtJudulHeader = dialogView.findViewById<TextView>(R.id.txtJudulHeader)
        val txtSubjudulHeader = dialogView.findViewById<TextView>(R.id.txtSubjudulHeader)

        val btnPilihGambar = dialogView.findViewById<LinearLayout>(R.id.btnPilihGambar)
        val cardPreviewGambar = dialogView.findViewById<MaterialCardView>(R.id.cardPreviewGambar)
        val imgPreviewProduk = dialogView.findViewById<ImageView>(R.id.imgPreviewProduk)
        val btnHapusGambar = dialogView.findViewById<TextView>(R.id.btnHapusGambar)

        val edtNamaProduk = dialogView.findViewById<EditText>(R.id.edtNamaProduk)
        val edtHargaProduk = dialogView.findViewById<EditText>(R.id.edtHargaProduk)
        val spinnerKategori = dialogView.findViewById<Spinner>(R.id.spinnerKategori)
        val edtStokProduk = dialogView.findViewById<EditText>(R.id.edtStokProduk)

        val btnReset = dialogView.findViewById<MaterialButton>(R.id.btnReset)
        val btnSimpanProduk = dialogView.findViewById<MaterialButton>(R.id.btnSimpanProduk)

        // Setup Spinner Kategori dari Room Database
        val adapterKategori = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            mutableListOf<String>()
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }

        spinnerKategori.adapter = adapterKategori
        spinnerKategori.isEnabled = false

        // Ambil kategori terbaru dari Room.
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val kategoriDatabase =
                    database.kategoriDao().getAllKategori().first()

                val daftarKategori = kategoriDatabase.map {
                    it.namaKategori
                }

                adapterKategori.clear()
                adapterKategori.addAll(daftarKategori)
                adapterKategori.notifyDataSetChanged()

                spinnerKategori.isEnabled = daftarKategori.isNotEmpty()

                // Pilih kategori produk lama ketika sedang Edit.
                val kategoriDipilih = produkLama?.kategori ?: (if (daftarKategori.isNotEmpty()) daftarKategori[0] else "")
                val posisiKategori = daftarKategori.indexOf(kategoriDipilih)

                if (posisiKategori >= 0) {
                    spinnerKategori.setSelection(posisiKategori)
                } else if (daftarKategori.isNotEmpty()) {
                    spinnerKategori.setSelection(0)
                }

                if (daftarKategori.isEmpty() && isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Belum ada kategori. Tambahkan kategori terlebih dahulu.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal mengambil kategori: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Format otomatis titik ribuan & batasan maksimal 999.999.999 untuk harga jual
        edtHargaProduk.addTextChangedListener(object : TextWatcher {
            private var currentText = ""

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val inputString = s.toString()
                if (inputString == currentText) return

                edtHargaProduk.removeTextChangedListener(this)

                val cleanString = inputString.replace("[^0-9]".toRegex(), "")

                if (cleanString.isNotEmpty()) {
                    var parsed = cleanString.toLongOrNull() ?: 0L

                    if (parsed > 999_999_999L) {
                        parsed = 999_999_999L
                    }

                    val formatted = DecimalFormat("#,###", DecimalFormatSymbols(Locale("id", "ID"))).format(parsed)

                    currentText = formatted
                    edtHargaProduk.setText(formatted)
                    edtHargaProduk.setSelection(formatted.length)
                } else {
                    currentText = ""
                    edtHargaProduk.setText("")
                }

                edtHargaProduk.addTextChangedListener(this)
            }
        })

        // Inisialisasi nilai awal
        imagePathSementara = produkLama?.imagePath
        txtJudulHeader.text = if (produkLama == null) "Tambah Produk" else "Edit Produk"
        txtSubjudulHeader?.text = if (produkLama == null) "Isi formulir rincian produk baru" else "Perbarui data rincian produk"

        if (produkLama != null) {
            edtNamaProduk.setText(produkLama.nama)
            if (produkLama.harga > 0) {
                val formattedHarga = DecimalFormat("#,###", DecimalFormatSymbols(Locale("id", "ID"))).format(produkLama.harga.toLong())
                edtHargaProduk.setText(formattedHarga)
            } else {
                edtHargaProduk.setText("")
            }
            edtStokProduk.setText(produkLama.stok.toString())

            // Tampilkan foto jika ada
            tampilkanPreviewGambar(produkLama.imagePath, cardPreviewGambar, imgPreviewProduk, btnPilihGambar)
        } else {
            cardPreviewGambar.visibility = View.GONE
            btnPilihGambar.visibility = View.VISIBLE
        }

        // Callback ketika foto baru dipilih dari galeri
        onImagePickedCallback = { path ->
            tampilkanPreviewGambar(path, cardPreviewGambar, imgPreviewProduk, btnPilihGambar)
        }

        // Event Listeners
        btnKembali.setOnClickListener { dialog.dismiss() }

        btnPilihGambar.setOnClickListener {
            pilihGambarLauncher.launch("image/*")
        }

        btnHapusGambar.setOnClickListener {
            imagePathSementara = null
            cardPreviewGambar.visibility = View.GONE
            btnPilihGambar.visibility = View.VISIBLE
        }

        btnReset.setOnClickListener {
            edtNamaProduk.text?.clear()
            edtHargaProduk.text?.clear()
            edtStokProduk.text?.clear()
            if (adapterKategori.count > 0) {
                spinnerKategori.setSelection(0)
            }
            imagePathSementara = null
            cardPreviewGambar.visibility = View.GONE
            btnPilihGambar.visibility = View.VISIBLE
        }

        // Fungsi Simpan
        val aksiSimpan = View.OnClickListener {
            val nama = edtNamaProduk.text.toString().trim()
            val hargaClean = edtHargaProduk.text.toString().replace("[^0-9]".toRegex(), "")
            val stokText = edtStokProduk.text.toString().trim()
            val kategori = spinnerKategori.selectedItem?.toString()

            if (kategori.isNullOrBlank()) {
                Toast.makeText(
                    requireContext(),
                    "Silakan pilih kategori produk terlebih dahulu",
                    Toast.LENGTH_SHORT
                ).show()
                return@OnClickListener
            }

            if (nama.isBlank()) {
                edtNamaProduk.error = "Nama produk wajib diisi"
                edtNamaProduk.requestFocus()
                return@OnClickListener
            }

            val harga = hargaClean.toDoubleOrNull()
            if (harga == null || !harga.isFinite() || harga <= 0.0) {
                edtHargaProduk.error = "Harga harus lebih besar dari 0"
                edtHargaProduk.requestFocus()
                return@OnClickListener
            }

            val stok = stokText.toIntOrNull()
            if (stok == null || stok < 0) {
                edtStokProduk.error = "Stok harus berupa bilangan tidak negatif"
                edtStokProduk.requestFocus()
                return@OnClickListener
            }

            val produkBaru = ProdukEntity(
                id = produkLama?.id ?: 0,
                nama = nama,
                harga = harga,
                stok = stok,
                imagePath = imagePathSementara,
                kategori = kategori
            )

            simpanProduk(produkBaru, produkLama != null)
            dialog.dismiss()
        }

        btnSimpanProduk.setOnClickListener(aksiSimpan)

        dialog.show()
    }

    private fun tampilkanPreviewGambar(
        path: String?,
        cardPreview: MaterialCardView,
        imgView: ImageView,
        btnPilihGambar: View
    ) {
        if (!path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    imgView.setImageBitmap(bitmap)
                    cardPreview.visibility = View.VISIBLE
                    btnPilihGambar.visibility = View.GONE
                    return
                }
            }
        }
        cardPreview.visibility = View.GONE
        btnPilihGambar.visibility = View.VISIBLE
    }

    private fun simpanGambarKeInternal(uri: Uri): String? {
        return try {
            val context = requireContext()
            val fileGambar = File(context.filesDir, "produk_${System.currentTimeMillis()}.img")
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            inputStream.use { input ->
                FileOutputStream(fileGambar).use { output ->
                    input.copyTo(output)
                }
            }
            fileGambar.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // Menyimpan produk baru atau memperbarui produk lama di Room.
    private fun simpanProduk(
        produk: ProdukEntity,
        isEdit: Boolean
    ) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                if (isEdit) {
                    database.produkDao().update(produk)
                } else {
                    database.produkDao().insert(produk)
                }

                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        if (isEdit) {
                            "Produk berhasil diperbarui"
                        } else {
                            "Produk berhasil ditambahkan"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal menyimpan produk: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Konfirmasi sebelum menghapus produk.
    private fun konfirmasiHapus(produk: ProdukEntity) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Produk")
            .setMessage("Apakah kamu yakin ingin menghapus produk \"${produk.nama}\"?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        database.produkDao().delete(produk)
                        if (isAdded) {
                            Toast.makeText(
                                requireContext(),
                                "Produk berhasil dihapus",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } catch (e: Exception) {
                        if (isAdded) {
                            Toast.makeText(
                                requireContext(),
                                "Gagal menghapus produk: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
            .show()
    }

    private fun formatHarga(harga: Double): String {
        val symbols = DecimalFormatSymbols(
            Locale("id", "ID")
        ).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }

        return DecimalFormat("#,##0", symbols).format(harga)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
