package com.apnakarobar

import com.facebook.react.ReactActivity

/** Internal staged entry point; the Compose activity remains the launcher. */
class ReactNativeActivity : ReactActivity() {
    override fun getMainComponentName(): String = "ApnaKarobar"
}
