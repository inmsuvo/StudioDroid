package com.studiodroid.ide

import android.app.Application
import com.studiodroid.ide.data.AppContainer

class StudioDroidApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
