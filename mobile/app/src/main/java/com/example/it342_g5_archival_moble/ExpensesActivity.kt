package com.example.it342_g5_archival_mobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.it342_g5_archival_mobile.databinding.ActivityExpensesBinding
import com.example.it342_g5_archival_mobile.network.*
import kotlinx.coroutines.launch

class ExpensesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExpensesBinding
    private var allExpenses = listOf<Expense>()
    private var categories = listOf<Category>()
    private var groups = listOf<Group>()
    private var filterType = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExpensesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddExpense.setOnClickListener { showExpenseDialog(null) }

        binding.rgFilter.setOnCheckedChangeListener { _, checkedId ->
            filterType = when (checkedId) {
                R.id.rbPersonal -> "PERSONAL"
                R.id.rbGroup -> "GROUP"
                else -> "ALL"
            }
            renderExpenses()
        }
    }

    override fun onResume() {
        super.onResume()
        loadAll()
    }

    private fun loadAll() {
        lifecycleScope.launch {
            try {
                val expRes = RetrofitClient.api.getExpenses()
                val catRes = RetrofitClient.api.getCategories()
                val grpRes = RetrofitClient.api.getGroups()
                allExpenses = expRes.body()?.data ?: emptyList()
                categories = catRes.body()?.data ?: emptyList()
                groups = grpRes.body()?.data ?: emptyList()
                renderExpenses()
            } catch (e: Exception) {
                Toast.makeText(this@ExpensesActivity, "Failed to load", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun renderExpenses() {
        val filtered = if (filterType == "ALL") allExpenses
        else allExpenses.filter { it.type == filterType }

        val total = filtered.sumOf { it.amount }
        binding.tvTotal.text = "Total: ₱%.2f · ${filtered.size} entries".format(total)

        binding.llExpenses.removeAllViews()
        if (filtered.isEmpty()) {
            val tv = TextView(this)
            tv.text = "No expenses found"
            tv.setTextColor(resources.getColor(R.color.text_secondary, null))
            tv.textSize = 14f
            tv.setPadding(0, 32, 0, 32)
            tv.gravity = android.view.Gravity.CENTER_HORIZONTAL
            binding.llExpenses.addView(tv)
            return
        }

        filtered.forEach { exp ->
            val card = LayoutInflater.from(this)
                .inflate(R.layout.item_expense_card, binding.llExpenses, false)
            card.findViewById<TextView>(R.id.tvDesc).text = exp.description
            card.findViewById<TextView>(R.id.tvCat).text = exp.category
            card.findViewById<TextView>(R.id.tvDate).text = exp.date
            card.findViewById<TextView>(R.id.tvAmount).text = "-₱%.2f".format(exp.amount)
            card.findViewById<TextView>(R.id.tvType).text = exp.type
            card.findViewById<TextView>(R.id.tvAddedBy).text = "By ${exp.addedBy}"
            if (exp.groupName.isNotEmpty()) {
                card.findViewById<TextView>(R.id.tvGroup).text = exp.groupName
                card.findViewById<TextView>(R.id.tvGroup).visibility = View.VISIBLE
            }
            card.findViewById<View>(R.id.btnEdit).setOnClickListener { showExpenseDialog(exp) }
            card.findViewById<View>(R.id.btnDelete).setOnClickListener { confirmDelete(exp) }
            binding.llExpenses.addView(card)
        }
    }

    private fun showExpenseDialog(existing: Expense?) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_expense, null)
        val etDesc = dialogView.findViewById<EditText>(R.id.etDesc)
        val etAmount = dialogView.findViewById<EditText>(R.id.etAmount)
        val etDate = dialogView.findViewById<EditText>(R.id.etDate)
        val spinnerCat = dialogView.findViewById<Spinner>(R.id.spinnerCategory)
        val spinnerType = dialogView.findViewById<Spinner>(R.id.spinnerType)
        val spinnerGroup = dialogView.findViewById<Spinner>(R.id.spinnerGroup)
        val groupLayout = dialogView.findViewById<View>(R.id.layoutGroup)
        val tvError = dialogView.findViewById<TextView>(R.id.tvError)

        // Populate category spinner
        val catNames = listOf("No category") + categories.map { it.name }
        spinnerCat.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, catNames)

        // Type spinner
        val types = listOf("PERSONAL", "GROUP")
        spinnerType.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, types)
        spinnerType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                groupLayout.visibility = if (types[pos] == "GROUP") View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        // Group spinner
        val groupNames = groups.map { it.name }
        spinnerGroup.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, groupNames)

        // Pre-fill if editing
        existing?.let {
            etDesc.setText(it.description)
            etAmount.setText(it.amount.toString())
            etDate.setText(it.date)
            spinnerType.setSelection(types.indexOf(it.type).coerceAtLeast(0))
            val catIdx = categories.indexOfFirst { c -> c.name == it.category }
            if (catIdx >= 0) spinnerCat.setSelection(catIdx + 1)
            val grpIdx = groups.indexOfFirst { g -> g.id == it.groupId }
            if (grpIdx >= 0) spinnerGroup.setSelection(grpIdx)
        }

//        val today = java.time.LocalDate.now().toString()
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date())
        if (existing == null) etDate.setText(today)

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Add Expense" else "Edit Expense")
            .setView(dialogView)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val desc = etDesc.text.toString().trim()
                        val amtStr = etAmount.text.toString()
                        val date = etDate.text.toString().trim()
                        val type = types[spinnerType.selectedItemPosition]

                        if (desc.isEmpty()) { tvError.text = "Description is required"; tvError.visibility = View.VISIBLE; return@setOnClickListener }
                        val amt = amtStr.toDoubleOrNull()
                        if (amt == null || amt <= 0) { tvError.text = "Enter a valid amount > 0"; tvError.visibility = View.VISIBLE; return@setOnClickListener }
                        if (date.isEmpty()) { tvError.text = "Date is required"; tvError.visibility = View.VISIBLE; return@setOnClickListener }

                        val catIdx = spinnerCat.selectedItemPosition
                        val catId = if (catIdx > 0) categories[catIdx - 1].id else null
                        val grpId = if (type == "GROUP" && groups.isNotEmpty()) groups[spinnerGroup.selectedItemPosition].id else null

                        if (type == "GROUP" && grpId == null) { tvError.text = "Select a group"; tvError.visibility = View.VISIBLE; return@setOnClickListener }

                        val req = ExpenseRequest(desc, amt, date, catId, type, grpId)
                        saveExpense(existing?.id, req, dialog)
                    }
                }
                dialog.show()
            }
    }

    private fun saveExpense(id: Long?, req: ExpenseRequest, dialog: AlertDialog) {
        lifecycleScope.launch {
            try {
                val res = if (id == null) RetrofitClient.api.addExpense(req)
                else RetrofitClient.api.updateExpense(id, req)
                if (res.isSuccessful && res.body()?.success == true) {
                    dialog.dismiss()
                    Toast.makeText(this@ExpensesActivity,
                        if (id == null) "Expense added" else "Expense updated",
                        Toast.LENGTH_SHORT).show()
                    loadAll()
                } else {
                    Toast.makeText(this@ExpensesActivity, res.body()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ExpensesActivity, "Error saving expense", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(exp: Expense) {
        AlertDialog.Builder(this)
            .setTitle("Delete Expense")
            .setMessage("Delete \"${exp.description}\"?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.deleteExpense(exp.id)
                        if (res.isSuccessful) {
                            Toast.makeText(this@ExpensesActivity, "Expense deleted", Toast.LENGTH_SHORT).show()
                            loadAll()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@ExpensesActivity, "Failed to delete", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}