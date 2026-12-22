package com.example.storeapp

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.storeapp.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val colorActive by lazy { ContextCompat.getColor(this, R.color.primary_blue) }
    private val colorInactive by lazy { ContextCompat.getColor(this, R.color.text_secondary) }

    // Riwayat navigasi tab utama
    private val mainTabHistory = mutableListOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Baca tema yang terakhir dipilih pengguna sebelum super.onCreate
        val prefs = getSharedPreferences(
            "profile_settings",
            MODE_PRIVATE
        )

        val tema = prefs.getString("tema", "Terang") ?: "Terang"
        val targetMode = if (tema == "Gelap") {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }

        if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
            AppCompatDelegate.setDefaultNightMode(targetMode)
        }

        // Aktifkan Edge-to-Edge agar WindowInsets diterima secara presisi di seluruh perangkat
        enableEdgeToEdge()

        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()

        if (savedInstanceState == null) {
            selectTab(R.id.dashboard)
        } else {
            syncBottomNavWithCurrentTab()
        }

        setupBackPressedCallback()

        // Listener Klik Tab Custom
        binding.navTabDashboard.setOnClickListener { selectTab(R.id.dashboard) }
        binding.navTabProduk.setOnClickListener { selectTab(R.id.produk) }
        binding.navTabRiwayat.setOnClickListener { selectTab(R.id.riwayat) }
        binding.navTabProfile.setOnClickListener { selectTab(R.id.profile) }

        // Tombol FAB Kasir
        binding.fabButton.setOnClickListener { selectTab(R.id.fab) }

        // Sinkronisasi jika BottomNavigationView.selectedItemId diubah eksternal
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            selectTab(item.itemId)
            true
        }
    }

    private fun setupWindowInsets() {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainCoordinatorLayout) { _, insets ->
            val sysNavInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            val navInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val bottomInset = if (navInset > 0) navInset else sysNavInset

            // 1. Terapkan margin bottom pada cardBottomNav agar posisinya otomatis berada tepat DI ATAS System Navigation Bar HP
            binding.cardBottomNav.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = bottomInset
            }

            // 2. Hitung total tinggi area Bottom Navigation (62dp bar + system inset)
            val density = resources.displayMetrics.density
            val navBarCardHeight = (62 * density).toInt()
            val totalBottomSpace = navBarCardHeight + bottomInset

            // 3. Terapkan paddingBottom secara terpusat pada frame_layout container
            binding.frameLayout.setPadding(0, 0, 0, totalBottomSpace)

            insets
        }

        ViewCompat.requestApplyInsets(binding.mainCoordinatorLayout)
    }

    // ==========================================
    // SISTEM PENGELOLAAN TAB & RIWAYAT NAVIGASI
    // ==========================================

    fun selectTab(itemId: Int) {
        // 1. Bersihkan sub-backstack fragment bertingkat ketika berpindah tab utama
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStackImmediate(
                null,
                FragmentManager.POP_BACK_STACK_INCLUSIVE
            )
        }

        // 2. Olah riwayat navigasi tab utama (hindari duplikasi berurutan)
        mainTabHistory.remove(itemId)
        mainTabHistory.add(itemId)

        // 3. Eksekusi perpindahan halaman dan visual
        switchTabInternal(itemId)
    }

    private fun switchTabInternal(itemId: Int) {
        updateTabVisuals(itemId)
        updateActiveIndicator(itemId)

        when (itemId) {
            R.id.dashboard -> replaceFragment(DashboardFragment())
            R.id.produk -> replaceFragment(ProdukFragment())
            R.id.fab -> replaceFragment(KasirFragment())
            R.id.riwayat -> replaceFragment(RiwayatFragment())
            R.id.profile -> replaceFragment(ProfileFragment())
        }
    }

    private fun syncBottomNavWithCurrentTab() {
        val activeTabId = if (mainTabHistory.isNotEmpty()) mainTabHistory.last() else R.id.dashboard
        updateTabVisuals(activeTabId)
        updateActiveIndicator(activeTabId)
    }

    private fun updateTabVisuals(selectedItemId: Int) {
        val tabs = listOf(
            Triple(R.id.dashboard, binding.navIconDashboard, binding.navLabelDashboard),
            Triple(R.id.produk, binding.navIconProduk, binding.navLabelProduk),
            Triple(R.id.riwayat, binding.navIconRiwayat, binding.navLabelRiwayat),
            Triple(R.id.profile, binding.navIconProfile, binding.navLabelProfile)
        )

        tabs.forEach { (id, iconView, labelView) ->
            val isSelected = (id == selectedItemId)
            val color = if (isSelected) colorActive else colorInactive

            iconView.setColorFilter(color)
            labelView.setTextColor(color)
            labelView.setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun updateActiveIndicator(itemId: Int) {
        binding.cardBottomNav.post {
            val totalWidth = binding.bottomNavContent.width
            if (totalWidth <= 0) return@post

            val tabWidth = totalWidth / 5f
            val indicatorWidth = binding.activeIndicatorLine.width

            val targetPosition = when (itemId) {
                R.id.dashboard -> 0
                R.id.produk -> 1
                R.id.riwayat -> 3
                R.id.profile -> 4
                else -> -1
            }

            if (targetPosition >= 0) {
                binding.activeIndicatorLine.visibility = View.VISIBLE
                val targetX = (tabWidth * targetPosition) + (tabWidth / 2f) - (indicatorWidth / 2f)
                binding.activeIndicatorLine.animate()
                    .x(targetX)
                    .setDuration(150)
                    .start()
            } else {
                binding.activeIndicatorLine.visibility = View.GONE
            }
        }
    }

    // ==========================================
    // PENANGANAN BACK BUTTON GLOBAL
    // ==========================================

    private fun setupBackPressedCallback() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // A. Jika ada navigasi bertingkat (Sub-Fragment BackStack)
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStackImmediate()
                    syncBottomNavWithCurrentTab()
                    return
                }

                // B. Jika ada riwayat tab utama sebelumnya
                if (mainTabHistory.size > 1) {
                    // Hapus tab saat ini dari riwayat
                    mainTabHistory.removeAt(mainTabHistory.lastIndex)
                    // Buka tab sebelumnya
                    val previousTabId = mainTabHistory.last()
                    switchTabInternal(previousTabId)
                    return
                }

                // C. Jika berada di Beranda utama tanpa riwayat -> Dialog Keluar Aplikasi
                tampilkanDialogKeluarAplikasi()
            }
        })
    }

    private fun tampilkanDialogKeluarAplikasi() {
        AlertDialog.Builder(this)
            .setTitle("Keluar Aplikasi?")
            .setMessage("Apakah Anda yakin ingin keluar dari StoreApp?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluar") { _, _ ->
                finish()
            }
            .show()
    }

    // Fungsi membuka halaman Kasir (untuk kompatibilitas eksternal)
    fun openKasir() {
        selectTab(R.id.fab)
    }

    // Fungsi navigasi dari Dashboard
    fun navigateTo(itemId: Int) {
        selectTab(itemId)
    }

    // Fungsi mengganti Fragment
    private fun replaceFragment(fragment: Fragment) {
        if (isFinishing || isDestroyed) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.frame_layout, fragment)
            .commitAllowingStateLoss()
    }
}
