package com.simran.tallys

import android.app.Application
import com.simran.tallys.data.SupabaseClient
import com.simran.tallys.data.TallysRepository

class TallysApp : Application() {
    lateinit var repository: TallysRepository
        private set

    override fun onCreate() {
        super.onCreate()
        SupabaseClient.init(this)
        repository = TallysRepository(this)
    }
}
