package com.stridesync.data.repository

import android.content.Context
import com.stridesync.data.db.AppDatabase
import com.stridesync.data.db.RunSession
import com.stridesync.model.RunSessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RunSessionRepository(context: Context) {

    private val db = AppDatabase.getInstance(context)
    val sessionDao = db.sessionDao()

    private val _sessionState = MutableStateFlow(RunSessionState())
    val sessionState: StateFlow<RunSessionState> = _sessionState.asStateFlow()

    fun updateState(transform: (RunSessionState) -> RunSessionState) {
        _sessionState.value = transform(_sessionState.value)
    }

    fun resetState() {
        _sessionState.value = RunSessionState()
    }

    suspend fun saveSession(session: RunSession): Long = sessionDao.insertSession(session)

    fun getRecentSessions() = sessionDao.getRecentSessions()

    fun getAllSessions() = sessionDao.getAllSessions()

    suspend fun getSessionById(id: Long) = sessionDao.getSessionById(id)
}
