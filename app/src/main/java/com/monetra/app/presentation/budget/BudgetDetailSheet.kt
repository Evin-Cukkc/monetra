package com.monetra.app.presentation.budget

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.monetra.app.R
import com.monetra.app.adapter.RecentTransactionAdapter
import com.monetra.app.databinding.SheetBudgetDetailBinding
import com.monetra.app.navigation.Args
import com.monetra.app.navigation.go
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.onTap
import com.monetra.app.utils.showMessages
import com.monetra.app.viewmodel.BudgetDetailViewModel
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.launch

/** "Budget Detail" page, presented as a bottom sheet. */
@AndroidEntryPoint
class BudgetDetailSheet : BottomSheetDialogFragment() {
    private val vm: BudgetDetailViewModel by viewModels()
    private var _b: SheetBudgetDetailBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = SheetBudgetDetailBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = RecentTransactionAdapter {
            dismiss()
            requireParentFragment().findNavController().go(R.id.transactionDetailFragment, bundleOf(Args.ID to it.id))
        }
        b.rvTx.layoutManager = LinearLayoutManager(requireContext()); b.rvTx.adapter = adapter
        b.btnEdit.onTap {
            val d = vm.detail.value ?: return@onTap
            BudgetEditDialog.show(this, vm.categories.value, d.budget.categoryId, d.budget.limit, true) { _, limit -> vm.update(limit) }
        }
        b.btnDelete.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Hapus anggaran?").setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ -> vm.delete { dismiss() } }.show()
        }
        showMessages(vm)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.detail.collect { d ->
                    if (d == null) return@collect
                    val u = d.budget
                    b.tvName.text = u.name
                    b.tvPeriod.text = DateUtils.monthLabel(u.month)
                    b.progressCircle.setIndicatorColor(Color.parseColor(u.color))
                    b.progressCircle.setProgressCompat(u.percent.coerceIn(0, 100), true)
                    b.tvPercent.text = "${u.percent}%"
                    b.tvSpent.text = "Terpakai: ${CurrencyFormatter.format(u.spent)}"
                    b.tvLimit.text = "Batas: ${CurrencyFormatter.format(u.limit)}"
                    b.tvRemaining.text = if (u.remaining >= 0) "Sisa: ${CurrencyFormatter.format(u.remaining)}" else "Lebih: ${CurrencyFormatter.format(-u.remaining)}"
                    adapter.submitList(d.transactions)
                    b.tvEmpty.isVisible = d.transactions.isEmpty()
                }
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
