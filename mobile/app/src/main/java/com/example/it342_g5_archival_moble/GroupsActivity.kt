package com.example.it342_g5_archival_mobile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.it342_g5_archival_mobile.databinding.ActivityGroupsBinding
import com.example.it342_g5_archival_mobile.network.GroupRequest
import com.example.it342_g5_archival_mobile.network.RetrofitClient
import kotlinx.coroutines.launch

class GroupsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnCreateGroup.setOnClickListener { showCreateGroupDialog() }
    }

    override fun onResume() {
        super.onResume()
        loadGroups()
    }

    private fun loadGroups() {
        lifecycleScope.launch {
            try {
                val res = RetrofitClient.api.getGroups()
                val groups = res.body()?.data ?: emptyList()
                binding.llGroups.removeAllViews()

                if (groups.isEmpty()) {
                    val tv = TextView(this@GroupsActivity)
                    tv.text = "No groups yet. Create one!"
                    tv.setTextColor(resources.getColor(R.color.text_secondary, null))
                    tv.textSize = 14f
                    tv.setPadding(0, 48, 0, 48)
                    tv.gravity = android.view.Gravity.CENTER_HORIZONTAL
                    binding.llGroups.addView(tv)
                    return@launch
                }

                groups.forEach { grp ->
                    val card = LayoutInflater.from(this@GroupsActivity)
                        .inflate(R.layout.item_group_card, binding.llGroups, false)
                    card.findViewById<TextView>(R.id.tvGroupName).text = grp.name
                    card.findViewById<TextView>(R.id.tvGroupMeta).text =
                        "${grp.memberCount} members · Created by ${grp.createdBy}"
                    card.findViewById<View>(R.id.btnView).setOnClickListener {
                        val intent = Intent(this@GroupsActivity, GroupDetailActivity::class.java)
                        intent.putExtra("groupId", grp.id)
                        intent.putExtra("groupName", grp.name)
                        startActivity(intent)
                    }
                    card.findViewById<View>(R.id.btnDelete).setOnClickListener {
                        confirmDeleteGroup(grp.id, grp.name)
                    }
                    binding.llGroups.addView(card)
                }
            } catch (e: Exception) {
                Toast.makeText(this@GroupsActivity, "Failed to load groups", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCreateGroupDialog() {
        val et = EditText(this)
        et.hint = "Group name"
        et.setPadding(48, 32, 48, 32)
        AlertDialog.Builder(this)
            .setTitle("Create Group")
            .setView(et)
            .setPositiveButton("Create") { _, _ ->
                val name = et.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, "Group name is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.createGroup(GroupRequest(name))
                        if (res.isSuccessful && res.body()?.success == true) {
                            Toast.makeText(this@GroupsActivity, "Group created", Toast.LENGTH_SHORT).show()
                            loadGroups()
                        } else {
                            Toast.makeText(this@GroupsActivity, res.body()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@GroupsActivity, "Error creating group", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDeleteGroup(id: Long, name: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Group")
            .setMessage("Delete \"$name\"? This will also delete all its expenses.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.deleteGroup(id)
                        if (res.isSuccessful) {
                            Toast.makeText(this@GroupsActivity, "Group deleted", Toast.LENGTH_SHORT).show()
                            loadGroups()
                        } else {
                            Toast.makeText(this@GroupsActivity, res.body()?.message ?: "Failed", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@GroupsActivity, "Error", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}