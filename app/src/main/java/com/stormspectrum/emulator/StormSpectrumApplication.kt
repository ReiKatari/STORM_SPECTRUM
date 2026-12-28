package com.stormspectrum.emulator

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.data.StormUserStorage
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class StormSpectrumApplication : Application() {
    private val appIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val NOTIFICATION_CHANNEL_ID_APP_UPDATES = "channel_app_updates"

        @Volatile
        lateinit var instance: StormSpectrumApplication
            private set

        fun appString(@StringRes resId: Int, vararg formatArgs: Any): String {
            val ctx = localizedContext()
            return if (formatArgs.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *formatArgs)
        }

        fun localizedContext(): Context {
            val app = instance
            val appLocales = AppCompatDelegate.getApplicationLocales()
            val locale = if (!appLocales.isEmpty) appLocales[0] else null
            if (locale == null) return app
            val conf = Configuration(app.resources.configuration)
            conf.setLocales(LocaleList(locale))
            return app.createConfigurationContext(conf)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        SpectrumPrefs.init(this)
        AppOrientationManager.registerLifecycleCallbacks(this)
        AppThemeManager.init(this)
        com.stormspectrum.emulator.data.StormEcosystemProfileSync.syncFromDisk(this)
        createNotificationChannels()
        StormUserStorage.ensureAndMigrateAsync(this)
        appIoScope.launch {
            StormSpectrumStorage.ensureFolderStructure(this@StormSpectrumApplication)
            SpectrumPrefs.warmUpBackgroundCaches(this@StormSpectrumApplication)
            ShaderRepository.ensureExtracted(this@StormSpectrumApplication)
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val updatesChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID_APP_UPDATES,
                getString(R.string.update_notif_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(updatesChannel)
        }
    }
}
