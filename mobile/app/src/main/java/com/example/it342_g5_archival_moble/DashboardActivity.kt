package com.example.it342_g5_archival_mobile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.it342_g5_archival_mobile.databinding.ActivityDashboardBinding
import com.example.it342_g5_archival_mobile.network.RetrofitClient
import com.example.it342_g5_archival_mobile.network.SessionCookieJar
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogout.setOnClickListener { logout() }
        binding.btnGoExpenses.setOnClickListener {
            startActivity(Intent(this, ExpensesActivity::class.java))
        }
        binding.btnGoGroups.setOnClickListener {
            startActivity(Intent(this, GroupsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadAll()
    }

    private fun loadAll() {
        lifecycleScope.launch {
            try {
                val userDeferred = async { RetrofitClient.api.getMe() }
                val expDeferred = async { RetrofitClient.api.getExpenses() }
                val grpDeferred = async { RetrofitClient.api.getGroups() }
                val invDeferred = async { RetrofitClient.api.getInvites() }

                val userRes = userDeferred.await()
                val expRes = expDeferred.await()
                val grpRes = grpDeferred.await()
                val invRes = invDeferred.await()

                val user = userRes.body()?.data
                val expenses = expRes.body()?.data ?: emptyList()
                val groups = grpRes.body()?.data ?: emptyList()
                val invites = invRes.body()?.data ?: emptyList()

                // Profile
                if (user != null) {
                    binding.tvAvatar.text = user.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                    binding.tvWelcome.text = "Welcome back, ${user.name}!"
                    binding.tvEmail.text = user.email
                }

                // Stats
                val total = expenses.sumOf { it.amount }
                val personalCount = expenses.count { it.type == "PERSONAL" }
                val groupCount = expenses.count { it.type == "GROUP" }
                binding.tvTotalSpent.text = "₱%.2f".format(total)
                binding.tvPersonalCount.text = personalCount.toString()
                binding.tvGroupExpCount.text = groupCount.toString()
                binding.tvGroupCount.text = groups.size.toString()

                // Recent expenses
                binding.llRecentExpenses.removeAllViews()
                val recent = expenses.take(5)
                if (recent.isEmpty()) {
                    val tv = TextView(this@DashboardActivity)
                    tv.text = "No expenses yet"
                    tv.setTextColor(resources.getColor(R.color.text_secondary, null))
                    tv.textSize = 14f
                    tv.setPadding(0, 16, 0, 16)
                    binding.llRecentExpenses.addView(tv)
                } else {
                    recent.forEach { exp ->
                        val row = LayoutInflater.from(this@DashboardActivity)
                            .inflate(R.layout.item_expense_row, binding.llRecentExpenses, false)
                        row.findViewById<TextView>(R.id.tvExpDesc).text = exp.description
                        row.findViewById<TextView>(R.id.tvExpCat).text = exp.category
                        row.findViewById<TextView>(R.id.tvExpAmount).text = "-₱%.2f".format(exp.amount)
                        row.findViewById<TextView>(R.id.tvExpDate).text = exp.date
                        binding.llRecentExpenses.addView(row)
                    }
                }

                // Groups summary
                binding.llGroups.removeAllViews()
                if (groups.isEmpty()) {
                    val tv = TextView(this@DashboardActivity)
                    tv.text = "No groups yet"
                    tv.setTextColor(resources.getColor(R.color.text_secondary, null))
                    tv.textSize = 14f
                    tv.setPadding(0, 16, 0, 16)
                    binding.llGroups.addView(tv)
                } else {
                    groups.take(3).forEach { grp ->
                        val row = LayoutInflater.from(this@DashboardActivity)
                            .inflate(R.layout.item_group_row, binding.llGroups, false)
                        row.findViewById<TextView>(R.id.tvGroupName).text = grp.name
                        row.findViewById<TextView>(R.id.tvGroupMeta).text = "${grp.memberCount} members"
                        row.setOnClickListener {
                            val intent = Intent(this@DashboardActivity, GroupDetailActivity::class.java)
                            intent.putExtra("groupId", grp.id)
                            intent.putExtra("groupName", grp.name)
                            startActivity(intent)
                        }
                        binding.llGroups.addView(row)
                    }
                }

                // Invites
                binding.cardInvites.visibility = if (invites.isEmpty()) View.GONE else View.VISIBLE
                binding.llInvites.removeAllViews()
                invites.forEach { inv ->
                    val row = LayoutInflater.from(this@DashboardActivity)
                        .inflate(R.layout.item_invite_row, binding.llInvites, false)
                    row.findViewById<TextView>(R.id.tvInviteGroup).text = inv.groupName
                    row.findViewById<TextView>(R.id.tvInviteBy).text = "Invited by ${inv.invitedBy}"
                    row.findViewById<View>(R.id.btnAccept).setOnClickListener {
                        respondInvite(inv.id, "accept")
                    }
                    row.findViewById<View>(R.id.btnDecline).setOnClickListener {
                        respondInvite(inv.id, "decline")
                    }
                    binding.llInvites.addView(row)
                }

            } catch (e: Exception) {
                Toast.makeText(this@DashboardActivity, "Failed to load data", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun respondInvite(inviteId: Long, action: String) {
        lifecycleScope.launch {
            try {
                val res = RetrofitClient.api.respondToInvite(inviteId, action)
                if (res.isSuccessful && res.body()?.success == true) {
                    Toast.makeText(this@DashboardActivity,
                        if (action == "accept") "Invite accepted!" else "Invite declined",
                        Toast.LENGTH_SHORT).show()
                    loadAll()
                }
            } catch (e: Exception) {
                Toast.makeText(this@DashboardActivity, "Failed to respond", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun logout() {
        lifecycleScope.launch {
            try { RetrofitClient.api.logout() } catch (_: Exception) {}
            SessionCookieJar.clear()
            val intent = Intent(this@DashboardActivity, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}