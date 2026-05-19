package com.example.it342_g5_archival_mobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.it342_g5_archival_mobile.databinding.ActivityGroupDetailBinding
import com.example.it342_g5_archival_mobile.network.*
import kotlinx.coroutines.launch

class GroupDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupDetailBinding
    private var groupId: Long = 0
    private var groupName: String = ""
    private var currentUserName: String = ""
    private var createdBy: String = ""
    private var categories = listOf<Category>()
    private var groupExpenses = listOf<Expense>()
    private var members = listOf<GroupMember>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        groupId = intent.getLongExtra("groupId", 0)
        groupName = intent.getStringExtra("groupName") ?: ""

        binding.tvGroupTitle.text = groupName
        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddGroupExpense.setOnClickListener { showExpenseDialog(null) }
        binding.btnInvite.setOnClickListener { showInviteDialog() }
        binding.btnLeave.setOnClickListener { confirmLeave() }
    }

    override fun onResume() {
        super.onResume()
        loadAll()
    }

    private fun loadAll() {
        lifecycleScope.launch {
            try {
                val meRes = RetrofitClient.api.getMe()
                currentUserName = meRes.body()?.data?.name ?: ""

                val grpRes = RetrofitClient.api.getGroupDetail(groupId)
                val expRes = RetrofitClient.api.getExpenses()
                val catRes = RetrofitClient.api.getCategories()

                val detail = grpRes.body()?.data
                groupExpenses = expRes.body()?.data?.filter { it.groupId == groupId } ?: emptyList()
                categories = catRes.body()?.data ?: emptyList()
                members = detail?.members ?: emptyList()
                createdBy = detail?.createdBy ?: ""

                // Show/hide leave button (creator can't leave)
                binding.btnLeave.visibility =
                    if (createdBy == currentUserName) View.GONE else View.VISIBLE

                // Stats
                val total = groupExpenses.sumOf { it.amount }
                binding.tvGroupTotal.text = "Total: ₱%.2f".format(total)
                binding.tvMemberCount.text = "${members.size} members"

                // Render expenses
                renderExpenses()

                // Render members
                renderMembers()

            } catch (e: Exception) {
                Toast.makeText(this@GroupDetailActivity, "Failed to load", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun renderExpenses() {
        binding.llGroupExpenses.removeAllViews()
        if (groupExpenses.isEmpty()) {
            val tv = TextView(this)
            tv.text = "No expenses yet"
            tv.setTextColor(resources.getColor(R.color.text_secondary, null))
            tv.textSize = 14f
            tv.setPadding(0, 24, 0, 24)
            binding.llGroupExpenses.addView(tv)
            return
        }
        groupExpenses.forEach { exp ->
            val card = LayoutInflater.from(this)
                .inflate(R.layout.item_expense_card, binding.llGroupExpenses, false)
            card.findViewById<TextView>(R.id.tvDesc).text = exp.description
            card.findViewById<TextView>(R.id.tvCat).text = exp.category
            card.findViewById<TextView>(R.id.tvDate).text = exp.date
            card.findViewById<TextView>(R.id.tvAmount).text = "-₱%.2f".format(exp.amount)
            card.findViewById<TextView>(R.id.tvType).visibility = View.GONE
            card.findViewById<TextView>(R.id.tvAddedBy).text = "By ${exp.addedBy}"
            card.findViewById<View>(R.id.btnEdit).setOnClickListener { showExpenseDialog(exp) }
            card.findViewById<View>(R.id.btnDelete).setOnClickListener { confirmDeleteExpense(exp) }
            binding.llGroupExpenses.addView(card)
        }
    }

    private fun renderMembers() {
        binding.llMembers.removeAllViews()
        members.forEach { m ->
            val row = LayoutInflater.from(this)
                .inflate(R.layout.item_member_row, binding.llMembers, false)
            val avatar = row.findViewById<TextView>(R.id.tvMemberAvatar)
            avatar.text = m.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            row.findViewById<TextView>(R.id.tvMemberName).text =
                if (m.name == createdBy) "${m.name} (Owner)" else m.name
            row.findViewById<TextView>(R.id.tvMemberEmail).text = m.email

            val btnRemove = row.findViewById<View>(R.id.btnRemoveMember)
            if (createdBy == currentUserName && m.name != createdBy) {
                btnRemove.visibility = View.VISIBLE
                btnRemove.setOnClickListener { confirmRemoveMember(m) }
            } else {
                btnRemove.visibility = View.GONE
            }
            binding.llMembers.addView(row)
        }
    }

    private fun showInviteDialog() {
        val et = EditText(this)
        et.hint = "Member email address"
        et.inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        et.setPadding(48, 32, 48, 32)
        AlertDialog.Builder(this)
            .setTitle("Invite Member")
            .setMessage("Enter the email of the user you want to invite")
            .setView(et)
            .setPositiveButton("Send Invite") { _, _ ->
                val email = et.text.toString().trim()
                if (email.isEmpty()) return@setPositiveButton
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.inviteMember(groupId, InviteMemberRequest(email))
                        Toast.makeText(this@GroupDetailActivity,
                            res.body()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@GroupDetailActivity, "Error", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmRemoveMember(member: GroupMember) {
        AlertDialog.Builder(this)
            .setTitle("Remove Member")
            .setMessage("Remove ${member.name} from this group?")
            .setPositiveButton("Remove") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.removeMember(groupId, member.id)
                        Toast.makeText(this@GroupDetailActivity,
                            res.body()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                        loadAll()
                    } catch (e: Exception) {
                        Toast.makeText(this@GroupDetailActivity, "Error", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmLeave() {
        AlertDialog.Builder(this)
            .setTitle("Leave Group")
            .setMessage("Leave \"$groupName\"? You will lose access to all group expenses.")
            .setPositiveButton("Leave") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.leaveGroup(groupId)
                        if (res.isSuccessful && res.body()?.success == true) {
                            Toast.makeText(this@GroupDetailActivity,
                                "You have left the group", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this@GroupDetailActivity,
                                res.body()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@GroupDetailActivity, "Error", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showExpenseDialog(existing: Expense?) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_expense, null)
        val etDesc = dialogView.findViewById<EditText>(R.id.etDesc)
        val etAmount = dialogView.findViewById<EditText>(R.id.etAmount)
        val etDate = dialogView.findViewById<EditText>(R.id.etDate)
        val spinnerCat = dialogView.findViewById<Spinner>(R.id.spinnerCategory)
        val tvError = dialogView.findViewById<TextView>(R.id.tvError)

        // Hide type and group spinners — always GROUP here
        dialogView.findViewById<View>(R.id.layoutType).visibility = View.GONE
        dialogView.findViewById<View>(R.id.layoutGroup).visibility = View.GONE

        val catNames = listOf("No category") + categories.map { it.name }
        spinnerCat.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, catNames)

        existing?.let {
            etDesc.setText(it.description)
            etAmount.setText(it.amount.toString())
            etDate.setText(it.date)
            val catIdx = categories.indexOfFirst { c -> c.name == it.category }
            if (catIdx >= 0) spinnerCat.setSelection(catIdx + 1)
        }

        if (existing == null) etDate.setText(java.time.LocalDate.now().toString())

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Add Group Expense" else "Edit Group Expense")
            .setView(dialogView)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val desc = etDesc.text.toString().trim()
                        val amt = etAmount.text.toString().toDoubleOrNull()
                        val date = etDate.text.toString().trim()

                        if (desc.isEmpty()) { tvError.text = "Description required"; tvError.visibility = View.VISIBLE; return@setOnClickListener }
                        if (amt == null || amt <= 0) { tvError.text = "Valid amount required"; tvError.visibility = View.VISIBLE; return@setOnClickListener }
                        if (date.isEmpty()) { tvError.text = "Date required"; tvError.visibility = View.VISIBLE; return@setOnClickListener }

                        val catIdx = spinnerCat.selectedItemPosition
                        val catId = if (catIdx > 0) categories[catIdx - 1].id else null
                        val req = ExpenseRequest(desc, amt, date, catId, "GROUP", groupId)

                        lifecycleScope.launch {
                            try {
                                val res = if (existing == null) RetrofitClient.api.addExpense(req)
                                else RetrofitClient.api.updateExpense(existing.id, req)
                                if (res.isSuccessful && res.body()?.success == true) {
                                    dialog.dismiss()
                                    Toast.makeText(this@GroupDetailActivity,
                                        if (existing == null) "Expense added" else "Expense updated",
                                        Toast.LENGTH_SHORT).show()
                                    loadAll()
                                } else {
                                    tvError.text = res.body()?.message ?: "Failed"
                                    tvError.visibility = View.VISIBLE
                                }
                            } catch (e: Exception) {
                                tvError.text = "Error saving"
                                tvError.visibility = View.VISIBLE
                            }
                        }
                    }
                }
                dialog.show()
            }
    }

    private fun confirmDeleteExpense(exp: Expense) {
        AlertDialog.Builder(this)
            .setTitle("Delete Expense")
            .setMessage("Delete \"${exp.description}\"?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        RetrofitClient.api.deleteExpense(exp.id)
                        Toast.makeText(this@GroupDetailActivity, "Expense deleted", Toast.LENGTH_SHORT).show()
                        loadAll()
                    } catch (e: Exception) {
                        Toast.makeText(this@GroupDetailActivity, "Error", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}