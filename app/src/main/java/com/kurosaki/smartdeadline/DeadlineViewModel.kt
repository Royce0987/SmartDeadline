package com.kurosaki.smartdeadline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kurosaki.smartdeadline.data.Deadline
import com.kurosaki.smartdeadline.data.DeadlineDao
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeadlineViewModel(private val deadlineDao: DeadlineDao) : ViewModel() {

    val allDeadlines: StateFlow<List<Deadline>> = deadlineDao.getAllDeadlines()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addDeadline(title: String, dueDate: String = "") {
        if (title.isBlank()) return
        val newDeadline = Deadline(title = title, dueDate = dueDate)
        viewModelScope.launch {
            deadlineDao.insert(newDeadline)
        }
    }

    fun updateDeadline(deadline: Deadline) {
        viewModelScope.launch {
            deadlineDao.update(deadline)
        }
    }

    fun deleteDeadline(deadline: Deadline) {
        viewModelScope.launch {
            deadlineDao.delete(deadline)
        }
    }

    fun markAsCompleted(deadline: Deadline, isCompleted: Boolean) {
        viewModelScope.launch {
            deadlineDao.update(deadline.copy(isCompleted = isCompleted))
        }
    }
}

class DeadlineViewModelFactory(private val deadlineDao: DeadlineDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DeadlineViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DeadlineViewModel(deadlineDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
