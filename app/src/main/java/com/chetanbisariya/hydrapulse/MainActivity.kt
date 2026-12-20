package com.chetanbisariya.hydrapulse

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.chetanbisariya.hydrapulse.ui.navigation.HydraPulseApp
import com.chetanbisariya.hydrapulse.ui.viewmodel.HydraPulseViewModel

class MainActivity : AppCompatActivity() {

    private val viewModel: HydraPulseViewModel by viewModels {
        HydraPulseViewModel.factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HydraPulseApp(viewModel = viewModel)
        }
    }
}
