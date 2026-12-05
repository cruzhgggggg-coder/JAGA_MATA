package com.jagamata.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import androidx.work.WorkManager
import com.jagamata.app.service.DailyRollupWorker
import com.jagamata.app.service.NotificationHelper
import com.jagamata.app.ui.viewModel.DetectionServiceLocator

class JagaMataApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        DetectionServiceLocator.init(this)
        // Poin #1: lacak apakah aplikasi sedang di depan — OverlayService menampilkan
        // banner in-app (Compose) saat true, system overlay hanya saat false
        // (anak berada di aplikasi lain / layar lain).
        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(
                    activity: Activity,
                    savedInstanceState: Bundle?,
                ) = Unit

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityResumed(activity: Activity) {
                    appInForeground = true
                }

                override fun onActivityPaused(activity: Activity) {
                    appInForeground = false
                }

                override fun onActivityStopped(activity: Activity) = Unit

                override fun onActivitySaveInstanceState(
                    activity: Activity,
                    outState: Bundle,
                ) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
        // WorkManager belum ter-init di unit test (Robolectric) — guard agar jangan crash.
        try {
            if (WorkManager.isInitialized()) {
                DailyRollupWorker.schedule(this)
            }
        } catch (t: Throwable) {
            Log.w("JagaMataApp", "DailyRollupWorker tidak terjadwalkan: ${t.message}")
        }
    }

    companion object {
        /**
         * True bila ada activity JagaMata yang sedang resumed (poin #1).
         * Dibaca OverlayService untuk memilih banner in-app vs system overlay.
         */
        @Volatile
        var appInForeground: Boolean = false
    }
}
