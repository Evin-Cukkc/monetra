package com.monetra.app.presentation.transaction

import android.os.Bundle
import android.view.View
import android.widget.PopupMenu
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.monetra.app.R
import com.monetra.app.adapter.TransactionAdapter
import com.monetra.app.databinding.FragmentTransactionsBinding
import com.monetra.app.domain.model.SortMode
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.navigation.Args
import com.monetra.app.navigation.go
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.collect
import com.monetra.app.utils.showMessages
import com.monetra.app.utils.onTap
import com.monetra.app.viewmodel.TransactionsViewModel
import com.monetra.app.viewmodel.UiState
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TransactionsFragment : Fragment(R.layout.fragment_transactions) {
    private val vm: TransactionsViewModel by viewModels()
    private var _b: FragmentTransactionsBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentTransactionsBinding.bind(view)
        val nav = findNavController()
        val adapter = TransactionAdapter { nav.go(R.id.transactionDetailFragment, bundleOf(Args.ID to it.id)) }
        b.rvTx.layoutManager = LinearLayoutManager(requireContext())
        b.rvTx.adapter = adapter
        b.refresh.setColorSchemeResources(R.color.primary)
        b.refresh.setOnRefreshListener {
            viewLifecycleOwner.lifecycleScope.launch { vm.refresh(); _b?.refresh?.isRefreshing = false }
        }
        b.fabAdd.onTap { nav.go(R.id.addTransactionFragment) }

        // Swipe a row to delete, with undo.
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun getSwipeDirs(rv: RecyclerView, vh: RecyclerView.ViewHolder) =
                if (vh is TransactionAdapter.RowVH) super.getSwipeDirs(rv, vh) else 0
            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {
                val tx = adapter.rowAt(vh.bindingAdapterPosition) ?: return
                vm.delete(tx.id) {
                    Snackbar.make(b.root, "Transaksi dihapus", Snackbar.LENGTH_LONG).setAction("Urungkan") { vm.undoDelete() }.show()
                }
            }
        }).attachToRecyclerView(b.rvTx)

        b.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) = Unit
            override fun onTextChanged(s: CharSequence?, st: Int, bf: Int, c: Int) = vm.setQuery(s?.toString().orEmpty())
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        if (arguments?.getBoolean(Args.FOCUS_SEARCH) == true && savedInstanceState == null) b.etSearch.requestFocus()

        b.chipGroupType.setOnCheckedStateChangeListener { _, ids ->
            vm.setType(when (ids.firstOrNull()) {
                R.id.chipIncome -> TransactionType.INCOME
                R.id.chipExpense -> TransactionType.EXPENSE
                R.id.chipBill -> TransactionType.BILL
                else -> null
            })
        }
        b.btnDate.onTap {
            val picker = MaterialDatePicker.Builder.dateRangePicker().setTitleText("Pilih rentang tanggal").build()
            picker.addOnPositiveButtonClickListener { sel ->
                val start = DateUtils.pickerToLocalStart(sel.first)
                vm.setRange(start to DateUtils.endOfDay(DateUtils.pickerToLocalStart(sel.second)))
            }
            picker.show(childFragmentManager, "range")
        }
        b.btnClearDate.onTap { vm.setRange(null) }
        b.btnSort.onTap { anchor ->
            PopupMenu(requireContext(), anchor).apply {
                SortMode.values().forEach { menu.add(0, it.ordinal, it.ordinal, it.label) }
                setOnMenuItemClickListener { vm.setSort(SortMode.values()[it.itemId]); true }
            }.show()
        }

        showMessages(vm, b.root)
        collect(vm.sort) { b.btnSort.text = it.label }
        collect(vm.range) { r ->
            b.btnClearDate.isVisible = r != null
            b.btnDate.text = r?.let { "${DateUtils.formatDate(it.first)} - ${DateUtils.formatDate(it.second)}" } ?: "Semua tanggal"
        }
        collect(vm.state) { s ->
            b.skeleton.root.isVisible = s is UiState.Loading
            when (s) {
                is UiState.Loading -> Unit
                is UiState.Error -> { b.refresh.isVisible = false; b.stateTx.showError(s.message) { vm.retry() } }
                is UiState.Success -> {
                    b.refresh.isVisible = true
                    adapter.submitList(s.data.items)
                    if (s.data.count == 0) {
                        b.stateTx.showEmpty(R.drawable.ic_receipt, "Tidak ada transaksi", "Coba ubah filter atau tambahkan transaksi baru.")
                    } else b.stateTx.hide()
                }
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
