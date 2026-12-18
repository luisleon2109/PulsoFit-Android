package com.pulsofit.app

import android.app.Application
import com.pulsofit.app.data.AppDatabase
import com.pulsofit.app.data.Prefs
import com.pulsofit.app.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PulsoFitApp : Application() {
    lateinit var repo: Repository
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        repo = Repository(AppDatabase.crear(this), Prefs(this))
        scope.launch { repo.sembrarSiNecesario() }
    }
}
