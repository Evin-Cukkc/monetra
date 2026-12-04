package com.monetra.app.presentation.transaction

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.monetra.app.R
import com.monetra.app.databinding.FragmentTransactionDetailBinding
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.navigation.Args
import com.monetra.app.navigation.go
import com.monetra.app.utils.*
import com.monetra.app.viewmodel.TransactionDetailViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TransactionDetailFragment : Fragment(R.layout.fragment_transaction_detail) {
    private val vm: TransactionDetailViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentTransactionDetailBinding.bind(view)
        val nav = findNavController()
        b.btnBack.onTap { nav.popBackStack() }
        b.btnEdit.onTap { nav.go(R.id.addTransactionFragment, bundleOf(Args.ID to vm.id)) }
        b.btnDelete.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Hapus transaksi?").setMessage("Tindakan ini tidak dapat dibatalkan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ -> vm.delete { nav.popBackStack() } }.show()
        }
        showMessages(vm)
        collect(vm.tx) { t ->
            if (t == null) return@collect
            val color = Color.parseColor(t.categoryColor ?: "#9297A5")
            b.ivIcon.setImageResource(requireContext().drawableByName(t.categoryIcon))
            b.ivIcon.imageTintList = ColorStateList.valueOf(color)
            b.tvName.text = t.name
            val income = t.type == TransactionType.INCOME.name
            b.tvAmount.text = (if (income) "+" else "-") + CurrencyFormatter.format(t.amount)
            b.tvType.text = TransactionType.from(t.type).label
            b.tvCategory.text = t.categoryName ?: "-"
            b.tvDate.text = DateUtils.formatDate(t.dateMillis)
            b.tvTime.text = DateUtils.formatTime(t.dateMillis)
            b.tvPayment.text = t.paymentMethod
            b.tvNote.text = t.note.ifBlank { "-" }
        }
    }
}
