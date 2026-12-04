package com.monetra.app.presentation.bills

import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.monetra.app.data.entity.BillEntity
import com.monetra.app.databinding.DialogBillBinding
import com.monetra.app.utils.DateUtils
import com.monetra.app.utils.MoneyTextWatcher
import com.monetra.app.utils.parseAmount
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object BillEditDialog {
    private val categories = listOf("Utilitas", "Internet", "Kesehatan", "Pendidikan", "Asuransi", "Cicilan", "Langganan", "Lainnya")
    private val reminders = listOf(0 to "Pada hari jatuh tempo", 1 to "1 hari sebelumnya", 3 to "3 hari sebelumnya", 7 to "7 hari sebelumnya")

    fun show(fragment: Fragment, existing: BillEntity?, onSave: (BillEntity) -> Unit) {
        val ctx = fragment.requireContext()
        val b = DialogBillBinding.inflate(fragment.layoutInflater)
        var due = existing?.dueMillis ?: DateUtils.addDays(DateUtils.startOfDay(System.currentTimeMillis()), 7)
        b.actCategory.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_list_item_1, categories))
        b.actReminder.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_list_item_1, reminders.map { it.second }))
        b.etAmount.addTextChangedListener(MoneyTextWatcher(b.etAmount))
        existing?.let { b.etName.setText(it.name); b.etAmount.setText(it.amount.toLong().toString()) }
        b.actCategory.setText(existing?.category ?: categories.first(), false)
        b.actReminder.setText(reminders.firstOrNull { it.first == (existing?.reminderDays ?: 1) }?.second ?: reminders[1].second, false)
        b.etDue.setText(DateUtils.formatDate(due))
        b.etDue.setOnClickListener {
            val p = MaterialDatePicker.Builder.datePicker().setSelection(DateUtils.localToPicker(due)).build()
            p.addOnPositiveButtonClickListener { sel -> due = DateUtils.pickerToLocalStart(sel); b.etDue.setText(DateUtils.formatDate(due)) }
            p.show(fragment.childFragmentManager, "due")
        }
        val dialog: AlertDialog = MaterialAlertDialogBuilder(ctx).setTitle(if (existing == null) "Tambah Tagihan" else "Edit Tagihan")
            .setView(b.root).setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = b.etName.text.toString().trim(); val amount = parseAmount(b.etAmount.text.toString())
            b.tilName.error = if (name.isEmpty()) "Nama wajib diisi" else null
            b.tilAmount.error = if (amount <= 0) "Nominal harus lebih dari 0" else null
            if (name.isEmpty() || amount <= 0) return@setOnClickListener
            val days = reminders.firstOrNull { it.second == b.actReminder.text.toString() }?.first ?: 1
            onSave((existing ?: BillEntity(name = name, amount = amount, dueMillis = due, category = "Lainnya"))
                .copy(name = name, amount = amount, dueMillis = due, category = b.actCategory.text.toString(), reminderDays = days))
            dialog.dismiss()
        }
    }
}
