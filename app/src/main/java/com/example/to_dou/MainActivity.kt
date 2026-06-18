package com.example.to_dou

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.to_dou.adapters.TaskAdapter
import com.example.to_dou.databinding.ActivityMainBinding
import com.example.to_dou.db.DatabaseHelper
import com.example.to_dou.models.Task

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: TaskAdapter
    private var userId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val savedMode = prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(savedMode)

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DatabaseHelper(this)
        userId = intent.getIntExtra("USER_ID", -1)

        if (userId == -1) {
            finish()
            return
        }

        setupToolbar()
        setupRecyclerView()
        setupSearch()
        refreshData()

        binding.fabAddTask.setOnClickListener {
            val intent = Intent(this, AddTaskActivity::class.java)
            intent.putExtra("USER_ID", userId)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshData()
    }

    private fun setupToolbar() {
        binding.toolbar.title = getString(R.string.my_tasks)
        binding.toolbar.inflateMenu(R.menu.main_menu)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_theme -> {
                    toggleTheme()
                    true
                }
                else -> false
            }
        }
    }

    private fun toggleTheme() {
        val prefs = getSharedPreferences("prefs", MODE_PRIVATE)
        val isDarkMode = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
        val newMode = if (isDarkMode) AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
        
        prefs.edit().putInt("theme_mode", newMode).apply()
        AppCompatDelegate.setDefaultNightMode(newMode)
    }

    private fun setupRecyclerView() {
        adapter = TaskAdapter(emptyList(), { task, isChecked ->
            dbHelper.updateTaskStatus(task.id, isChecked)
            updateStats()
        }, { task ->
            showTaskOptions(task)
        })
        binding.rvTasks.layoutManager = LinearLayoutManager(this)
        binding.rvTasks.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                refreshData(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun refreshData(query: String? = null) {
        val tasks = dbHelper.getTasksForUser(userId, query)
        adapter.updateTasks(tasks)
        updateStats()
    }

    private fun updateStats() {
        val (pending, completed) = dbHelper.getTaskStats(userId)
        binding.tvStats.text = getString(R.string.task_stats, pending, completed)
    }

    private fun showTaskOptions(task: Task) {
        val popup = PopupMenu(this, binding.rvTasks.findViewHolderForAdapterPosition(adapter.tasks.indexOf(task))?.itemView)
        popup.menu.add("Edit")
        popup.menu.add("Delete")
        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Edit" -> {
                    val intent = Intent(this, AddTaskActivity::class.java)
                    intent.putExtra("USER_ID", userId)
                    intent.putExtra("TASK_ID", task.id)
                    intent.putExtra("TASK_TITLE", task.title)
                    intent.putExtra("TASK_DATE", task.dueDate)
                    startActivity(intent)
                    true
                }
                "Delete" -> {
                    showDeleteConfirmation(task)
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun showDeleteConfirmation(task: Task) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_task)
            .setMessage(R.string.delete_confirm)
            .setPositiveButton(R.string.delete) { _, _ ->
                dbHelper.deleteTask(task.id)
                refreshData()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
