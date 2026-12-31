package cz.cvut.fel.dcgi.pan.boardgameclub

import android.app.Application
import cz.cvut.fel.dcgi.pan.boardgameclub.di.appModule
import cz.cvut.fel.dcgi.pan.boardgameclub.push.Notifications
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class BoardGameClubApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        startKoin {
            androidContext(this@BoardGameClubApp)
            modules(appModule)
        }
    }
}
