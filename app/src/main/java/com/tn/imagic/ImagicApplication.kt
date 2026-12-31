package com.tn.imagic

import android.app.Application
import com.tn.imagic.data.MediaExportManager

class ImagicApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Remove any leftover temporary files on startup
        MediaExportManager.cleanupTempFiles(this)
    }
}
