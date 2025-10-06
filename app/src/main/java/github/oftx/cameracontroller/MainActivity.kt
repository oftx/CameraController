package github.oftx.cameracontroller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import github.oftx.cameracontroller.data.local.SessionManager
import github.oftx.cameracontroller.navigation.AppNavigation
import github.oftx.cameracontroller.ui.theme.CameraControllerTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    // 不再需要注入和手动设置 ImageLoader
    // @Inject
    // lateinit var imageLoader: ImageLoader

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 不再需要手动设置 Coil
        // Coil.setImageLoader(imageLoader)

        enableEdgeToEdge()
        setContent {
            CameraControllerTheme {
                AppNavigation(sessionManager)
            }
        }
    }
}