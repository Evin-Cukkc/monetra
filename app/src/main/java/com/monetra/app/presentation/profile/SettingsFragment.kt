package com.monetra.app.presentation.profile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.monetra.app.R
import com.monetra.app.databinding.DialogPinBinding
import com.monetra.app.databinding.FragmentSettingsBinding
import com.monetra.app.utils.*
import com.monetra.app.viewmodel.SettingsViewModel
import com.monetra.app.viewmodel.SplashViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Every setting is a field of the signed-in user's Firestore document and is only applied after Firestore confirmed it. */
@AndroidEntryPoint
class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private val vm: SettingsViewModel by viewModels()
    @Inject lateinit var exporter: ExportManager
    private var _b: FragmentSettingsBinding? = null
    private val b get() = _b!!
    private var ready = false      // chips/switches were initialised from the profile
    private var suppress = false   // programmatic changes must not trigger listeners

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted && _b != null) {
            Snackbar.make(b.root, "Notifikasi dinonaktifkan, pengingat tidak akan muncul.", Snackbar.LENGTH_LONG)
                .setAction("Pengaturan") {
                    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName))
                }.show()
        }
    }

    private fun themeChip(t: String) = when (t) { "light" -> R.id.chipThemeLight; "dark" -> R.id.chipThemeDark; else -> R.id.chipThemeSystem }
    private fun currencyChip(c: String) = when (c) { "USD" -> R.id.chipUsd; "EUR" -> R.id.chipEur; else -> R.id.chipIdr }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentSettingsBinding.bind(view)
        ready = false
        b.btnBack.onTap { findNavController().popBackStack() }
        showMessages(vm, b.root)

        b.chipGroupTheme.setOnCheckedStateChangeListener { _, ids ->
            if (!ready || suppress) return@setOnCheckedStateChangeListener
            val theme = when (ids.firstOrNull()) { R.id.chipThemeLight -> "light"; R.id.chipThemeDark -> "dark"; else -> "system" }
            val old = vm.profile.value?.theme ?: "system"
            if (theme == old) return@setOnCheckedStateChangeListener
            vm.setTheme(theme,
                onDone = { AppCompatDelegate.setDefaultNightMode(SplashViewModel.themeMode(theme)) },
                onFail = { revert { b.chipGroupTheme.check(themeChip(old)) } })
        }
        // Display format only - amounts are never converted between currencies.
        b.chipGroupCurrency.setOnCheckedStateChangeListener { _, ids ->
            if (!ready || suppress) return@setOnCheckedStateChangeListener
            val code = when (ids.firstOrNull()) { R.id.chipUsd -> "USD"; R.id.chipEur -> "EUR"; else -> "IDR" }
            val old = vm.profile.value?.currency ?: "IDR"
            if (code == old) return@setOnCheckedStateChangeListener
            vm.setCurrency(code, onDone = { CurrencyFormatter.code = code }, onFail = { revert { b.chipGroupCurrency.check(currencyChip(old)) } })
        }

        b.switchReminder.setOnClickListener {
            val want = b.switchReminder.isChecked
            vm.setReminders(want,
                onDone = {
                    ReminderScheduler.update(requireContext().applicationContext, want)
                    if (want && Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onFail = { revert { b.switchReminder.isChecked = !want } })
        }

        b.switchPin.setOnClickListener {
            if (!b.switchPin.isChecked) {
                vm.setPin(null, onDone = { _b?.let { Snackbar.make(it.root, "PIN dinonaktifkan", Snackbar.LENGTH_SHORT).show() } },
                    onFail = { revert { b.switchPin.isChecked = true } })
                return@setOnClickListener
            }
            val d = DialogPinBinding.inflate(layoutInflater)
            val dialog = MaterialAlertDialogBuilder(requireContext()).setTitle("Buat PIN").setView(d.root)
                .setNegativeButton("Batal") { _, _ -> b.switchPin.isChecked = false }
                .setOnCancelListener { b.switchPin.isChecked = false }
                .setPositiveButton("Simpan", null).create()
            dialog.show()
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pin = d.etPin.text.toString()
                if (pin.length < 4) { d.tilPin.error = "Minimal 4 angka"; return@setOnClickListener }
                dialog.dismiss()
                vm.setPin(pin, onDone = { _b?.let { Snackbar.make(it.root, "PIN aktif", Snackbar.LENGTH_SHORT).show() } },
                    onFail = { revert { b.switchPin.isChecked = false } })
            }
        }

        fun export(pdf: Boolean) = viewLifecycleOwner.lifecycleScope.launch {
            runCatching { exporter.exportAndShare(requireContext(), pdf) }
                .onFailure { e -> _b?.let { Snackbar.make(it.root, e.message ?: "Gagal mengekspor", Snackbar.LENGTH_LONG).show() } }
        }
        b.btnExportCsv.onTap { export(false) }
        b.btnExportPdf.onTap { export(true) }

        b.btnLoadDemo.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Muat data demo?")
                .setMessage("Menambahkan contoh transaksi, anggaran, dan tagihan ke akunmu di cloud. Hanya bisa dilakukan saat akun belum punya data keuangan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Muat") { _, _ ->
                    vm.loadDemo { ok -> _b?.let { Snackbar.make(it.root, if (ok) "Data demo dimuat" else "Data demo hanya bisa dimuat saat akun masih kosong", Snackbar.LENGTH_LONG).show() } }
                }.show()
        }
        b.btnWipe.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Hapus semua data?")
                .setMessage("Semua transaksi, anggaran, tagihan, dan notifikasi akun ini akan dihapus permanen dari cloud. Profil dan pengaturan tetap tersimpan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus Semua") { _, _ ->
                    vm.wipe { _b?.let { Snackbar.make(it.root, "Semua data dihapus", Snackbar.LENGTH_LONG).show() } }
                }.show()
        }

        // Initialise the controls once from the cloud profile.
        collect(vm.profile) { p ->
            if (p == null || ready) return@collect
            suppress = true
            b.chipGroupTheme.check(themeChip(p.theme))
            b.chipGroupCurrency.check(currencyChip(p.currency))
            b.switchReminder.isChecked = p.remindersEnabled
            b.switchPin.isChecked = p.pinHash != null
            suppress = false
            ready = true
        }
    }

    private fun revert(block: () -> Unit) { suppress = true; if (_b != null) block(); suppress = false }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
