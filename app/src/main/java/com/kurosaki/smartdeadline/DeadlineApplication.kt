package com.kurosaki.smartdeadline

import android.app.Application
import com.kurosaki.smartdeadline.data.AppDatabase

class DeadlineApplication : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
}
