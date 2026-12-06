package com.challengeiberia

import android.app.Application
import com.challengeiberia.features.series.di.seriesModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class ChallengeIberiaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@ChallengeIberiaApplication)
            modules(seriesModule)
        }
    }
}
