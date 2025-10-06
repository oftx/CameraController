package github.oftx.cameracontroller

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import dagger.hilt.android.HiltAndroidApp
import github.oftx.cameracontroller.util.LogManager
import javax.inject.Inject
import javax.inject.Provider

@HiltAndroidApp
class MainApplication : Application(), ImageLoaderFactory {

    // 使用 Provider<ImageLoader> 进行延迟注入，避免循环依赖
    @Inject
    lateinit var imageLoaderProvider: Provider<ImageLoader>

    override fun onCreate() {
        super.onCreate()
        LogManager.addLog("Application starting.")
    }

    // 实现 ImageLoaderFactory 接口
    // Coil 会自动调用这个方法来获取全局的 ImageLoader 实例
    override fun newImageLoader(): ImageLoader {
        return imageLoaderProvider.get()
    }
}