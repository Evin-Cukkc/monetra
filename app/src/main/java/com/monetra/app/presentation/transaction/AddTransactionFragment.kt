package com.monetra.app.presentation.transaction

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.monetra.app.R
import com.monetra.app.data.entity.CategoryEntity
import com.monetra.app.databinding.FragmentAddTransactionBinding
import com.monetra.app.domain.model.TransactionInput
import com.monetra.app.domain.model.TransactionType
import com.monetra.app.utils.*
import com.monetra.app.viewmodel.AddTransactionViewModel
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Calendar

/** Handles both "add" (no id argument) and "edit" (id argument). */
@AndroidEntryPoint
class AddTransactionFragment : Fragment(R.layout.fragment_add_transaction) {
    private val vm: AddTransactionViewModel by viewModels()
    private var _b: FragmentAddTransactionBinding? = null
    private val b get() = _b!!

    private var type = TransactionType.EXPENSE
    private var categories: List<CategoryEntity> = emptyList()
    private var pendingCategoryId: String? = null
    private var populated = false
    private val cal: Calendar = Calendar.getInstance()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentAddTransactionBinding.bind(view)
        // Restore what view-state saving cannot: the chosen date/time and type (otherwise rotation would silently save "now").
        savedInstanceState?.let {
            cal.timeInMillis = it.getLong(KEY_CAL, cal.timeInMillis)
            type = TransactionType.from(it.getString(KEY_TYPE) ?: type.name)
            populated = it.getBoolean(KEY_POPULATED)
        } ?: run { type = vm.presetType ?: TransactionType.EXPENSE }

        b.btnBack.onTap { findNavController().popBackStack() }
        b.etAmount.addTextChangedListener(MoneyTextWatcher(b.etAmount))
        b.actPayment.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1,
            listOf("Tunai", "Kartu Debit", "Kartu Kredit", "Transfer Bank", "E-Wallet", "QRIS")))
        if (savedInstanceState == null) b.actPayment.setText("Tunai", false)

        b.toggleType.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            type = when (id) { R.id.btnTypeIncome -> TransactionType.INCOME; R.id.btnTypeBill -> TransactionType.BILL; else -> TransactionType.EXPENSE }
            refreshCategories()
        }
        b.toggleType.check(typeButton(type))
        collect(vm.categories) { categories = it; refreshCategories() }

        updateDateTime()
        b.etDate.setOnClickListener { pickDate() }
        b.etTime.setOnClickListener { pickTime() }
        b.btnSave.onTap { save() }
        b.btnDelete.onTap {
            MaterialAlertDialogBuilder(requireContext()).setTitle("Hapus transaksi?").setMessage("Tindakan ini tidak dapat dibatalkan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ ->
                    vm.delete {
                        val nav = findNavController()
                        // Edit is always opened from Detail, which no longer has anything to show: leave both screens.
                        if (!nav.popBackStack(R.id.transactionDetailFragment, true)) nav.popBackStack()
                    }
                }.show()
        }

        showMessages(vm, b.root)
        if (vm.editId.isNotEmpty()) {
            b.tvTitle.text = "Edit Transaksi"; b.btnDelete.visibility = View.VISIBLE
            if (!populated) viewLifecycleOwner.lifecycleScope.launch {
                val e = vm.load() ?: return@launch
                populated = true
                cal.timeInMillis = e.dateMillis
                pendingCategoryId = e.categoryId
                b.etName.setText(e.name); b.etAmount.setText(e.amount.toLong().toString())
                b.etNote.setText(e.note); b.actPayment.setText(e.paymentMethod, false)
                b.toggleType.check(typeButton(TransactionType.from(e.type)))
                updateDateTime(); refreshCategories()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_CAL, cal.timeInMillis)
        outState.putString(KEY_TYPE, type.name)
        outState.putBoolean(KEY_POPULATED, populated)
    }

    private fun typeButton(t: TransactionType) = when (t) {
        TransactionType.INCOME -> R.id.btnTypeIncome; TransactionType.BILL -> R.id.btnTypeBill; else -> R.id.btnTypeExpense
    }

    private fun categoryType() = if (type == TransactionType.INCOME) "INCOME" else "EXPENSE"

    private fun refreshCategories() {
        val bind = _b ?: return
        val list = categories.filter { it.type == categoryType() }
        bind.actCategory.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, list.map { it.name }))
        pendingCategoryId?.let { id -> list.firstOrNull { it.id == id }?.let { bind.actCategory.setText(it.name, false); pendingCategoryId = null } }
        // a selection that doesn't belong to the new type is cleared
        if (pendingCategoryId == null && list.none { it.name == bind.actCategory.text.toString() }) bind.actCategory.setText("", false)
    }

    private fun updateDateTime() {
        b.etDate.setText(DateUtils.formatDate(cal.timeInMillis)); b.etTime.setText(DateUtils.formatTime(cal.timeInMillis))
    }

    private fun pickDate() {
        val p = MaterialDatePicker.Builder.datePicker().setSelection(DateUtils.localToPicker(cal.timeInMillis)).build()
        p.addOnPositiveButtonClickListener { sel ->
            val c = Calendar.getInstance().apply { timeInMillis = DateUtils.pickerToLocalStart(sel) }
            cal.set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
            if (_b != null) updateDateTime()
        }
        p.show(childFragmentManager, "date")
    }

    private fun pickTime() {
        val p = MaterialTimePicker.Builder().setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(cal.get(Calendar.HOUR_OF_DAY)).setMinute(cal.get(Calendar.MINUTE)).build()
        p.addOnPositiveButtonClickListener {
            cal.set(Calendar.HOUR_OF_DAY, p.hour); cal.set(Calendar.MINUTE, p.minute)
            if (_b != null) updateDateTime()
        }
        p.show(childFragmentManager, "time")
    }

    private fun save() {
        b.tilName.error = null; b.tilAmount.error = null; b.tilCategory.error = null
        val category = categories.firstOrNull { it.type == categoryType() && it.name == b.actCategory.text.toString() }
        val input = TransactionInput(b.etName.text.toString(), b.etAmount.text.toString(), type, category,
            cal.timeInMillis, b.etNote.text.toString(), b.actPayment.text.toString().ifBlank { "Tunai" })
        b.btnSave.isEnabled = false   // prevents a double tap from saving twice
        vm.submit(input) { r ->
            val bind = _b ?: return@submit
            bind.btnSave.isEnabled = true
            if (r.ok) { findNavController().popBackStack(); return@submit }
            bind.tilName.error = r.errors["name"]; bind.tilAmount.error = r.errors["amount"]; bind.tilCategory.error = r.errors["category"]
            r.errors["general"]?.let { Snackbar.make(bind.root, it, Snackbar.LENGTH_LONG).show() }
            bind.root.haptic()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    private companion object { const val KEY_CAL = "cal"; const val KEY_TYPE = "type"; const val KEY_POPULATED = "populated" }
}
