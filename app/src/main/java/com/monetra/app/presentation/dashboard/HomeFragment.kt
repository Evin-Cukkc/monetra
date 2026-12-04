package com.monetra.app.presentation.dashboard

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.monetra.app.R
import com.monetra.app.adapter.RecentTransactionAdapter
import com.monetra.app.components.ChartStyle
import com.monetra.app.databinding.FragmentHomeBinding
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.navigation.Args
import com.monetra.app.navigation.go
import com.monetra.app.navigation.goTab
import com.monetra.app.utils.CurrencyFormatter
import com.monetra.app.utils.collect
import com.monetra.app.utils.onTap
import com.monetra.app.utils.showMessages
import com.monetra.app.viewmodel.HomeState
import com.monetra.app.viewmodel.HomeViewModel
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlin.math.abs

@AndroidEntryPoint
class HomeFragment : Fragment(R.layout.fragment_home) {
    private val vm: HomeViewModel by viewModels()
    @javax.inject.Inject lateinit var avatars: com.monetra.app.utils.AvatarLoader
    private var avatarJob: kotlinx.coroutines.Job? = null
    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentHomeBinding.bind(view)
        val nav = findNavController()
        val adapter = RecentTransactionAdapter { nav.go(R.id.transactionDetailFragment, bundleOf(Args.ID to it.id)) }
        b.rvRecent.layoutManager = LinearLayoutManager(requireContext())
        b.rvRecent.adapter = adapter
        b.refresh.setColorSchemeResources(R.color.primary)
        b.refresh.setOnRefreshListener {
            viewLifecycleOwner.lifecycleScope.launch { vm.refresh(); _b?.refresh?.isRefreshing = false }
        }
        b.btnQuickIncome.onTap { nav.go(R.id.addTransactionFragment, bundleOf(Args.TYPE to TransactionType.INCOME.name)) }
        b.btnQuickExpense.onTap { nav.go(R.id.addTransactionFragment, bundleOf(Args.TYPE to TransactionType.EXPENSE.name)) }
        b.btnQuickBill.onTap { nav.go(R.id.billsFragment, bundleOf(Args.OPEN_ADD to true)) }
        b.cardBills.onTap { nav.go(R.id.billsFragment) }
        b.btnNotif.onTap { nav.go(R.id.notificationsFragment) }
        b.btnSearch.onTap { nav.goTab(R.id.transactionsFragment, bundleOf(Args.FOCUS_SEARCH to true)) }
        b.tvSeeAll.onTap { nav.goTab(R.id.transactionsFragment) }
        b.cardBudget.onTap { nav.goTab(R.id.budgetFragment) }

        showMessages(vm, b.root)
        collect(vm.state) { render(it, adapter) }
    }

    private fun render(s: HomeState, adapter: RecentTransactionAdapter) {
        b.skeleton.root.isVisible = s.loading
        if (s.loading) return
        if (s.error != null) {
            b.stateRecent.showError(s.error) { requireActivity().recreate() }
            return
        }
        avatarJob?.cancel()
        avatarJob = avatars.bind(viewLifecycleOwner.lifecycleScope, s.photoUrl, s.name, b.ivAvatar, b.tvInitial)
        b.tvGreeting.text = "${s.greeting} 👋"
        b.tvUserName.text = s.name
        b.tvMonthLabel.text = s.monthLabel
        b.tvBalance.text = CurrencyFormatter.format(s.balance)
        b.tvIncome.text = CurrencyFormatter.format(s.income)
        b.tvExpense.text = CurrencyFormatter.format(s.expense)
        b.dotNotif.isVisible = s.unread > 0
        b.tvBillsInfo.text = if (s.pendingBills == 0) "Tidak ada tagihan tertunda" else "${s.pendingBills} tagihan menunggu pembayaran"

        s.incomeDelta?.let {
            b.tvFlowDelta.isVisible = true
            b.tvFlowDelta.text = (if (it >= 0) "▲ +" else "▼ -") + "%.1f%%".format(abs(it))
            b.tvFlowDelta.setTextColor(ContextCompat.getColor(requireContext(), if (it >= 0) R.color.income else R.color.expense))
        } ?: run { b.tvFlowDelta.isVisible = false }

        // Cash-flow chart (last 6 months, from Room data)
        val textColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)
        val grid = ContextCompat.getColor(requireContext(), R.color.divider)
        val labels = s.monthly.map { it.label }
        val incSet = ChartStyle.lineSet(s.monthly.mapIndexed { i, m -> Entry(i.toFloat(), m.income.toFloat()) }, "Pemasukan",
            ContextCompat.getColor(requireContext(), R.color.income))
        val expSet = ChartStyle.lineSet(s.monthly.mapIndexed { i, m -> Entry(i.toFloat(), m.expense.toFloat()) }, "Pengeluaran",
            ContextCompat.getColor(requireContext(), R.color.expense))
        b.chartFlow.apply {
            ChartStyle.axes(this, labels, textColor, grid)
            data = LineData(incSet, expSet); animateX(500); invalidate()
        }

        val bud = s.budget
        b.cardBudget.isVisible = bud != null
        if (bud != null) {
            b.tvBudgetTitle.text = bud.name
            b.tvBudgetPercent.text = "${bud.percent}%"
            b.tvBudgetSub.text = "${CurrencyFormatter.format(bud.spent)} dari ${CurrencyFormatter.format(bud.limit)}"
            b.progressBudget.setProgressCompat(bud.percent.coerceIn(0, 100), true)
        }

        adapter.submitList(s.recent)
        if (s.recent.isEmpty()) b.stateRecent.showEmpty(R.drawable.ic_receipt, "Belum ada transaksi", "Tambahkan transaksi pertamamu lewat tombol di atas.")
        else b.stateRecent.hide()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
