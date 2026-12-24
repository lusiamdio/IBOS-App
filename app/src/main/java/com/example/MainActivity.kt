package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.IbosAppRoot
import com.example.ui.theme.IbosTheme
import com.example.ui.viewmodel.IbosViewModel
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val app = application as IbosApplication
        setContent {
            IbosTheme {
                val vm: IbosViewModel = viewModel(
                    factory = IbosViewModel.factory(
                        repository = app.repository,
                        aiRepository = app.aiRepository,
                        networkMonitor = app.networkMonitor
                    )
                )
                IbosAppRoot(viewModel = vm)
            }
        }
    }
}
