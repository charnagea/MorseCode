package com.charnagea.cwpractice.ui

import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.charnagea.cwpractice.MainViewModel

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent {
            CwTheme {
                CwApp(vm)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onStart()
    }

    override fun onStop() {
        vm.onStop()
        super.onStop()
    }

    /** Lets a keyboard, a USB/Bluetooth key adapter or the volume buttons act as the key. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (vm.onHardwareKey(event)) return true
        return super.dispatchKeyEvent(event)
    }
}
