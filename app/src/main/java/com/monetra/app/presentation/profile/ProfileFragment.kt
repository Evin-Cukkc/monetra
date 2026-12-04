package com.monetra.app.presentation.profile

import android.os.Bundle
import android.view.View
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.monetra.app.R
import com.monetra.app.databinding.DialogProfileBinding
import com.monetra.app.databinding.FragmentProfileBinding
import com.monetra.app.navigation.go
import com.monetra.app.utils.*
import com.monetra.app.viewmodel.ProfileViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ProfileFragment : Fragment(R.layout.fragment_profile) {
    private val vm: ProfileViewModel by viewModels()
    @Inject lateinit var exporter: ExportManager
    @Inject lateinit var avatars: AvatarLoader
    private var avatarJob: Job? = null

    /** System photo picker: no storage permission needed. The chosen image is processed in memory and uploaded to Firebase Storage. */
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.uploadPhoto(uri)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentProfileBinding.bind(view)
        val nav = findNavController()
        showMessages(vm, b.root)

        b.rowSettings.onTap { nav.go(R.id.settingsFragment) }
        b.rowNotif.onTap { nav.go(R.id.notificationsFragment) }
        b.rowBills.onTap { nav.go(R.id.billsFragment) }
        b.rowExport.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Ekspor Laporan")
                .setItems(arrayOf("Transaksi (CSV)", "Laporan keuangan (PDF)")) { _, which ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        runCatching { exporter.exportAndShare(requireContext(), which == 1) }
                            .onFailure { e -> Snackbar.make(b.root, e.message ?: "Gagal mengekspor", Snackbar.LENGTH_LONG).show() }
                    }
                }.show()
        }
        b.rowAbout.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Monetra v2.0.0")
                .setMessage("Personal Finance Tracker\nKotlin • MVVM • Firebase (Auth, Firestore, Storage) • Hilt").setPositiveButton("Tutup", null).show()
        }
        b.rowLogout.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Keluar dari akun?")
                .setMessage("Kamu perlu login lagi untuk mengakses data keuanganmu.")
                .setNegativeButton("Batal", null).setPositiveButton("Keluar") { _, _ -> vm.logout() }.show()
        }

        // ---- profile photo: add / change / remove ----
        val photoMenu: (View) -> Unit = { _ ->
            val hasPhoto = vm.profile.value?.photoUrl?.isNotEmpty() == true
            val items = if (hasPhoto) arrayOf("Pilih dari galeri", "Hapus foto") else arrayOf("Pilih dari galeri")
            MaterialAlertDialogBuilder(requireContext()).setTitle("Foto profil").setItems(items) { _, which ->
                if (which == 0) pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) else vm.deletePhoto()
            }.show()
        }
        b.btnPhoto.onTap(photoMenu)
        b.ivAvatar.onTap(photoMenu)
        b.tvInitial.onTap(photoMenu)

        b.btnEditProfile.onTap {
            val d = DialogProfileBinding.inflate(layoutInflater)
            d.etName.setText(vm.profile.value?.name)
            d.etEmail.setText(vm.profile.value?.email); d.tilEmail.isEnabled = false   // email is managed by Firebase Auth
            val dialog = MaterialAlertDialogBuilder(requireContext()).setTitle("Edit Profil").setView(d.root)
                .setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create()
            dialog.show()
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = d.etName.text.toString().trim()
                d.tilName.error = com.monetra.app.domain.usecase.AuthValidator.name(name)
                if (d.tilName.error == null) { vm.saveName(name); dialog.dismiss() }
            }
        }

        collect(vm.profile) { p ->
            b.tvName.text = p?.name ?: ""; b.tvEmail.text = p?.email ?: ""
            avatarJob?.cancel()
            avatarJob = avatars.bind(viewLifecycleOwner.lifecycleScope, p?.photoUrl ?: "", p?.name ?: "", b.ivAvatar, b.tvInitial)
        }
        collect(vm.photoBusy) { busy -> b.progressPhoto.isVisible = busy; b.btnPhoto.isEnabled = !busy }
        collect(vm.unread) { n -> b.tvNotifBadge.isVisible = n > 0; b.tvNotifBadge.text = n.toString() }
    }
}
