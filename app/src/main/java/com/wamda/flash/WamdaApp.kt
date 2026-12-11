package com.wamda.flash

import android.app.Application
import com.wamda.flash.core.Store
import com.wamda.flash.core.Torch

class WamdaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Torch.init(this)
    }
}
