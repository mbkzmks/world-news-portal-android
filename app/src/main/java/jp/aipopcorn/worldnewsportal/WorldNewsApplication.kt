package jp.aipopcorn.worldnewsportal

import android.app.Application
import jp.aipopcorn.worldnewsportal.data.di.dataModule
import jp.aipopcorn.worldnewsportal.ui.feed.feedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class WorldNewsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@WorldNewsApplication)
            modules(dataModule, feedModule)
        }
    }
}
