package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.ads.AdManager
import com.example.data.GameProgressStore
import com.example.game.SoundEffects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LaddooBlastApp : Application(), DefaultLifecycleObserver {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var progressStore: GameProgressStore
        private set
    lateinit var adManager: AdManager
        private set
    lateinit var soundEffects: SoundEffects
        private set

    private var hasBooted = false

    override fun onCreate() {
        super<Application>.onCreate()
        progressStore = GameProgressStore(this)
        adManager = AdManager(this)
        soundEffects = SoundEffects()

        adManager.setPersistenceCallback { total, lastInterstitial, lastAppOpen, completedAtLast ->
            appScope.launch(Dispatchers.IO) {
                progressStore.saveAdFrequency(total, lastInterstitial, lastAppOpen, completedAtLast)
            }
        }

        // Hydrate persisted frequency counters on launch
        appScope.launch {
            val saved = progressStore.progress.first()
            soundEffects.enabled = saved.soundEnabled
            adManager.restoreFrequency(
                totalCompletedLevels = saved.totalCompletedLevels,
                lastInterstitialAtMs = saved.lastInterstitialAtMs,
                lastAppOpenAtMs = saved.lastAppOpenAtMs,
                completedAtLastInterstitial = saved.completedAtLastInterstitial
            )
        }

        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                adManager.attachActivity(activity)
            }
            override fun onActivityStarted(activity: Activity) {
                adManager.attachActivity(activity)
            }
            override fun onActivityResumed(activity: Activity) {
                adManager.attachActivity(activity)
            }
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) {
                adManager.detachActivity(activity)
            }
        })
    }

    override fun onStart(owner: LifecycleOwner) {
        if (hasBooted) {
            // App resumed from background — check App Open cooldown, active gameplay & expiry
            adManager.onAppForegrounded()
        } else {
            hasBooted = true
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        adManager.onAppBackgrounded()
    }
}
