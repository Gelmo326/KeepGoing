package com.guillem.keepgoing

import android.app.Application
import com.guillem.keepgoing.data.database.KeepGoingDatabase

class KeepGoingApp : Application() {
    val database: KeepGoingDatabase by lazy {
        KeepGoingDatabase.getDatabase(this)
    }
}