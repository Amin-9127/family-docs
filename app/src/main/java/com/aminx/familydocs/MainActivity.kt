package com.aminx.familydocs

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import com.aminx.familydocs.ui.AppRoot
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.theme.FamilyDocsTheme

class MainActivity : AppCompatActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applySecure(App.prefs.hideRecents)
        setContent {
            FamilyDocsTheme(dark = App.prefs.darkMode) { AppRoot(vm) }
        }
    }

    override fun onStart() {
        super.onStart()
        if (vm.externalActivity) vm.externalActivity = false else vm.onForeground()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !vm.externalActivity) vm.onBackground()
    }

    fun applySecure(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!on)
    }
}
