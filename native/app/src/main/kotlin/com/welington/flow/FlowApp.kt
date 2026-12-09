package com.welington.flow

import android.app.Application
import com.welington.flow.data.FlowDatabase
import com.welington.flow.data.FlowRepository
import com.welington.flow.data.SettingsStore

class FlowApp : Application() {
    val container: FlowContainer by lazy { FlowContainer(this) }
}

/** Simple manual DI container: database, repositories, settings. */
class FlowContainer(application: Application) {
    val settings = SettingsStore(application)
    val database: FlowDatabase = FlowDatabase.build(application)
    val repo = FlowRepository(database, settings)
}
