package com.monetra.app.presentation.budget

import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.monetra.app.data.entity.CategoryEntity
import com.monetra.app.databinding.DialogBudgetBinding
import com.monetra.app.utils.MoneyTextWatcher
import com.monetra.app.utils.parseAmount
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Create/edit dialog. [categoryId] == null with [lockCategory] = true means the overall monthly budget. */
object BudgetEditDialog {
    private const val OVERALL = "Total Bulanan"

    fun show(
        fragment: Fragment, categories: List<CategoryEntity>, initialCategory: String?, initialLimit: Double?,
        lockCategory: Boolean, onSave: (categoryId: String?, limit: Double) -> Unit
    ) {
        val b = DialogBudgetBinding.inflate(fragment.layoutInflater)
        val expense = categories.filter { it.type == "EXPENSE" }
        b.actCategory.setAdapter(ArrayAdapter(fragment.requireContext(), android.R.layout.simple_list_item_1, listOf(OVERALL) + expense.map { it.name }))
        b.actCategory.setText(expense.firstOrNull { it.id == initialCategory }?.name ?: if (lockCategory || initialCategory == null && initialLimit != null) OVERALL else "", false)
        b.tilCategory.isEnabled = !lockCategory
        b.etLimit.addTextChangedListener(MoneyTextWatcher(b.etLimit))
        initialLimit?.let { b.etLimit.setText(it.toLong().toString()) }

        val dialog: AlertDialog = MaterialAlertDialogBuilder(fragment.requireContext())
            .setTitle(if (initialLimit == null) "Atur Anggaran" else "Ubah Anggaran")
            .setView(b.root).setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = b.actCategory.text.toString()
            val limit = parseAmount(b.etLimit.text.toString())
            b.tilCategory.error = if (name.isBlank()) "Pilih kategori" else null
            b.tilLimit.error = if (limit <= 0) "Batas harus lebih dari 0" else null
            if (name.isBlank() || limit <= 0) return@setOnClickListener
            onSave(if (name == OVERALL) null else expense.first { it.name == name }.id, limit)
            dialog.dismiss()
        }
    }
}
