package com.example.to_dou.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.to_dou.models.Task

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "todou.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_USERS = "users"
        private const val COLUMN_USER_ID = "id"
        private const val COLUMN_USER_EMAIL = "email"
        private const val COLUMN_USER_PASSWORD = "password"

        private const val TABLE_TASKS = "tasks"
        private const val COLUMN_TASK_ID = "id"
        private const val COLUMN_TASK_USER_ID = "user_id"
        private const val COLUMN_TASK_TITLE = "title"
        private const val COLUMN_TASK_DUE_DATE = "due_date"
        private const val COLUMN_TASK_DONE = "done"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUsersTable = ("CREATE TABLE $TABLE_USERS (" +
                "$COLUMN_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$COLUMN_USER_EMAIL TEXT UNIQUE, " +
                "$COLUMN_USER_PASSWORD TEXT)")
        db.execSQL(createUsersTable)

        val createTasksTable = ("CREATE TABLE $TABLE_TASKS (" +
                "$COLUMN_TASK_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$COLUMN_TASK_USER_ID INTEGER, " +
                "$COLUMN_TASK_TITLE TEXT, " +
                "$COLUMN_TASK_DUE_DATE TEXT, " +
                "$COLUMN_TASK_DONE INTEGER DEFAULT 0)")
        db.execSQL(createTasksTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TASKS")
        onCreate(db)
    }

    // User operations
    fun registerUser(email: String, password: String): Long {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COLUMN_USER_EMAIL, email)
        values.put(COLUMN_USER_PASSWORD, password)
        return db.insert(TABLE_USERS, null, values)
    }

    fun loginUser(email: String, password: String): Int {
        val db = this.readableDatabase
        val cursor = db.query(TABLE_USERS, arrayOf(COLUMN_USER_ID),
            "$COLUMN_USER_EMAIL=? AND $COLUMN_USER_PASSWORD=?",
            arrayOf(email, password), null, null, null)
        
        var userId = -1
        if (cursor.moveToFirst()) {
            userId = cursor.getInt(0)
        }
        cursor.close()
        return userId
    }

    // Task operations
    fun addTask(userId: Int, title: String, dueDate: String): Long {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COLUMN_TASK_USER_ID, userId)
        values.put(COLUMN_TASK_TITLE, title)
        values.put(COLUMN_TASK_DUE_DATE, dueDate)
        values.put(COLUMN_TASK_DONE, 0)
        return db.insert(TABLE_TASKS, null, values)
    }

    fun updateTask(id: Int, title: String, dueDate: String): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COLUMN_TASK_TITLE, title)
        values.put(COLUMN_TASK_DUE_DATE, dueDate)
        return db.update(TABLE_TASKS, values, "$COLUMN_TASK_ID=?", arrayOf(id.toString()))
    }

    fun updateTaskStatus(id: Int, isDone: Boolean): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COLUMN_TASK_DONE, if (isDone) 1 else 0)
        return db.update(TABLE_TASKS, values, "$COLUMN_TASK_ID=?", arrayOf(id.toString()))
    }

    fun deleteTask(id: Int): Int {
        val db = this.writableDatabase
        return db.delete(TABLE_TASKS, "$COLUMN_TASK_ID=?", arrayOf(id.toString()))
    }

    fun getTasksForUser(userId: Int, query: String? = null): List<Task> {
        val taskList = mutableListOf<Task>()
        val db = this.readableDatabase
        
        val selection = if (query.isNullOrEmpty()) {
            "$COLUMN_TASK_USER_ID=?"
        } else {
            "$COLUMN_TASK_USER_ID=? AND $COLUMN_TASK_TITLE LIKE ?"
        }
        
        val selectionArgs = if (query.isNullOrEmpty()) {
            arrayOf(userId.toString())
        } else {
            arrayOf(userId.toString(), "%$query%")
        }

        val cursor = db.query(TABLE_TASKS, null, selection, selectionArgs, null, null, "$COLUMN_TASK_DUE_DATE ASC")
        
        if (cursor.moveToFirst()) {
            do {
                val task = Task(
                    cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TASK_ID)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TASK_USER_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_TITLE)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_DUE_DATE)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TASK_DONE)) == 1
                )
                taskList.add(task)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return taskList
    }

    fun getTaskStats(userId: Int): Pair<Int, Int> {
        val db = this.readableDatabase
        val pendingCursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_TASKS WHERE $COLUMN_TASK_USER_ID=? AND $COLUMN_TASK_DONE=0", arrayOf(userId.toString()))
        val completedCursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_TASKS WHERE $COLUMN_TASK_USER_ID=? AND $COLUMN_TASK_DONE=1", arrayOf(userId.toString()))
        
        var pending = 0
        var completed = 0
        
        if (pendingCursor.moveToFirst()) pending = pendingCursor.getInt(0)
        if (completedCursor.moveToFirst()) completed = completedCursor.getInt(0)
        
        pendingCursor.close()
        completedCursor.close()
        
        return Pair(pending, completed)
    }
}
