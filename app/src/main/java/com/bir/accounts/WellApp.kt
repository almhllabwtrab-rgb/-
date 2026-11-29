package com.bir.accounts

import android.app.Application
import com.bir.accounts.data.AppDatabase
import com.bir.accounts.security.SecureStore

class WellApp : Application() {
    lateinit var store: SecureStore
    lateinit var db: AppDatabase

    override fun onCreate() {
        super.onCreate()
        System.loadLibrary("sqlcipher")
        store = SecureStore(this)
        db = AppDatabase.create(this, store.dbPassphrase())
    }
}
