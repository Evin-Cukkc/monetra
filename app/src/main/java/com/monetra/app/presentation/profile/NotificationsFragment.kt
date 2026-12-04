package com.monetra.app.presentation.profile

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.monetra.app.R
import com.monetra.app.adapter.NotificationAdapter
import com.monetra.app.databinding.FragmentNotificationsBinding
import com.monetra.app.utils.collect
import com.monetra.app.utils.showMessages
import com.monetra.app.utils.onTap
import com.monetra.app.viewmodel.NotificationsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NotificationsFragment : Fragment(R.layout.fragment_notifications) {
    private val vm: NotificationsViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentNotificationsBinding.bind(view)
        val adapter = NotificationAdapter { vm.markRead(it.id) }
        b.rvNotifications.layoutManager = LinearLayoutManager(requireContext()); b.rvNotifications.adapter = adapter
        b.btnBack.onTap { findNavController().popBackStack() }
        b.btnMarkRead.onTap { vm.markAllRead() }
        b.btnClear.onTap { vm.clear() }
        showMessages(vm)
        collect(vm.items) { list ->
            adapter.submitList(list)
            if (list.isEmpty()) b.stateNotif.showEmpty(R.drawable.ic_bell, "Belum ada notifikasi", "Pengingat tagihan dan peringatan anggaran muncul di sini.")
            else b.stateNotif.hide()
        }
    }
}
