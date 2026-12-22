package com.example.storeapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.storeapp.database.AppDatabase
import com.example.storeapp.database.KategoriDenganJumlahProduk
import com.example.storeapp.database.KategoriEntity
import com.example.storeapp.databinding.FragmentKategoriManagementBinding
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class KategoriManagementFragment : Fragment() {

    private var _binding: FragmentKategoriManagementBinding? = null
    private val binding get() = _binding!!

    private lateinit var database: AppDatabase
    private lateinit var adapter: KategoriAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentKategoriManagementBinding.inflate(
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
        setupTombol()
        amatiDataKategori()
    }

    private fun setupRecyclerView() {
        val kategoriAdapter = KategoriAdapter(
            onLihat = { kategori ->
                lihatProdukKategori(kategori)
            },
            onEdit = { kategori ->
                dialogEditKategori(kategori)
            },
            onHapus = { kategori ->
                dialogHapusKategori(kategori)
            }
        )
        this.adapter = kategoriAdapter

        binding.rvKategori.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = kategoriAdapter
            setHasFixedSize(true)
        }
    }

    private fun setupTombol() {
        binding.btnKembali.setOnClickListener {
            if (!parentFragmentManager.popBackStackImmediate()) {
                requireActivity()
                    .onBackPressedDispatcher
                    .onBackPressed()
            }
        }

        binding.btnTambahKategori.setOnClickListener {
            dialogTambahKategori()
        }
    }

    private fun amatiDataKategori() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                launch {
                    database.kategoriDao()
                        .getKategoriDenganJumlahProduk()
                        .collect { daftar ->
                            adapter.submitList(daftar)
                        }
                }

                launch {
                    database.kategoriDao()
                        .getTotalKategori()
                        .collect { jumlah ->
                            binding.txtTotalKategori.text =
                                jumlah.toString()
                        }
                }

                launch {
                    database.kategoriDao()
                        .getTotalProduk()
                        .collect { jumlah ->
                            binding.txtTotalProduk.text =
                                jumlah.toString()
                        }
                }
            }
        }
    }

    // =========================
    // TAMBAH KATEGORI
    // =========================

    private fun dialogTambahKategori() {
        val input = EditText(requireContext()).apply {
            hint = "Contoh: Skincare"
            setSingleLine(true)
            setPadding(32, 24, 32, 24)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Tambah Kategori Baru")
            .setMessage("Masukkan nama kategori yang ingin dibuat.")
            .setView(input)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create()
            .also { dialog ->

                dialog.setOnShowListener {
                    dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                    ).setOnClickListener {

                        val nama = input.text.toString().trim()

                        if (!validasiNama(nama)) {
                            return@setOnClickListener
                        }

                        viewLifecycleOwner.lifecycleScope.launch {
                            val berhasil = withContext(Dispatchers.IO) {
                                val dao = database.kategoriDao()

                                val sudahAda =
                                    dao.getKategoriByNama(nama)

                                if (sudahAda != null) {
                                    false
                                } else {
                                    dao.insertKategori(
                                        KategoriEntity(
                                            namaKategori = nama
                                        )
                                    ) != -1L
                                }
                            }

                            if (berhasil) {
                                Toast.makeText(
                                    requireContext(),
                                    "Kategori berhasil ditambahkan",
                                    Toast.LENGTH_SHORT
                                ).show()

                                dialog.dismiss()
                            } else {
                                input.error =
                                    "Kategori sudah tersedia"
                            }
                        }
                    }
                }

                dialog.show()
            }
    }

    // =========================
    // EDIT KATEGORI
    // =========================

    private fun dialogEditKategori(
        kategori: KategoriDenganJumlahProduk
    ) {
        val input = EditText(requireContext()).apply {
            setText(kategori.namaKategori)
            setSingleLine(true)
            setPadding(32, 24, 32, 24)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Kategori")
            .setMessage("Masukkan nama kategori yang baru.")
            .setView(input)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create()
            .also { dialog ->

                dialog.setOnShowListener {
                    dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                    ).setOnClickListener {

                        val namaBaru =
                            input.text.toString().trim()

                        if (!validasiNama(namaBaru)) {
                            return@setOnClickListener
                        }

                        if (namaBaru.equals(
                                kategori.namaKategori,
                                ignoreCase = true
                            )
                        ) {
                            dialog.dismiss()
                            return@setOnClickListener
                        }

                        viewLifecycleOwner.lifecycleScope.launch {
                            val hasil = withContext(Dispatchers.IO) {
                                val dao = database.kategoriDao()

                                val sudahAda =
                                    dao.getKategoriByNama(namaBaru)

                                if (sudahAda != null) {
                                    false
                                } else {
                                    dao.renameKategori(
                                        kategori.namaKategori,
                                        namaBaru
                                    )
                                    true
                                }
                            }

                            if (hasil) {
                                Toast.makeText(
                                    requireContext(),
                                    "Kategori berhasil diperbarui",
                                    Toast.LENGTH_SHORT
                                ).show()

                                dialog.dismiss()
                            } else {
                                input.error =
                                    "Nama kategori sudah digunakan"
                            }
                        }
                    }
                }

                dialog.show()
            }
    }

    // =========================
    // HAPUS KATEGORI
    // =========================

    private fun dialogHapusKategori(
        kategori: KategoriDenganJumlahProduk
    ) {
        // Cek jika kategori masih memiliki produk
        if (kategori.jumlahProduk > 0) {
            AlertDialog.Builder(requireContext())
                .setTitle("Tidak Dapat Menghapus Kategori")
                .setMessage("Kategori \"${kategori.namaKategori}\" tidak dapat dihapus karena masih memiliki ${kategori.jumlahProduk} produk di dalamnya.\n\nPindahkan atau hapus produk terlebih dahulu.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Kategori")
            .setMessage("Apakah Anda yakin ingin menghapus kategori \"${kategori.namaKategori}\"?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            database.kategoriDao()
                                .deleteKategori(kategori.namaKategori)
                        }

                        Toast.makeText(
                            requireContext(),
                            "Kategori berhasil dihapus",
                            Toast.LENGTH_SHORT
                        ).show()

                    } catch (e: Exception) {
                        Toast.makeText(
                            requireContext(),
                            "Gagal menghapus kategori: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .show()
    }

    // =========================
    // LIHAT PRODUK PER KATEGORI
    // =========================

    private fun lihatProdukKategori(
        kategori: KategoriDenganJumlahProduk
    ) {
        parentFragmentManager.beginTransaction()
            .replace(
                R.id.frame_layout,
                DetailKategoriFragment.newInstance(kategori.namaKategori)
            )
            .addToBackStack("detail_kategori")
            .commit()
    }

    // =========================
    // VALIDASI
    // =========================

    private fun validasiNama(nama: String): Boolean {

        if (nama.isBlank()) {
            Toast.makeText(
                requireContext(),
                "Nama kategori tidak boleh kosong",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        if (nama.length < 2) {
            Toast.makeText(
                requireContext(),
                "Nama kategori minimal 2 karakter",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        if (nama.length > 30) {
            Toast.makeText(
                requireContext(),
                "Nama kategori maksimal 30 karakter",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        return true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}