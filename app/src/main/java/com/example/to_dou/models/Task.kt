package com.example.to_dou.models

data class Task(
    val id: Int,
    val userId: Int,
    val title: String,
    val dueDate: String,
    val done: Boolean
)
