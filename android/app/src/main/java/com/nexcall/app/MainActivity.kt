package com.nexcall.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.nexcall.app.ui.navigation.NexcallAppRoot
import com.nexcall.app.ui.theme.NexcallTheme
import com.nexcall.app.ui.viewmodel.NexcallViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: NexcallViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsState()
            NexcallTheme(darkTheme = prefs.darkTheme) {
                NexcallAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Verificar el estado real de permisos y rol cada vez que el usuario regresa a la app
        viewModel.refreshProtectionStatus()
    }
}
