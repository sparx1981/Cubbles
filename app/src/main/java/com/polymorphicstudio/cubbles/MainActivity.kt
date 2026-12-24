package com.polymorphicstudio.cubbles

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.polymorphicstudio.cubbles.device.ShakeSensor
import com.polymorphicstudio.cubbles.ui.CubblesApp

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels { viewModelFactory { initializer { AppModel(application) } } }
    private lateinit var shake: ShakeSensor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shake = ShakeSensor(this, { ContextCompat.getDisplayOrDefault(this).rotation }) { change, push -> model.game?.onShake(change, push) }
        setContent {
            val style = model.settings.style
            LaunchedEffect(style.dark) {
                val bars = if (style.dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
                enableEdgeToEdge(bars, bars)
            }
            // Thinking time has no touches in it, so do not let the screen dim during a round.
            val playing = model.game?.phase == Phase.PLAYING
            LaunchedEffect(playing) {
                if (playing) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            shake.detector.sensitivity = model.settings.shakeSensitivity
            CubblesApp(model, canShake = shake.available)
        }
    }

    override fun onResume() {
        super.onResume()
        model.onForeground()
        shake.start()
    }

    /** Also what a car calls when it sets off: the clock stops and all sound ends here. */
    override fun onPause() {
        shake.stop()
        model.onBackground()
        super.onPause()
    }
}
