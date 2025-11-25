package com.hybridvoicetotext

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.hybridvoicetotext.ui.MainScreen
import com.hybridvoicetotext.ui.PermissionRequestScreen
import com.hybridvoicetotext.viewmodel.SpeechViewModel

/**
 * Main Activity for Hybrid Voice to Text application
 */
class MainActivity : ComponentActivity() {
    
    private val viewModel: SpeechViewModel by viewModels()
    
    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Request permissions
                    val permissionsState = rememberMultiplePermissionsState(
                        permissions = listOf(
                            Manifest.permission.RECORD_AUDIO,
                            Manifest.permission.INTERNET
                        )
                    )
                    
                    if (permissionsState.allPermissionsGranted) {
                        // All permissions granted, show main screen
                        MainScreen(
                            viewModel = viewModel,
                            onRequestPermission = {
                                permissionsState.launchMultiplePermissionRequest()
                            }
                        )
                    } else {
                        // Request permissions
                        PermissionRequestScreen(
                            onRequestPermission = {
                                permissionsState.launchMultiplePermissionRequest()
                            }
                        )
                    }
                }
            }
        }
    }
}

