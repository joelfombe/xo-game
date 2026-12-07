package com.game.xo_game

import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

private const val TabletMinWidthDp = 600
private const val LocalNetworkPermission = "android.permission.ACCESS_LOCAL_NETWORK"

class MainActivity : ComponentActivity() {
    private val localNetwork = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (resources.configuration.smallestScreenWidthDp < TabletMinWidthDp) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
        }

        requestLocalNetworkAccess()

        setContent {
            App()
        }
    }

    private fun requestLocalNetworkAccess() {
        if (Build.VERSION.SDK_INT < 37) return
        if (checkSelfPermission(LocalNetworkPermission) == PackageManager.PERMISSION_GRANTED) return
        localNetwork.launch(LocalNetworkPermission)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}