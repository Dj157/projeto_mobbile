package com.example.to_dou

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.to_dou.databinding.ActivityAddTaskBinding
import com.example.to_dou.db.DatabaseHelper
import java.util.*

class AddTaskActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddTaskBinding
    private lateinit var dbHelper: DatabaseHelper
    private var userId: Int = -1
    private var taskId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddTaskBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DatabaseHelper(this)
        userId = intent.getIntExtra("USER_ID", -1)
        taskId = intent.getIntExtra("TASK_ID", -1)

        if (taskId != -1) {
            title = getString(R.string.edit_task)
            binding.etTaskTitle.setText(intent.getStringExtra("TASK_TITLE"))
            binding.etDueDate.setText(intent.getStringExtra("TASK_DATE"))
            binding.btnSaveTask.setText(R.string.update_task)
        } else {
            title = getString(R.string.add_task)
        }

        binding.etDueDate.setOnClickListener {
            showDatePicker()
        }

        binding.btnSaveTask.setOnClickListener {
            saveTask()
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val formattedDate = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            binding.etDueDate.setText(formattedDate)
        }, year, month, day)

        datePickerDialog.show()
    }

    private fun saveTask() {
        val title = binding.etTaskTitle.text.toString()
        val date = binding.etDueDate.text.toString()

        if (title.isNotEmpty() && date.isNotEmpty()) {
            if (taskId != -1) {
                dbHelper.updateTask(taskId, title, date)
                Toast.makeText(this, "Task updated", Toast.LENGTH_SHORT).show()
            } else {
                dbHelper.addTask(userId, title, date)
                Toast.makeText(this, "Task added", Toast.LENGTH_SHORT).show()
            }
            finish()
        } else {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
        }
    }
}
