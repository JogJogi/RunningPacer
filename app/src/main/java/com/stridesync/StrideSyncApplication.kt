package com.stridesync

import android.app.Application
import com.stridesync.data.preferences.UserPreferences
import com.stridesync.data.repository.RunSessionRepository

class StrideSyncApplication : Application() {
    val repository by lazy { RunSessionRepository(this) }
    val userPreferences by lazy { UserPreferences(this) }
}
