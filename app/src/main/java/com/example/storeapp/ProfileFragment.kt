package com.example.storeapp

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import java.io.File
import java.io.FileOutputStream

class ProfileFragment : Fragment() {

    private lateinit var txtNamaToko: TextView
    private lateinit var txtModeTema: TextView
    private lateinit var txtUkuranTeks: TextView
    private lateinit var txtBahasa: TextView

    private fun getPrefs(): SharedPreferences? {
        val ctx = context ?: return null
        return ctx.getSharedPreferences("profile_settings", Context.MODE_PRIVATE)
    }

    // Pemilih gambar dari galeri
    private val pilihLogoLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                simpanLogoToko(uri)
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        try {
            // Bind Views secara langsung dan aman
            txtNamaToko = view.findViewById(R.id.txtNamaToko)
            txtModeTema = view.findViewById(R.id.txtModeTema)
            txtUkuranTeks = view.findViewById(R.id.txtUkuranTeks)
            txtBahasa = view.findViewById(R.id.txtBahasa)

            loadSettings()
            setupStoreMenu(view)
            setupAppearanceMenu(view)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ==========================================
    // MEMUAT PENGATURAN
    // ==========================================

    private fun loadSettings() {
        val sp = getPrefs() ?: return

        val namaToko = sp.getString("nama_toko", "Kasir Toko") ?: "Kasir Toko"
        val tema = sp.getString("tema", "Terang") ?: "Terang"
        val ukuranTeks = sp.getString("ukuran_teks", "Sedang") ?: "Sedang"
        val bahasa = sp.getString("bahasa", "Indonesia") ?: "Indonesia"

        if (::txtNamaToko.isInitialized) txtNamaToko.text = namaToko
        if (::txtModeTema.isInitialized) txtModeTema.text = tema
        if (::txtUkuranTeks.isInitialized) txtUkuranTeks.text = ukuranTeks
        if (::txtBahasa.isInitialized) txtBahasa.text = bahasa
    }

    // ==========================================
    // PENGATURAN TOKO
    // ==========================================

    private fun setupStoreMenu(rootView: View) {
        val btnNamaToko = rootView.findViewById<View>(R.id.btnNamaToko)
        val btnLogoToko = rootView.findViewById<View>(R.id.btnLogoToko)

        btnNamaToko?.setOnClickListener {
            val sp = getPrefs()
            val currentNama = sp?.getString("nama_toko", "Kasir Toko") ?: "Kasir Toko"
            showEditDialog(
                judul = "Nama Toko",
                nilaiAwal = currentNama,
                key = "nama_toko"
            )
        }

        btnLogoToko?.setOnClickListener {
            try {
                pilihLogoLauncher.launch("image/*")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ==========================================
    // MEMILIH DAN MENYIMPAN LOGO TOKO
    // ==========================================

    private fun simpanLogoToko(uri: Uri) {
        val safeContext = context ?: return

        try {
            val fileSementara = File(safeContext.filesDir, "logo_toko.tmp")
            val fileLogo = File(safeContext.filesDir, "logo_toko.img")

            val inputStream = safeContext.contentResolver.openInputStream(uri)
                ?: throw Exception("Gambar tidak dapat dibuka")

            inputStream.use { input ->
                FileOutputStream(fileSementara).use { output ->
                    input.copyTo(output)
                }
            }

            if (fileLogo.exists()) {
                fileLogo.delete()
            }

            if (!fileSementara.renameTo(fileLogo)) {
                fileSementara.delete()
                throw Exception("Gagal menyimpan file logo")
            }

            getPrefs()?.edit()
                ?.putString("logo_toko_path", fileLogo.absolutePath)
                ?.apply()

            if (isAdded && context != null) {
                Toast.makeText(
                    safeContext,
                    "Logo toko berhasil disimpan",
                    Toast.LENGTH_SHORT
                ).show()
            }

        } catch (e: Exception) {
            if (isAdded && context != null) {
                Toast.makeText(
                    safeContext,
                    "Gagal menyimpan logo: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ==========================================
    // PENGATURAN TAMPILAN
    // ==========================================

    private fun setupAppearanceMenu(rootView: View) {
        val btnModeTema = rootView.findViewById<View>(R.id.btnModeTema)
        val btnUkuranTeks = rootView.findViewById<View>(R.id.btnUkuranTeks)
        val btnBahasa = rootView.findViewById<View>(R.id.btnBahasa)

        btnModeTema?.setOnClickListener {
            val pilihanTema = arrayOf("Terang", "Gelap")

            showChoiceDialog(
                judul = "Pilih Mode Tampilan",
                pilihan = pilihanTema,
                key = "tema"
            ) { pilihan ->

                if (::txtModeTema.isInitialized) {
                    txtModeTema.text = pilihan
                }

                val targetMode = if (pilihan == "Gelap") {
                    AppCompatDelegate.MODE_NIGHT_YES
                } else {
                    AppCompatDelegate.MODE_NIGHT_NO
                }

                if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
                    AppCompatDelegate.setDefaultNightMode(targetMode)
                }
            }
        }

        btnUkuranTeks?.setOnClickListener {
            val pilihanUkuran = arrayOf("Kecil", "Sedang", "Besar")

            showChoiceDialog(
                judul = "Pilih Ukuran Teks",
                pilihan = pilihanUkuran,
                key = "ukuran_teks"
            ) { pilihan ->
                if (::txtUkuranTeks.isInitialized) {
                    txtUkuranTeks.text = pilihan
                }
            }
        }

        btnBahasa?.setOnClickListener {
            val pilihanBahasa = arrayOf("Indonesia", "English")

            showChoiceDialog(
                judul = "Pilih Bahasa",
                pilihan = pilihanBahasa,
                key = "bahasa"
            ) { pilihan ->
                if (::txtBahasa.isInitialized) {
                    txtBahasa.text = pilihan
                }
            }
        }
    }

    // ==========================================
    // DIALOG EDIT TEKS
    // ==========================================

    private fun showEditDialog(
        judul: String,
        nilaiAwal: String,
        key: String
    ) {
        val safeContext = context ?: return

        val editText = EditText(safeContext).apply {
            setText(nilaiAwal)
            setSelection(text.length)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(48, 24, 48, 24)
        }

        AlertDialog.Builder(safeContext)
            .setTitle("Ubah $judul")
            .setView(editText)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->

                val nilaiBaru = editText.text.toString().trim()

                if (nilaiBaru.isNotEmpty()) {

                    getPrefs()?.edit()
                        ?.putString(key, nilaiBaru)
                        ?.apply()

                    if (key == "nama_toko" && ::txtNamaToko.isInitialized) {
                        txtNamaToko.text = nilaiBaru
                    }

                    if (isAdded && context != null) {
                        Toast.makeText(
                            safeContext,
                            "$judul berhasil diperbarui",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } else {

                    if (isAdded && context != null) {
                        Toast.makeText(
                            safeContext,
                            "$judul tidak boleh kosong",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .show()
    }

    // ==========================================
    // DIALOG PILIHAN
    // ==========================================

    private fun showChoiceDialog(
        judul: String,
        pilihan: Array<String>,
        key: String,
        onSelected: (String) -> Unit
    ) {
        val safeContext = context ?: return

        val pilihanSekarang = getPrefs()?.getString(
            key,
            pilihan[0]
        ) ?: pilihan[0]

        val indexTerpilih = pilihan.indexOf(pilihanSekarang)
            .let { if (it >= 0) it else 0 }

        AlertDialog.Builder(safeContext)
            .setTitle(judul)
            .setSingleChoiceItems(
                pilihan,
                indexTerpilih
            ) { dialog, which ->

                val nilaiPilihan = pilihan[which]

                getPrefs()?.edit()
                    ?.putString(key, nilaiPilihan)
                    ?.apply()

                onSelected(nilaiPilihan)

                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
