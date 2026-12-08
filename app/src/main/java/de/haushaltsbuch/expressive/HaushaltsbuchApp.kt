package de.haushaltsbuch.expressive

import android.app.Application
import android.content.Context
import de.haushaltsbuch.expressive.i18n.LocaleHelper

class HaushaltsbuchApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        LocaleHelper.apply(this)
    }
}
