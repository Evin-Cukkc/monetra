package com.monetra.app.presentation.budget

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.monetra.app.R
import com.monetra.app.adapter.BudgetAdapter
import com.monetra.app.databinding.FragmentBudgetBinding
import com.monetra.app.domain.model.BudgetState
import com.monetra.app.navigation.Args
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.collect
import com.monetra.app.utils.showMessages
import com.monetra.app.utils.onTap
import com.monetra.app.viewmodel.BudgetViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BudgetFragment : Fragment(R.layout.fragment_budget) {
    private val vm: BudgetViewModel by viewModels()
    private var _b: FragmentBudgetBinding? = null
    private val b get() = _b!!
    private var history = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentBudgetBinding.bind(view)
        val open: (com.monetra.app.domain.model.BudgetUi) -> Unit = {
            BudgetDetailSheet().apply { arguments = bundleOf(Args.ID to it.id) }.show(childFragmentManager, "budget_detail")
        }
        val current = BudgetAdapter(false, open); val past = BudgetAdapter(true, open)
        b.rvBudgets.layoutManager = LinearLayoutManager(requireContext())
        b.rvBudgets.adapter = current

        b.chipGroupBudget.setOnCheckedStateChangeListener { _, ids ->
            history = ids.firstOrNull() == R.id.chipHistory
            b.rvBudgets.adapter = if (history) past else current
            render(vm.state.value, current, past)
        }
        b.btnAddBudget.onTap {
            BudgetEditDialog.show(this, vm.categories.value, null, null, false) { cat, limit -> vm.save(cat, limit) }
        }
        showMessages(vm)
        collect(vm.state) { render(it, current, past) }
    }

    private fun render(s: com.monetra.app.viewmodel.BudgetScreen?, current: BudgetAdapter, past: BudgetAdapter) {
        b.skeleton.root.isVisible = s == null
        if (s == null) return
        b.tvMonth.text = "Anggaran ${s.monthLabel}"
        val o = s.overall
        b.progressCircle.setProgressCompat((o?.percent ?: 0).coerceIn(0, 100), true)
        b.tvPercent.text = "${o?.percent ?: 0}%"
        b.tvRemaining.text = CurrencyFormatter.format(o?.remaining ?: 0.0)
        b.tvLimit.text = if (o == null) "Belum ada anggaran" else "Batas ${CurrencyFormatter.format(o.limit)}\nTerpakai ${CurrencyFormatter.format(o.spent)}"

        // Warning banner at >= 80% and when exceeded
        val warn = s.current.filter { it.state != BudgetState.NORMAL }
        b.cardWarning.isVisible = warn.isNotEmpty()
        if (warn.isNotEmpty()) {
            val w = warn.maxByOrNull { it.percent }!!
            b.tvWarning.text = if (w.state == BudgetState.EXCEEDED) "Anggaran ${w.name} melebihi batas (${w.percent}%)."
            else "Penggunaan anggaran ${w.name} sudah mencapai ${w.percent}%."
        }

        current.submitList(s.current); past.submitList(s.history)
        val empty = if (history) s.history.isEmpty() else s.current.isEmpty()
        if (empty) b.stateBudget.showEmpty(R.drawable.ic_wallet,
            if (history) "Belum ada riwayat" else "Belum ada anggaran", if (history) "Anggaran bulan lalu akan tampil di sini." else "Tekan tombol Atur untuk membuat anggaran.")
        else b.stateBudget.hide()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
