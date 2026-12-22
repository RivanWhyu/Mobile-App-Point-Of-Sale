package com.example.storeapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.storeapp.database.AppDatabase
import com.example.storeapp.database.ProdukEntity
import com.example.storeapp.databinding.FragmentDetailKategoriBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DetailKategoriFragment : Fragment() {

    private var _binding: FragmentDetailKategoriBinding? = null
    private val binding get() = _binding!!

    private lateinit var database: AppDatabase
    private lateinit var adapter: DetailKategoriAdapter

    private var namaKategori: String = ""

    companion object {
        private const val ARG_NAMA_KATEGORI = "nama_kategori"

        fun newInstance(namaKategori: String): DetailKategoriFragment {
            val fragment = DetailKategoriFragment()
            val args = Bundle().apply {
                putString(ARG_NAMA_KATEGORI, namaKategori)
            }
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        namaKategori = arguments?.getString(ARG_NAMA_KATEGORI) ?: ""
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailKategoriBinding.inflate(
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

        setupHeader()
        setupRecyclerView()
        amatiProdukKategori()
    }

    private fun setupHeader() {
        binding.txtNamaKategoriDetail.text = namaKategori

        binding.btnKembaliDetailKategori.setOnClickListener {
            if (!parentFragmentManager.popBackStackImmediate()) {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    private fun setupRecyclerView() {
        val detailAdapter = DetailKategoriAdapter { produk ->
            konfirmasiKeluarkanProduk(produk)
        }
        this.adapter = detailAdapter

        binding.rvProdukDetailKategori.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = detailAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun amatiProdukKategori() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                database.kategoriDao()
                    .getProdukByKategori(namaKategori)
                    .collectLatest { daftarProduk ->
                        val jumlahProduk = daftarProduk.size
                        binding.txtJumlahProdukDetail.text = "$jumlahProduk produk"

                        adapter.submitList(daftarProduk)

                        binding.cardEmptyStateKategori.visibility =
                            if (daftarProduk.isEmpty()) View.VISIBLE else View.GONE

                        binding.rvProdukDetailKategori.visibility =
                            if (daftarProduk.isEmpty()) View.GONE else View.VISIBLE
                    }
            }
        }
    }

    private fun konfirmasiKeluarkanProduk(produk: ProdukEntity) {
        AlertDialog.Builder(requireContext())
            .setTitle("Keluarkan Produk?")
            .setMessage("Produk \"${produk.nama}\" akan dikeluarkan dari kategori $namaKategori.\n\nProduk tidak akan dihapus dari database (akan dipindahkan ke kategori Lainnya).")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluarkan") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            database.produkDao().updateKategoriProdukSingle(produk.id, "Lainnya")
                        }

                        Toast.makeText(
                            requireContext(),
                            "Produk berhasil dikeluarkan dari kategori",
                            Toast.LENGTH_SHORT
                        ).show()

                    } catch (e: Exception) {
                        Toast.makeText(
                            requireContext(),
                            "Gagal mengeluarkan produk: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
