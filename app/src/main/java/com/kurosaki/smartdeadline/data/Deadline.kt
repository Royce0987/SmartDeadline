package com.kurosaki.smartdeadline.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "deadlines")
data class Deadline(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val dueDate: String, // Keeping as String for MVP simplicity
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
