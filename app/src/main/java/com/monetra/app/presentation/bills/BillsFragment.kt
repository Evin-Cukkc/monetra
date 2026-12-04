package com.monetra.app.presentation.bills

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.monetra.app.R
import com.monetra.app.adapter.BillAdapter
import com.monetra.app.data.entity.BillEntity
import com.monetra.app.databinding.FragmentBillsBinding
import com.monetra.app.navigation.Args
import com.monetra.app.utils.collect
import com.monetra.app.utils.showMessages
import com.monetra.app.utils.onTap
import com.monetra.app.viewmodel.BillsScreen
import com.monetra.app.viewmodel.BillsViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BillsFragment : Fragment(R.layout.fragment_bills) {
    private val vm: BillsViewModel by viewModels()
    private var _b: FragmentBillsBinding? = null
    private val b get() = _b!!
    private var tab = R.id.chipUpcoming

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentBillsBinding.bind(view)
        val adapter = BillAdapter(object : BillAdapter.Listener {
            override fun onPay(bill: BillEntity) {
                vm.pay(bill) { paid ->
                    val root = _b?.root ?: return@pay
                    Snackbar.make(root, if (paid) "${bill.name} ditandai lunas" else "Tagihan ini sudah lunas", Snackbar.LENGTH_SHORT).show()
                }
            }
            override fun onEdit(bill: BillEntity) {
                if (bill.paid) Snackbar.make(b.root, "Tagihan yang sudah lunas tidak dapat diubah", Snackbar.LENGTH_SHORT).show()
                else BillEditDialog.show(this@BillsFragment, bill) { vm.save(it) }
            }
            override fun onDelete(bill: BillEntity) {
                MaterialAlertDialogBuilder(requireContext()).setTitle("Hapus tagihan?").setMessage(bill.name)
                    .setNegativeButton("Batal", null).setPositiveButton("Hapus") { _, _ -> vm.delete(bill) }.show()
            }
        })
        b.rvBills.layoutManager = LinearLayoutManager(requireContext()); b.rvBills.adapter = adapter
        b.btnBack.onTap { findNavController().popBackStack() }
        b.fabAddBill.onTap { BillEditDialog.show(this, null) { vm.save(it) } }
        b.chipGroupBills.setOnCheckedStateChangeListener { _, ids -> tab = ids.firstOrNull() ?: R.id.chipUpcoming; render(vm.state.value, adapter) }
        if (arguments?.getBoolean(Args.OPEN_ADD) == true && savedInstanceState == null) {
            arguments?.putBoolean(Args.OPEN_ADD, false)
            b.root.post { if (_b != null) BillEditDialog.show(this, null) { vm.save(it) } }
        }
        showMessages(vm, b.root)
        collect(vm.state) { render(it, adapter) }
    }

    private fun render(s: BillsScreen?, adapter: BillAdapter) {
        if (s == null) return
        b.chipUpcoming.text = "Mendatang (${s.upcoming.size})"
        b.chipOverdue.text = "Terlambat (${s.overdue.size})"
        b.chipPaid.text = "Riwayat"
        val list = when (tab) { R.id.chipOverdue -> s.overdue; R.id.chipPaid -> s.paid; else -> s.upcoming }
        adapter.submitList(list)
        if (list.isEmpty()) b.stateBills.showEmpty(R.drawable.ic_receipt,
            when (tab) { R.id.chipOverdue -> "Tidak ada tagihan terlambat"; R.id.chipPaid -> "Belum ada riwayat"; else -> "Tidak ada tagihan mendatang" },
            "Tekan tombol + untuk menambahkan tagihan.")
        else b.stateBills.hide()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
